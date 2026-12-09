
package com.devaihub.backend.services;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Service
public class CodeReviewArchiveService {

    private static final long MAX_ARCHIVE_SIZE = 10L * 1024 * 1024;
    private static final long MAX_EXPANDED_SIZE = 20L * 1024 * 1024;
    private static final int MAX_ENTRIES = 100;
    private static final int MAX_FILE_SIZE = 1024 * 1024;

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "java", "js", "jsx", "ts", "tsx",
            "py", "html", "css", "json", "xml",
            "sql", "php", "go", "rs", "cpp",
            "c", "h", "cs", "kt", "swift",
            "rb", "yml", "yaml", "md"
    );


    public Map<String, String> extractSourceFiles(
            MultipartFile archive
    ) {

        validateArchive(archive);

        Map<String, String> sourceFiles = new LinkedHashMap<>();

        long totalExpandedSize = 0;
        int entryCount = 0;

        try (
                InputStream inputStream = archive.getInputStream();
                ZipInputStream zipInputStream =
                        new ZipInputStream(inputStream)
        ) {

            ZipEntry entry;

            while ((entry = zipInputStream.getNextEntry()) != null) {

                entryCount++;

                if (entryCount > MAX_ENTRIES) {
                    throw new ResponseStatusException(
                            HttpStatus.PAYLOAD_TOO_LARGE,
                            "ZIP archive contains too many entries."
                    );
                }

                String entryName = validateEntryPath(entry.getName());

                if (entry.isDirectory()) {
                    zipInputStream.closeEntry();
                    continue;
                }

                String extension = getExtension(entryName);

                boolean supported =
                        ALLOWED_EXTENSIONS.contains(extension);

                if (supported && sourceFiles.containsKey(entryName)) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Duplicate file entry: " + entryName
                    );
                }

                ByteArrayOutputStream output =
                        new ByteArrayOutputStream();

                byte[] buffer = new byte[8192];

                int bytesRead;
                long fileSize = 0;

                while ((bytesRead = zipInputStream.read(buffer)) != -1) {

                    fileSize += bytesRead;
                    totalExpandedSize += bytesRead;

                    if (fileSize > MAX_FILE_SIZE) {
                        throw new ResponseStatusException(
                                HttpStatus.PAYLOAD_TOO_LARGE,
                                "ZIP entry exceeds 1 MB: " + entryName
                        );
                    }

                    if (totalExpandedSize > MAX_EXPANDED_SIZE) {
                        throw new ResponseStatusException(
                                HttpStatus.PAYLOAD_TOO_LARGE,
                                "Expanded ZIP archive exceeds 20 MB."
                        );
                    }

                    if (supported) {
                        output.write(buffer, 0, bytesRead);
                    }
                }

                if (supported) {
                    sourceFiles.put(
                            entryName,
                            output.toString(StandardCharsets.UTF_8)
                    );
                }

                zipInputStream.closeEntry();
            }

        } catch (ResponseStatusException exception) {

            throw exception;

        } catch (IOException exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unable to read ZIP archive."
            );
        }

        if (sourceFiles.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "ZIP archive contains no supported source files."
            );
        }

        return sourceFiles;
    }

    private void validateArchive(MultipartFile archive) {

        if (archive == null || archive.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please upload a ZIP archive."
            );
        }

        if (archive.getSize() > MAX_ARCHIVE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "ZIP archive must not exceed 10 MB."
            );
        }

        String fileName = archive.getOriginalFilename();

        if (fileName == null
                || !fileName.toLowerCase().endsWith(".zip")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only ZIP archives are supported."
            );
        }
    }

    private String validateEntryPath(String entryName) {

        if (entryName == null || entryName.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "ZIP archive contains an invalid file path."
            );
        }

        String normalized = entryName.replace('\\', '/');

        if (normalized.startsWith("/")
                || normalized.matches("^[a-zA-Z]:.*")
                || normalized.contains("\u0000")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsafe ZIP entry path detected."
            );
        }

        String[] segments = normalized.split("/");

        for (String segment : segments) {

            if (segment.equals("..")) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "ZIP path traversal detected."
                );
            }
        }

        return normalized;
    }

    private String getExtension(String fileName) {

        int lastDot = fileName.lastIndexOf('.');

        if (lastDot <= 0 || lastDot == fileName.length() - 1) {
            return "";
        }

        return fileName.substring(lastDot + 1).toLowerCase();
    }
}
