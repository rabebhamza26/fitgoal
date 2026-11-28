package com.example.backend.dto.admin;
import java.math.BigDecimal; import jakarta.validation.constraints.*;
public record AiCostAlertRequest(@NotBlank @Email String email,@NotNull @DecimalMin("0.00") BigDecimal monthlyLimit,boolean enabled){}
