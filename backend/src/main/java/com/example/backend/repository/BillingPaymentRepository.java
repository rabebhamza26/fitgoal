package com.example.backend.repository;
import java.util.List; import org.springframework.data.jpa.repository.JpaRepository; import com.example.backend.entity.BillingPayment;
public interface BillingPaymentRepository extends JpaRepository<BillingPayment,Long>{List<BillingPayment> findAllByOrderByCreatedAtDesc(); List<BillingPayment> findAllBySubscriptionId(Long subscriptionId);}
