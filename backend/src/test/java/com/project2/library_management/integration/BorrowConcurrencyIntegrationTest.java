package com.project2.library_management.integration;

import com.project2.library_management.dto.request.BorrowBookRequest;
import com.project2.library_management.entity.Author;
import com.project2.library_management.entity.Book;
import com.project2.library_management.entity.Category;
import com.project2.library_management.entity.User;
import com.project2.library_management.enums.UserRole;
import com.project2.library_management.repository.AuthorRepository;
import com.project2.library_management.repository.BookRepository;
import com.project2.library_management.repository.CategoryRepository;
import com.project2.library_management.repository.UserRepository;
import com.project2.library_management.service.BorrowRecordService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BorrowConcurrencyIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private BorrowRecordService borrowRecordService;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private AuthorRepository authorRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void concurrentBorrowOfLastCopy_allowsExactlyOneWinner_andNeverCorruptsStock() throws Exception {
        Author author = authorRepository.findAll().get(0);
        Category category = categoryRepository.findAll().get(0);

        Book scarceBook = new Book();
        scarceBook.setTitle("Concurrent Systems Last Copy");
        scarceBook.setIsbn("978-0000009999");
        scarceBook.setQuantity(1);
        scarceBook.setAvailableQuantity(1);
        scarceBook.setAuthor(author);
        scarceBook.setCategory(category);
        Book savedBook = bookRepository.saveAndFlush(scarceBook);

        int threads = 10;
        List<User> readers = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            User u = new User();
            u.setUsername("concurrent_user_" + i);
            u.setPassword("$2a$10$TXmlE2O6sh9PdW97xcezxu/qb/NKzzMWwSjRWqNgrqwUuWO65o2dq");
            u.setFullName("Concurrent Reader " + i);
            u.setEmail("concurrent_" + i + "@test.local");
            u.setRole(UserRole.USER);
            readers.add(userRepository.saveAndFlush(u));
        }

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger(0);
        AtomicInteger failures = new AtomicInteger(0);
        List<Future<?>> futures = new ArrayList<>();

        for (User reader : readers) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                try {
                    start.await(5, TimeUnit.SECONDS);
                    BorrowBookRequest req = new BorrowBookRequest();
                    req.setUserId(reader.getId());
                    req.setBookId(savedBook.getId());
                    req.setDueDate(LocalDate.now().plusDays(14));
                    borrowRecordService.borrowBook(req, "librarian");
                    successes.incrementAndGet();
                } catch (Exception ex) {
                    failures.incrementAndGet();
                }
            }));
        }

        ready.await(5, TimeUnit.SECONDS);
        start.countDown();
        for (Future<?> f : futures) {
            f.get(15, TimeUnit.SECONDS);
        }
        pool.shutdown();

        Book reloaded = bookRepository.findById(savedBook.getId()).orElseThrow();
        assertEquals(1, successes.get(), "Exactly one reader should acquire the last copy");
        assertEquals(threads - 1, failures.get(), "All remaining concurrent readers must be rejected");
        assertEquals(0, reloaded.getAvailableQuantity(), "Stock must never go negative");
    }
}
