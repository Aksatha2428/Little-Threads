package com.kidswear.billing.grpc;

import com.kidswear.billing.grpc.v1.BillingServiceGrpc;
import com.kidswear.billing.grpc.v1.GetInvoiceRequest;
import com.kidswear.billing.invoice.InvoiceService;
import com.kidswear.billing.payment.PaymentService;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.netty.shaded.io.grpc.netty.GrpcSslContexts;
import io.grpc.netty.shaded.io.grpc.netty.NettyChannelBuilder;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import io.grpc.netty.shaded.io.netty.handler.ssl.ClientAuth;
import io.grpc.netty.shaded.io.netty.handler.ssl.SslContext;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GrpcMtlsTest {

    @Test
    void grpcServerFailsClosedWithoutClientCertAndAcceptsValidMtlsClient() throws Exception {
        Path certsDir = Path.of("..", "certs");
        Path caCrt = certsDir.resolve("ca.crt");
        Path serverCrt = certsDir.resolve("billing-service.crt");
        Path serverKey = certsDir.resolve("billing-service.key");
        Path clientCrt = certsDir.resolve("smoke-client.crt");
        Path clientKey = certsDir.resolve("smoke-client.key");

        Assumptions.assumeTrue(
                Files.exists(caCrt) && Files.exists(serverCrt) && Files.exists(serverKey)
                        && Files.exists(clientCrt) && Files.exists(clientKey),
                "Local mTLS certs not generated; skipping live handshake test"
        );

        SslContext serverSsl = GrpcSslContexts.forServer(serverCrt.toFile(), serverKey.toFile())
                .trustManager(caCrt.toFile())
                .clientAuth(ClientAuth.REQUIRE)
                .build();

        BillingGrpcService service = new BillingGrpcService(
                Mockito.mock(InvoiceService.class),
                Mockito.mock(PaymentService.class),
                Mockito.mock(OrderGrpcClient.class)
        );

        Server server = NettyServerBuilder.forPort(0)
                .sslContext(serverSsl)
                .addService(service)
                .build()
                .start();

        ManagedChannel noCertChannel = null;
        ManagedChannel mtlsChannel = null;
        try {
            int port = server.getPort();

            // 1. Client without a client certificate must fail closed at TLS handshake
            SslContext noCertSsl = GrpcSslContexts.forClient()
                    .trustManager(caCrt.toFile())
                    .build();
            noCertChannel = NettyChannelBuilder.forAddress("localhost", port)
                    .sslContext(noCertSsl)
                    .build();
            BillingServiceGrpc.BillingServiceBlockingStub noCertStub =
                    BillingServiceGrpc.newBlockingStub(noCertChannel);

            assertThatThrownBy(() -> noCertStub.getInvoice(GetInvoiceRequest.newBuilder().build()))
                    .isInstanceOf(StatusRuntimeException.class)
                    .satisfies(ex -> assertThat(((StatusRuntimeException) ex).getStatus().getCode())
                            .isEqualTo(Status.Code.UNAVAILABLE));

            // 2. Client with valid CA-signed client cert completes mTLS and reaches BillingGrpcService
            SslContext mtlsSsl = GrpcSslContexts.forClient()
                    .keyManager(clientCrt.toFile(), clientKey.toFile())
                    .trustManager(caCrt.toFile())
                    .build();
            mtlsChannel = NettyChannelBuilder.forAddress("localhost", port)
                    .sslContext(mtlsSsl)
                    .build();
            BillingServiceGrpc.BillingServiceBlockingStub mtlsStub =
                    BillingServiceGrpc.newBlockingStub(mtlsChannel);

            assertThatThrownBy(() -> mtlsStub.getInvoice(GetInvoiceRequest.newBuilder().build()))
                    .isInstanceOf(StatusRuntimeException.class)
                    .satisfies(ex -> assertThat(((StatusRuntimeException) ex).getStatus().getCode())
                            .isEqualTo(Status.Code.INVALID_ARGUMENT));
        } finally {
            if (noCertChannel != null) {
                noCertChannel.shutdownNow().awaitTermination(3, TimeUnit.SECONDS);
            }
            if (mtlsChannel != null) {
                mtlsChannel.shutdownNow().awaitTermination(3, TimeUnit.SECONDS);
            }
            server.shutdownNow().awaitTermination(3, TimeUnit.SECONDS);
        }
    }
}
