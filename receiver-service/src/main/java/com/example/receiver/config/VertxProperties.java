package com.example.receiver.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Configuration for the clustered Vert.x instance and its receiver verticles.
 *
 * This service can run MULTIPLE independent receivers side by side — e.g. a generic
 * catch-all receiver, an "order" receiver, and a "payment" receiver — each listening
 * on its own event-bus address, each with its own configurable worker pool, and each
 * persisting into its own table. See {@link ReceiverConfig} and the three nested
 * receiver groups below (generic/order/payment).
 */
@ConfigurationProperties(prefix = "app.vertx")
public class VertxProperties {

    /** Whether verticles run on Vert.x's worker thread pool. False since persistence is non-blocking. */
    private boolean worker = false;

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
    private int hazelcastPort = 5702;

    /** Kubernetes namespace to search for peer pods (used only when kubernetes=true). */
    private String kubernetesNamespace = "vertx-cluster";

    /** Kubernetes headless Service name fronting the Hazelcast cluster members. */
    private String kubernetesServiceName = "hazelcast-cluster-service";

    /** Generic catch-all receiver (writes to the `events` table). */
    private ReceiverConfig generic = new ReceiverConfig("event.ingest", 2);

    /** Order-domain receiver (writes to the `orders` table). */
    private ReceiverConfig order = new ReceiverConfig("order.events", 2);

    /** Payment-domain receiver (writes to the `payments` table). */
    private ReceiverConfig payment = new ReceiverConfig("payment.events", 2);

    public boolean isWorker() {
        return worker;
    }

    public void setWorker(boolean worker) {
        this.worker = worker;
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

    public ReceiverConfig getGeneric() {
        return generic;
    }

    public void setGeneric(ReceiverConfig generic) {
        this.generic = generic;
    }

    public ReceiverConfig getOrder() {
        return order;
    }

    public void setOrder(ReceiverConfig order) {
        this.order = order;
    }

    public ReceiverConfig getPayment() {
        return payment;
    }

    public void setPayment(ReceiverConfig payment) {
        this.payment = payment;
    }

    /** Per-receiver settings: which event-bus address it listens on, and its worker pool size. */
    public static class ReceiverConfig {
        private String eventBusAddress;
        private int workerInstances;

        public ReceiverConfig() {
        }

        public ReceiverConfig(String eventBusAddress, int workerInstances) {
            this.eventBusAddress = eventBusAddress;
            this.workerInstances = workerInstances;
        }

        public String getEventBusAddress() {
            return eventBusAddress;
        }

        public void setEventBusAddress(String eventBusAddress) {
            this.eventBusAddress = eventBusAddress;
        }

        public int getWorkerInstances() {
            return workerInstances;
        }

        public void setWorkerInstances(int workerInstances) {
            this.workerInstances = workerInstances;
        }
    }
}
