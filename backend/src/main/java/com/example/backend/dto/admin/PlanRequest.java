package com.example.backend.dto.admin;
import java.math.BigDecimal; import jakarta.validation.constraints.*;
public record PlanRequest(@NotBlank @Size(max=100) String name,@NotNull @DecimalMin("0.00") @Digits(integer=10,fraction=2) BigDecimal price,@NotBlank @Pattern(regexp="[A-Z]{3}") String currency,@Min(1) @Max(3650) int durationDays,@Size(max=2000) String description,@Size(max=4000) String content,Boolean active){}
