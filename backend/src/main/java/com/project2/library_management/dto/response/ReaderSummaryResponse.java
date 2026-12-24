package com.project2.library_management.dto.response;

/**
 * Minimal reader projection exposed to LIBRARIAN and ADMIN for counter checkout workflows.
 */
public record ReaderSummaryResponse(
        Long id,
        String username,
        String fullName,
        String email
) {
}
