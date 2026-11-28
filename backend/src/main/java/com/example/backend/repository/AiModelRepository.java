package com.example.backend.repository;
import org.springframework.data.jpa.repository.JpaRepository; import com.example.backend.entity.AiModel;
public interface AiModelRepository extends JpaRepository<AiModel,Long>{}
