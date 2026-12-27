package com.kidswear.catalog.grpc;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import java.io.File;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

// SmartLifecycle starts the Netty gRPC server with Spring Boot and stops it cleanly on shutdown,
// while staying unloaded during @WebMvcTest web-slice tests.
@Component
public class GrpcServerRunner implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(GrpcServerRunner.class);

    private final CatalogInventoryGrpcImpl grpcService;
    private final int port;
    private final boolean tlsEnabled;
    private final String certChainFile;
    private final String privateKeyFile;

    private Server server;
    private volatile boolean running = false;

    public GrpcServerRunner(
            CatalogInventoryGrpcImpl grpcService,
            @Value("${grpc.server.port:9092}") int port,
            @Value("${grpc.server.tls.enabled:false}") boolean tlsEnabled,
            @Value("${grpc.server.tls.cert-chain-file:}") String certChainFile,
            @Value("${grpc.server.tls.private-key-file:}") String privateKeyFile) {
        this.grpcService = grpcService;
        this.port = port;
        this.tlsEnabled = tlsEnabled;
        this.certChainFile = certChainFile;
        this.privateKeyFile = privateKeyFile;
    }

    @Override
    public void start() {
        try {
            ServerBuilder<?> builder = ServerBuilder.forPort(port)
                    .addService(grpcService);

            if (tlsEnabled && certChainFile != null && !certChainFile.isBlank()
                    && privateKeyFile != null && !privateKeyFile.isBlank()) {
                builder.useTransportSecurity(new File(certChainFile), new File(privateKeyFile));
                log.info("Starting gRPC server with TLS on port {}", port);
            } else {
                log.info("Starting gRPC server in plaintext mode on port {}", port);
            }

            this.server = builder.build().start();
            this.running = true;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to start gRPC server on port " + port, ex);
        }
    }

    @Override
    public void stop() {
        if (this.server != null) {
            this.server.shutdown();
            this.running = false;
            log.info("Stopped gRPC server on port {}", port);
        }
    }

    @Override
    public boolean isRunning() {
        return this.running;
    }
}
