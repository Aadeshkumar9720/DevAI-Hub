package com.devaihub.backend.services;

import com.google.genai.Client;
import com.google.genai.types.GenerateContentResponse;
import org.springframework.stereotype.Service;
import com.google.genai.types.HttpOptions;
import com.google.genai.types.HttpRetryOptions;

@Service
public class AIProviderImpl implements AIProvider {

    private static final String MODEL_NAME = "gemini-3.8-flash";

    private final Client client;
    private final GroqAIProvider groqAIProvider;
    public AIProviderImpl(GroqAIProvider groqAIProvider) {
        this.groqAIProvider = groqAIProvider;
        String apiKey = System.getenv("GEMINI_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "GEMINI_API_KEY environment variable is not configured."
            );
        }

        this.client = Client.builder()
                .apiKey(apiKey)
                .httpOptions(
                        HttpOptions.builder()
                                .timeout(10_000)
                                .retryOptions(
                                        HttpRetryOptions.builder()
                                                .attempts(1)
                                                .build()
                                )
                                .build()
                )
                .build();
    }

    @Override
    public String generateResponse(String message) {
        long start = System.currentTimeMillis();

        System.out.println("[Gemini] Starting request");
        System.out.println("[Gemini] Model: " + MODEL_NAME);
        System.out.println("[Gemini] Prompt length: " + message.length());

        try {
            System.out.println("[Gemini] Calling generateContent...");

            GenerateContentResponse response =
                    client.models.generateContent(
                            MODEL_NAME,
                            message,
                            null
                    );

            System.out.println(
                    "[Gemini] Response received after "
                            + (System.currentTimeMillis() - start)
                            + " ms"
            );

            String generatedText = response.text();

            if (generatedText == null || generatedText.isBlank()) {
                throw new IllegalStateException(
                        "Gemini returned an empty response."
                );
            }

            return generatedText;

        } catch (RuntimeException ex) {

            System.err.println(
                    "[Gemini] Failed after "
                            + (System.currentTimeMillis() - start)
                            + " ms: " + ex.getMessage()
            );

            System.err.println("[AI] Switching to Groq fallback...");

            try {
                String fallbackResponse =
                        groqAIProvider.generateResponse(message);

                System.out.println(
                        "[AI] Groq fallback completed successfully."
                );

                return fallbackResponse;

            } catch (RuntimeException fallbackEx) {

                System.err.println(
                        "[Groq] Fallback also failed: "
                                + fallbackEx.getMessage()
                );

                fallbackEx.addSuppressed(ex);

                throw new IllegalStateException(
                        "Both Gemini and Groq AI providers failed.",
                        fallbackEx
                );
            }
        }
    }
}