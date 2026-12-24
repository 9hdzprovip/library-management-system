package com.project2.library_management.dto.response;

import com.project2.library_management.enums.BorrowStatus;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DashboardSummaryResponse(
        long totalBooks,
        long totalPhysicalCopies,
        long availablePhysicalCopies,
        long totalAuthors,
        long totalCategories,
        long totalUsers,
        long pendingBorrows,
        long activeBorrows,
        long overdueBorrows,
        long activeReservations,
        BigDecimal unpaidFinesTotal,
        List<TopBookItem> topBorrowedBooks,
        List<RecentBorrowItem> recentBorrows
) implements Serializable {
    public record TopBookItem(Long bookId, String title, long borrowCount) implements Serializable {}

    public record RecentBorrowItem(
            Long id,
            String username,
            String fullName,
            String bookTitle,
            BorrowStatus status,
            LocalDate borrowDate,
            LocalDate dueDate
    ) implements Serializable {}
}
