package com.project2.library_management.unit;

import com.project2.library_management.dto.response.FineResponse;
import com.project2.library_management.entity.Book;
import com.project2.library_management.entity.BorrowRecord;
import com.project2.library_management.entity.Fine;
import com.project2.library_management.entity.User;
import com.project2.library_management.enums.FineStatus;
import com.project2.library_management.enums.UserRole;
import com.project2.library_management.event.UserNotificationEvent;
import com.project2.library_management.exception.BusinessRuleException;
import com.project2.library_management.exception.ResourceConflictException;
import com.project2.library_management.repository.FineRepository;
import com.project2.library_management.repository.UserRepository;
import com.project2.library_management.service.AuditLogService;
import com.project2.library_management.service.FineService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FineServiceTest {

    @Mock
    private FineRepository fineRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private FineService fineService;
    private User reader;
    private BorrowRecord record;

    @BeforeEach
    void setUp() {
        fineService = new FineService(
                fineRepository,
                userRepository,
                auditLogService,
                eventPublisher,
                BigDecimal.valueOf(5000)
        );
        reader = new User(3L, "student1", "pwd", "Tran Van An", "an@edu.vn", UserRole.USER, LocalDateTime.now());
        Book book = new Book();
        book.setId(1L);
        book.setTitle("Clean Code");
        record = new BorrowRecord();
        record.setId(50L);
        record.setUser(reader);
        record.setBook(book);
    }

    @Test
    void createOverdueFineIfApplicable_returnsEmptyWhenReturnedOnOrBeforeDueDate() {
        record.setDueDate(LocalDate.now());
        record.setReturnDate(LocalDate.now());

        Optional<Fine> result = fineService.createOverdueFineIfApplicable(record);

        assertTrue(result.isEmpty());
        verify(fineRepository, never()).save(any());
    }

    @Test
    void createOverdueFineIfApplicable_computesAmountAndPublishesEvent() {
        record.setDueDate(LocalDate.now().minusDays(4));
        record.setReturnDate(LocalDate.now());

        when(fineRepository.findByBorrowRecordId(50L)).thenReturn(Optional.empty());
        when(fineRepository.save(any(Fine.class))).thenAnswer(inv -> {
            Fine f = inv.getArgument(0);
            f.setId(9L);
            return f;
        });

        Optional<Fine> result = fineService.createOverdueFineIfApplicable(record);

        assertTrue(result.isPresent());
        assertEquals(4, result.get().getOverdueDays());
        assertEquals(BigDecimal.valueOf(20000), result.get().getAmount());
        assertEquals(FineStatus.UNPAID, result.get().getStatus());
        verify(eventPublisher).publishEvent(any(UserNotificationEvent.class));
    }

    @Test
    void payFine_transitionsUnpaidToPaid_andPreventsDoublePay() {
        Fine fine = new Fine();
        fine.setId(9L);
        fine.setUser(reader);
        fine.setBorrowRecord(record);
        fine.setAmount(BigDecimal.valueOf(15000));
        fine.setOverdueDays(3);
        fine.setReason("Trả sách quá hạn 3 ngày");
        fine.setStatus(FineStatus.UNPAID);

        when(fineRepository.findById(9L)).thenReturn(Optional.of(fine));
        when(fineRepository.save(any(Fine.class))).thenAnswer(inv -> inv.getArgument(0));

        FineResponse paid = fineService.payFine(9L, "librarian");
        assertEquals(FineStatus.PAID, paid.getStatus());
        assertEquals("librarian", paid.getProcessedBy());

        assertThrows(ResourceConflictException.class, () -> fineService.payFine(9L, "librarian"));
    }

    @Test
    void waiveFine_throwsWhenProcessorTargetsOwnFine() {
        User admin = new User(1L, "admin", "pwd", "Admin", "admin@edu.vn", UserRole.ADMIN, LocalDateTime.now());
        Fine fine = new Fine();
        fine.setId(10L);
        fine.setUser(admin);
        fine.setStatus(FineStatus.UNPAID);

        when(fineRepository.findById(10L)).thenReturn(Optional.of(fine));

        assertThrows(BusinessRuleException.class, () -> fineService.waiveFine(10L, "admin"));
        verify(fineRepository, never()).save(any());
    }
}
