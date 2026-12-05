package com.triagecare.ai.embedding;

import java.util.ArrayList;
import java.util.List;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingOptions;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingOptions.TaskType;
import org.springframework.stereotype.Component;

/** Vectorisation via Spring AI (Gemini), par lots, avec contrôle de la dimension des vecteurs. */
@Component
class SpringAiTextEmbedder implements TextEmbedder {

    private static final int BATCH_SIZE = 50;

    private final EmbeddingModel embeddingModel;
    private final RagProperties properties;

    SpringAiTextEmbedder(EmbeddingModel embeddingModel, RagProperties properties) {
        this.embeddingModel = embeddingModel;
        this.properties = properties;
    }

    @Override
    public List<float[]> embedDocuments(List<String> texts) {
        List<float[]> vectors = new ArrayList<>(texts.size());
        for (int start = 0; start < texts.size(); start += BATCH_SIZE) {
            vectors.addAll(embed(texts.subList(start, Math.min(texts.size(), start + BATCH_SIZE)),
                    TaskType.RETRIEVAL_DOCUMENT));
        }
        return vectors;
    }

    @Override
    public float[] embedQuery(String text) {
        return embed(List.of(text), TaskType.RETRIEVAL_QUERY).getFirst();
    }

    @Override
    public String modelName() {
        return properties.embeddingModel();
    }

    private List<float[]> embed(List<String> texts, TaskType taskType) {
        GoogleGenAiTextEmbeddingOptions options = GoogleGenAiTextEmbeddingOptions.builder()
                .model(properties.embeddingModel())
                .taskType(taskType)
                .dimensions(properties.embeddingDimensions())
                .build();
        List<float[]> vectors = embeddingModel.call(new EmbeddingRequest(texts, options)).getResults().stream()
                .map(Embedding::getOutput)
                .toList();
        if (vectors.size() != texts.size()) {
            throw new IllegalStateException(
                    "Vectorisation incomplète : " + vectors.size() + " vecteurs pour " + texts.size() + " textes");
        }
        for (float[] vector : vectors) {
            if (vector.length != properties.embeddingDimensions()) {
                throw new IllegalStateException("Vecteur de dimension " + vector.length + " au lieu de "
                        + properties.embeddingDimensions() + " : vérifiez triagecare.rag.embedding-dimensions");
            }
        }
        return vectors;
    }
}
