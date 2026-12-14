
package com.devaihub.backend.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class KnowledgeEmbeddingService {

    private final ObjectMapper objectMapper =
            new ObjectMapper();

    private final HttpClient httpClient =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();

    @Value("${knowledge.embedding.base-url}")
    private String baseUrl;

    @Value("${knowledge.embedding.model}")
    private String model;

    @Value("${knowledge.embedding.dimensions}")
    private int dimensions;

    @Value("${knowledge.embedding.batch-size}")
    private int batchSize;

    @Value("${knowledge.embedding.timeout-seconds}")
    private int timeoutSeconds;

    public String getModel() {
        return model;
    }

    public int getDimensions() {
        return dimensions;
    }

    public double[] embedQuery(String query) {

        if (query == null || query.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Embedding query is required."
            );
        }

        return generateBatch(
                List.of("search_query: " + query.trim())
        ).get(0);
    }

    public List<double[]> embedDocuments(
            List<String> documents
    ) {

        if (documents == null || documents.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Document chunks are required."
            );
        }

        if (batchSize < 1 || batchSize > 64) {
            throw new IllegalStateException(
                    "Invalid embedding batch size."
            );
        }

        List<double[]> embeddings =
                new ArrayList<>();

        for (int start = 0;
             start < documents.size();
             start += batchSize) {

            int end = Math.min(
                    start + batchSize,
                    documents.size()
            );

            List<String> batch = documents
                    .subList(start, end)
                    .stream()
                    .map(text -> "search_document: " + text)
                    .toList();

            embeddings.addAll(generateBatch(batch));
        }

        return List.copyOf(embeddings);
    }

    private List<double[]> generateBatch(
            List<String> inputs
    ) {

        try {

            String requestBody =
                    objectMapper.writeValueAsString(
                            Map.of(
                                    "model", model,
                                    "input", inputs,
                                    "truncate", false
                            )
                    );

            HttpRequest request =
                    HttpRequest.newBuilder()
                            .uri(URI.create(
                                    baseUrl.replaceAll("/+$", "")
                                            + "/api/embed"
                            ))
                            .timeout(
                                    Duration.ofSeconds(
                                            timeoutSeconds
                                    )
                            )
                            .header(
                                    "Content-Type",
                                    "application/json"
                            )
                            .POST(
                                    HttpRequest.BodyPublishers
                                            .ofString(requestBody)
                            )
                            .build();

            HttpResponse<String> response =
                    httpClient.send(
                            request,
                            HttpResponse.BodyHandlers.ofString()
                    );

            if (response.statusCode() != 200) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Ollama embedding request failed."
                );
            }

            JsonNode root =
                    objectMapper.readTree(response.body());

            JsonNode vectors = root.path("embeddings");

            if (!vectors.isArray()
                    || vectors.size() != inputs.size()) {

                throw invalidEmbedding();
            }

            List<double[]> result =
                    new ArrayList<>();

            for (JsonNode vector : vectors) {

                if (!vector.isArray()
                        || vector.size() != dimensions) {

                    throw invalidEmbedding();
                }

                double[] values =
                        new double[dimensions];

                double normSquared = 0.0;

                for (int index = 0;
                     index < dimensions;
                     index++) {

                    JsonNode value = vector.get(index);

                    if (!value.isNumber()) {
                        throw invalidEmbedding();
                    }

                    double number = value.asDouble();

                    if (!Double.isFinite(number)) {
                        throw invalidEmbedding();
                    }

                    values[index] = number;
                    normSquared += number * number;
                }

                if (!Double.isFinite(normSquared)
                        || normSquared <= 0.0) {

                    throw invalidEmbedding();
                }

                result.add(values);
            }

            return result;

        } catch (ResponseStatusException exception) {

            throw exception;

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Embedding generation was interrupted."
            );

        } catch (Exception exception) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Unable to connect to the Ollama "
                            + "embedding service."
            );
        }
    }

    public String serializeEmbedding(double[] embedding) {

        try {

            return objectMapper.writeValueAsString(
                    embedding
            );

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Unable to serialize embedding.",
                    exception
            );
        }
    }

    private ResponseStatusException invalidEmbedding() {

        return new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Ollama returned an invalid embedding."
        );
    }
}
