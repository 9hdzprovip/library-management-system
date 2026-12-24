package com.project2.library_management.service;

import com.project2.library_management.dto.request.BorrowBookRequest;
import com.project2.library_management.dto.request.BorrowDecisionRequest;
import com.project2.library_management.dto.request.UserBorrowRequest;
import com.project2.library_management.dto.response.BorrowRecordResponse;
import com.project2.library_management.dto.response.PageResponse;
import com.project2.library_management.entity.Book;
import com.project2.library_management.entity.BorrowRecord;
import com.project2.library_management.entity.User;
import com.project2.library_management.enums.BorrowStatus;
import com.project2.library_management.enums.NotificationType;
import com.project2.library_management.event.UserNotificationEvent;
import com.project2.library_management.exception.BusinessRuleException;
import com.project2.library_management.exception.ResourceConflictException;
import com.project2.library_management.repository.BookRepository;
import com.project2.library_management.repository.BorrowRecordRepository;
import com.project2.library_management.repository.FineRepository;
import com.project2.library_management.repository.UserRepository;
import com.project2.library_management.repository.spec.BorrowRecordSpecification;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class BorrowRecordService {

    private static final Set<BorrowStatus> ACTIVE_QUOTA_STATUSES =
            EnumSet.of(BorrowStatus.PENDING, BorrowStatus.BORROWED, BorrowStatus.OVERDUE);

    private final BorrowRecordRepository borrowRecordRepository;
    private final UserRepository userRepository;
    private final BookRepository bookRepository;
    private final FineRepository fineRepository;
    private final ReservationService reservationService;
    private final FineService fineService;
    private final AuditLogService auditLogService;
    private final ApplicationEventPublisher eventPublisher;
    private final int maxActiveBorrows;
    private final int defaultBorrowDays;
    private final int maxBorrowDays;
    private final int maxRenewals;

    public BorrowRecordService(
            BorrowRecordRepository borrowRecordRepository,
            UserRepository userRepository,
            BookRepository bookRepository,
            FineRepository fineRepository,
            ReservationService reservationService,
            FineService fineService,
            AuditLogService auditLogService,
            ApplicationEventPublisher eventPublisher,
            @Value("${app.library.max-active-borrows:5}") int maxActiveBorrows,
            @Value("${app.library.default-borrow-days:14}") int defaultBorrowDays,
            @Value("${app.library.max-borrow-days:30}") int maxBorrowDays,
            @Value("${app.library.max-renewals:2}") int maxRenewals) {
        this.borrowRecordRepository = borrowRecordRepository;
        this.userRepository = userRepository;
        this.bookRepository = bookRepository;
        this.fineRepository = fineRepository;
        this.reservationService = reservationService;
        this.fineService = fineService;
        this.auditLogService = auditLogService;
        this.eventPublisher = eventPublisher;
        this.maxActiveBorrows = maxActiveBorrows;
        this.defaultBorrowDays = defaultBorrowDays;
        this.maxBorrowDays = maxBorrowDays;
        this.maxRenewals = maxRenewals;
    }

    public List<BorrowRecordResponse> getAllBorrowRecords() {
        return borrowRecordRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    public PageResponse<BorrowRecordResponse> getBorrowRecordsPaged(
            BorrowStatus status,
            Long userId,
            Long bookId,
            String keyword,
            int page,
            int size) {
        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                Math.min(Math.max(1, size), 100),
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id"))
        );
        return PageResponse.from(borrowRecordRepository.findAll(
                BorrowRecordSpecification.filter(status, userId, bookId, keyword),
                pageable
        ).map(this::convertToResponse));
    }

    public PageResponse<BorrowRecordResponse> getMyBorrowRecordsPaged(
            String username,
            BorrowStatus status,
            String keyword,
            int page,
            int size) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy người dùng"));
        return getBorrowRecordsPaged(status, user.getId(), null, keyword, page, size);
    }

    public BorrowRecordResponse getBorrowRecordById(Long id) {
        BorrowRecord borrowRecord = borrowRecordRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy phiếu mượn với id = " + id));
        return convertToResponse(borrowRecord);
    }

    @Transactional
    public BorrowRecordResponse requestBorrow(String username, UserBorrowRequest request) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy người dùng: " + username));
        Book book = bookRepository.findById(request.getBookId())
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy sách với id = " + request.getBookId()));

        LocalDate today = LocalDate.now();
        LocalDate dueDate = request.getDueDate() != null ? request.getDueDate() : today.plusDays(defaultBorrowDays);
        if (dueDate.isBefore(today)) {
            throw new IllegalArgumentException("Ngày hẹn trả không được trước ngày hiện tại");
        }
        if (dueDate.isAfter(today.plusDays(maxBorrowDays))) {
            throw new BusinessRuleException("Thời gian mượn tối đa là " + maxBorrowDays + " ngày");
        }

        validateBorrowEligibility(user.getId(), book);

        BorrowRecord record = new BorrowRecord();
        record.setUser(user);
        record.setBook(book);
        record.setBorrowDate(today);
        record.setDueDate(dueDate);
        record.setStatus(BorrowStatus.PENDING);
        record.setRenewalCount(0);
        record.setNotes(request.getNotes() != null ? request.getNotes().trim() : null);

        return convertToResponse(borrowRecordRepository.save(record));
    }

    @Transactional
    public BorrowRecordResponse approveBorrow(Long id, String librarianUsername, BorrowDecisionRequest request) {
        BorrowRecord record = borrowRecordRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy phiếu mượn với id = " + id));

        if (librarianUsername != null && librarianUsername.equals(record.getUser().getUsername())) {
            throw new BusinessRuleException("Bạn không thể tự duyệt phiếu mượn của chính mình");
        }
        if (record.getStatus() != BorrowStatus.PENDING) {
            throw new ResourceConflictException("Chỉ có thể duyệt phiếu mượn đang ở trạng thái PENDING");
        }

        // Acquire row lock on book before checking/deducting stock to prevent race conditions.
        Book book = bookRepository.findByIdForUpdate(record.getBook().getId())
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy sách với id = " + record.getBook().getId()));
        if (!reservationService.hasFreeCopyForUser(book, record.getUser().getId())) {
            throw new ResourceConflictException("Sách hiện không còn bản trống hoặc đang được giữ cho lượt đặt trước");
        }

        LocalDate today = LocalDate.now();
        LocalDate effectiveDueDate = (request != null && request.getDueDate() != null)
                ? request.getDueDate()
                : record.getDueDate();
        if (effectiveDueDate.isBefore(today)) {
            throw new IllegalArgumentException("Ngày hẹn trả không được trước ngày duyệt mượn");
        }

        if (borrowRecordRepository.existsByUserIdAndStatus(record.getUser().getId(), BorrowStatus.OVERDUE)) {
            throw new BusinessRuleException("Độc giả đang có sách quá hạn chưa trả, không thể duyệt mượn thêm");
        }
        if (fineService.hasUnpaidFines(record.getUser().getId())) {
            throw new BusinessRuleException("Độc giả đang có khoản phạt chưa thanh toán, không thể duyệt mượn thêm");
        }

        book.setAvailableQuantity(book.getAvailableQuantity() - 1);
        bookRepository.save(book);
        reservationService.fulfillIfReady(book.getId(), record.getUser().getId());

        record.setBorrowDate(today);
        record.setDueDate(effectiveDueDate);
        record.setStatus(BorrowStatus.BORROWED);
        record.setApprovedBy(librarianUsername);
        record.setApprovedAt(LocalDateTime.now());
        if (request != null && request.getNotes() != null && !request.getNotes().isBlank()) {
            record.setNotes(request.getNotes().trim());
        }

        BorrowRecord saved = borrowRecordRepository.save(record);
        auditLogService.record(librarianUsername, "BORROW_APPROVE", "BORROW_RECORD", saved.getId(),
                "Approved borrow for user=" + saved.getUser().getUsername() + ", bookId=" + book.getId());
        eventPublisher.publishEvent(new UserNotificationEvent(
                saved.getUser().getId(),
                NotificationType.BORROW_APPROVED,
                saved.getId(),
                "Yêu cầu mượn sách đã được duyệt",
                "Phiếu mượn #" + saved.getId() + " cho cuốn \"" + book.getTitle() + "\" đã được duyệt. Hạn trả: " + saved.getDueDate() + "."
        ));
        return convertToResponse(saved);
    }

    @Transactional
    public BorrowRecordResponse rejectBorrow(Long id, String librarianUsername, BorrowDecisionRequest request) {
        BorrowRecord record = borrowRecordRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy phiếu mượn với id = " + id));

        if (librarianUsername != null && librarianUsername.equals(record.getUser().getUsername())) {
            throw new BusinessRuleException("Bạn không thể tự từ chối phiếu mượn của chính mình");
        }
        if (record.getStatus() != BorrowStatus.PENDING) {
            throw new ResourceConflictException("Chỉ có thể từ chối phiếu mượn đang ở trạng thái PENDING");
        }

        record.setStatus(BorrowStatus.REJECTED);
        record.setApprovedBy(librarianUsername);
        record.setApprovedAt(LocalDateTime.now());
        if (request != null && request.getNotes() != null && !request.getNotes().isBlank()) {
            record.setNotes(request.getNotes().trim());
        }

        BorrowRecord saved = borrowRecordRepository.save(record);
        auditLogService.record(librarianUsername, "BORROW_REJECT", "BORROW_RECORD", saved.getId(),
                "Rejected borrow request for user=" + saved.getUser().getUsername());
        eventPublisher.publishEvent(new UserNotificationEvent(
                saved.getUser().getId(),
                NotificationType.BORROW_REJECTED,
                saved.getId(),
                "Yêu cầu mượn sách bị từ chối",
                "Yêu cầu mượn cuốn \"" + saved.getBook().getTitle() + "\" chưa được duyệt."
        ));
        return convertToResponse(saved);
    }

    @Transactional
    public BorrowRecordResponse cancelBorrowRequest(Long id, String username) {
        BorrowRecord record = borrowRecordRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy phiếu mượn với id = " + id));

        if (!record.getUser().getUsername().equals(username)) {
            throw new AccessDeniedException("Bạn không có quyền hủy phiếu mượn của người khác");
        }
        if (record.getStatus() != BorrowStatus.PENDING) {
            throw new ResourceConflictException("Chỉ có thể hủy yêu cầu đang ở trạng thái PENDING");
        }

        record.setStatus(BorrowStatus.CANCELLED);
        return convertToResponse(borrowRecordRepository.save(record));
    }

    @Transactional
    public BorrowRecordResponse borrowBook(BorrowBookRequest request, String librarianUsername) {
        if (request.getUserId() == null || request.getBookId() == null || request.getDueDate() == null) {
            throw new IllegalArgumentException("Thông tin tạo phiếu mượn không được để trống");
        }

        LocalDate today = LocalDate.now();
        if (request.getDueDate().isBefore(today)) {
            throw new IllegalArgumentException("Ngày hẹn trả không được trước ngày mượn");
        }
        if (request.getDueDate().isAfter(today.plusDays(maxBorrowDays))) {
            throw new BusinessRuleException("Thời gian mượn tối đa là " + maxBorrowDays + " ngày");
        }

        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy người dùng với id = " + request.getUserId()));

        Book book = bookRepository.findByIdForUpdate(request.getBookId())
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy sách với id = " + request.getBookId()));

        validateBorrowEligibility(user.getId(), book);

        book.setAvailableQuantity(book.getAvailableQuantity() - 1);
        bookRepository.save(book);
        reservationService.fulfillIfReady(book.getId(), user.getId());

        BorrowRecord borrowRecord = new BorrowRecord();
        borrowRecord.setUser(user);
        borrowRecord.setBook(book);
        borrowRecord.setBorrowDate(today);
        borrowRecord.setDueDate(request.getDueDate());
        borrowRecord.setReturnDate(null);
        borrowRecord.setStatus(BorrowStatus.BORROWED);
        borrowRecord.setRenewalCount(0);
        borrowRecord.setApprovedBy(librarianUsername);
        borrowRecord.setApprovedAt(LocalDateTime.now());

        BorrowRecord saved = borrowRecordRepository.save(borrowRecord);
        auditLogService.record(librarianUsername, "BORROW_COUNTER_CHECKOUT", "BORROW_RECORD", saved.getId(),
                "Counter checkout for user=" + user.getUsername() + ", bookId=" + book.getId());
        return convertToResponse(saved);
    }

    @Transactional
    public BorrowRecordResponse renewBorrow(Long id, String actorUsername, boolean privilegedActor) {
        BorrowRecord record = borrowRecordRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy phiếu mượn với id = " + id));

        if (!privilegedActor && !record.getUser().getUsername().equals(actorUsername)) {
            throw new AccessDeniedException("Bạn không có quyền gia hạn phiếu mượn này");
        }

        if (record.getStatus() != BorrowStatus.BORROWED) {
            throw new BusinessRuleException("Chỉ có thể gia hạn sách đang ở trạng thái BORROWED");
        }

        if (record.getDueDate() != null && record.getDueDate().isBefore(LocalDate.now())) {
            throw new BusinessRuleException("Phiếu mượn đã quá hạn, vui lòng trả sách tại quầy");
        }

        int currentRenewals = record.getRenewalCount() != null ? record.getRenewalCount() : 0;
        if (currentRenewals >= maxRenewals) {
            throw new BusinessRuleException("Đã đạt giới hạn tối đa " + maxRenewals + " lần gia hạn");
        }
        if (reservationService.hasWaitingReservations(record.getBook().getId())) {
            throw new BusinessRuleException("Không thể gia hạn vì sách đang có độc giả khác đặt giữ chỗ");
        }
        if (fineService.hasUnpaidFines(record.getUser().getId())) {
            throw new BusinessRuleException("Bạn đang có khoản phạt chưa thanh toán, vui lòng hoàn tất trước khi gia hạn");
        }

        record.setDueDate(record.getDueDate().plusDays(defaultBorrowDays));
        record.setRenewalCount(currentRenewals + 1);
        return convertToResponse(borrowRecordRepository.save(record));
    }

    @Transactional
    public BorrowRecordResponse returnBook(Long id, String librarianUsername) {
        BorrowRecord borrowRecord = borrowRecordRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy phiếu mượn với id = " + id));

        if (borrowRecord.getStatus() != BorrowStatus.BORROWED && borrowRecord.getStatus() != BorrowStatus.OVERDUE) {
            throw new ResourceConflictException("Chỉ có thể trả sách ở trạng thái BORROWED hoặc OVERDUE");
        }

        if (borrowRecord.getBook() == null) {
            throw new IllegalArgumentException("Phiếu mượn không gắn với sách hợp lệ");
        }
        Book book = bookRepository.findByIdForUpdate(borrowRecord.getBook().getId())
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy sách"));

        int currentAvailableQuantity = book.getAvailableQuantity() != null ? book.getAvailableQuantity() : 0;
        Integer bookQuantity = book.getQuantity();
        if (bookQuantity != null && currentAvailableQuantity >= bookQuantity) {
            throw new ResourceConflictException("Số lượng sách còn lại không được lớn hơn tổng số lượng sách");
        }

        book.setAvailableQuantity(currentAvailableQuantity + 1);
        bookRepository.save(book);

        borrowRecord.setReturnDate(LocalDate.now());
        borrowRecord.setStatus(BorrowStatus.RETURNED);
        borrowRecord.setReturnedBy(librarianUsername);

        BorrowRecord saved = borrowRecordRepository.save(borrowRecord);
        fineService.createOverdueFineIfApplicable(saved);
        reservationService.promoteNextWaitingReservation(book);
        auditLogService.record(librarianUsername, "BORROW_RETURN", "BORROW_RECORD", saved.getId(),
                "Returned bookId=" + book.getId() + " by user=" + saved.getUser().getUsername());
        eventPublisher.publishEvent(new UserNotificationEvent(
                saved.getUser().getId(),
                NotificationType.BOOK_RETURNED,
                saved.getId(),
                "Đã xác nhận trả sách",
                "Cảm ơn bạn đã hoàn trả cuốn \"" + book.getTitle() + "\" (phiếu #" + saved.getId() + ")."
        ));
        return convertToResponse(saved);
    }

    @Transactional
    public BorrowRecordResponse markLost(Long id, String librarianUsername, BorrowDecisionRequest request) {
        BorrowRecord record = borrowRecordRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy phiếu mượn với id = " + id));

        if (record.getStatus() != BorrowStatus.BORROWED && record.getStatus() != BorrowStatus.OVERDUE) {
            throw new ResourceConflictException("Chỉ có thể báo mất đối với sách đang mượn hoặc quá hạn");
        }

        Book book = bookRepository.findByIdForUpdate(record.getBook().getId())
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy sách"));
        if (book.getQuantity() != null && book.getQuantity() > 0) {
            book.setQuantity(book.getQuantity() - 1);
            if (book.getAvailableQuantity() != null && book.getAvailableQuantity() > book.getQuantity()) {
                book.setAvailableQuantity(book.getQuantity());
            }
            bookRepository.save(book);
        }

        record.setStatus(BorrowStatus.LOST);
        record.setReturnDate(LocalDate.now());
        record.setReturnedBy(librarianUsername);
        if (request != null && request.getNotes() != null && !request.getNotes().isBlank()) {
            record.setNotes(request.getNotes().trim());
        }

        BorrowRecord saved = borrowRecordRepository.save(record);
        fineService.createLostBookFine(saved);
        auditLogService.record(librarianUsername, "BORROW_MARK_LOST", "BORROW_RECORD", saved.getId(),
                "Marked bookId=" + book.getId() + " as LOST for user=" + saved.getUser().getUsername());
        return convertToResponse(saved);
    }

    @Transactional
    public List<BorrowRecordResponse> updateOverdueBorrowRecords() {
        LocalDate today = LocalDate.now();
        List<BorrowRecord> overdueRecords = borrowRecordRepository.findByStatusAndDueDateBefore(BorrowStatus.BORROWED, today);
        overdueRecords.forEach(record -> record.setStatus(BorrowStatus.OVERDUE));
        if (!overdueRecords.isEmpty()) {
            borrowRecordRepository.saveAll(overdueRecords);
            for (BorrowRecord record : overdueRecords) {
                eventPublisher.publishEvent(new UserNotificationEvent(
                        record.getUser().getId(),
                        NotificationType.OVERDUE,
                        record.getId(),
                        "Sách đã quá hạn trả",
                        "Phiếu mượn #" + record.getId() + " cho cuốn \"" + record.getBook().getTitle()
                                + "\" đã quá hạn từ ngày " + record.getDueDate() + "."
                ));
            }
        }
        return overdueRecords.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public void deleteBorrowRecord(Long id) {
        BorrowRecord record = borrowRecordRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy phiếu mượn với id = " + id));
        if (record.getStatus() == BorrowStatus.BORROWED || record.getStatus() == BorrowStatus.OVERDUE) {
            throw new ResourceConflictException("Không thể xóa phiếu mượn đang ở trạng thái đang mượn hoặc quá hạn");
        }
        if (fineRepository.findByBorrowRecordId(id).isPresent()) {
            throw new ResourceConflictException("Không thể xóa phiếu mượn đã phát sinh khoản phạt để đảm bảo lịch sử kế toán");
        }
        borrowRecordRepository.delete(record);
        auditLogService.record(null, "BORROW_DELETE", "BORROW_RECORD", id,
                "Deleted borrow record for user=" + record.getUser().getUsername() + ", status=" + record.getStatus());
    }

    public List<BorrowRecordResponse> getBorrowRecordsByUserId(Long userId) {
        userRepository.findById(userId)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy người dùng với id = " + userId));
        return borrowRecordRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    public List<BorrowRecordResponse> getMyBorrowRecords(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy người dùng"));

        return borrowRecordRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    public List<BorrowRecordResponse> getBorrowRecordsByStatus(String statusStr) {
        BorrowStatus status;
        try {
            status = BorrowStatus.valueOf(statusStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Trạng thái không hợp lệ: " + statusStr);
        }
        return borrowRecordRepository.findByStatus(status)
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    protected void validateBorrowEligibility(Long userId, Book book) {
        if (!reservationService.hasFreeCopyForUser(book, userId)) {
            throw new ResourceConflictException("Sách hiện không còn bản trống hoặc đang được giữ chỗ, bạn có thể đặt trước");
        }
        if (borrowRecordRepository.existsByUserIdAndStatus(userId, BorrowStatus.OVERDUE)) {
            throw new BusinessRuleException("Bạn đang có sách quá hạn chưa trả, vui lòng hoàn trả trước khi mượn thêm");
        }
        if (fineService.hasUnpaidFines(userId)) {
            throw new BusinessRuleException("Bạn đang có khoản phạt chưa thanh toán, vui lòng hoàn tất trước khi mượn sách");
        }
        if (borrowRecordRepository.existsByUserIdAndBookIdAndStatusIn(userId, book.getId(), ACTIVE_QUOTA_STATUSES)) {
            throw new ResourceConflictException("Bạn đang có yêu cầu hoặc phiếu mượn hoạt động cho cuốn sách này");
        }
        long activeCount = borrowRecordRepository.countByUserIdAndStatusIn(userId, ACTIVE_QUOTA_STATUSES);
        if (activeCount >= maxActiveBorrows) {
            throw new BusinessRuleException("Đã đạt giới hạn tối đa " + maxActiveBorrows + " sách đang mượn/chờ duyệt");
        }
    }

    protected BorrowRecordResponse convertToResponse(BorrowRecord record) {
        return new BorrowRecordResponse(
                record.getId(),
                record.getUser() != null ? record.getUser().getId() : null,
                record.getUser() != null ? record.getUser().getUsername() : null,
                record.getUser() != null ? record.getUser().getFullName() : null,
                record.getBook() != null ? record.getBook().getId() : null,
                record.getBook() != null ? record.getBook().getTitle() : null,
                record.getBook() != null ? record.getBook().getIsbn() : null,
                record.getBorrowDate(),
                record.getDueDate(),
                record.getReturnDate(),
                record.getStatus(),
                record.getRenewalCount(),
                record.getNotes(),
                record.getApprovedBy(),
                record.getApprovedAt(),
                record.getReturnedBy(),
                record.getCreatedAt()
        );
    }
}
