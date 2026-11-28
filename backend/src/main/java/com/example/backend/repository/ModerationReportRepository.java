package com.example.backend.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import com.example.backend.entity.ModerationReport;
public interface ModerationReportRepository extends JpaRepository<ModerationReport,Long> {}
