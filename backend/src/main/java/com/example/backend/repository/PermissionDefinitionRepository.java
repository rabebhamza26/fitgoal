package com.example.backend.repository;
import java.util.Optional; import org.springframework.data.jpa.repository.JpaRepository; import com.example.backend.entity.PermissionDefinition;
public interface PermissionDefinitionRepository extends JpaRepository<PermissionDefinition,Long>{Optional<PermissionDefinition> findByKey(String key);}
