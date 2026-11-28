package com.example.backend.repository;
import java.util.List; import org.springframework.data.jpa.repository.JpaRepository; import com.example.backend.entity.AiConfigHistory;
public interface AiConfigHistoryRepository extends JpaRepository<AiConfigHistory,Long>{List<AiConfigHistory> findAllByOrderByCreatedAtDesc();}
