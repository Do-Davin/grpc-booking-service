package com.restaurant.booking_service.grpc.service;

import java.util.Optional;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.restaurant.booking.grpc.ListPlacesRequest;
import com.restaurant.booking.grpc.ListPlacesResponse;
import com.restaurant.booking.grpc.PlaceResponse;
import com.restaurant.booking.grpc.PlaceServiceGrpc;
import com.restaurant.booking_service.grpc.client.BranchClient;
import com.restaurant.booking_service.model.entity.Place;
import com.restaurant.booking_service.service.PlaceService;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class PlaceGrpcService extends PlaceServiceGrpc.PlaceServiceImplBase {

    private final Optional<BranchClient> branchClient;
    private final PlaceService placeService;
    private final String localBranchId;

    public PlaceGrpcService(
            Optional<BranchClient> branchClient,
            PlaceService placeService,
            @Value("${app.branch-id}") String localBranchId) {
        this.branchClient = branchClient;
        this.placeService = placeService;
        this.localBranchId = localBranchId;
    }

    @Override
    public void listPlaces(ListPlacesRequest request, StreamObserver<ListPlacesResponse> responseObserver) {
        try {
            int branchId = request.getBranchId();
            if (branchId <= 0) {
                throw Status.INVALID_ARGUMENT
                        .withDescription("Branch id must be a positive number")
                        .asRuntimeException();
            }

            responseObserver.onNext(branchClient.isPresent()
                    ? forwardToBranch(branchClient.get(), request)
                    : listLocalPlaces(branchId));
            responseObserver.onCompleted();

        } catch (StatusRuntimeException e) {
            responseObserver.onError(e);
        } catch (RuntimeException e) {
            log.error("Unexpected error in PlaceService", e);
            responseObserver.onError(
                    Status.INTERNAL
                            .withDescription("Internal server error")
                            .asRuntimeException());
        }
    }

    // Central: routes the request to the branch that owns the places
    private static ListPlacesResponse forwardToBranch(BranchClient client, ListPlacesRequest request) {
        PlaceServiceGrpc.PlaceServiceBlockingStub stub;
        try {
            stub = client.getPlaceStub(String.valueOf(request.getBranchId()));
        } catch (IllegalArgumentException e) {
            throw Status.NOT_FOUND.withDescription(e.getMessage()).asRuntimeException();
        }

        return stub
                .withDeadlineAfter(3, TimeUnit.SECONDS)
                .listPlaces(request);
    }

    // Branch: answers only for its own configured branch id
    private ListPlacesResponse listLocalPlaces(int branchId) {
        int localId = parseLocalBranchId();
        if (branchId != localId) {
            throw Status.FAILED_PRECONDITION
                    .withDescription("This server is branch " + localId + ", not branch " + branchId)
                    .asRuntimeException();
        }

        return ListPlacesResponse.newBuilder()
                .addAllPlaces(placeService.listPlaces(localId).stream()
                        .map(PlaceGrpcService::toResponse)
                        .toList())
                .build();
    }

    private int parseLocalBranchId() {
        try {
            int id = Integer.parseInt(localBranchId.strip());
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException ignored) {
        }
        throw Status.FAILED_PRECONDITION
                .withDescription("This server has no valid app.branch-id")
                .asRuntimeException();
    }

    // Converts an entity into a Protobuf response
    private static PlaceResponse toResponse(Place place) {
        return PlaceResponse.newBuilder()
                .setId(place.getId())
                .setType(PlaceResponse.PlaceType.valueOf(place.getType().name()))
                .setName(place.getName())
                .setCapacity(place.getCapacity())
                .build();
    }
}
