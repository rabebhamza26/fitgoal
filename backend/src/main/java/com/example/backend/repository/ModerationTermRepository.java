package com.example.backend.repository;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.example.backend.entity.ModerationTerm;
public interface ModerationTermRepository extends JpaRepository<ModerationTerm,Long> { List<ModerationTerm> findAllByOrderByKindAscValueAsc(); }
