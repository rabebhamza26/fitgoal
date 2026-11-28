package com.example.backend.repository;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.example.backend.entity.ModerationAction;
public interface ModerationActionRepository extends JpaRepository<ModerationAction,Long> { List<ModerationAction> findAllByReportIdOrderByOccurredAtDesc(Long reportId); void deleteAllByReportId(Long reportId); }
