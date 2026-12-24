package com.project2.library_management.repository.spec;

import com.project2.library_management.entity.BorrowRecord;
import com.project2.library_management.enums.BorrowStatus;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class BorrowRecordSpecification {

    private BorrowRecordSpecification() {
    }

    public static Specification<BorrowRecord> filter(
            BorrowStatus status,
            Long userId,
            Long bookId,
            String keyword) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            if (userId != null) {
                predicates.add(cb.equal(root.get("user").get("id"), userId));
            }

            if (bookId != null) {
                predicates.add(cb.equal(root.get("book").get("id"), bookId));
            }

            if (keyword != null && !keyword.trim().isEmpty()) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                var bookJoin = root.join("book", JoinType.LEFT);
                var userJoin = root.join("user", JoinType.LEFT);
                predicates.add(cb.or(
                        cb.like(cb.lower(cb.coalesce(bookJoin.get("title"), "")), pattern),
                        cb.like(cb.lower(cb.coalesce(bookJoin.get("isbn"), "")), pattern),
                        cb.like(cb.lower(cb.coalesce(userJoin.get("username"), "")), pattern),
                        cb.like(cb.lower(cb.coalesce(userJoin.get("fullName"), "")), pattern)
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
