package tn.esprit.cityfix.gateway;

import java.net.ServerSocket;
import java.net.Socket;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class InfrastructureGatewayTest {
    @Test
    void streamsBinaryDataInBothDirections() throws Exception {
        try (var backend = new ServerSocket(0, 1, java.net.InetAddress.getByName("127.0.0.1"))) {
            backend.setSoTimeout(5000);
            var relay = InfrastructureGateway.relay("127.0.0.1", 0, "127.0.0.1", backend.getLocalPort());
            try (var client = new Socket("127.0.0.1", relay.port());
                 var server = backend.accept()) {
                client.setSoTimeout(5000);
                server.setSoTimeout(5000);
                byte[] frame = {65, 77, 81, 80, 0, 0, 9, 1};
                client.getOutputStream().write(frame);
                assertArrayEquals(frame, server.getInputStream().readNBytes(frame.length));
                server.getOutputStream().write(frame);
                assertArrayEquals(frame, client.getInputStream().readNBytes(frame.length));
            } finally {
                relay.disposeNow();
            }
        }
    }
}
