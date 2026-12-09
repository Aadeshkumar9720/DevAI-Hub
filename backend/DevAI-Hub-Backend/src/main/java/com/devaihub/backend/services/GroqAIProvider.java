
package com.devaihub.backend.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class GroqAIProvider {

    private static final String API_URL =
            "https://api.groq.com/openai/v1/chat/completions";

    private static final String MODEL_NAME =
            System.getenv().getOrDefault(
                    "GROQ_MODEL",
                    "openai/gpt-oss-20b"
            );

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public GroqAIProvider() {
        this.objectMapper = new ObjectMapper();

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public String generateResponse(String message) {

        String apiKey = System.getenv("GROQ_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "GROQ_API_KEY environment variable is not configured."
            );
        }

        long start = System.currentTimeMillis();

        try {
            System.out.println("[Groq] Starting fallback request");
            System.out.println("[Groq] Model: " + MODEL_NAME);
            System.out.println("[Groq] Prompt length: " + message.length());

            Map<String, Object> requestBody = Map.of(
                    "model", MODEL_NAME,
                    "messages", List.of(
                            Map.of(
                                    "role", "user",
                                    "content", message
                            )
                    ),

                    "temperature", 0.7,
                    "reasoning_effort", "low",
                    "max_completion_tokens", 4096,
                    "stream", false

            );

            String jsonBody = objectMapper.writeValueAsString(requestBody);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(API_URL))
                    .timeout(Duration.ofSeconds(25))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() < 200 ||
                    response.statusCode() >= 300) {

                throw new IllegalStateException(
                        "Groq API returned HTTP " +
                                response.statusCode() +
                                ": " + response.body()
                );
            }


            JsonNode root = objectMapper.readTree(response.body());

            JsonNode choices = root.path("choices");
            JsonNode firstChoice = choices.path(0);
            JsonNode messageNode = firstChoice.path("message");
            JsonNode content = messageNode.path("content");

            String generatedText = content.asText(null);

            if (generatedText == null || generatedText.isBlank()) {

                System.err.println("[Groq Diagnostics] HTTP Status: "
                        + response.statusCode());

                System.err.println("[Groq Diagnostics] Choices count: "
                        + (choices.isArray() ? choices.size() : "not an array"));

                System.err.println("[Groq Diagnostics] Finish reason: "
                        + firstChoice.path("finish_reason").asText("missing"));

                System.err.println("[Groq Diagnostics] Message exists: "
                        + !messageNode.isMissingNode());

                System.err.println("[Groq Diagnostics] Content node type: "
                        + content.getNodeType());

                System.err.println("[Groq Diagnostics] Content length: "
                        + (generatedText == null ? "null" : generatedText.length()));

                System.err.println("[Groq Diagnostics] Reasoning field exists: "
                        + messageNode.has("reasoning"));

                System.err.println("[Groq Diagnostics] Usage: "
                        + root.path("usage").toString());

                throw new IllegalStateException(
                        "Groq returned an empty response. Check diagnostic logs."
                );
            }


            System.out.println(
                    "[Groq] Response received after " +
                            (System.currentTimeMillis() - start) + " ms"
            );

            return generatedText;

        } catch (InterruptedException ex) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Groq request was interrupted.", ex
            );

        } catch (IOException ex) {

            throw new IllegalStateException(
                    "Groq HTTP request failed: " + ex.getMessage(), ex
            );

        } catch (RuntimeException ex) {

            System.err.println(
                    "[Groq] Failed after " +
                            (System.currentTimeMillis() - start) +
                            " ms: " + ex.getMessage()
            );

            throw ex;
        }
    }
}
