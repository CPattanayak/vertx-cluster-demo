package com.example.receiver.config;

import io.vertx.core.Vertx;
import io.vertx.pgclient.PgConnectOptions;
import io.vertx.pgclient.PgPool;
import io.vertx.sqlclient.PoolOptions;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Non-blocking reactive Postgres connection pool (Vert.x Reactive SQL Client).
 * Replaces the traditional blocking JDBC DataSource used by Spring Data JPA/Hibernate.
 * All queries issued against this pool run on Vert.x's event loop without blocking a thread.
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

        // Shares the same clustered Vert.x instance/event loops used by the ReceiverVerticle
        return PgPool.pool(vertx, connectOptions, poolOptions);
    }
}
