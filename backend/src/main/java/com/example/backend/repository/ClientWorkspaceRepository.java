package com.example.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.backend.entity.ClientWorkspaceRecord;

public interface ClientWorkspaceRepository extends JpaRepository<ClientWorkspaceRecord, Long> {
	List<ClientWorkspaceRecord> findAllByClientEmailAndResourceOrderByUpdatedAtDesc(String clientEmail, String resource);
	List<ClientWorkspaceRecord> findAllByClientEmailOrderByUpdatedAtDesc(String clientEmail);
	Optional<ClientWorkspaceRecord> findByIdAndClientEmailAndResource(Long id, String clientEmail, String resource);
	boolean existsByClientEmailAndResourceAndCoachEmail(String clientEmail, String resource, String coachEmail);
}
