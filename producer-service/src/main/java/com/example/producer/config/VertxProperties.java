package com.example.producer.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app.vertx")
public class VertxProperties {

    /** Number of Vert.x ProducerVerticle instances to deploy (worker pool size). */
    private int workerInstances = 2;

    /** Whether verticles run as Vert.x "worker" verticles (blocking-friendly thread pool). */
    private boolean worker = true;

    /** Event bus address used to publish messages to the receiver cluster (generic/default). */
    private String eventBusAddress = "event.ingest";

    /** Event bus address used to publish order events (consumed by OrderReceiverVerticle). */
    private String orderEventBusAddress = "order.events";

    /** Event bus address used to publish payment events (consumed by PaymentReceiverVerticle). */
    private String paymentEventBusAddress = "payment.events";

    /**
     * Whether Hazelcast cluster discovery should use Kubernetes-based member discovery
     * instead of the static TCP-IP member list. true in application-prod.yml,
     * false in application-dev.yml / application-local.yml.
     */
    private boolean kubernetes = false;

    /** Static "host:port" member list used for TCP-IP discovery (dev/local clustering). */
    private List<String> clusterMembers = List.of("127.0.0.1:5701", "127.0.0.1:5702");

    /**
     * Local port this node's Hazelcast member binds to. Only needs to be distinct from
     * other nodes when running multiple services as separate local JVM processes sharing
     * 127.0.0.1 (see application-local.yml).
     */
    private int hazelcastPort = 5701;

    /** Kubernetes namespace to search for peer pods (used only when kubernetes=true). */
    private String kubernetesNamespace = "vertx-cluster";

    /** Kubernetes headless Service name fronting the Hazelcast cluster members. */
    private String kubernetesServiceName = "hazelcast-cluster-service";

    public int getWorkerInstances() {
        return workerInstances;
    }

    public void setWorkerInstances(int workerInstances) {
        this.workerInstances = workerInstances;
    }

    public boolean isWorker() {
        return worker;
    }

    public void setWorker(boolean worker) {
        this.worker = worker;
    }

    public String getEventBusAddress() {
        return eventBusAddress;
    }

    public void setEventBusAddress(String eventBusAddress) {
        this.eventBusAddress = eventBusAddress;
    }

    public String getOrderEventBusAddress() {
        return orderEventBusAddress;
    }

    public void setOrderEventBusAddress(String orderEventBusAddress) {
        this.orderEventBusAddress = orderEventBusAddress;
    }

    public String getPaymentEventBusAddress() {
        return paymentEventBusAddress;
    }

    public void setPaymentEventBusAddress(String paymentEventBusAddress) {
        this.paymentEventBusAddress = paymentEventBusAddress;
    }

    public boolean isKubernetes() {
        return kubernetes;
    }

    public void setKubernetes(boolean kubernetes) {
        this.kubernetes = kubernetes;
    }

    public List<String> getClusterMembers() {
        return clusterMembers;
    }

    public void setClusterMembers(List<String> clusterMembers) {
        this.clusterMembers = clusterMembers;
    }

    public int getHazelcastPort() {
        return hazelcastPort;
    }

    public void setHazelcastPort(int hazelcastPort) {
        this.hazelcastPort = hazelcastPort;
    }

    public String getKubernetesNamespace() {
        return kubernetesNamespace;
    }

    public void setKubernetesNamespace(String kubernetesNamespace) {
        this.kubernetesNamespace = kubernetesNamespace;
    }

    public String getKubernetesServiceName() {
        return kubernetesServiceName;
    }

    public void setKubernetesServiceName(String kubernetesServiceName) {
        this.kubernetesServiceName = kubernetesServiceName;
    }
}
