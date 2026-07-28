package com.example.receiver.repository;

import com.example.receiver.model.EventRecord;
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
 * Non-blocking data access for the `events` table using Vert.x's SQL Client Templates
 * (io.vertx:vertx-sql-client-templates). This is Vert.x's lightweight, reactive
 * equivalent of an "entity framework": named-parameter templated SQL + POJO/record
 * row mapping, without any blocking JDBC calls or a full ORM/Hibernate session.
 */
@Repository
public class EventRepository {

    private static final RowMapper<EventRecord> ROW_MAPPER = EventRepository::mapRow;

    private final PgPool pool;

    public EventRepository(PgPool pool) {
        this.pool = pool;
    }

    private static EventRecord mapRow(Row row) {
        return new EventRecord(
                row.getString("id"),
                row.getString("payload"),
                row.getString("source"),
                row.getOffsetDateTime("created_at"),
                row.getOffsetDateTime("received_at"),
                row.getString("processed_by_node")
        );
    }

    public Future<Void> save(EventRecord event) {
        Map<String, Object> params = new HashMap<>();
        params.put("id", event.id());
        params.put("payload", event.payload());
        params.put("source", event.source());
        params.put("createdAt", event.createdAt());
        params.put("receivedAt", event.receivedAt());
        params.put("processedByNode", event.processedByNode());

        return SqlTemplate
                .forUpdate(pool, """
                        INSERT INTO events (id, payload, source, created_at, received_at, processed_by_node)
                        VALUES (#{id}, #{payload}, #{source}, #{createdAt}, #{receivedAt}, #{processedByNode})
                        """)
                .execute(params)
                .mapEmpty();
    }

    public Future<List<EventRecord>> findAll() {
        return SqlTemplate
                .forQuery(pool, "SELECT * FROM events ORDER BY created_at DESC")
                .mapTo(ROW_MAPPER)
                .execute(Map.of())
                .map(EventRepository::toList);
    }

    public Future<EventRecord> findById(String id) {
        return SqlTemplate
                .forQuery(pool, "SELECT * FROM events WHERE id = #{id}")
                .mapTo(ROW_MAPPER)
                .execute(Map.of("id", id))
                .map(rows -> {
                    var it = rows.iterator();
                    return it.hasNext() ? it.next() : null;
                });
    }

    private static List<EventRecord> toList(RowSet<EventRecord> rows) {
        List<EventRecord> list = new ArrayList<>();
        rows.forEach(list::add);
        return list;
    }
}
