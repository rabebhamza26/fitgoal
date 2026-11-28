package com.example.backend.repository;
import java.time.Instant; import java.util.List; import org.springframework.data.jpa.repository.JpaRepository; import com.example.backend.entity.AiUsageLog;
public interface AiUsageLogRepository extends JpaRepository<AiUsageLog,Long>{List<AiUsageLog> findAllByCreatedAtAfterOrderByCreatedAtDesc(Instant from); long countByCreatedAtBetween(Instant from,Instant to);}
