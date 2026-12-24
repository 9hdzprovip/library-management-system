package com.project2.library_management.event;

import com.project2.library_management.service.NotificationService;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class LibraryEventListener {

    private final NotificationService notificationService;

    public LibraryEventListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @EventListener
    public void onUserNotification(UserNotificationEvent event) {
        notificationService.createSystemNotification(
                event.userId(),
                event.type(),
                event.referenceId(),
                event.title(),
                event.message()
        );
    }
}
