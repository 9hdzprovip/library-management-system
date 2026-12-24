package com.project2.library_management.event;

import com.project2.library_management.enums.NotificationType;

public record UserNotificationEvent(
        Long userId,
        NotificationType type,
        Long referenceId,
        String title,
        String message
) {
}
