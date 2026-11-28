package com.example.backend.repository;
import java.util.List; import org.springframework.data.jpa.repository.JpaRepository; import com.example.backend.entity.AccessPolicy;
public interface AccessPolicyRepository extends JpaRepository<AccessPolicy,Long>{List<AccessPolicy> findAllByEnabledTrue();}
