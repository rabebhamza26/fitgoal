package com.example.backend.dto.admin;
import java.math.BigDecimal; import jakarta.validation.constraints.*;
public record InvoiceCorrectionRequest(@NotBlank @Size(max=140) String description,@NotNull @DecimalMin("0.00") @Digits(integer=10,fraction=2) BigDecimal subtotal,@NotNull @DecimalMin("0.00") @Digits(integer=10,fraction=2) BigDecimal taxAmount,@Size(max=1000) String billingAddress){}
