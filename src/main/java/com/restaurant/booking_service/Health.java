package com.restaurant.booking_service;

import org.springframework.stereotype.Service;
import com.restaurant.booking.grpc.HealthServiceGrpc;
import com.restaurant.booking.grpc.PingRequest;
import com.restaurant.booking.grpc.PingResponse;

import io.grpc.stub.StreamObserver;

@Service
public class Health extends HealthServiceGrpc.HealthServiceImplBase {

    @Override
    public void ping(PingRequest request, StreamObserver<PingResponse> responseObserver) {
        var response = PingResponse.newBuilder()
                .setMessage("Pong")
                .build();

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }
}
