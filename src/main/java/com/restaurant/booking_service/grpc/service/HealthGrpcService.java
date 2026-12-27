package com.restaurant.booking_service.grpc.service;

import java.util.Optional;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Service;
import com.restaurant.booking.grpc.HealthServiceGrpc;
import com.restaurant.booking.grpc.PingRequest;
import com.restaurant.booking.grpc.PingResponse;
import com.restaurant.booking_service.grpc.client.BranchClient;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;

@Service
public class HealthGrpcService extends HealthServiceGrpc.HealthServiceImplBase {

    private final Optional<BranchClient> branchClient;

    public HealthGrpcService(Optional<BranchClient> branchClient) {
        this.branchClient = branchClient;
    }

    @Override
    public void ping(PingRequest request, StreamObserver<PingResponse> responseObserver) {

        String branchId = request.getBranchId();

        try {
            if (branchId.isEmpty()) {
                responseObserver.onNext(
                        PingResponse.newBuilder()
                                .setMessage("Pong")
                                .build());
            } else if (branchClient.isPresent()) {
                responseObserver.onNext(
                        branchClient.get()
                                .getHealthStub(branchId)
                                .withDeadlineAfter(3, TimeUnit.SECONDS)
                                .ping(PingRequest.newBuilder().build()));
            } else {
                responseObserver.onError(
                        Status.FAILED_PRECONDITION
                                .withDescription("Only central can forward requests")
                                .asRuntimeException());
                return;
            }

            responseObserver.onCompleted();

        } catch (IllegalArgumentException e) {
            responseObserver.onError(
                    Status.NOT_FOUND
                            .withDescription(e.getMessage())
                            .asRuntimeException());
        } catch (StatusRuntimeException e) {
            responseObserver.onError(e);
        }
    }
}
