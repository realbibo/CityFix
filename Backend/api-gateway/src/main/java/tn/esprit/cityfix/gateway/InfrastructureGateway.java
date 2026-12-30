package tn.esprit.cityfix.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Mono;
import reactor.netty.DisposableServer;
import reactor.netty.tcp.TcpClient;
import reactor.netty.tcp.TcpServer;

/** Fixed destinations only. Preserve both Eureka HTTP and RabbitMQ AMQP frames. */
@Configuration
class InfrastructureGateway {
    @Value("${relay.registry-port:18761}")
    int registryListenPort;

    @Value("${relay.broker-port:15673}")
    int brokerListenPort;

    @Bean(destroyMethod = "disposeNow")
    DisposableServer registryRelay(@Value("${RELAY_BIND:127.0.0.1}") String bind,
                                   @Value("${REGISTRY_HOST:localhost}") String host,
                                   @Value("${REGISTRY_PORT:8761}") int port) {
        return relay(bind, registryListenPort, host, port);
    }

    @Bean(destroyMethod = "disposeNow")
    DisposableServer brokerRelay(@Value("${RELAY_BIND:127.0.0.1}") String bind,
                                 @Value("${BROKER_HOST:localhost}") String host,
                                 @Value("${BROKER_PORT:5672}") int port) {
        return relay(bind, brokerListenPort, host, port);
    }

    static DisposableServer relay(String bind, int listenPort, String host, int port) {
        TcpClient upstream = TcpClient.create().host(host).port(port);
        return TcpServer.create().host(bind).port(listenPort)
                .handle((in, out) -> Mono.usingWhen(upstream.connect(),
                        peer -> Mono.firstWithSignal(
                                peer.outbound().send(in.receive().retain()).then(),
                                out.send(peer.inbound().receive().retain()).then()),
                        peer -> {
                            peer.dispose();
                            return peer.onDispose();
                        }))
                .bindNow();
    }
}
