package com.example.receiver.repository;

import com.example.receiver.model.PaymentRecord;
import io.vertx.core.Future;
import io.vertx.pgclient.PgPool;
import io.vertx.sqlclient.Row;
import io.vertx.sqlclient.RowSet;
import io.vertx.sqlclient.templates.RowMapper;
import io.vertx.sqlclient.templates.SqlTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Non-blocking data access for the `payments` table, following the same
 * Vert.x SQL Client Templates pattern as {@link EventRepository}.
 */
@Repository
public class PaymentRepository {

    private static final RowMapper<PaymentRecord> ROW_MAPPER = PaymentRepository::mapRow;

    private final PgPool pool;

    public PaymentRepository(PgPool pool) {
        this.pool = pool;
    }

    private static PaymentRecord mapRow(Row row) {
        return new PaymentRecord(
                row.getString("id"),
                row.getString("order_id"),
                row.getBigDecimal("amount"),
                row.getString("currency"),
                row.getString("status"),
                row.getString("source"),
                row.getOffsetDateTime("created_at"),
                row.getOffsetDateTime("received_at"),
                row.getString("processed_by_node")
        );
    }

    public Future<Void> save(PaymentRecord payment) {
        Map<String, Object> params = new HashMap<>();
        params.put("id", payment.id());
        params.put("orderId", payment.orderId());
        params.put("amount", payment.amount() != null ? payment.amount() : BigDecimal.ZERO);
        params.put("currency", payment.currency());
        params.put("status", payment.status());
        params.put("source", payment.source());
        params.put("createdAt", payment.createdAt());
        params.put("receivedAt", payment.receivedAt());
        params.put("processedByNode", payment.processedByNode());

        return SqlTemplate
                .forUpdate(pool, """
                        INSERT INTO payments (id, order_id, amount, currency, status, source, created_at, received_at, processed_by_node)
                        VALUES (#{id}, #{orderId}, #{amount}, #{currency}, #{status}, #{source}, #{createdAt}, #{receivedAt}, #{processedByNode})
                        """)
                .execute(params)
                .mapEmpty();
    }

    public Future<List<PaymentRecord>> findAll() {
        return SqlTemplate
                .forQuery(pool, "SELECT * FROM payments ORDER BY created_at DESC")
                .mapTo(ROW_MAPPER)
                .execute(Map.of())
                .map(PaymentRepository::toList);
    }

    public Future<PaymentRecord> findById(String id) {
        return SqlTemplate
                .forQuery(pool, "SELECT * FROM payments WHERE id = #{id}")
                .mapTo(ROW_MAPPER)
                .execute(Map.of("id", id))
                .map(rows -> {
                    var it = rows.iterator();
                    return it.hasNext() ? it.next() : null;
                });
    }

    private static List<PaymentRecord> toList(RowSet<PaymentRecord> rows) {
        List<PaymentRecord> list = new ArrayList<>();
        rows.forEach(list::add);
        return list;
    }
}
