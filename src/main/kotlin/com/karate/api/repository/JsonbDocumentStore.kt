package com.karate.api.repository

import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Component
import java.util.Optional

@Component
class JsonbDocumentStore(
    private val jdbcClient: JdbcClient,
    private val mapper: JsonbDocumentMapper
) {

    fun <T : Any> save(table: String, id: String, entity: T): T {
        jdbcClient.sql(
            "INSERT INTO $table (id, data) VALUES (:id, CAST(:data AS jsonb)) " +
                "ON CONFLICT (id) DO UPDATE SET data = EXCLUDED.data"
        )
            .param("id", id)
            .param("data", mapper.toJson(entity))
            .update()
        return entity
    }

    fun <T : Any> findById(table: String, id: String, type: Class<T>): Optional<T> {
        return jdbcClient.sql("SELECT data::text AS data FROM $table WHERE id = :id")
            .param("id", id)
            .query { rs, _ -> mapper.fromJson(rs.getString("data"), type) }
            .optional()
    }

    fun <T : Any> findAll(
        table: String,
        whereClause: String,
        params: Map<String, Any?>,
        type: Class<T>
    ): List<T> {
        val sql = buildString {
            append("SELECT data::text AS data FROM ")
            append(table)
            if (whereClause.isNotBlank()) {
                append(" WHERE ")
                append(whereClause)
            }
            append(" ORDER BY id")
        }
        var statement = jdbcClient.sql(sql)
        params.forEach { (name, value) -> statement = statement.param(name, value) }
        return statement
            .query { rs, _ -> mapper.fromJson(rs.getString("data"), type) }
            .list()
    }

    fun count(table: String): Long {
        return jdbcClient.sql("SELECT COUNT(*) FROM $table")
            .query { rs, _ -> rs.getLong(1) }
            .list()
            .firstOrNull() ?: 0L
    }

    fun existsById(table: String, id: String): Boolean {
        return jdbcClient.sql("SELECT COUNT(*) FROM $table WHERE id = :id")
            .param("id", id)
            .query { rs, _ -> rs.getLong(1) }
            .list()
            .firstOrNull()?.let { it > 0 } ?: false
    }

    fun deleteById(table: String, id: String) {
        jdbcClient.sql("DELETE FROM $table WHERE id = :id")
            .param("id", id)
            .update()
    }
}
