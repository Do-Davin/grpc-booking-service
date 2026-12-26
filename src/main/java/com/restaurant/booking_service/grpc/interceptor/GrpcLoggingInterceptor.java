package com.restaurant.booking_service.grpc.interceptor;

import org.springframework.grpc.server.GlobalServerInterceptor;
import org.springframework.stereotype.Component;
import io.grpc.ForwardingServerCall.SimpleForwardingServerCall;
import io.grpc.Grpc;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCall.Listener;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.Status;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@GlobalServerInterceptor
public class GrpcLoggingInterceptor implements ServerInterceptor {

    @Override
    public <ReqT, RespT> Listener<ReqT> interceptCall(ServerCall<ReqT, RespT> call, Metadata headers,
            ServerCallHandler<ReqT, RespT> next) {

        var startTime = System.nanoTime();
        var method = call.getMethodDescriptor().getFullMethodName();
        var client = call.getAttributes().get(Grpc.TRANSPORT_ATTR_REMOTE_ADDR);
        var server = call.getAttributes().get(Grpc.TRANSPORT_ATTR_LOCAL_ADDR);

        log.info("[RPC] Method: {}", method);
        log.info("[RPC] Client: {}", client);
        log.info("[RPC] Server: {}", server);

        return next.startCall(
                new SimpleForwardingServerCall<ReqT, RespT>(call) {

                    @Override
                    public void close(Status status, Metadata trailers) {
                        var duration = (System.nanoTime() - startTime) / 1_000_000;

                        log.info("[RPC] Status: {}", status.getCode());
                        log.info("[RPC] Duration: {}ms", duration);

                        super.close(status, trailers);
                    }
                }, headers);
    }

}
