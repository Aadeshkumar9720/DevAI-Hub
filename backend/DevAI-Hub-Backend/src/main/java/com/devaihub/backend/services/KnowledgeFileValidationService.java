
package com.devaihub.backend.services;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;

@Service
public class KnowledgeFileValidationService {

    public static final long MAX_FILE_SIZE =
            10L * 1024 * 1024;

    private static final Set<String> SUPPORTED_EXTENSIONS =
            Set.of(
                    "pdf", "docx", "txt", "md",
                    "java", "js", "jsx", "ts", "tsx",
                    "py", "json", "xml", "sql",
                    "html", "css", "csv", "yaml", "yml"
            );

    public record ValidatedFile(
            String fileName,
            String extension,
            String contentType,
            long fileSize,
            String checksum,
            byte[] content
    ) {
    }

    public ValidatedFile validate(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw badRequest("Document file is required.");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "Document cannot exceed 10 MB."
            );
        }

        String fileName = file.getOriginalFilename();

        if (fileName == null || fileName.isBlank()) {
            throw badRequest("Invalid document filename.");
        }

        fileName = fileName.trim();

        if (fileName.length() > 255
                || fileName.contains("/")
                || fileName.contains("\\")
                || fileName.contains("..")
                || fileName.chars().anyMatch(
                Character::isISOControl
        )) {

            throw badRequest("Invalid document filename.");
        }

        int dotIndex = fileName.lastIndexOf('.');

        if (dotIndex <= 0
                || dotIndex == fileName.length() - 1) {

            throw badRequest("File extension is required.");
        }

        String extension = fileName
                .substring(dotIndex + 1)
                .toLowerCase(Locale.ROOT);

        if (!SUPPORTED_EXTENSIONS.contains(extension)) {

            throw new ResponseStatusException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Unsupported document format."
            );
        }

        byte[] content;

        try {
            content = file.getBytes();
        } catch (IOException exception) {
            throw badRequest("Unable to read document.");
        }

        if (content.length == 0) {
            throw badRequest("Document is empty.");
        }

        if (content.length > MAX_FILE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "Document cannot exceed 10 MB."
            );
        }

        validateSignature(extension, content);

        return new ValidatedFile(
                fileName,
                extension,
                resolveContentType(extension),
                content.length,
                generateChecksum(content),
                content
        );
    }

    private void validateSignature(
            String extension,
            byte[] content
    ) {

        if ("pdf".equals(extension)) {

            boolean valid = content.length >= 5
                    && content[0] == '%'
                    && content[1] == 'P'
                    && content[2] == 'D'
                    && content[3] == 'F'
                    && content[4] == '-';

            if (!valid) {
                throw badRequest("Invalid PDF file.");
            }

            return;
        }

        if ("docx".equals(extension)) {

            boolean valid = content.length >= 4
                    && content[0] == 0x50
                    && content[1] == 0x4B
                    && content[2] == 0x03
                    && content[3] == 0x04;

            if (!valid) {
                throw badRequest("Invalid DOCX file.");
            }

            return;
        }

        for (byte value : content) {

            if (value == 0) {
                throw badRequest(
                        "Binary content is not allowed "
                                + "in text documents."
                );
            }
        }
    }

    private String resolveContentType(String extension) {

        return switch (extension) {

            case "pdf" -> "application/pdf";

            case "docx" ->
                    "application/vnd.openxmlformats-"
                            + "officedocument.wordprocessingml.document";

            case "json" -> "application/json";

            case "xml" -> "application/xml";

            case "html" -> "text/html";

            case "css" -> "text/css";

            case "csv" -> "text/csv";

            case "md" -> "text/markdown";

            default -> "text/plain";
        };
    }

    private String generateChecksum(byte[] content) {

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            return HexFormat.of().formatHex(
                    digest.digest(content)
            );

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(
                    "SHA-256 is unavailable.",
                    exception
            );
        }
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
