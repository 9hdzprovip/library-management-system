package com.project2.library_management.repository;
import com.project2.library_management.entity.User;
import com.project2.library_management.enums.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
	Optional<User> findByUsername(String username);

	boolean existsByUsername(String username);

	boolean existsByEmail(String email);

	long countByRole(UserRole role);

	@Query("""
			SELECT u FROM User u
			WHERE u.role = :role
			  AND (:keyword IS NULL OR :keyword = ''
			       OR LOWER(u.username) LIKE LOWER(CONCAT('%', :keyword, '%'))
			       OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
			       OR LOWER(COALESCE(u.email, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
			ORDER BY u.fullName ASC, u.username ASC
			""")
	List<User> findReadersByRoleAndKeyword(@Param("role") UserRole role, @Param("keyword") String keyword);
}