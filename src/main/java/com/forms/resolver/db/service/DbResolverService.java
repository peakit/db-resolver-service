package com.forms.resolver.db.service;

import com.forms.resolver.db.dto.FieldResolutionRequest;
import com.forms.resolver.db.dto.FieldResolutionResponse;

/**
 * Interface for DB Resolver Service
 */
public interface DbResolverService {
    FieldResolutionResponse resolveField(FieldResolutionRequest request, String domain);
}
