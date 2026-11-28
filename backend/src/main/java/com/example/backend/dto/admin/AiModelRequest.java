package com.example.backend.dto.admin;
import java.math.BigDecimal; import jakarta.validation.constraints.*;
public record AiModelRequest(@NotBlank @Size(max=100) String name,@NotBlank @Pattern(regexp="EXTERNAL|INTERNAL") String providerType,@NotBlank @Size(max=120) String modelCode,@Size(max=500) String endpointUrl,@Size(max=4000) String apiKey,boolean enabled,@NotNull @DecimalMin("0.00000000") @Digits(integer=4,fraction=8) BigDecimal costPerThousandTokens){}
