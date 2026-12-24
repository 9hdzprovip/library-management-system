package com.project2.library_management.repository;

import com.project2.library_management.entity.BorrowRecord;
import com.project2.library_management.enums.BorrowStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BorrowRecordRepository extends JpaRepository<BorrowRecord, Long> {

    @Override
    @EntityGraph(attributePaths = {"user", "book"})
    List<BorrowRecord> findAll();

    @Override
    @EntityGraph(attributePaths = {"user", "book"})
    Optional<BorrowRecord> findById(Long id);

    @EntityGraph(attributePaths = {"user", "book"})
    List<BorrowRecord> findByStatus(BorrowStatus status);

    @EntityGraph(attributePaths = {"user", "book"})
    List<BorrowRecord> findByUserId(Long userId);

    @EntityGraph(attributePaths = {"user", "book"})
    List<BorrowRecord> findByUserIdOrderByCreatedAtDesc(Long userId);

    long countByUserIdAndStatusIn(Long userId, Collection<BorrowStatus> statuses);

    boolean existsByUserIdAndStatus(Long userId, BorrowStatus status);

    boolean existsByUserIdAndBookIdAndStatusIn(Long userId, Long bookId, Collection<BorrowStatus> statuses);

    @EntityGraph(attributePaths = {"user", "book"})
    List<BorrowRecord> findByStatusAndDueDateBefore(BorrowStatus status, LocalDate date);

    @EntityGraph(attributePaths = {"user", "book"})
    List<BorrowRecord> findByStatusAndDueDateBetween(BorrowStatus status, LocalDate start, LocalDate end);
}
