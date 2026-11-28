package com.example.backend.repository;
import org.springframework.data.jpa.repository.JpaRepository; import com.example.backend.entity.AnalyticsAlert;
public interface AnalyticsAlertRepository extends JpaRepository<AnalyticsAlert,Long>{}
