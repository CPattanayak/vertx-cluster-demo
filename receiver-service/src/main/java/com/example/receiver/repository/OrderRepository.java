package com.example.receiver.repository;

import com.example.receiver.model.OrderRecord;
import io.vertx.core.Future;
import io.vertx.pgclient.PgPool;
import io.vertx.sqlclient.Row;
import io.vertx.sqlclient.RowSet;
import io.vertx.sqlclient.templates.RowMapper;
import io.vertx.sqlclient.templates.SqlTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Non-blocking data access for the `orders` table, following the same
 * Vert.x SQL Client Templates pattern as {@link EventRepository}.
 */
@Repository
public class OrderRepository {

    private static final RowMapper<OrderRecord> ROW_MAPPER = OrderRepository::mapRow;

    private final PgPool pool;

    public OrderRepository(PgPool pool) {
        this.pool = pool;
    }

    private static OrderRecord mapRow(Row row) {
        return new OrderRecord(
                row.getString("id"),
                row.getString("order_id"),
                row.getString("customer_id"),
                row.getString("payload"),
                row.getString("status"),
                row.getString("source"),
                row.getOffsetDateTime("created_at"),
                row.getOffsetDateTime("received_at"),
                row.getString("processed_by_node")
        );
    }

    public Future<Void> save(OrderRecord order) {
        Map<String, Object> params = new HashMap<>();
        params.put("id", order.id());
        params.put("orderId", order.orderId());
        params.put("customerId", order.customerId());
        params.put("payload", order.payload());
        params.put("status", order.status());
        params.put("source", order.source());
        params.put("createdAt", order.createdAt());
        params.put("receivedAt", order.receivedAt());
        params.put("processedByNode", order.processedByNode());

        return SqlTemplate
                .forUpdate(pool, """
                        INSERT INTO orders (id, order_id, customer_id, payload, status, source, created_at, received_at, processed_by_node)
                        VALUES (#{id}, #{orderId}, #{customerId}, #{payload}, #{status}, #{source}, #{createdAt}, #{receivedAt}, #{processedByNode})
                        """)
                .execute(params)
                .mapEmpty();
    }

    public Future<List<OrderRecord>> findAll() {
        return SqlTemplate
                .forQuery(pool, "SELECT * FROM orders ORDER BY created_at DESC")
                .mapTo(ROW_MAPPER)
                .execute(Map.of())
                .map(OrderRepository::toList);
    }

    public Future<OrderRecord> findById(String id) {
        return SqlTemplate
                .forQuery(pool, "SELECT * FROM orders WHERE id = #{id}")
                .mapTo(ROW_MAPPER)
                .execute(Map.of("id", id))
                .map(rows -> {
                    var it = rows.iterator();
                    return it.hasNext() ? it.next() : null;
                });
    }

    private static List<OrderRecord> toList(RowSet<OrderRecord> rows) {
        List<OrderRecord> list = new ArrayList<>();
        rows.forEach(list::add);
        return list;
    }
}
