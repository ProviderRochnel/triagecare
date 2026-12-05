package com.triagecare.ai.protocol;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Accès SQL aux protocoles et à leurs passages. Les vecteurs sont transmis à pgvector sous leur
 * forme texte ({@code [0.1,0.2,...]}), ce qui évite toute dépendance supplémentaire.
 */
@Repository
public class ProtocolRepository {

    private static final String SUMMARY_COLUMNS = """
            p.id, p.title, p.version, p.source, p.active, p.embedding_model, p.imported_at,
            (SELECT count(*) FROM protocol_chunk c WHERE c.protocol_id = p.id) AS chunk_count
            """;

    private final JdbcClient jdbc;

    ProtocolRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public boolean exists(String title, String version) {
        return jdbc.sql("SELECT count(*) FROM protocol WHERE title = :title AND version = :version")
                .param("title", title)
                .param("version", version)
                .query(Long.class)
                .single() > 0;
    }

    public void deactivateVersionsOf(String title) {
        jdbc.sql("UPDATE protocol SET active = FALSE WHERE title = :title AND active")
                .param("title", title)
                .update();
    }

    public void insertProtocol(UUID id, ProtocolDocument document, String contentSha256, String embeddingModel,
            Instant importedAt) {
        jdbc.sql("""
                INSERT INTO protocol (id, title, version, source, content_sha256, embedding_model, active, imported_at)
                VALUES (:id, :title, :version, :source, :sha, :model, TRUE, :importedAt)
                """)
                .param("id", id)
                .param("title", document.title())
                .param("version", document.version())
                .param("source", document.source())
                .param("sha", contentSha256)
                .param("model", embeddingModel)
                .param("importedAt", Timestamp.from(importedAt))
                .update();
    }

    public void insertChunk(UUID protocolId, int position, ProtocolChunker.Chunk chunk, float[] embedding) {
        jdbc.sql("""
                INSERT INTO protocol_chunk (id, protocol_id, position, section, content, embedding)
                VALUES (:id, :protocolId, :position, :section, :content, CAST(:embedding AS vector))
                """)
                .param("id", UUID.randomUUID())
                .param("protocolId", protocolId)
                .param("position", position)
                .param("section", chunk.section())
                .param("content", chunk.content())
                .param("embedding", toVectorLiteral(embedding))
                .update();
    }

    public Optional<ProtocolSummary> findById(UUID id) {
        return jdbc.sql("SELECT " + SUMMARY_COLUMNS + " FROM protocol p WHERE p.id = :id")
                .param("id", id)
                .query(ProtocolRepository::toSummary)
                .optional();
    }

    public List<ProtocolSummary> findAll() {
        return jdbc.sql("SELECT " + SUMMARY_COLUMNS + " FROM protocol p ORDER BY p.title, p.imported_at DESC")
                .query(ProtocolRepository::toSummary)
                .list();
    }

    /** Passages les plus proches de la requête, parmi les versions actives des protocoles. */
    public List<RetrievedPassage> findNearest(float[] query, int limit) {
        return jdbc.sql("""
                SELECT p.title, p.version, c.section, c.content,
                       1 - (c.embedding <=> CAST(:query AS vector)) AS similarity
                FROM protocol_chunk c
                JOIN protocol p ON p.id = c.protocol_id
                WHERE p.active
                ORDER BY c.embedding <=> CAST(:query AS vector)
                LIMIT :limit
                """)
                .param("query", toVectorLiteral(query))
                .param("limit", limit)
                .query((rs, row) -> new RetrievedPassage(rs.getString("title"), rs.getString("version"),
                        rs.getString("section"), rs.getString("content"), rs.getDouble("similarity")))
                .list();
    }

    private static ProtocolSummary toSummary(ResultSet rs, int row) throws SQLException {
        return new ProtocolSummary(
                rs.getObject("id", UUID.class),
                rs.getString("title"),
                rs.getString("version"),
                rs.getString("source"),
                rs.getBoolean("active"),
                rs.getInt("chunk_count"),
                rs.getString("embedding_model"),
                rs.getTimestamp("imported_at").toInstant());
    }

    static String toVectorLiteral(float[] vector) {
        StringBuilder literal = new StringBuilder(vector.length * 10).append('[');
        for (int i = 0; i < vector.length; i++) {
            if (i > 0) {
                literal.append(',');
            }
            literal.append(vector[i]);
        }
        return literal.append(']').toString();
    }
}
