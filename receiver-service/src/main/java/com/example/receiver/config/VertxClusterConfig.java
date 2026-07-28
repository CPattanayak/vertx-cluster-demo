package com.example.receiver.config;

import com.example.receiver.verticle.OrderReceiverVerticle;
import com.example.receiver.verticle.PaymentReceiverVerticle;
import com.example.receiver.verticle.ReceiverVerticle;
import com.hazelcast.config.Config;
import com.hazelcast.config.JoinConfig;
import com.hazelcast.config.NetworkConfig;
import com.hazelcast.config.TcpIpConfig;
import io.vertx.core.DeploymentOptions;
import io.vertx.core.Future;
import io.vertx.core.Verticle;
import io.vertx.core.Vertx;
import io.vertx.core.VertxOptions;
import io.vertx.spi.cluster.hazelcast.HazelcastClusterManager;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Bootstraps a clustered Vert.x instance using Hazelcast as the cluster manager, joining
 * the same logical cluster as producer-service, and deploys THREE independent receiver
 * verticle groups side by side:
 *
 *   - ReceiverVerticle (generic catch-all)  -> app.vertx.generic.*  -> `events` table
 *   - OrderReceiverVerticle                 -> app.vertx.order.*   -> `orders` table
 *   - PaymentReceiverVerticle               -> app.vertx.payment.* -> `payments` table
 *
 * Each listens on its own event-bus address and has its own configurable worker-pool
 * size, so order-processing and payment-processing can be scaled independently of each
 * other and of the generic receiver, without needing separate microservices. To add a
 * new receiver domain, add a nested ReceiverConfig to VertxProperties, write a verticle +
 * persistence service + repository following the same pattern, and deploy it here.
 *
 * Hazelcast config is built programmatically. Dev/local uses static TCP-IP member
 * discovery; prod/Kubernetes uses the hazelcast-kubernetes discovery plugin, selected
 * via app.vertx.kubernetes.
 */
@Configuration
@EnableConfigurationProperties(VertxProperties.class)
public class VertxClusterConfig {

    private static final Logger log = LoggerFactory.getLogger(VertxClusterConfig.class);

    private Vertx vertx;

    @Bean
    public Vertx vertx(VertxProperties properties) throws Exception {
        HazelcastClusterManager clusterManager = new HazelcastClusterManager(buildHazelcastConfig(properties));

        VertxOptions options = new VertxOptions()
                .setClusterManager(clusterManager);

        CompletableFuture<Vertx> future = new CompletableFuture<>();
        Vertx.clusteredVertx(options, ar -> {
            if (ar.succeeded()) {
                future.complete(ar.result());
            } else {
                future.completeExceptionally(ar.cause());
            }
        });

        this.vertx = future.get(60, TimeUnit.SECONDS);
        log.info("Clustered Vert.x instance started (Hazelcast cluster manager) on receiver-service, kubernetes={}",
                properties.isKubernetes());

        deployReceiver("ReceiverVerticle (generic)", properties.getGeneric(), properties.isWorker(),
                () -> new ReceiverVerticle(properties.getGeneric().getEventBusAddress()));

        deployReceiver("OrderReceiverVerticle", properties.getOrder(), properties.isWorker(),
                () -> new OrderReceiverVerticle(properties.getOrder().getEventBusAddress()));

        deployReceiver("PaymentReceiverVerticle", properties.getPayment(), properties.isWorker(),
                () -> new PaymentReceiverVerticle(properties.getPayment().getEventBusAddress()));

        return this.vertx;
    }

    private void deployReceiver(String label, VertxProperties.ReceiverConfig config, boolean worker,
                                 Supplier<Verticle> factory) {
        DeploymentOptions deploymentOptions = new DeploymentOptions()
                .setInstances(config.getWorkerInstances())
                .setWorker(worker);

        Future<String> deployFuture = this.vertx.deployVerticle(factory, deploymentOptions);

        deployFuture
                .onSuccess(id -> log.info("Deployed {} x {} listening on '{}', deployment id={}",
                        config.getWorkerInstances(), label, config.getEventBusAddress(), id))
                .onFailure(err -> log.error("Failed to deploy {}", label, err));
    }

    private Config buildHazelcastConfig(VertxProperties properties) {
        Config config = new Config();
        // Must match on every node for them to join the same cluster.
        config.setClusterName("vertx-cluster");
        config.setInstanceName("receiver-hazelcast-node");

        NetworkConfig networkConfig = config.getNetworkConfig();
        networkConfig.setPort(properties.getHazelcastPort());
        networkConfig.setPortAutoIncrement(false);

        JoinConfig joinConfig = networkConfig.getJoin();
        joinConfig.getMulticastConfig().setEnabled(false);
        joinConfig.getAutoDetectionConfig().setEnabled(false);

        if (properties.isKubernetes()) {
            joinConfig.getKubernetesConfig()
                    .setEnabled(true)
                    .setProperty("namespace", properties.getKubernetesNamespace())
                    .setProperty("service-name", properties.getKubernetesServiceName());
            log.info("Hazelcast discovery: Kubernetes (namespace={}, service={})",
                    properties.getKubernetesNamespace(), properties.getKubernetesServiceName());
        } else {
            TcpIpConfig tcpIpConfig = joinConfig.getTcpIpConfig();
            tcpIpConfig.setEnabled(true);
            properties.getClusterMembers().forEach(tcpIpConfig::addMember);
            log.info("Hazelcast discovery: TCP-IP (members={}, localPort={})",
                    properties.getClusterMembers(), properties.getHazelcastPort());
        }

        return config;
    }

    @PreDestroy
    public void shutdown() {
        if (vertx != null) {
            vertx.close();
        }
    }
}
