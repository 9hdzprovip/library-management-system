package com.project2.library_management.dto.response;

import java.time.LocalDateTime;

public record AuditLogResponse(
        Long id,
        String actorUsername,
        String action,
        String entityType,
        Long entityId,
        String details,
        LocalDateTime createdAt
) {
}
