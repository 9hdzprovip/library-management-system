package com.project2.library_management.service;

import com.project2.library_management.dto.response.ReservationResponse;
import com.project2.library_management.entity.Book;
import com.project2.library_management.entity.Reservation;
import com.project2.library_management.entity.User;
import com.project2.library_management.enums.BorrowStatus;
import com.project2.library_management.enums.NotificationType;
import com.project2.library_management.enums.ReservationStatus;
import com.project2.library_management.event.UserNotificationEvent;
import com.project2.library_management.exception.BusinessRuleException;
import com.project2.library_management.exception.ResourceConflictException;
import com.project2.library_management.repository.BookRepository;
import com.project2.library_management.repository.BorrowRecordRepository;
import com.project2.library_management.repository.ReservationRepository;
import com.project2.library_management.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;

@Service
public class ReservationService {

    private static final Set<BorrowStatus> ACTIVE_BORROW_STATUSES =
            EnumSet.of(BorrowStatus.PENDING, BorrowStatus.BORROWED, BorrowStatus.OVERDUE);
    private static final Set<ReservationStatus> ACTIVE_RESERVATION_STATUSES =
            EnumSet.of(ReservationStatus.WAITING, ReservationStatus.READY_FOR_PICKUP);

    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;
    private final BookRepository bookRepository;
    private final BorrowRecordRepository borrowRecordRepository;
    private final FineService fineService;
    private final ApplicationEventPublisher eventPublisher;
    private final long holdHours;

    public ReservationService(
            ReservationRepository reservationRepository,
            UserRepository userRepository,
            BookRepository bookRepository,
            BorrowRecordRepository borrowRecordRepository,
            FineService fineService,
            ApplicationEventPublisher eventPublisher,
            @Value("${app.library.reservation-hold-hours:48}") long holdHours) {
        this.reservationRepository = reservationRepository;
        this.userRepository = userRepository;
        this.bookRepository = bookRepository;
        this.borrowRecordRepository = borrowRecordRepository;
        this.fineService = fineService;
        this.eventPublisher = eventPublisher;
        this.holdHours = holdHours;
    }

    @Transactional
    public ReservationResponse createReservation(String username, Long bookId) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy người dùng: " + username));
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy sách với id = " + bookId));

        long readyCount = reservationRepository.countByBookIdAndStatus(bookId, ReservationStatus.READY_FOR_PICKUP);
        int freeCopies = (book.getAvailableQuantity() != null ? book.getAvailableQuantity() : 0) - (int) readyCount;
        if (freeCopies > 0) {
            throw new BusinessRuleException("Sách hiện vẫn còn bản sẵn có trên kệ, bạn có thể gửi yêu cầu mượn trực tiếp");
        }

        if (borrowRecordRepository.existsByUserIdAndStatus(user.getId(), BorrowStatus.OVERDUE)) {
            throw new BusinessRuleException("Bạn đang có sách quá hạn chưa trả, không thể đặt giữ chỗ");
        }
        if (fineService.hasUnpaidFines(user.getId())) {
            throw new BusinessRuleException("Bạn đang có khoản phạt chưa thanh toán, không thể đặt giữ chỗ");
        }

        if (borrowRecordRepository.existsByUserIdAndBookIdAndStatusIn(user.getId(), bookId, ACTIVE_BORROW_STATUSES)) {
            throw new ResourceConflictException("Bạn đang mượn hoặc đang chờ duyệt cuốn sách này");
        }

        if (reservationRepository.existsByUserIdAndBookIdAndStatusIn(user.getId(), bookId, ACTIVE_RESERVATION_STATUSES)) {
            throw new ResourceConflictException("Bạn đã có lượt đặt giữ chỗ hoạt động cho cuốn sách này");
        }

        Reservation reservation = new Reservation();
        reservation.setUser(user);
        reservation.setBook(book);
        reservation.setStatus(ReservationStatus.WAITING);

        return convertToResponse(reservationRepository.save(reservation));
    }

    @Transactional
    public ReservationResponse cancelReservation(Long id, String username, boolean privileged) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy đặt chỗ với id = " + id));

        if (!privileged && !reservation.getUser().getUsername().equals(username)) {
            throw new AccessDeniedException("Bạn không có quyền hủy lượt đặt chỗ này");
        }
        if (reservation.getStatus() != ReservationStatus.WAITING
                && reservation.getStatus() != ReservationStatus.READY_FOR_PICKUP) {
            throw new ResourceConflictException("Chỉ có thể hủy đặt chỗ đang WAITING hoặc READY_FOR_PICKUP");
        }

        boolean wasReady = reservation.getStatus() == ReservationStatus.READY_FOR_PICKUP;
        reservation.setStatus(ReservationStatus.CANCELLED);
        Reservation saved = reservationRepository.save(reservation);

        // If a held slot was released and copies are available, promote the next reader in FIFO order.
        if (wasReady && saved.getBook().getAvailableQuantity() != null && saved.getBook().getAvailableQuantity() > 0) {
            promoteNextWaitingReservation(saved.getBook());
        }

        return convertToResponse(saved);
    }

    public List<ReservationResponse> getMyReservations(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy người dùng: " + username));
        return reservationRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    public List<ReservationResponse> getAllReservations(ReservationStatus status) {
        List<Reservation> list = status != null
                ? reservationRepository.findByStatusOrderByCreatedAtDesc(status)
                : reservationRepository.findAllByOrderByCreatedAtDesc();
        return list.stream().map(this::convertToResponse).toList();
    }

    @Transactional
    public Optional<Reservation> promoteNextWaitingReservation(Book book) {
        long readyCount = reservationRepository.countByBookIdAndStatus(book.getId(), ReservationStatus.READY_FOR_PICKUP);
        int available = book.getAvailableQuantity() != null ? book.getAvailableQuantity() : 0;
        if (available <= readyCount) {
            return Optional.empty();
        }

        Optional<Reservation> nextOpt = reservationRepository
                .findFirstByBookIdAndStatusOrderByCreatedAtAsc(book.getId(), ReservationStatus.WAITING);
        if (nextOpt.isEmpty()) {
            return Optional.empty();
        }

        Reservation next = nextOpt.get();
        LocalDateTime now = LocalDateTime.now();
        next.setStatus(ReservationStatus.READY_FOR_PICKUP);
        next.setNotifiedAt(now);
        next.setExpiresAt(now.plusHours(holdHours));
        Reservation saved = reservationRepository.save(next);
        eventPublisher.publishEvent(new UserNotificationEvent(
                saved.getUser().getId(),
                NotificationType.RESERVATION_READY,
                saved.getId(),
                "Sách đặt trước đã sẵn sàng",
                "Cuốn \"" + book.getTitle() + "\" đã được trả và đang giữ cho bạn trong " + holdHours + " giờ."
        ));
        return Optional.of(saved);
    }

    @Transactional
    public void fulfillIfReady(Long bookId, Long userId) {
        reservationRepository.findByBookIdAndUserIdAndStatus(bookId, userId, ReservationStatus.READY_FOR_PICKUP)
                .ifPresent(reservation -> {
                    reservation.setStatus(ReservationStatus.FULFILLED);
                    reservationRepository.save(reservation);
                });
    }

    public boolean hasFreeCopyForUser(Book book, Long userId) {
        int available = book.getAvailableQuantity() != null ? book.getAvailableQuantity() : 0;
        if (available <= 0) {
            return false;
        }
        long readyCount = reservationRepository.countByBookIdAndStatus(book.getId(), ReservationStatus.READY_FOR_PICKUP);
        if (available > readyCount) {
            return true;
        }
        return reservationRepository
                .findByBookIdAndUserIdAndStatus(book.getId(), userId, ReservationStatus.READY_FOR_PICKUP)
                .isPresent();
    }

    public boolean hasWaitingReservations(Long bookId) {
        return reservationRepository.existsByBookIdAndStatus(bookId, ReservationStatus.WAITING);
    }

    @Transactional
    public int expireReadyReservations() {
        List<Reservation> expired = reservationRepository
                .findByStatusAndExpiresAtBefore(ReservationStatus.READY_FOR_PICKUP, LocalDateTime.now());
        for (Reservation reservation : expired) {
            reservation.setStatus(ReservationStatus.EXPIRED);
            reservationRepository.save(reservation);
            promoteNextWaitingReservation(reservation.getBook());
        }
        return expired.size();
    }

    private ReservationResponse convertToResponse(Reservation reservation) {
        Long queuePosition = null;
        if (reservation.getStatus() == ReservationStatus.WAITING) {
            queuePosition = reservationRepository.countByBookIdAndStatusAndCreatedAtBefore(
                    reservation.getBook().getId(),
                    ReservationStatus.WAITING,
                    reservation.getCreatedAt()
            ) + 1;
        }

        return new ReservationResponse(
                reservation.getId(),
                reservation.getUser().getId(),
                reservation.getUser().getUsername(),
                reservation.getUser().getFullName(),
                reservation.getBook().getId(),
                reservation.getBook().getTitle(),
                reservation.getStatus(),
                queuePosition,
                reservation.getNotifiedAt(),
                reservation.getExpiresAt(),
                reservation.getCreatedAt()
        );
    }
}
