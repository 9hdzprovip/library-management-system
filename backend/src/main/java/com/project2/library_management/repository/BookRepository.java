package com.project2.library_management.repository;

import com.project2.library_management.entity.Book;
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

import java.util.List;
import java.util.Optional;

public interface BookRepository extends JpaRepository<Book, Long>, JpaSpecificationExecutor<Book> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Book b WHERE b.id = :id")
    Optional<Book> findByIdForUpdate(@Param("id") Long id);

    @Override
    @EntityGraph(attributePaths = {"author", "category"})
    List<Book> findAll();

    @Override
    @EntityGraph(attributePaths = {"author", "category"})
    Optional<Book> findById(Long id);

    @Override
    @EntityGraph(attributePaths = {"author", "category"})
    Page<Book> findAll(Specification<Book> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"author", "category"})
    List<Book> findByTitleContainingIgnoreCase(String title);

    @EntityGraph(attributePaths = {"author", "category"})
    List<Book> findByAuthorId(Long authorId);

    @EntityGraph(attributePaths = {"author", "category"})
    List<Book> findByCategoryId(Long categoryId);

    @Query("SELECT COALESCE(SUM(b.availableQuantity), 0) FROM Book b")
    long sumAvailableQuantity();

    @Query("SELECT COALESCE(SUM(b.quantity), 0) FROM Book b")
    long sumTotalQuantity();
}
