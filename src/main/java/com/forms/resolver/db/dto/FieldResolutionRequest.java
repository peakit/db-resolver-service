package com.forms.resolver.db.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request to resolve a field from database
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FieldResolutionRequest {
    private String fieldName;       // Field name to resolve (column name)
    private String resourceId;      // Primary key or identifier for the record
    private String query;           // Optional: Custom query to execute
    private String tableName;       // Optional: Table name (can be in config)
}
