package com.example.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.backend.entity.CoachWorkspaceRecord;

public interface CoachWorkspaceRepository extends JpaRepository<CoachWorkspaceRecord, Long> {
	List<CoachWorkspaceRecord> findAllByCoachEmailAndResourceOrderByUpdatedAtDesc(String coachEmail, String resource);
	List<CoachWorkspaceRecord> findAllByResourceAndStatus(String resource, String status);
	List<CoachWorkspaceRecord> findAllByResourceAndClientEmailOrderByUpdatedAtDesc(String resource, String clientEmail);
	List<CoachWorkspaceRecord> findAllByCoachEmailAndClientEmailAndResourceOrderByUpdatedAtDesc(String coachEmail, String clientEmail, String resource);
	Optional<CoachWorkspaceRecord> findByIdAndClientEmailAndResource(Long id, String clientEmail, String resource);
	Optional<CoachWorkspaceRecord> findByIdAndCoachEmailAndResource(Long id, String coachEmail, String resource);
	Optional<CoachWorkspaceRecord> findByResourceAndInviteToken(String resource, String inviteToken);
	boolean existsByCoachEmailAndResourceAndClientEmailIgnoreCase(String coachEmail, String resource, String clientEmail);
	boolean existsByCoachEmailAndResourceAndClientEmailIgnoreCaseAndIdNot(String coachEmail, String resource, String clientEmail, Long id);
	long countByCoachEmailAndResourceAndStatus(String coachEmail, String resource, String status);
	long countByCoachEmailAndResource(String coachEmail, String resource);
}
