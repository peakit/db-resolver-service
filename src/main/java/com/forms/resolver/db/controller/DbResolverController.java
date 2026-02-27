package com.forms.resolver.db.controller;

import com.forms.resolver.db.dto.FieldResolutionRequest;
import com.forms.resolver.db.dto.FieldResolutionResponse;
import com.forms.resolver.db.service.DbResolverService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST Controller for Generic DB Field Resolution
 * Handles any domain that is configured to use DB resolver
 */
@Slf4j
@RestController
@RequestMapping("/resolve")
public class DbResolverController {

    @Autowired
    private DbResolverService dbResolverService;

    /**
     * Generic endpoint to resolve fields for any DB-based domain
     * Domain is specified in the URL path
     */
    @PostMapping("/{domain}")
    public ResponseEntity<FieldResolutionResponse> resolveField(
            @PathVariable String domain,
            @RequestBody FieldResolutionRequest request) {
        log.info("POST request to resolve field for domain: {} with fieldName: {}", domain, request.getFieldName());

        try {
            if (request.getFieldName() == null || request.getFieldName().isBlank()) {
                log.warn("FieldName is empty");
                return ResponseEntity.badRequest()
                        .body(FieldResolutionResponse.builder()
                                .success(false)
                                .message("FieldName cannot be empty")
                                .build());
            }

            if (request.getResourceId() == null || request.getResourceId().isBlank()) {
                log.warn("ResourceId is empty");
                return ResponseEntity.badRequest()
                        .body(FieldResolutionResponse.builder()
                                .success(false)
                                .message("ResourceId cannot be empty")
                                .build());
            }

            FieldResolutionResponse response = dbResolverService.resolveField(request, domain);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error resolving field for domain: {}", domain, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(FieldResolutionResponse.builder()
                            .success(false)
                            .message("Error resolving field: " + e.getMessage())
                            .fieldName(request.getFieldName())
                            .build());
        }
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("DB Resolver Service is up and running");
    }
}
