package com.restaurant.booking_service.grpc.client;

import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import com.restaurant.booking.grpc.HealthServiceGrpc;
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

    public HealthServiceGrpc.HealthServiceBlockingStub getStub(String branchId) {
        if (!channels.containsKey(branchId)) {
            throw new IllegalArgumentException("Unknown branch: " + branchId);
        }

        return HealthServiceGrpc.newBlockingStub(channels.get(branchId));
    }

    @PreDestroy
    public void close() {
        channels.values().forEach(ManagedChannel::shutdown);
    }
}
