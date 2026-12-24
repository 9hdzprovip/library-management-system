package com.project2.library_management.unit;

import com.project2.library_management.dto.response.ReservationResponse;
import com.project2.library_management.entity.Book;
import com.project2.library_management.entity.Reservation;
import com.project2.library_management.entity.User;
import com.project2.library_management.enums.BorrowStatus;
import com.project2.library_management.enums.ReservationStatus;
import com.project2.library_management.enums.UserRole;
import com.project2.library_management.event.UserNotificationEvent;
import com.project2.library_management.exception.BusinessRuleException;
import com.project2.library_management.repository.BookRepository;
import com.project2.library_management.repository.BorrowRecordRepository;
import com.project2.library_management.repository.ReservationRepository;
import com.project2.library_management.repository.UserRepository;
import com.project2.library_management.service.FineService;
import com.project2.library_management.service.ReservationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock
    private ReservationRepository reservationRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private BookRepository bookRepository;
    @Mock
    private BorrowRecordRepository borrowRecordRepository;
    @Mock
    private FineService fineService;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private ReservationService reservationService;
    private User reader;
    private Book book;

    @BeforeEach
    void setUp() {
        reservationService = new ReservationService(
                reservationRepository,
                userRepository,
                bookRepository,
                borrowRecordRepository,
                fineService,
                eventPublisher,
                48L
        );
        reader = new User(4L, "student2", "pwd", "Le Thi Binh", "binh@edu.vn", UserRole.USER, LocalDateTime.now());
        book = new Book();
        book.setId(7L);
        book.setTitle("Tôi Thấy Hoa Vàng Trên Cỏ Xanh");
        book.setQuantity(4);
        book.setAvailableQuantity(0);
    }

    @Test
    void createReservation_throwsWhenBookStillHasFreeCopies() {
        book.setAvailableQuantity(2);
        when(userRepository.findByUsername("student2")).thenReturn(Optional.of(reader));
        when(bookRepository.findById(7L)).thenReturn(Optional.of(book));
        when(reservationRepository.countByBookIdAndStatus(7L, ReservationStatus.READY_FOR_PICKUP)).thenReturn(0L);

        assertThrows(BusinessRuleException.class, () -> reservationService.createReservation("student2", 7L));
    }

    @Test
    void createReservation_createsWaitingRecordWithQueuePosition() {
        when(userRepository.findByUsername("student2")).thenReturn(Optional.of(reader));
        when(bookRepository.findById(7L)).thenReturn(Optional.of(book));
        when(reservationRepository.countByBookIdAndStatus(7L, ReservationStatus.READY_FOR_PICKUP)).thenReturn(0L);
        when(borrowRecordRepository.existsByUserIdAndStatus(4L, BorrowStatus.OVERDUE)).thenReturn(false);
        when(fineService.hasUnpaidFines(4L)).thenReturn(false);
        when(borrowRecordRepository.existsByUserIdAndBookIdAndStatusIn(eq(4L), eq(7L), any())).thenReturn(false);
        when(reservationRepository.existsByUserIdAndBookIdAndStatusIn(eq(4L), eq(7L), any())).thenReturn(false);
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> {
            Reservation r = inv.getArgument(0);
            r.setId(15L);
            r.setCreatedAt(LocalDateTime.now());
            return r;
        });
        when(reservationRepository.countByBookIdAndStatusAndCreatedAtBefore(eq(7L), eq(ReservationStatus.WAITING), any()))
                .thenReturn(1L);

        ReservationResponse response = reservationService.createReservation("student2", 7L);

        assertEquals(ReservationStatus.WAITING, response.getStatus());
        assertEquals(2L, response.getQueuePosition());
    }

    @Test
    void promoteNextWaitingReservation_promotesOldestFifoAndNotifiesUser() {
        book.setAvailableQuantity(1);
        Reservation waiting = new Reservation();
        waiting.setId(20L);
        waiting.setUser(reader);
        waiting.setBook(book);
        waiting.setStatus(ReservationStatus.WAITING);

        when(reservationRepository.countByBookIdAndStatus(7L, ReservationStatus.READY_FOR_PICKUP)).thenReturn(0L);
        when(reservationRepository.findFirstByBookIdAndStatusOrderByCreatedAtAsc(7L, ReservationStatus.WAITING))
                .thenReturn(Optional.of(waiting));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<Reservation> promoted = reservationService.promoteNextWaitingReservation(book);

        assertTrue(promoted.isPresent());
        assertEquals(ReservationStatus.READY_FOR_PICKUP, promoted.get().getStatus());
        assertNotNull(promoted.get().getExpiresAt());
        verify(eventPublisher).publishEvent(any(UserNotificationEvent.class));
    }
}
