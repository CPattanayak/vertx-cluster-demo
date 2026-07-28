package com.example.eventreceiver.config;

import com.example.eventreceiver.verticle.EventReceiverVerticle;
import com.hazelcast.config.Config;
import com.hazelcast.config.JoinConfig;
import com.hazelcast.config.NetworkConfig;
import com.hazelcast.config.TcpIpConfig;
import io.vertx.core.DeploymentOptions;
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

/**
 * Bootstraps a clustered Vert.x instance using Hazelcast, joining the SAME logical
 * cluster ("vertx-cluster") as producer-service and the other two standalone receiver
 * microservices (order-receiver-service, payment-receiver-service). This service only
 * deploys EventReceiverVerticle, listening on "event.ingest" and persisting into the
 * shared Postgres database's `events` table.
 */
@Configuration
@EnableConfigurationProperties(VertxProperties.class)
public class VertxClusterConfig {

    private static final Logger log = LoggerFactory.getLogger(VertxClusterConfig.class);

    private Vertx vertx;

    @Bean
    public Vertx vertx(VertxProperties properties) throws Exception {
        HazelcastClusterManager clusterManager = new HazelcastClusterManager(buildHazelcastConfig(properties));

        VertxOptions options = new VertxOptions().setClusterManager(clusterManager);

        CompletableFuture<Vertx> future = new CompletableFuture<>();
        Vertx.clusteredVertx(options, ar -> {
            if (ar.succeeded()) future.complete(ar.result());
            else future.completeExceptionally(ar.cause());
        });

        this.vertx = future.get(60, TimeUnit.SECONDS);
        log.info("Clustered Vert.x instance started (Hazelcast) on event-receiver-service, kubernetes={}",
                properties.isKubernetes());

        DeploymentOptions deploymentOptions = new DeploymentOptions()
                .setInstances(properties.getWorkerInstances())
                .setWorker(properties.isWorker());

        this.vertx.deployVerticle(
                        () -> new EventReceiverVerticle(properties.getEventBusAddress()),
                        deploymentOptions)
                .onSuccess(id -> log.info("Deployed {} x EventReceiverVerticle listening on '{}', deployment id={}",
                        properties.getWorkerInstances(), properties.getEventBusAddress(), id))
                .onFailure(err -> log.error("Failed to deploy EventReceiverVerticle", err));

        return this.vertx;
    }

    private Config buildHazelcastConfig(VertxProperties properties) {
        Config config = new Config();
        config.setClusterName("vertx-cluster");
        config.setInstanceName("event-receiver-hazelcast-node");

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
