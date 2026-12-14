
package com.devaihub.backend.services;

import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

@Service
public class KnowledgeSimilarityService {

    private static final Set<String> STOP_WORDS =
            Set.of(
                    "a", "an", "the", "is", "are",
                    "was", "were", "be", "been",
                    "of", "to", "in", "on", "at",
                    "for", "from", "with", "and",
                    "or", "as", "by", "it", "its",
                    "this", "that", "these", "those",
                    "what", "which", "who", "when",
                    "where", "why", "how", "does",
                    "do", "did", "can", "could",
                    "should", "would", "will",
                    "please", "tell", "me", "about"
            );

    public double cosineSimilarity(
            double[] first,
            double[] second
    ) {

        if (first == null
                || second == null
                || first.length == 0
                || first.length != second.length) {

            return 0.0;
        }

        double dotProduct = 0.0;
        double firstNorm = 0.0;
        double secondNorm = 0.0;

        for (int index = 0;
             index < first.length;
             index++) {

            double a = first[index];
            double b = second[index];

            if (!Double.isFinite(a)
                    || !Double.isFinite(b)) {

                return 0.0;
            }

            dotProduct += a * b;
            firstNorm += a * a;
            secondNorm += b * b;
        }

        if (firstNorm <= 0.0
                || secondNorm <= 0.0) {

            return 0.0;
        }

        double similarity = dotProduct /
                (Math.sqrt(firstNorm)
                        * Math.sqrt(secondNorm));

        if (!Double.isFinite(similarity)) {
            return 0.0;
        }

        return Math.max(
                -1.0,
                Math.min(1.0, similarity)
        );
    }

    public double keywordSimilarity(
            String query,
            String content
    ) {

        Set<String> queryTokens = tokenize(query);

        Set<String> contentTokens = tokenize(content);

        if (queryTokens.isEmpty()
                || contentTokens.isEmpty()) {

            return 0.0;
        }

        long matched = queryTokens.stream()
                .filter(contentTokens::contains)
                .count();

        return (double) matched /
                queryTokens.size();
    }

    public double hybridScore(
            double semanticScore,
            double keywordScore
    ) {

        double semantic = Math.max(
                0.0,
                Math.min(1.0, semanticScore)
        );

        double keyword = Math.max(
                0.0,
                Math.min(1.0, keywordScore)
        );

        return 0.75 * semantic
                + 0.25 * keyword;
    }

    private Set<String> tokenize(String text) {

        Set<String> tokens = new HashSet<>();

        if (text == null || text.isBlank()) {
            return tokens;
        }

        String normalized = text
                .replaceAll(
                        "([a-z0-9])([A-Z])",
                        "$1 $2"
                )
                .toLowerCase(Locale.ROOT);

        for (String token : normalized.split(
                "[^\\p{L}\\p{N}]+"
        )) {

            if (token.length() >= 2
                    && !STOP_WORDS.contains(token)) {

                tokens.add(token);
            }
        }

        return tokens;
    }
}
