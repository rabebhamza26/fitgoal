package com.example.backend.repository;

import java.util.Optional;
import java.time.Instant;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.domain.Pageable;

import com.example.backend.entity.Role;
import com.example.backend.entity.User;
import com.example.backend.entity.UserStatus;

public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {
	Optional<User> findByEmail(String email);

	Optional<User> findByEmailIgnoreCase(String email);

	java.util.List<User> findAllByRoleAndStatusAndArchivedFalse(Role role, UserStatus status);

	boolean existsByEmail(String email);

	boolean existsByEmailIgnoreCase(String email);

	boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

	long countByArchivedFalse();

	long countByRoleAndArchivedFalse(Role role);

	long countByRoleAndStatusAndArchivedFalse(Role role, UserStatus status);

	long countByStatusAndArchivedFalse(UserStatus status);

	long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant from, Instant to);

	long countByArchivedFalseAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant from, Instant to);

	java.util.List<User> findAllByArchivedFalseOrderByCreatedAtDesc(Pageable pageable);
}
