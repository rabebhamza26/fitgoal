package com.example.backend.repository;
import java.util.List; import org.springframework.data.jpa.repository.JpaRepository; import com.example.backend.entity.RoleAssignmentAudit;
public interface RoleAssignmentAuditRepository extends JpaRepository<RoleAssignmentAudit,Long>{List<RoleAssignmentAudit> findAllByOrderByCreatedAtDesc();List<RoleAssignmentAudit> findAllByTargetEmailIgnoreCaseOrderByCreatedAtDesc(String email);}
