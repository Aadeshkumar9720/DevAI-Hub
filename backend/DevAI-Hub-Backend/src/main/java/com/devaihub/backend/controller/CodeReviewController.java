package com.devaihub.backend.controller;

import com.devaihub.backend.dto.ai.review.CodeReviewRequest;
import com.devaihub.backend.dto.ai.review.CodeReviewResponse;
import com.devaihub.backend.services.CodeReviewArchiveService;
import com.devaihub.backend.services.CodeReviewService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.devaihub.backend.dto.ai.review.CodeReviewFinding;

@RestController
@RequestMapping("/api/ai/reviews")
public class CodeReviewController {

    private final CodeReviewService codeReviewService;
    private final CodeReviewArchiveService codeReviewArchiveService;

    public CodeReviewController(
            CodeReviewService codeReviewService,
            CodeReviewArchiveService codeReviewArchiveService
    ) {
        this.codeReviewService = codeReviewService;
        this.codeReviewArchiveService = codeReviewArchiveService;
    }

    @PostMapping("/code")
    public ResponseEntity<CodeReviewResponse> reviewCode(
            @Valid @RequestBody CodeReviewRequest request
    ) {

        CodeReviewResponse response =
                codeReviewService.reviewCode(request);

        return ResponseEntity.ok(response);
    }

    private static final long MAX_FILE_SIZE = 1024 * 1024; // 1 MB
    private static final int MAX_FILES = 20;

    private static final long MAX_TOTAL_SIZE = 10L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "java", "js", "jsx", "ts", "tsx",
            "py", "html", "css", "json", "xml",
            "sql", "php", "go", "rs", "cpp",
            "c", "h", "cs", "kt", "swift",
            "rb", "yml", "yaml", "md"
    );

    @PostMapping("/files")
    public ResponseEntity<CodeReviewResponse> reviewFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "projectId", required = false) Long projectId
    ) {

        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please upload a source code file."
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "File size must not exceed 1 MB."
            );
        }

        String originalName = file.getOriginalFilename();

        if (originalName == null || originalName.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid file name."
            );
        }

        // Remove any directory components from the supplied filename.
        String fileName = originalName.replace('\\', '/');
        fileName = fileName.substring(fileName.lastIndexOf('/') + 1);

        int extensionIndex = fileName.lastIndexOf('.');

        if (extensionIndex <= 0 || extensionIndex == fileName.length() - 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "File must have a supported source code extension."
            );
        }

        String extension = fileName
                .substring(extensionIndex + 1)
                .toLowerCase();

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported file type: " + extension
            );
        }

        try {
            String sourceCode = new String(
                    file.getBytes(),
                    StandardCharsets.UTF_8
            );

            CodeReviewRequest request = new CodeReviewRequest(
                    sourceCode,
                    fileName,
                    extension,
                    projectId
            );

            CodeReviewResponse response =
                    codeReviewService.reviewCode(request);

            return ResponseEntity.ok(response);

        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unable to read the uploaded file."
            );
        }
    }

    @PostMapping("/multiple")
    public ResponseEntity<CodeReviewResponse> reviewMultipleFiles(
            @RequestParam("files") List<MultipartFile> files,
            @RequestParam(value = "projectId", required = false) Long projectId
    ) {

        if (files == null || files.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please upload at least one source code file."
            );
        }

        if (files.size() > MAX_FILES) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "Maximum 20 files are allowed per request."
            );
        }

        long totalSize = 0;
        List<CodeReviewRequest> requests = new ArrayList<>();

        // Stage 1: validate every file before invoking the AI provider.
        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "One of the uploaded files is empty.");
            }
            if (file.getSize() > MAX_FILE_SIZE) {
                throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,
                        "Each file must not exceed 1 MB.");
            }
            totalSize += file.getSize();
            if (totalSize > MAX_TOTAL_SIZE) {
                throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,
                        "Combined file size must not exceed 10 MB.");
            }

            String originalName = file.getOriginalFilename();

            if (originalName == null || originalName.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "An uploaded file has an invalid filename."
                );
            }

            // Remove directory components from the supplied filename.
            String fileName = originalName.replace('\\', '/');
            fileName = fileName.substring(fileName.lastIndexOf('/') + 1);

            int extensionIndex = fileName.lastIndexOf('.');

            if (extensionIndex <= 0 || extensionIndex == fileName.length() - 1) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "File must have a supported source code extension: " + fileName
                );
            }

            String extension = fileName
                    .substring(extensionIndex + 1)
                    .toLowerCase();

            if (!ALLOWED_EXTENSIONS.contains(extension)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Unsupported file type: " + extension
                );
            }

            try {
                String sourceCode = new String(
                        file.getBytes(),
                        StandardCharsets.UTF_8
                );

                requests.add(new CodeReviewRequest(
                        sourceCode, fileName, extension, projectId));
            } catch (IOException exception) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Unable to read uploaded file: " + fileName);
            }
        }

        // Validate DTO-equivalent constraints after checking the batch size.
        if (projectId != null && projectId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Project ID must be positive.");
        }
        for (CodeReviewRequest request : requests) {
            if (request.getSourceCode().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Source code must not be blank: " + request.getFileName());
            }
            if (request.getSourceCode().length() > 100000) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Source code must not exceed 100000 characters: " + request.getFileName());
            }
            if (request.getFileName().length() > 255) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "File name must not exceed 255 characters.");
            }
        }

        // Stage 2: review only after the entire batch passes validation.
        List<CodeReviewFinding> allFindings = new ArrayList<>();
        List<String> assessments = new ArrayList<>();
        for (CodeReviewRequest request : requests) {
            CodeReviewResponse review = codeReviewService.reviewCode(request);
            if (review.getFindings() != null) {
                allFindings.addAll(review.getFindings());
            }
            if (review.getOverallAssessment() != null) {
                assessments.add(request.getFileName() + ": " + review.getOverallAssessment());
            }
        }

        CodeReviewResponse response = new CodeReviewResponse(
                String.join("\n", assessments),
                allFindings
        );

        return ResponseEntity.ok(response);
    }

    @PostMapping("/archive")
    public ResponseEntity<CodeReviewResponse> reviewArchive(
            @RequestParam("file") MultipartFile archive,
            @RequestParam(value = "projectId", required = false) Long projectId
    ) {

        Map<String, String> sourceFiles =
                codeReviewArchiveService.extractSourceFiles(archive);

        List<CodeReviewFinding> allFindings = new ArrayList<>();

        List<String> assessments = new ArrayList<>();

        for (Map.Entry<String, String> entry : sourceFiles.entrySet()) {

            CodeReviewRequest request = new CodeReviewRequest(
                    entry.getValue(),
                    entry.getKey(),
                    "Auto-detected",
                    projectId
            );

            CodeReviewResponse review =
                    codeReviewService.reviewCode(request);

            if (review.getFindings() != null) {
                allFindings.addAll(review.getFindings());
            }

            if (review.getOverallAssessment() != null) {
                assessments.add(
                        entry.getKey() + ": " + review.getOverallAssessment()
                );
            }
        }

        CodeReviewResponse response = new CodeReviewResponse(
                String.join("\n", assessments),
                allFindings
        );

        return ResponseEntity.ok(response);
    }

}
