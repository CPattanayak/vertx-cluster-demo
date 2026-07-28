package com.example.paymentreceiver.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app.vertx")
public class VertxProperties {

    private int workerInstances = 2;
    private boolean worker = false;
    private String eventBusAddress = "payment.events";
    private boolean kubernetes = false;
    private List<String> clusterMembers = List.of("127.0.0.1:5701", "127.0.0.1:5702", "127.0.0.1:5703", "127.0.0.1:5704");
    private int hazelcastPort = 5704;
    private String kubernetesNamespace = "vertx-cluster";
    private String kubernetesServiceName = "hazelcast-cluster-service";

    public int getWorkerInstances() { return workerInstances; }
    public void setWorkerInstances(int workerInstances) { this.workerInstances = workerInstances; }
    public boolean isWorker() { return worker; }
    public void setWorker(boolean worker) { this.worker = worker; }
    public String getEventBusAddress() { return eventBusAddress; }
    public void setEventBusAddress(String eventBusAddress) { this.eventBusAddress = eventBusAddress; }
    public boolean isKubernetes() { return kubernetes; }
    public void setKubernetes(boolean kubernetes) { this.kubernetes = kubernetes; }
    public List<String> getClusterMembers() { return clusterMembers; }
    public void setClusterMembers(List<String> clusterMembers) { this.clusterMembers = clusterMembers; }
    public int getHazelcastPort() { return hazelcastPort; }
    public void setHazelcastPort(int hazelcastPort) { this.hazelcastPort = hazelcastPort; }
    public String getKubernetesNamespace() { return kubernetesNamespace; }
    public void setKubernetesNamespace(String kubernetesNamespace) { this.kubernetesNamespace = kubernetesNamespace; }
    public String getKubernetesServiceName() { return kubernetesServiceName; }
    public void setKubernetesServiceName(String kubernetesServiceName) { this.kubernetesServiceName = kubernetesServiceName; }
}
