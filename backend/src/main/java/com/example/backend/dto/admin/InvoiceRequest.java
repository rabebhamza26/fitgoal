package com.example.backend.dto.admin;
import java.math.BigDecimal; import java.time.Instant; import jakarta.validation.constraints.*;
public record InvoiceRequest(@NotBlank @Email @Size(max=254) String customerEmail,@NotBlank @Size(max=140) String description,@NotNull @DecimalMin("0.00") @Digits(integer=10,fraction=2) BigDecimal subtotal,@DecimalMin("0.00") @Digits(integer=10,fraction=2) BigDecimal taxAmount,String currency,Instant dueAt,@Size(max=1000) String billingAddress){}
