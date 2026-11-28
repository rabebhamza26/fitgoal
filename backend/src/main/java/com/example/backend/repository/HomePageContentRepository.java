package com.example.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.example.backend.entity.HomePageContent;

public interface HomePageContentRepository extends JpaRepository<HomePageContent, Long> {}
