package com.project2.library_management.service;

import com.project2.library_management.dto.response.FineResponse;
import com.project2.library_management.entity.BorrowRecord;
import com.project2.library_management.entity.Fine;
import com.project2.library_management.entity.User;
import com.project2.library_management.enums.FineStatus;
import com.project2.library_management.enums.NotificationType;
import com.project2.library_management.event.UserNotificationEvent;
import com.project2.library_management.exception.BusinessRuleException;
import com.project2.library_management.exception.ResourceConflictException;
import com.project2.library_management.repository.FineRepository;
import com.project2.library_management.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
public class FineService {

    private final FineRepository fineRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final ApplicationEventPublisher eventPublisher;
    private final BigDecimal finePerDay;

    public FineService(
            FineRepository fineRepository,
            UserRepository userRepository,
            AuditLogService auditLogService,
            ApplicationEventPublisher eventPublisher,
            @Value("${app.library.fine-per-day:5000}") BigDecimal finePerDay) {
        this.fineRepository = fineRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
        this.eventPublisher = eventPublisher;
        this.finePerDay = finePerDay;
    }

    @Transactional
    public Optional<Fine> createOverdueFineIfApplicable(BorrowRecord record) {
        if (record.getDueDate() == null || record.getReturnDate() == null) {
            return Optional.empty();
        }
        long overdueDays = ChronoUnit.DAYS.between(record.getDueDate(), record.getReturnDate());
        if (overdueDays <= 0) {
            return Optional.empty();
        }
        if (fineRepository.findByBorrowRecordId(record.getId()).isPresent()) {
            return Optional.empty();
        }

        Fine fine = new Fine();
        fine.setBorrowRecord(record);
        fine.setUser(record.getUser());
        fine.setOverdueDays((int) overdueDays);
        fine.setAmount(finePerDay.multiply(BigDecimal.valueOf(overdueDays)));
        fine.setReason("Trả sách quá hạn " + overdueDays + " ngày");
        fine.setStatus(FineStatus.UNPAID);
        Fine saved = fineRepository.save(fine);
        eventPublisher.publishEvent(new UserNotificationEvent(
                saved.getUser().getId(),
                NotificationType.FINE_ISSUED,
                saved.getId(),
                "Phát sinh phí phạt quá hạn",
                "Phiếu mượn #" + record.getId() + " bị trễ " + overdueDays + " ngày. Số tiền phạt: " + saved.getAmount() + " VNĐ."
        ));
        return Optional.of(saved);
    }

    @Transactional
    public Fine createLostBookFine(BorrowRecord record) {
        return fineRepository.findByBorrowRecordId(record.getId()).orElseGet(() -> {
            Fine fine = new Fine();
            fine.setBorrowRecord(record);
            fine.setUser(record.getUser());
            fine.setOverdueDays(0);
            fine.setAmount(finePerDay.multiply(BigDecimal.valueOf(20)));
            fine.setReason("Báo mất sách: " + record.getBook().getTitle());
            fine.setStatus(FineStatus.UNPAID);
            return fineRepository.save(fine);
        });
    }

    public boolean hasUnpaidFines(Long userId) {
        return fineRepository.existsByUserIdAndStatus(userId, FineStatus.UNPAID);
    }

    public List<FineResponse> getMyFines(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy người dùng: " + username));
        return fineRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    public List<FineResponse> getAllFines(FineStatus status) {
        List<Fine> fines = status != null
                ? fineRepository.findByStatusOrderByCreatedAtDesc(status)
                : fineRepository.findAllByOrderByCreatedAtDesc();
        return fines.stream().map(this::convertToResponse).toList();
    }

    @Transactional
    public FineResponse payFine(Long id, String processorUsername) {
        return settleFine(id, processorUsername, FineStatus.PAID);
    }

    @Transactional
    public FineResponse waiveFine(Long id, String processorUsername) {
        return settleFine(id, processorUsername, FineStatus.WAIVED);
    }

    private FineResponse settleFine(Long id, String processorUsername, FineStatus targetStatus) {
        Fine fine = fineRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy khoản phạt với id = " + id));

        if (processorUsername != null && processorUsername.equals(fine.getUser().getUsername())) {
            throw new BusinessRuleException("Bạn không thể tự xác nhận thu hoặc miễn giảm khoản phạt của chính mình");
        }
        if (fine.getStatus() != FineStatus.UNPAID) {
            throw new ResourceConflictException("Khoản phạt này đã được xử lý trước đó");
        }

        fine.setStatus(targetStatus);
        fine.setPaidAt(LocalDateTime.now());
        fine.setProcessedBy(processorUsername);
        Fine saved = fineRepository.save(fine);
        auditLogService.record(processorUsername, "FINE_" + targetStatus.name(), "FINE", saved.getId(),
                "Amount=" + saved.getAmount() + ", user=" + saved.getUser().getUsername());
        return convertToResponse(saved);
    }

    private FineResponse convertToResponse(Fine fine) {
        BorrowRecord record = fine.getBorrowRecord();
        return new FineResponse(
                fine.getId(),
                record != null ? record.getId() : null,
                fine.getUser().getId(),
                fine.getUser().getUsername(),
                fine.getUser().getFullName(),
                record != null && record.getBook() != null ? record.getBook().getId() : null,
                record != null && record.getBook() != null ? record.getBook().getTitle() : null,
                fine.getAmount(),
                fine.getOverdueDays(),
                fine.getReason(),
                fine.getStatus(),
                fine.getPaidAt(),
                fine.getProcessedBy(),
                fine.getCreatedAt()
        );
    }
}
