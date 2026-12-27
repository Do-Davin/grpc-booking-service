package com.restaurant.booking_service.grpc.service;

import java.util.NoSuchElementException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import com.restaurant.booking.grpc.BranchResponse;
import com.restaurant.booking.grpc.BranchServiceGrpc;
import com.restaurant.booking.grpc.CreateBranchRequest;
import com.restaurant.booking.grpc.ListBranchesRequest;
import com.restaurant.booking.grpc.ListBranchesResponse;
import com.restaurant.booking.grpc.UpdateBranchRequest;
import com.restaurant.booking_service.model.entity.Branch;
import com.restaurant.booking_service.service.BranchService;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.role", havingValue = "central")
public class BranchGrpcService extends BranchServiceGrpc.BranchServiceImplBase {

    private static final String BRANCH_NAME_KEY = "branches_name_key";

    private final BranchService branchService;

    @Override
    public void createBranch(CreateBranchRequest request, StreamObserver<BranchResponse> responseObserver) {
        try {
            Branch branch = branchService.createBranch(
                    request.getName(),
                    request.hasAddress() ? request.getAddress() : null,
                    request.hasPhone() ? request.getPhone() : null);

            responseObserver.onNext(toResponse(branch));
            responseObserver.onCompleted();

        } catch (RuntimeException e) {
            responseObserver.onError(toStatus(e));
        }
    }

    @Override
    public void updateBranch(UpdateBranchRequest request, StreamObserver<BranchResponse> responseObserver) {
        try {
            Branch branch = branchService.updateBranch(
                    request.getId(),
                    request.getName(),
                    request.hasAddress() ? request.getAddress() : null,
                    request.hasPhone() ? request.getPhone() : null,
                    request.hasActive() ? request.getActive() : null);

            responseObserver.onNext(toResponse(branch));
            responseObserver.onCompleted();

        } catch (RuntimeException e) {
            responseObserver.onError(toStatus(e));
        }
    }

    @Override
    public void listBranches(ListBranchesRequest request, StreamObserver<ListBranchesResponse> responseObserver) {
        try {
            responseObserver.onNext(
                    ListBranchesResponse.newBuilder()
                            .addAllBranches(branchService.listBranches().stream()
                                    .map(BranchGrpcService::toResponse)
                                    .toList())
                            .build());
            responseObserver.onCompleted();

        } catch (RuntimeException e) {
            responseObserver.onError(toStatus(e));
        }
    }

    // Converts an entity into a Protobuf response
    private static BranchResponse toResponse(Branch branch) {
        BranchResponse.Builder response = BranchResponse.newBuilder()
                .setId(branch.getId())
                .setName(branch.getName())
                .setActive(branch.isActive());

        if (branch.getAddress() != null) {
            response.setAddress(branch.getAddress());
        }
        if (branch.getPhone() != null) {
            response.setPhone(branch.getPhone());
        }
        return response.build();
    }

    // Converts Java exceptions into gRPC status codes
    private static StatusRuntimeException toStatus(RuntimeException e) {
        Status status = switch (e) {
            case ConstraintViolationException v -> Status.INVALID_ARGUMENT.withDescription(v.getMessage());
            case IllegalArgumentException v -> Status.INVALID_ARGUMENT.withDescription(v.getMessage());
            case NoSuchElementException v -> Status.NOT_FOUND.withDescription(v.getMessage());
            case DataIntegrityViolationException v when violates(v, BRANCH_NAME_KEY) ->
                Status.ALREADY_EXISTS.withDescription("A branch with that name already exists");
            default -> {
                log.error("Unexpected error in BranchService", e);
                yield Status.INTERNAL.withDescription("Internal server error");
            }
        };
        return status.asRuntimeException();
    }

    private static boolean violates(Throwable e, String constraintName) {
        for (Throwable cause = e; cause != null; cause = cause.getCause()) {
            if (cause instanceof org.hibernate.exception.ConstraintViolationException violation) {
                return constraintName.equals(violation.getConstraintName());
            }
        }
        return false;
    }
}
