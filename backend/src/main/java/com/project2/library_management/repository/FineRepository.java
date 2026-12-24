package com.project2.library_management.repository;

import com.project2.library_management.entity.Fine;
import com.project2.library_management.enums.FineStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FineRepository extends JpaRepository<Fine, Long> {

    @Override
    @EntityGraph(attributePaths = {"user", "borrowRecord", "borrowRecord.book"})
    List<Fine> findAll();

    @Override
    @EntityGraph(attributePaths = {"user", "borrowRecord", "borrowRecord.book"})
    Optional<Fine> findById(Long id);

    @EntityGraph(attributePaths = {"user", "borrowRecord", "borrowRecord.book"})
    List<Fine> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"user", "borrowRecord", "borrowRecord.book"})
    List<Fine> findByStatusOrderByCreatedAtDesc(FineStatus status);

    @EntityGraph(attributePaths = {"user", "borrowRecord", "borrowRecord.book"})
    List<Fine> findByUserIdOrderByCreatedAtDesc(Long userId);

    boolean existsByUserIdAndStatus(Long userId, FineStatus status);

    Optional<Fine> findByBorrowRecordId(Long borrowRecordId);
}
