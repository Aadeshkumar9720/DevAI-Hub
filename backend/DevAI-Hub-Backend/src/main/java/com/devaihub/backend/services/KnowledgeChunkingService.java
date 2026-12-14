
package com.devaihub.backend.services;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

@Service
public class KnowledgeChunkingService {

    public static final int CHUNK_SIZE = 1200;

    public static final int CHUNK_OVERLAP = 200;

    public static final int MAX_CHUNKS = 500;

    public record TextChunk(
            int chunkIndex,
            String content,
            int characterCount,
            int startOffset,
            int endOffset,
            Integer pageNumber
    ) {
    }

    public List<TextChunk> createChunks(
            KnowledgeTextExtractionService
                    .ExtractedDocument document
    ) {

        List<TextChunk> chunks =
                new ArrayList<>();

        int globalOffset = 0;

        for (
                KnowledgeTextExtractionService.TextSection section
                : document.sections()
        ) {

            String text = section.content();

            if (text == null || text.isBlank()) {
                continue;
            }

            int start = 0;

            while (start < text.length()) {

                int proposedEnd = Math.min(
                        start + CHUNK_SIZE,
                        text.length()
                );

                int end = findBoundary(
                        text,
                        start,
                        proposedEnd
                );

                if (end < text.length()
                        && Character.isLowSurrogate(
                        text.charAt(end)
                )) {

                    end--;
                }

                if (end <= start) {
                    end = proposedEnd;
                }

                int contentStart = start;
                int contentEnd = end;

                while (contentStart < contentEnd
                        && Character.isWhitespace(
                        text.charAt(contentStart)
                )) {

                    contentStart++;
                }

                while (contentEnd > contentStart
                        && Character.isWhitespace(
                        text.charAt(contentEnd - 1)
                )) {

                    contentEnd--;
                }

                if (contentEnd > contentStart) {

                    if (chunks.size() >= MAX_CHUNKS) {

                        throw new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "Document exceeds the "
                                        + "maximum of 500 chunks."
                        );
                    }

                    String content = text.substring(
                            contentStart,
                            contentEnd
                    );

                    chunks.add(
                            new TextChunk(
                                    chunks.size(),
                                    content,
                                    content.length(),
                                    globalOffset + contentStart,
                                    globalOffset + contentEnd,
                                    section.pageNumber()
                            )
                    );
                }

                if (end >= text.length()) {
                    break;
                }

                int nextStart = Math.max(
                        start + 1,
                        end - CHUNK_OVERLAP
                );

                if (nextStart < text.length()
                        && Character.isLowSurrogate(
                        text.charAt(nextStart)
                )) {

                    nextStart++;
                }

                start = nextStart;
            }

            globalOffset += text.length() + 2;
        }

        if (chunks.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No searchable document chunks "
                            + "could be generated."
            );
        }

        return List.copyOf(chunks);
    }

    private int findBoundary(
            String text,
            int start,
            int proposedEnd
    ) {

        if (proposedEnd >= text.length()) {
            return text.length();
        }

        int minimumEnd = start
                + (CHUNK_SIZE * 3 / 4);

        for (int index = proposedEnd - 1;
             index >= minimumEnd;
             index--) {

            if (text.charAt(index) == '\n') {
                return index + 1;
            }
        }

        for (int index = proposedEnd - 1;
             index >= minimumEnd;
             index--) {

            if (Character.isWhitespace(
                    text.charAt(index)
            )) {

                return index + 1;
            }
        }

        return proposedEnd;
    }
}
