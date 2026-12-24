package com.project2.library_management.repository;

import com.project2.library_management.entity.Reservation;
import com.project2.library_management.enums.ReservationStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    @Override
    @EntityGraph(attributePaths = {"user", "book"})
    List<Reservation> findAll();

    @Override
    @EntityGraph(attributePaths = {"user", "book"})
    Optional<Reservation> findById(Long id);

    @EntityGraph(attributePaths = {"user", "book"})
    List<Reservation> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"user", "book"})
    List<Reservation> findByUserIdOrderByCreatedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"user", "book"})
    List<Reservation> findByStatusOrderByCreatedAtDesc(ReservationStatus status);

    @EntityGraph(attributePaths = {"user", "book"})
    Optional<Reservation> findFirstByBookIdAndStatusOrderByCreatedAtAsc(Long bookId, ReservationStatus status);

    Optional<Reservation> findByBookIdAndUserIdAndStatus(Long bookId, Long userId, ReservationStatus status);

    long countByBookIdAndStatus(Long bookId, ReservationStatus status);

    long countByStatus(ReservationStatus status);

    long countByBookIdAndStatusAndCreatedAtBefore(Long bookId, ReservationStatus status, LocalDateTime createdAt);

    boolean existsByBookIdAndStatus(Long bookId, ReservationStatus status);

    boolean existsByBookIdAndStatusIn(Long bookId, Collection<ReservationStatus> statuses);

    boolean existsByUserIdAndBookIdAndStatusIn(Long userId, Long bookId, Collection<ReservationStatus> statuses);

    @EntityGraph(attributePaths = {"user", "book"})
    List<Reservation> findByStatusAndExpiresAtBefore(ReservationStatus status, LocalDateTime time);
}
