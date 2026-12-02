package com.example.backend.service;

import static com.example.backend.service.TestSupport.status;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.*;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import com.example.backend.dto.admin.*;
import com.example.backend.entity.*;
import com.example.backend.repository.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AdminBillingServiceTest {
    @Mock GlobalPlanRepository plans;
    @Mock DiscountCodeRepository discounts;
    @Mock GlobalSubscriptionRepository subscriptions;
    @Mock BillingInvoiceRepository invoices;
    @Mock BillingPaymentRepository payments;
    @Mock PaymentGatewayRepository gateways;
    @Mock BillingSettingsRepository settings;
    @Mock JavaMailSender mailSender;
    @InjectMocks AdminBillingService service;

    @Test void deletePlanWithActiveSubscriptionReturns409() {
        when(plans.findById(1L)).thenReturn(Optional.of(mock(GlobalPlan.class)));
        GlobalSubscription s = mock(GlobalSubscription.class);
        when(s.getPlanId()).thenReturn(1L);
        when(s.getStatus()).thenReturn("ACTIVE");
        when(subscriptions.findAll()).thenReturn(List.of(s));
        status(HttpStatus.CONFLICT, () -> service.deletePlan(1L));
    }
    @Test void deletePlanWithoutSubscriptionWorks() {
        GlobalPlan p = mock(GlobalPlan.class);
        when(plans.findById(1L)).thenReturn(Optional.of(p));
        when(subscriptions.findAll()).thenReturn(List.of());
        service.deletePlan(1L);
        verify(plans).delete(p);
    }
    @Test void createSubscriptionWithInactivePlanReturns409() {
        GlobalPlan p = mock(GlobalPlan.class);
        when(p.isActive()).thenReturn(false);
        when(plans.findById(1L)).thenReturn(Optional.of(p));
        SubscriptionRequest r = mock(SubscriptionRequest.class);
        when(r.planId()).thenReturn(1L);
        status(HttpStatus.CONFLICT, () -> service.createSubscription(r));
    }
    @Test void createSubscriptionWithInvalidDiscountReturns400() {
        GlobalPlan p = mock(GlobalPlan.class);
        when(p.isActive()).thenReturn(true);
        when(p.getPrice()).thenReturn(new BigDecimal("100"));
        when(plans.findById(1L)).thenReturn(Optional.of(p));
        when(discounts.findByCodeIgnoreCase("BAD")).thenReturn(Optional.empty());
        SubscriptionRequest r = mock(SubscriptionRequest.class);
        when(r.planId()).thenReturn(1L);
        when(r.discountCode()).thenReturn("BAD");
        status(HttpStatus.BAD_REQUEST, () -> service.createSubscription(r));
    }
    @Test void createDiscountUppercasesCode() {
        DiscountRequest r = mock(DiscountRequest.class);
        when(r.code()).thenReturn(" promo10 ");
        when(r.percentOff()).thenReturn(new BigDecimal("10"));
        when(discounts.save(any(DiscountCode.class))).thenAnswer(i -> i.getArgument(0));
        assertEquals("PROMO10", service.createDiscount(r).getCode());
    }
    @Test void refundNonPaidPaymentReturns409() {
        BillingPayment p = mock(BillingPayment.class);
        when(p.getStatus()).thenReturn("PENDING");
        when(payments.findById(1L)).thenReturn(Optional.of(p));
        PaymentActionRequest r = mock(PaymentActionRequest.class);
        when(r.status()).thenReturn("REFUNDED");
        status(HttpStatus.CONFLICT, () -> service.paymentAction(1L, r));
    }
    @Test void disputeNoteSetsDisputedStatus() {
        BillingPayment p = mock(BillingPayment.class);
        when(payments.findById(1L)).thenReturn(Optional.of(p));
        PaymentActionRequest r = mock(PaymentActionRequest.class);
        when(r.disputeNote()).thenReturn("litige");
        service.paymentAction(1L, r);
        verify(p).setDisputeNote("litige");
        verify(p).setStatus("DISPUTED");
    }
    @Test void retryOnlyFailedPayments() {
        BillingPayment ok = mock(BillingPayment.class);
        when(ok.getStatus()).thenReturn("PAID");
        when(payments.findById(1L)).thenReturn(Optional.of(ok));
        status(HttpStatus.CONFLICT, () -> service.retryPayment(1L));
        BillingPayment failed = mock(BillingPayment.class);
        when(failed.getStatus()).thenReturn("FAILED");
        when(payments.findById(2L)).thenReturn(Optional.of(failed));
        service.retryPayment(2L);
        verify(failed).setStatus("PENDING");
    }
    @Test void archivePaymentsCountsOldOnes() {
        BillingPayment old = mock(BillingPayment.class);
        when(old.getCreatedAt()).thenReturn(Instant.parse("2020-01-01T00:00:00Z"));
        when(old.isArchived()).thenReturn(false);
        BillingPayment recent = mock(BillingPayment.class);
        when(recent.getCreatedAt()).thenReturn(Instant.now());
        when(payments.findAll()).thenReturn(List.of(old, recent));
        assertEquals(1, service.archivePayments(LocalDate.of(2025, 1, 1)));
        verify(old).setArchived(true);
    }
    @Test void invoiceNotFoundReturns404() {
        when(invoices.findById(1L)).thenReturn(Optional.empty());
        status(HttpStatus.NOT_FOUND, () -> service.invoice(1L));
    }
    @Test void deletePaidInvoiceReturns409() {
        BillingInvoice i = mock(BillingInvoice.class);
        when(i.getId()).thenReturn(1L);
        when(invoices.findById(1L)).thenReturn(Optional.of(i));
        BillingPayment p = mock(BillingPayment.class);
        when(p.getInvoiceId()).thenReturn(1L);
        when(p.getStatus()).thenReturn("PAID");
        when(payments.findAll()).thenReturn(List.of(p));
        status(HttpStatus.CONFLICT, () -> service.deleteInvoice(1L));
    }
    @Test void sendInvoiceSendsMail() {
        BillingInvoice i = mock(BillingInvoice.class);
        when(i.getCustomerEmail()).thenReturn("c@x.com");
        when(i.getInvoiceNumber()).thenReturn("INV-1");
        when(i.getTotal()).thenReturn(BigDecimal.TEN);
        when(i.getCurrency()).thenReturn("EUR");
        when(invoices.findById(1L)).thenReturn(Optional.of(i));
        service.sendInvoice(1L);
        ArgumentCaptor<SimpleMailMessage> c = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(c.capture());
        assertEquals("Facture INV-1", c.getValue().getSubject());
    }
    @Test void getSettingsDefaultsToEur() {
        when(settings.findById(1L)).thenReturn(Optional.empty());
        assertEquals("EUR", service.getSettings().getCurrency());
    }
    @Test void exportEscapesFormulaInjection() {
        BillingPayment p = mock(BillingPayment.class);
        when(p.getId()).thenReturn(1L);
        when(p.getCustomerEmail()).thenReturn("=cmd@x.com");
        when(p.getAmount()).thenReturn(BigDecimal.TEN);
        when(p.getCurrency()).thenReturn("EUR");
        when(p.getStatus()).thenReturn("PAID");
        when(p.getCreatedAt()).thenReturn(Instant.now());
        when(payments.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(p));
        String csv = new String(service.export(), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(csv.contains("\"'=cmd@x.com\""));
    }
}