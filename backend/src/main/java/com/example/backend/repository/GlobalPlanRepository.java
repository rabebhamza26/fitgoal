package com.example.backend.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import com.example.backend.entity.GlobalPlan;
public interface GlobalPlanRepository extends JpaRepository<GlobalPlan,Long>{}
