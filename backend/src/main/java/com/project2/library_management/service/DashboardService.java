package com.project2.library_management.service;

import com.project2.library_management.dto.response.DashboardSummaryResponse;
import com.project2.library_management.enums.BorrowStatus;
import com.project2.library_management.enums.FineStatus;
import com.project2.library_management.enums.ReservationStatus;
import com.project2.library_management.repository.*;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class DashboardService {

    private final BookRepository bookRepository;
    private final AuthorRepository authorRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final BorrowRecordRepository borrowRecordRepository;
    private final ReservationRepository reservationRepository;
    private final FineRepository fineRepository;

    public DashboardService(
            BookRepository bookRepository,
            AuthorRepository authorRepository,
            CategoryRepository categoryRepository,
            UserRepository userRepository,
            BorrowRecordRepository borrowRecordRepository,
            ReservationRepository reservationRepository,
            FineRepository fineRepository) {
        this.bookRepository = bookRepository;
        this.authorRepository = authorRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.borrowRecordRepository = borrowRecordRepository;
        this.reservationRepository = reservationRepository;
        this.fineRepository = fineRepository;
    }

    @Cacheable(value = "dashboardSummary", key = "#includeStaffMetrics")
    public DashboardSummaryResponse getSummary(boolean includeStaffMetrics) {
        long totalBooks = bookRepository.count();
        long totalCopies = bookRepository.sumTotalQuantity();
        long availableCopies = bookRepository.sumAvailableQuantity();
        long totalAuthors = authorRepository.count();
        long totalCategories = categoryRepository.count();

        List<DashboardSummaryResponse.TopBookItem> topBooks = borrowRecordRepository
                .findTopBorrowedBooks(PageRequest.of(0, 5))
                .stream()
                .map(row -> new DashboardSummaryResponse.TopBookItem(
                        (Long) row[0],
                        (String) row[1],
                        ((Number) row[2]).longValue()
                ))
                .toList();

        if (!includeStaffMetrics) {
            return new DashboardSummaryResponse(
                    totalBooks, totalCopies, availableCopies, totalAuthors, totalCategories,
                    0, 0, 0, 0, 0, BigDecimal.ZERO, topBooks, List.of()
            );
        }

        long totalUsers = userRepository.count();
        long pendingBorrows = borrowRecordRepository.countByStatus(BorrowStatus.PENDING);
        long activeBorrows = borrowRecordRepository.countByStatus(BorrowStatus.BORROWED);
        long overdueBorrows = borrowRecordRepository.countByStatus(BorrowStatus.OVERDUE);
        long activeReservations = reservationRepository.countByStatus(ReservationStatus.WAITING)
                + reservationRepository.countByStatus(ReservationStatus.READY_FOR_PICKUP);
        BigDecimal unpaidFinesTotal = fineRepository.sumAmountByStatus(FineStatus.UNPAID);

        List<DashboardSummaryResponse.RecentBorrowItem> recentBorrows = borrowRecordRepository
                .findTop5ByOrderByCreatedAtDesc()
                .stream()
                .map(r -> new DashboardSummaryResponse.RecentBorrowItem(
                        r.getId(),
                        r.getUser().getUsername(),
                        r.getUser().getFullName(),
                        r.getBook().getTitle(),
                        r.getStatus(),
                        r.getBorrowDate(),
                        r.getDueDate()
                ))
                .toList();

        return new DashboardSummaryResponse(
                totalBooks,
                totalCopies,
                availableCopies,
                totalAuthors,
                totalCategories,
                totalUsers,
                pendingBorrows,
                activeBorrows,
                overdueBorrows,
                activeReservations,
                unpaidFinesTotal,
                topBooks,
                recentBorrows
        );
    }
}
