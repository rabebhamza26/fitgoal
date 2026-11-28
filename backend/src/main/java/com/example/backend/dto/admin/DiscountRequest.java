package com.example.backend.dto.admin;
import java.math.BigDecimal; import java.time.Instant; import jakarta.validation.constraints.*;
public record DiscountRequest(@NotBlank @Pattern(regexp="[A-Za-z0-9_-]{3,40}") String code,@NotNull @DecimalMin("0.01") @DecimalMax("100.00") BigDecimal percentOff,Instant expiresAt,Boolean active,@Size(max=300) String description){}
