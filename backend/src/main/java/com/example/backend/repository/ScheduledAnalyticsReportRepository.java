package com.example.backend.repository;
import java.time.Instant; import java.util.List; import org.springframework.data.jpa.repository.JpaRepository; import com.example.backend.entity.ScheduledAnalyticsReport;
public interface ScheduledAnalyticsReportRepository extends JpaRepository<ScheduledAnalyticsReport,Long>{List<ScheduledAnalyticsReport> findAllByEnabledTrueAndNextRunAtBefore(Instant now);}
