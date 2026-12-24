package com.project2.library_management.unit;

import com.project2.library_management.dto.request.BookRequest;
import com.project2.library_management.entity.Book;
import com.project2.library_management.exception.BusinessRuleException;
import com.project2.library_management.exception.ResourceConflictException;
import com.project2.library_management.repository.AuthorRepository;
import com.project2.library_management.repository.BookRepository;
import com.project2.library_management.repository.BorrowRecordRepository;
import com.project2.library_management.repository.CategoryRepository;
import com.project2.library_management.repository.ReservationRepository;
import com.project2.library_management.service.AuditLogService;
import com.project2.library_management.service.BookService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;
    @Mock
    private AuthorRepository authorRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private BorrowRecordRepository borrowRecordRepository;
    @Mock
    private ReservationRepository reservationRepository;
    @Mock
    private AuditLogService auditLogService;

    private BookService bookService;

    @BeforeEach
    void setUp() {
        bookService = new BookService(
                bookRepository,
                authorRepository,
                categoryRepository,
                borrowRecordRepository,
                reservationRepository,
                auditLogService
        );
    }

    @Test
    void updateBook_blocksReducingQuantityBelowActiveBorrowedCopies() {
        Book existing = new Book();
        existing.setId(1L);
        existing.setTitle("Clean Code");
        existing.setQuantity(5);
        existing.setAvailableQuantity(2);

        BookRequest req = new BookRequest();
        req.setQuantity(2);
        req.setAvailableQuantity(2);

        when(bookRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(existing));
        when(borrowRecordRepository.countByBookIdAndStatusIn(eq(1L), any())).thenReturn(3L);

        assertThrows(BusinessRuleException.class, () -> bookService.updateBook(1L, req));
        verify(bookRepository, never()).save(any());
    }

    @Test
    void deleteBook_blocksWhenActiveReservationsExist() {
        when(bookRepository.existsById(1L)).thenReturn(true);
        when(borrowRecordRepository.existsByBookIdAndStatusIn(eq(1L), any())).thenReturn(false);
        when(reservationRepository.existsByBookIdAndStatusIn(eq(1L), any())).thenReturn(true);

        assertThrows(ResourceConflictException.class, () -> bookService.deleteBook(1L));
        verify(bookRepository, never()).deleteById(1L);
    }
}
