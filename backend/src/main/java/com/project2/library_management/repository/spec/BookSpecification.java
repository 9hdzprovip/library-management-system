package com.project2.library_management.repository.spec;

import com.project2.library_management.entity.Book;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class BookSpecification {

    private BookSpecification() {
    }

    public static Specification<Book> filter(
            String keyword,
            Long authorId,
            Long categoryId,
            Boolean availableOnly,
            Integer publishYearFrom,
            Integer publishYearTo) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (keyword != null && !keyword.trim().isEmpty()) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                var authorJoin = root.join("author", JoinType.LEFT);
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("isbn"), "")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("publisher"), "")), pattern),
                        cb.like(cb.lower(cb.coalesce(authorJoin.get("name"), "")), pattern)
                ));
            }

            if (authorId != null) {
                predicates.add(cb.equal(root.get("author").get("id"), authorId));
            }

            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }

            if (Boolean.TRUE.equals(availableOnly)) {
                predicates.add(cb.greaterThan(root.get("availableQuantity"), 0));
            }

            if (publishYearFrom != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("publishYear"), publishYearFrom));
            }

            if (publishYearTo != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("publishYear"), publishYearTo));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
