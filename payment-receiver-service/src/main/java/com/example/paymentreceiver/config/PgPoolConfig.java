package com.example.paymentreceiver.config;

import io.vertx.core.Vertx;
import io.vertx.pgclient.PgConnectOptions;
import io.vertx.pgclient.PgPool;
import io.vertx.sqlclient.PoolOptions;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Non-blocking reactive Postgres connection pool (Vert.x Reactive SQL Client).
 * Points at the SAME shared Postgres instance/database as the other receiver
 * microservices and producer-service — this service only ever touches its own table.
 */
@Configuration
@EnableConfigurationProperties(PgProperties.class)
public class PgPoolConfig {

    @Bean
    public PgPool pgPool(Vertx vertx, PgProperties props) {
        PgConnectOptions connectOptions = new PgConnectOptions()
                .setHost(props.getHost())
                .setPort(props.getPort())
                .setDatabase(props.getDatabase())
                .setUser(props.getUsername())
                .setPassword(props.getPassword());

        PoolOptions poolOptions = new PoolOptions()
                .setMaxSize(props.getMaxPoolSize());

        return PgPool.pool(vertx, connectOptions, poolOptions);
    }
}
