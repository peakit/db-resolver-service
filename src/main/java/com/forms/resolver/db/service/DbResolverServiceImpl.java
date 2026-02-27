package com.forms.resolver.db.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.forms.resolver.db.dto.FieldResolutionRequest;
import com.forms.resolver.db.dto.FieldResolutionResponse;

import lombok.extern.slf4j.Slf4j;

/**
 * Implementation of DB Resolver Service
 * Resolves field values from any configured database
 */
@Slf4j
@Service
public class DbResolverServiceImpl implements DbResolverService {

    @Autowired(required = false)
    private JdbcTemplate jdbcTemplate;

    @Override
    public FieldResolutionResponse resolveField(FieldResolutionRequest request, String domain) {
        log.info("Resolving database field with fieldName: {} for domain: {}",
                request.getFieldName(), domain);

        String fieldName = request.getFieldName();
        String resourceId = request.getResourceId();

        if (jdbcTemplate == null) {
            log.error("JdbcTemplate not configured. Ensure database is properly configured.");
            return FieldResolutionResponse.builder()
                    .success(false)
                    .message("Database not configured")
                    .fieldName(fieldName)
                    .build();
        }

        try {
            // Build and execute query to fetch field value
            String value = fetchFieldFromDatabase(fieldName, resourceId, request, domain);

            if (value == null) {
                log.warn("Field {} not found for resource {} in domain {}", fieldName, resourceId, domain);
                return FieldResolutionResponse.builder()
                        .success(false)
                        .message(String.format("Field %s not found for resource %s", fieldName, resourceId))
                        .fieldName(fieldName)
                        .build();
            }

            log.info("Successfully resolved field {} to value: {}", fieldName, value);
            return FieldResolutionResponse.builder()
                    .success(true)
                    .message("Field resolved successfully")
                    .fieldName(fieldName)
                    .value(value)
                    .build();

        } catch (Exception e) {
            log.error("Error resolving field {} from database", fieldName, e);
            return FieldResolutionResponse.builder()
                    .success(false)
                    .message("Error resolving field: " + e.getMessage())
                    .fieldName(fieldName)
                    .build();
        }
    }

    /**
     * Fetch field value from database using JDBC
     */
    private String fetchFieldFromDatabase(String fieldName, String resourceId,
            FieldResolutionRequest request, String domain) {
        try {
            // If custom query is provided, use it
            if (request.getQuery() != null && !request.getQuery().isBlank()) {
                log.debug("Executing custom query: {}", request.getQuery());
                return jdbcTemplate.queryForObject(request.getQuery(), String.class, resourceId);
            }

            // Otherwise build a generic query
            // Default table name is the domain name with "_data" suffix
            String tableName = request.getTableName() != null ? request.getTableName() : domain + "_data";

            String query = String.format("SELECT %s FROM %s WHERE id = ?",
                    fieldName, tableName);

            log.debug("Executing query: {}", query);
            return jdbcTemplate.queryForObject(query, String.class, resourceId);

        } catch (EmptyResultDataAccessException e) {
            log.debug("No result found for query");
            return null;
        } catch (Exception e) {
            log.error("Database query failed", e);
            throw e;
        }
    }
}
