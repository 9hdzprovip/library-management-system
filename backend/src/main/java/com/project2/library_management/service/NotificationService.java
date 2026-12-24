package com.project2.library_management.service;

import com.project2.library_management.dto.request.NotificationRequest;
import com.project2.library_management.dto.response.NotificationResponse;
import com.project2.library_management.entity.Notification;
import com.project2.library_management.entity.User;
import com.project2.library_management.enums.NotificationType;
import com.project2.library_management.repository.NotificationRepository;
import com.project2.library_management.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository, UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public NotificationResponse createNotification(NotificationRequest request) {
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy người dùng với id = " + request.getUserId()));

        Notification notification = new Notification();
        notification.setUser(user);
        notification.setType(request.getType() != null ? request.getType() : NotificationType.GENERAL);
        notification.setReferenceId(request.getReferenceId());
        notification.setTitle(request.getTitle().trim());
        notification.setMessage(request.getMessage().trim());
        notification.setRead(false);

        return convertToResponse(notificationRepository.save(notification));
    }

    @Transactional
    public void createSystemNotification(
            Long userId,
            NotificationType type,
            Long referenceId,
            String title,
            String message) {
        userRepository.findById(userId).ifPresent(user -> {
            Notification notification = new Notification();
            notification.setUser(user);
            notification.setType(type != null ? type : NotificationType.GENERAL);
            notification.setReferenceId(referenceId);
            notification.setTitle(title);
            notification.setMessage(message);
            notification.setRead(false);
            notificationRepository.save(notification);
        });
    }

    public List<NotificationResponse> getMyNotifications(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy người dùng"));

        return notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    public long getUnreadCount(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy người dùng"));
        return notificationRepository.countByUserIdAndReadFalse(user.getId());
    }

    @Transactional
    public NotificationResponse markAsRead(Long id, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy người dùng"));

        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy thông báo với id = " + id));

        if (!notification.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("Bạn không có quyền sửa đổi thông báo này");
        }

        notification.setRead(true);
        return convertToResponse(notificationRepository.save(notification));
    }

    @Transactional
    public int markAllAsRead(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy người dùng"));
        return notificationRepository.markAllAsReadByUserId(user.getId());
    }

    private NotificationResponse convertToResponse(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getUser() != null ? notification.getUser().getId() : null,
                notification.getUser() != null ? notification.getUser().getUsername() : null,
                notification.getUser() != null ? notification.getUser().getFullName() : null,
                notification.getType(),
                notification.getReferenceId(),
                notification.getTitle(),
                notification.getMessage(),
                notification.isRead(),
                notification.getCreatedAt()
        );
    }
}
