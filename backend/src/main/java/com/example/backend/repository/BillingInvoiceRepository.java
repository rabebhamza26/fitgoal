package com.example.backend.repository;
import java.util.Optional; import org.springframework.data.jpa.repository.JpaRepository; import com.example.backend.entity.BillingInvoice;
public interface BillingInvoiceRepository extends JpaRepository<BillingInvoice,Long>{Optional<BillingInvoice> findByInvoiceNumber(String number);}
