package com.devaihub.backend.controller;

import com.devaihub.backend.dto.SearchResponse;
import com.devaihub.backend.dto.SearchType;
import com.devaihub.backend.services.SearchService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/search")
public class SearchController {

    private final SearchService searchService;

    public SearchController(
            SearchService searchService
    ) {
        this.searchService = searchService;
    }

    @GetMapping
    public ResponseEntity<List<SearchResponse>> search(

            @RequestParam
            SearchType type,

            @RequestParam(required = false)
            String keyword,

            @RequestParam(required = false)
            String status,

            @RequestParam(required = false)
            String priority,

            @RequestParam(required = false)
            Long projectId,

            @RequestParam(required = false)
            Long sprintId,

            @RequestParam(required = false)
            Long assignedToUserId,

            @RequestParam(required = false)
            String dueDateFrom,

            @RequestParam(required = false)
            String dueDateTo,

            @RequestParam(required = false)
            String startDateFrom,

            @RequestParam(required = false)
            String startDateTo,

            @RequestParam(required = false)
            String endDateFrom,

            @RequestParam(required = false)
            String endDateTo,

            @RequestParam(required = false)
            String role
    ) {

        List<SearchResponse> results =
                searchService.search(
                        type,
                        keyword,
                        status,
                        priority,
                        projectId,
                        sprintId,
                        assignedToUserId,
                        dueDateFrom,
                        dueDateTo,
                        startDateFrom,
                        startDateTo,
                        endDateFrom,
                        endDateTo,
                        role
                );

        return ResponseEntity.ok(results);
    }
}