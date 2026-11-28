package com.example.backend.repository;
import java.util.Optional; import org.springframework.data.jpa.repository.JpaRepository; import com.example.backend.entity.DiscountCode;
public interface DiscountCodeRepository extends JpaRepository<DiscountCode,Long>{Optional<DiscountCode> findByCodeIgnoreCase(String code);}
