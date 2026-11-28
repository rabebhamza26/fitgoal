package com.example.backend.repository;
import java.time.Instant; import java.util.List; import org.springframework.data.jpa.repository.JpaRepository; import com.example.backend.entity.GlobalSubscription;
public interface GlobalSubscriptionRepository extends JpaRepository<GlobalSubscription,Long>{List<GlobalSubscription> findAllByOrderByCreatedAtDesc(); List<GlobalSubscription> findAllByExpiresAtBetweenAndStatus(Instant from,Instant to,String status);}
