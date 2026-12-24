package com.project2.library_management.unit;

import com.project2.library_management.dto.request.BorrowDecisionRequest;
import com.project2.library_management.dto.request.UserBorrowRequest;
import com.project2.library_management.dto.response.BorrowRecordResponse;
import com.project2.library_management.entity.Book;
import com.project2.library_management.entity.BorrowRecord;
import com.project2.library_management.entity.User;
import com.project2.library_management.enums.BorrowStatus;
import com.project2.library_management.enums.UserRole;
import com.project2.library_management.event.UserNotificationEvent;
import com.project2.library_management.exception.BusinessRuleException;
import com.project2.library_management.exception.ResourceConflictException;
import com.project2.library_management.repository.BookRepository;
import com.project2.library_management.repository.BorrowRecordRepository;
import com.project2.library_management.repository.FineRepository;
import com.project2.library_management.repository.UserRepository;
import com.project2.library_management.service.AuditLogService;
import com.project2.library_management.service.BorrowRecordService;
import com.project2.library_management.service.FineService;
import com.project2.library_management.service.ReservationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BorrowRecordServiceTest {

    @Mock
    private BorrowRecordRepository borrowRecordRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private BookRepository bookRepository;
    @Mock
    private FineRepository fineRepository;
    @Mock
    private ReservationService reservationService;
    @Mock
    private FineService fineService;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private BorrowRecordService borrowRecordService;
    private User reader;
    private Book book;

    @BeforeEach
    void setUp() {
        borrowRecordService = new BorrowRecordService(
                borrowRecordRepository,
                userRepository,
                bookRepository,
                fineRepository,
                reservationService,
                fineService,
                auditLogService,
                eventPublisher,
                5,
                14,
                30,
                2
        );
        reader = new User(3L, "student1", "pwd", "Tran Van An", "an@edu.vn", UserRole.USER, LocalDateTime.now());
        book = new Book();
        book.setId(1L);
        book.setTitle("Clean Code");
        book.setIsbn("978-0132350884");
        book.setQuantity(5);
        book.setAvailableQuantity(2);
    }

    @Test
    void requestBorrow_throwsBusinessRule_whenUserHasOverdueBook() {
        UserBorrowRequest req = new UserBorrowRequest();
        req.setBookId(1L);

        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(reader));
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(reservationService.hasFreeCopyForUser(book, 3L)).thenReturn(true);
        when(borrowRecordRepository.existsByUserIdAndStatus(3L, BorrowStatus.OVERDUE)).thenReturn(true);

        assertThrows(BusinessRuleException.class, () -> borrowRecordService.requestBorrow("student1", req));
    }

    @Test
    void requestBorrow_throwsBusinessRule_whenUserHasUnpaidFine() {
        UserBorrowRequest req = new UserBorrowRequest();
        req.setBookId(1L);

        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(reader));
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(reservationService.hasFreeCopyForUser(book, 3L)).thenReturn(true);
        when(borrowRecordRepository.existsByUserIdAndStatus(3L, BorrowStatus.OVERDUE)).thenReturn(false);
        when(fineService.hasUnpaidFines(3L)).thenReturn(true);

        assertThrows(BusinessRuleException.class, () -> borrowRecordService.requestBorrow("student1", req));
    }

    @Test
    void requestBorrow_throwsBusinessRule_whenQuotaExceeded() {
        UserBorrowRequest req = new UserBorrowRequest();
        req.setBookId(1L);

        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(reader));
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(reservationService.hasFreeCopyForUser(book, 3L)).thenReturn(true);
        when(borrowRecordRepository.existsByUserIdAndStatus(3L, BorrowStatus.OVERDUE)).thenReturn(false);
        when(fineService.hasUnpaidFines(3L)).thenReturn(false);
        when(borrowRecordRepository.existsByUserIdAndBookIdAndStatusIn(eq(3L), eq(1L), any())).thenReturn(false);
        when(borrowRecordRepository.countByUserIdAndStatusIn(eq(3L), any())).thenReturn(5L);

        assertThrows(BusinessRuleException.class, () -> borrowRecordService.requestBorrow("student1", req));
    }

    @Test
    void approveBorrow_deductsAvailableQuantity_andEmitsNotification() {
        BorrowRecord pending = new BorrowRecord();
        pending.setId(100L);
        pending.setUser(reader);
        pending.setBook(book);
        pending.setBorrowDate(LocalDate.now());
        pending.setDueDate(LocalDate.now().plusDays(14));
        pending.setStatus(BorrowStatus.PENDING);

        when(borrowRecordRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(pending));
        when(bookRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(book));
        when(reservationService.hasFreeCopyForUser(book, 3L)).thenReturn(true);
        when(borrowRecordRepository.existsByUserIdAndStatus(3L, BorrowStatus.OVERDUE)).thenReturn(false);
        when(fineService.hasUnpaidFines(3L)).thenReturn(false);
        when(borrowRecordRepository.save(any(BorrowRecord.class))).thenAnswer(inv -> inv.getArgument(0));

        BorrowRecordResponse response = borrowRecordService.approveBorrow(100L, "librarian", new BorrowDecisionRequest());

        assertEquals(BorrowStatus.BORROWED, response.getStatus());
        assertEquals(1, book.getAvailableQuantity());
        assertEquals("librarian", response.getApprovedBy());
        verify(reservationService).fulfillIfReady(1L, 3L);
        verify(eventPublisher).publishEvent(any(UserNotificationEvent.class));
        verify(auditLogService).record(eq("librarian"), eq("BORROW_APPROVE"), eq("BORROW_RECORD"), eq(100L), anyString());
    }

    @Test
    void renewBorrow_throwsWhenBookHasWaitingReservation() {
        BorrowRecord borrowed = new BorrowRecord();
        borrowed.setId(101L);
        borrowed.setUser(reader);
        borrowed.setBook(book);
        borrowed.setStatus(BorrowStatus.BORROWED);
        borrowed.setDueDate(LocalDate.now().plusDays(3));
        borrowed.setRenewalCount(0);

        when(borrowRecordRepository.findById(101L)).thenReturn(Optional.of(borrowed));
        when(reservationService.hasWaitingReservations(1L)).thenReturn(true);

        assertThrows(BusinessRuleException.class, () -> borrowRecordService.renewBorrow(101L, "student1", false));
    }

    @Test
    void returnBook_incrementsStock_createsFine_andPromotesNextReservation() {
        BorrowRecord overdue = new BorrowRecord();
        overdue.setId(102L);
        overdue.setUser(reader);
        overdue.setBook(book);
        overdue.setStatus(BorrowStatus.OVERDUE);
        overdue.setBorrowDate(LocalDate.now().minusDays(20));
        overdue.setDueDate(LocalDate.now().minusDays(5));

        when(borrowRecordRepository.findByIdForUpdate(102L)).thenReturn(Optional.of(overdue));
        when(bookRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(book));
        when(borrowRecordRepository.save(any(BorrowRecord.class))).thenAnswer(inv -> inv.getArgument(0));

        BorrowRecordResponse response = borrowRecordService.returnBook(102L, "librarian");

        assertEquals(BorrowStatus.RETURNED, response.getStatus());
        assertEquals(3, book.getAvailableQuantity());
        verify(fineService).createOverdueFineIfApplicable(overdue);
        verify(reservationService).promoteNextWaitingReservation(book);
        verify(auditLogService).record(eq("librarian"), eq("BORROW_RETURN"), eq("BORROW_RECORD"), eq(102L), anyString());
    }

    @Test
    void requestBorrow_throwsWhenDueDateExceedsMaxBorrowDays() {
        UserBorrowRequest req = new UserBorrowRequest();
        req.setBookId(1L);
        req.setDueDate(LocalDate.now().plusDays(45));

        when(userRepository.findByUsername("student1")).thenReturn(Optional.of(reader));
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));

        assertThrows(BusinessRuleException.class, () -> borrowRecordService.requestBorrow("student1", req));
    }

    @Test
    void approveBorrow_throwsWhenStaffTriesToSelfApprove() {
        User librarian = new User(2L, "librarian", "pwd", "Thu Thu", "lib@edu.vn", UserRole.LIBRARIAN, LocalDateTime.now());
        BorrowRecord pending = new BorrowRecord();
        pending.setId(105L);
        pending.setUser(librarian);
        pending.setBook(book);
        pending.setStatus(BorrowStatus.PENDING);

        when(borrowRecordRepository.findByIdForUpdate(105L)).thenReturn(Optional.of(pending));

        assertThrows(BusinessRuleException.class,
                () -> borrowRecordService.approveBorrow(105L, "librarian", new BorrowDecisionRequest()));
    }

    @Test
    void deleteBorrowRecord_throwsWhenFineExists() {
        BorrowRecord returned = new BorrowRecord();
        returned.setId(106L);
        returned.setUser(reader);
        returned.setStatus(BorrowStatus.RETURNED);

        when(borrowRecordRepository.findById(106L)).thenReturn(Optional.of(returned));
        when(fineRepository.findByBorrowRecordId(106L)).thenReturn(Optional.of(new com.project2.library_management.entity.Fine()));

        assertThrows(ResourceConflictException.class, () -> borrowRecordService.deleteBorrowRecord(106L));
        verify(borrowRecordRepository, never()).delete(any(BorrowRecord.class));
    }
}
