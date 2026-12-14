
package com.devaihub.backend.services;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

import java.util.ArrayList;
import java.util.List;

@Service
public class KnowledgeTextExtractionService {

    public static final int MAX_EXTRACTED_CHARACTERS =
            500_000;

    private static final int MAX_PDF_PAGES = 300;

    public record TextSection(
            Integer pageNumber,
            String content
    ) {
    }

    public record ExtractedDocument(
            String fullText,
            List<TextSection> sections,
            int characterCount
    ) {
    }

    public ExtractedDocument extract(
            KnowledgeFileValidationService.ValidatedFile file
    ) {

        List<TextSection> sections;

        try {

            sections = switch (file.extension()) {

                case "pdf" ->
                        extractPdf(file.content());

                case "docx" ->
                        extractDocx(file.content());

                default ->
                        extractPlainText(file.content());
            };

        } catch (ResponseStatusException exception) {

            throw exception;

        } catch (IOException | RuntimeException exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Document extraction failed. "
                            + "The file may be invalid, "
                            + "encrypted or corrupted."
            );
        }

        StringBuilder fullText = new StringBuilder();

        List<TextSection> normalizedSections =
                new ArrayList<>();

        for (TextSection section : sections) {

            String normalized =
                    normalizeText(section.content());

            if (normalized.isBlank()) {
                continue;
            }

            int separatorLength =
                    fullText.length() == 0 ? 0 : 2;

            if ((long) fullText.length()
                    + separatorLength
                    + normalized.length()
                    > MAX_EXTRACTED_CHARACTERS) {

                throw badRequest(
                        "Extracted document exceeds "
                                + "500000 characters."
                );
            }

            if (fullText.length() > 0) {
                fullText.append("\n\n");
            }

            fullText.append(normalized);

            normalizedSections.add(
                    new TextSection(
                            section.pageNumber(),
                            normalized
                    )
            );
        }

        if (fullText.toString().isBlank()) {

            throw badRequest(
                    "No readable text was found. "
                            + "Scanned PDFs requiring OCR "
                            + "are not supported."
            );
        }

        return new ExtractedDocument(
                fullText.toString(),
                List.copyOf(normalizedSections),
                fullText.length()
        );
    }

    private List<TextSection> extractPdf(
            byte[] content
    ) throws IOException {

        List<TextSection> sections =
                new ArrayList<>();

        try (PDDocument document =
                     Loader.loadPDF(content)) {

            if (document.isEncrypted()) {

                throw badRequest(
                        "Encrypted PDF files are not supported."
                );
            }

            int pageCount =
                    document.getNumberOfPages();

            if (pageCount > MAX_PDF_PAGES) {

                throw badRequest(
                        "PDF cannot exceed 300 pages."
                );
            }

            PDFTextStripper stripper =
                    new PDFTextStripper();

            stripper.setSortByPosition(true);

            long totalCharacters = 0;

            for (int page = 1;
                 page <= pageCount;
                 page++) {

                stripper.setStartPage(page);
                stripper.setEndPage(page);

                String text =
                        stripper.getText(document);

                totalCharacters += text.length();

                if (totalCharacters
                        > MAX_EXTRACTED_CHARACTERS) {

                    throw badRequest(
                            "PDF extracted text is too large."
                    );
                }

                sections.add(
                        new TextSection(page, text)
                );
            }
        }

        return sections;
    }

    private List<TextSection> extractDocx(
            byte[] content
    ) throws IOException {

        try (
                ByteArrayInputStream input =
                        new ByteArrayInputStream(content);

                XWPFDocument document =
                        new XWPFDocument(input);

                XWPFWordExtractor extractor =
                        new XWPFWordExtractor(document)
        ) {

            String text = extractor.getText();

            if (text.length()
                    > MAX_EXTRACTED_CHARACTERS) {

                throw badRequest(
                        "DOCX extracted text is too large."
                );
            }

            return List.of(
                    new TextSection(null, text)
            );
        }
    }

    private List<TextSection> extractPlainText(
            byte[] content
    ) throws IOException {

        String text = StandardCharsets.UTF_8
                .newDecoder()
                .onMalformedInput(
                        CodingErrorAction.REPORT
                )
                .onUnmappableCharacter(
                        CodingErrorAction.REPORT
                )
                .decode(ByteBuffer.wrap(content))
                .toString();

        if (text.length()
                > MAX_EXTRACTED_CHARACTERS) {

            throw badRequest(
                    "Text document is too large."
            );
        }

        return List.of(
                new TextSection(null, text)
        );
    }

    private String normalizeText(String text) {

        if (text == null) {
            return "";
        }

        return text
                .replace("\uFEFF", "")
                .replace("\r\n", "\n")
                .replace("\r", "\n")
                .replace("\u0000", "")
                .replaceAll(
                        "[\\p{Cc}&&[^\\n\\t]]",
                        " "
                )
                .strip();
    }

    private ResponseStatusException badRequest(
            String message
    ) {

        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }
}
