package com.example.backend.dto.admin;
import java.math.BigDecimal; import jakarta.validation.constraints.*;
public record AiUsageRequest(Long modelId,@NotBlank @Size(max=40) String feature,@Min(1) @Max(100000) int requests,@Min(0) long tokens,@NotNull @DecimalMin("0.00") BigDecimal estimatedCost,@NotBlank @Pattern(regexp="SUCCESS|FAILED") String outcome){}
