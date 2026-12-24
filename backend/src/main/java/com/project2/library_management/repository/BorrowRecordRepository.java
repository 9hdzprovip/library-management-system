package com.project2.library_management.repository;

import com.project2.library_management.entity.BorrowRecord;
import com.project2.library_management.enums.BorrowStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BorrowRecordRepository extends JpaRepository<BorrowRecord, Long>, JpaSpecificationExecutor<BorrowRecord> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT br FROM BorrowRecord br JOIN FETCH br.user JOIN FETCH br.book WHERE br.id = :id")
    Optional<BorrowRecord> findByIdForUpdate(@Param("id") Long id);

    @Override
    @EntityGraph(attributePaths = {"user", "book"})
    List<BorrowRecord> findAll();

    @Override
    @EntityGraph(attributePaths = {"user", "book"})
    Page<BorrowRecord> findAll(Specification<BorrowRecord> spec, Pageable pageable);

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

    long countByBookIdAndStatusIn(Long bookId, Collection<BorrowStatus> statuses);

    boolean existsByUserIdAndStatus(Long userId, BorrowStatus status);

    boolean existsByBookIdAndStatusIn(Long bookId, Collection<BorrowStatus> statuses);

    boolean existsByUserIdAndBookIdAndStatusIn(Long userId, Long bookId, Collection<BorrowStatus> statuses);

    @EntityGraph(attributePaths = {"user", "book"})
    List<BorrowRecord> findByStatusAndDueDateBefore(BorrowStatus status, LocalDate date);

    @EntityGraph(attributePaths = {"user", "book"})
    List<BorrowRecord> findByStatusAndDueDateBetween(BorrowStatus status, LocalDate start, LocalDate end);

    long countByStatus(BorrowStatus status);

    @EntityGraph(attributePaths = {"user", "book"})
    List<BorrowRecord> findTop5ByOrderByCreatedAtDesc();

    @Query("SELECT br.book.id, br.book.title, COUNT(br.id) as cnt FROM BorrowRecord br " +
            "GROUP BY br.book.id, br.book.title ORDER BY cnt DESC")
    List<Object[]> findTopBorrowedBooks(Pageable pageable);
}
