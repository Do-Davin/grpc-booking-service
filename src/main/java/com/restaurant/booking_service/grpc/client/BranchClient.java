package com.restaurant.booking_service.grpc.client;

import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import com.restaurant.booking.grpc.HealthServiceGrpc;
import com.restaurant.booking.grpc.PlaceServiceGrpc;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import jakarta.annotation.PreDestroy;

@Component
@ConditionalOnProperty(name = "app.role", havingValue = "central")
public class BranchClient {

    private final Map<String, ManagedChannel> channels = new HashMap<>();

    public BranchClient(
            @Value("${app.branch-addresses}") String branchAddresses) {
        for (String branchAddress : branchAddresses.split(",")) {
            String[] parts = branchAddress.split("=", 2);

            channels.put(
                    parts[0],
                    ManagedChannelBuilder
                            .forTarget(parts[1])
                            .usePlaintext()
                            .build());
        }
    }

    public HealthServiceGrpc.HealthServiceBlockingStub getHealthStub(String branchId) {
        return HealthServiceGrpc.newBlockingStub(getChannel(branchId));
    }

    public PlaceServiceGrpc.PlaceServiceBlockingStub getPlaceStub(String branchId) {
        return PlaceServiceGrpc.newBlockingStub(getChannel(branchId));
    }

    private ManagedChannel getChannel(String branchId) {
        if (!channels.containsKey(branchId)) {
            throw new IllegalArgumentException("Unknown branch: " + branchId);
        }

        return channels.get(branchId);
    }

    @PreDestroy
    public void close() {
        channels.values().forEach(ManagedChannel::shutdown);
    }
}
