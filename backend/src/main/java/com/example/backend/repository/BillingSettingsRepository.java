package com.example.backend.repository;
import org.springframework.data.jpa.repository.JpaRepository; import com.example.backend.entity.BillingSettings;
public interface BillingSettingsRepository extends JpaRepository<BillingSettings,Long>{}
