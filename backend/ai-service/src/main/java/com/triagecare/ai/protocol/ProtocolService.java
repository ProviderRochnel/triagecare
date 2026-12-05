package com.triagecare.ai.protocol;

import com.triagecare.ai.common.DomainException;
import com.triagecare.ai.common.ErrorCode;
import com.triagecare.ai.embedding.RagProperties;
import com.triagecare.ai.embedding.TextEmbedder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Import et recherche des protocoles (F-12). L'import découpe le texte, vectorise chaque passage,
 * puis enregistre le tout en une transaction : la nouvelle version devient active et remplace
 * la précédente du même titre, qui reste conservée.
 */
@Service
public class ProtocolService {

    private static final Logger LOG = LoggerFactory.getLogger(ProtocolService.class);

    private final ProtocolRepository protocols;
    private final TextEmbedder embedder;
    private final ProtocolChunker chunker;
    private final TransactionTemplate transaction;
    private final RagProperties rag;
    private final Clock clock;

    ProtocolService(ProtocolRepository protocols, TextEmbedder embedder, TransactionTemplate transaction,
            RagProperties rag, Clock clock) {
        this.protocols = protocols;
        this.embedder = embedder;
        this.chunker = new ProtocolChunker(rag.maxChunkChars());
        this.transaction = transaction;
        this.rag = rag;
        this.clock = clock;
    }

    public ProtocolSummary importProtocol(ProtocolDocument document) {
        ensureNotImported(document);
        List<ProtocolChunker.Chunk> chunks = chunker.split(document.content());
        if (chunks.isEmpty()) {
            throw new DomainException(ErrorCode.PROTOCOL_EMPTY, "Le protocole ne contient aucun texte à indexer.");
        }
        // Appel externe hors transaction : la connexion à la base n'est pas retenue pendant la vectorisation.
        List<float[]> embeddings = embedder.embedDocuments(
                chunks.stream().map(chunk -> embeddingText(document.title(), chunk)).toList());
        UUID id = UUID.randomUUID();
        transaction.executeWithoutResult(status -> {
            ensureNotImported(document);
            protocols.deactivateVersionsOf(document.title());
            protocols.insertProtocol(id, document, sha256(document.content()), embedder.modelName(), clock.instant());
            for (int position = 0; position < chunks.size(); position++) {
                protocols.insertChunk(id, position, chunks.get(position), embeddings.get(position));
            }
        });
        LOG.info("Protocole « {} » version {} indexé : {} passages", document.title(), document.version(),
                chunks.size());
        return protocols.findById(id).orElseThrow();
    }

    public boolean isImported(String title, String version) {
        return protocols.exists(title, version);
    }

    public List<ProtocolSummary> list() {
        return protocols.findAll();
    }

    /** Passages pertinents pour la requête : au plus {@code topK}, au-dessus du seuil de similarité. */
    public List<RetrievedPassage> search(String query) {
        float[] vector = embedder.embedQuery(query);
        return protocols.findNearest(vector, rag.topK()).stream()
                .filter(passage -> passage.similarity() >= rag.minSimilarity())
                .toList();
    }

    private void ensureNotImported(ProtocolDocument document) {
        if (protocols.exists(document.title(), document.version())) {
            throw new DomainException(ErrorCode.PROTOCOL_VERSION_EXISTS, "Le protocole « " + document.title()
                    + " » version " + document.version() + " est déjà importé. Changez de version.");
        }
    }

    /** Texte vectorisé : le titre et la section situent le passage, ce qui améliore la recherche. */
    private static String embeddingText(String title, ProtocolChunker.Chunk chunk) {
        return "Document : " + title + "\nSection : " + chunk.section() + "\n\n" + chunk.content();
    }

    private static String sha256(String content) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(content.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
