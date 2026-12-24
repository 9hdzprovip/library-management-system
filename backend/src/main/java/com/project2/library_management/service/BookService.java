package com.project2.library_management.service;

import com.project2.library_management.dto.request.BookRequest;
import com.project2.library_management.dto.response.BookResponse;
import com.project2.library_management.dto.response.PageResponse;
import com.project2.library_management.dto.response.UpdateResponse;
import com.project2.library_management.entity.Author;
import com.project2.library_management.entity.Book;
import com.project2.library_management.entity.Category;
import com.project2.library_management.enums.BorrowStatus;
import com.project2.library_management.enums.ReservationStatus;
import com.project2.library_management.exception.BusinessRuleException;
import com.project2.library_management.exception.ResourceConflictException;
import com.project2.library_management.repository.AuthorRepository;
import com.project2.library_management.repository.BookRepository;
import com.project2.library_management.repository.BorrowRecordRepository;
import com.project2.library_management.repository.CategoryRepository;
import com.project2.library_management.repository.ReservationRepository;
import com.project2.library_management.repository.spec.BookSpecification;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class BookService {

    private static final Set<BorrowStatus> ACTIVE_OUT_STATUSES =
            EnumSet.of(BorrowStatus.BORROWED, BorrowStatus.OVERDUE);
    private static final Set<BorrowStatus> ACTIVE_BORROW_STATUSES =
            EnumSet.of(BorrowStatus.PENDING, BorrowStatus.BORROWED, BorrowStatus.OVERDUE);
    private static final Set<ReservationStatus> ACTIVE_RESERVATION_STATUSES =
            EnumSet.of(ReservationStatus.WAITING, ReservationStatus.READY_FOR_PICKUP);

    private final BookRepository bookRepository;
    private final AuthorRepository authorRepository;
    private final CategoryRepository categoryRepository;
    private final BorrowRecordRepository borrowRecordRepository;
    private final ReservationRepository reservationRepository;
    private final AuditLogService auditLogService;

    public BookService(BookRepository bookRepository,
                       AuthorRepository authorRepository,
                       CategoryRepository categoryRepository,
                       BorrowRecordRepository borrowRecordRepository,
                       ReservationRepository reservationRepository,
                       AuditLogService auditLogService) {
        this.bookRepository = bookRepository;
        this.authorRepository = authorRepository;
        this.categoryRepository = categoryRepository;
        this.borrowRecordRepository = borrowRecordRepository;
        this.reservationRepository = reservationRepository;
        this.auditLogService = auditLogService;
    }

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("id", "title", "publishYear", "availableQuantity", "createdAt");

    public List<BookResponse> getAllBooks() {
        return bookRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    public PageResponse<BookResponse> searchBooksPaged(
            String keyword,
            Long authorId,
            Long categoryId,
            Boolean availableOnly,
            Integer publishYearFrom,
            Integer publishYearTo,
            int page,
            int size,
            String sortBy,
            String sortDir) {
        String safeSort = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "id";
        Sort.Direction direction = "desc".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100), Sort.by(direction, safeSort));

        Page<BookResponse> result = bookRepository.findAll(
                BookSpecification.filter(keyword, authorId, categoryId, availableOnly, publishYearFrom, publishYearTo),
                pageable
        ).map(this::convertToResponse);
        return PageResponse.from(result);
    }

    public BookResponse getBookById(Long id) {
        // Do not return null when record is missing.
        Book book = bookRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy sách với id = " + id));
        return convertToResponse(book);
    }

    @CacheEvict(value = "dashboardSummary", allEntries = true)
    public BookResponse createBook(BookRequest request) {
        Book book = new Book();
        book.setIsbn(normalizeText(request.getIsbn()));
        book.setCoverUrl(normalizeText(request.getCoverUrl()));
        book.setTitle(request.getTitle());
        book.setDescription(request.getDescription());
        book.setPublisher(request.getPublisher());
        book.setPublishYear(request.getPublishYear());
        book.setQuantity(request.getQuantity());
        book.setAvailableQuantity(request.getAvailableQuantity());

        // Validate availableQuantity <= quantity
        if (request.getAvailableQuantity() > request.getQuantity()) {
            throw new IllegalArgumentException("Số lượng sách còn lại không được lớn hơn tổng số lượng sách");
        }

        // Resolve author
        Author author = authorRepository.findById(request.getAuthorId())
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy tác giả với id = " + request.getAuthorId()));
        book.setAuthor(author);

        // Resolve category
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy thể loại với id = " + request.getCategoryId()));
        book.setCategory(category);

        Book savedBook = bookRepository.save(book);
        auditLogService.record(null, "BOOK_CREATE", "BOOK", savedBook.getId(),
                "Created book '" + savedBook.getTitle() + "', qty=" + savedBook.getQuantity());
        return convertToResponse(savedBook);
    }

    @Transactional
    @CacheEvict(value = "dashboardSummary", allEntries = true)
    public UpdateResponse<BookResponse> updateBook(Long id, BookRequest request) {
        Book oldBook = bookRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy sách với id = " + id));
        boolean isChanged = false;

        if (request.getIsbn() != null && !Objects.equals(oldBook.getIsbn(), normalizeText(request.getIsbn()))) {
            oldBook.setIsbn(normalizeText(request.getIsbn()));
            isChanged = true;
        }
        if (request.getCoverUrl() != null && !Objects.equals(oldBook.getCoverUrl(), normalizeText(request.getCoverUrl()))) {
            oldBook.setCoverUrl(normalizeText(request.getCoverUrl()));
            isChanged = true;
        }

        // Update only if the new value is provided and different.
        if (request.getTitle() != null && !Objects.equals(oldBook.getTitle(), request.getTitle())) {
            oldBook.setTitle(request.getTitle());
            isChanged = true;
        }

        if (request.getDescription() != null && !Objects.equals(oldBook.getDescription(), request.getDescription())) {
            oldBook.setDescription(request.getDescription());
            isChanged = true;
        }

        if (request.getPublisher() != null && !Objects.equals(oldBook.getPublisher(), request.getPublisher())) {
            oldBook.setPublisher(request.getPublisher());
            isChanged = true;
        }

        if (request.getPublishYear() != null && !Objects.equals(oldBook.getPublishYear(), request.getPublishYear())) {
            oldBook.setPublishYear(request.getPublishYear());
            isChanged = true;
        }

        if (request.getQuantity() != null && !Objects.equals(oldBook.getQuantity(), request.getQuantity())) {
            oldBook.setQuantity(request.getQuantity());
            isChanged = true;
        }

        if (request.getAvailableQuantity() != null && !Objects.equals(oldBook.getAvailableQuantity(), request.getAvailableQuantity())) {
            oldBook.setAvailableQuantity(request.getAvailableQuantity());
            isChanged = true;
        }

        // Validate availableQuantity <= quantity and consistency with active loans
        if (oldBook.getAvailableQuantity() > oldBook.getQuantity()) {
            throw new IllegalArgumentException("Số lượng sách còn lại không được lớn hơn tổng số lượng sách");
        }
        long activeOut = borrowRecordRepository.countByBookIdAndStatusIn(id, ACTIVE_OUT_STATUSES);
        if (oldBook.getQuantity() < activeOut) {
            throw new BusinessRuleException("Tổng số lượng sách không thể nhỏ hơn số bản đang được mượn (" + activeOut + " bản)");
        }
        if (oldBook.getAvailableQuantity() > oldBook.getQuantity() - activeOut) {
            throw new BusinessRuleException("Số bản sẵn sàng không thể vượt quá " + (oldBook.getQuantity() - activeOut)
                    + " bản (hiện có " + activeOut + " bản đang được mượn)");
        }

        // Update author if authorId provided
        if (request.getAuthorId() != null) {
            Long oldAuthorId = oldBook.getAuthor() != null ? oldBook.getAuthor().getId() : null;
            if (!Objects.equals(oldAuthorId, request.getAuthorId())) {
                Author author = authorRepository.findById(request.getAuthorId())
                        .orElseThrow(() -> new NoSuchElementException("Không tìm thấy tác giả với id = " + request.getAuthorId()));
                oldBook.setAuthor(author);
                isChanged = true;
            }
        }

        // Update category if categoryId provided
        if (request.getCategoryId() != null) {
            Long oldCategoryId = oldBook.getCategory() != null ? oldBook.getCategory().getId() : null;
            if (!Objects.equals(oldCategoryId, request.getCategoryId())) {
                Category category = categoryRepository.findById(request.getCategoryId())
                        .orElseThrow(() -> new NoSuchElementException("Không tìm thấy thể loại với id = " + request.getCategoryId()));
                oldBook.setCategory(category);
                isChanged = true;
            }
        }

        Book savedBook = isChanged ? bookRepository.save(oldBook) : oldBook;
        if (isChanged) {
            auditLogService.record(null, "BOOK_UPDATE", "BOOK", savedBook.getId(),
                    "Updated book '" + savedBook.getTitle() + "', qty=" + savedBook.getQuantity()
                            + ", available=" + savedBook.getAvailableQuantity());
        }
        String message = isChanged ? "Cập nhật sách thành công" : "Không có gì thay đổi";
        return new UpdateResponse<>(message, isChanged, convertToResponse(savedBook));
    }

    @Transactional
    @CacheEvict(value = "dashboardSummary", allEntries = true)
    public void deleteBook(Long id) {
        if (!bookRepository.existsById(id)) {
            throw new NoSuchElementException("Không tìm thấy sách với id = " + id);
        }
        if (borrowRecordRepository.existsByBookIdAndStatusIn(id, ACTIVE_BORROW_STATUSES)) {
            throw new ResourceConflictException("Không thể xóa đầu sách đang có phiếu mượn hoạt động hoặc chờ duyệt");
        }
        if (reservationRepository.existsByBookIdAndStatusIn(id, ACTIVE_RESERVATION_STATUSES)) {
            throw new ResourceConflictException("Không thể xóa đầu sách đang có độc giả đặt giữ chỗ trong hàng đợi");
        }
        bookRepository.deleteById(id);
        auditLogService.record(null, "BOOK_DELETE", "BOOK", id, "Deleted book id=" + id);
    }

    public List<BookResponse> searchBooksByTitle(String title) {
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Tiêu đề sách không được để trống");
        }
        return bookRepository.findByTitleContainingIgnoreCase(title)
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    public List<BookResponse> getBooksByAuthorId(Long authorId) {
        authorRepository.findById(authorId)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy tác giả với id = " + authorId));
        return bookRepository.findByAuthorId(authorId)
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    public List<BookResponse> getBooksByCategoryId(Long categoryId) {
        categoryRepository.findById(categoryId)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy thể loại với id = " + categoryId));
        return bookRepository.findByCategoryId(categoryId)
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    private String normalizeText(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }

    private BookResponse convertToResponse(Book book) {
        return new BookResponse(
                book.getId(),
                book.getIsbn(),
                book.getCoverUrl(),
                book.getTitle(),
                book.getDescription(),
                book.getPublisher(),
                book.getPublishYear(),
                book.getQuantity(),
                book.getAvailableQuantity(),
                book.getAuthor() != null ? book.getAuthor().getId() : null,
                book.getAuthor() != null ? book.getAuthor().getName() : null,
                book.getCategory() != null ? book.getCategory().getId() : null,
                book.getCategory() != null ? book.getCategory().getName() : null,
                book.getCreatedAt()
        );
    }
}
