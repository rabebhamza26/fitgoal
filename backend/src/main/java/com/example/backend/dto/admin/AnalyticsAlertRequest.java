package com.example.backend.dto.admin;
import java.math.BigDecimal; import jakarta.validation.constraints.*;
public record AnalyticsAlertRequest(@NotBlank @Size(max=100) String name,@NotBlank @Pattern(regexp="REVENUE|USERS|CONVERSION") String metric,@NotBlank @Pattern(regexp="BELOW|ABOVE") String comparison,@NotNull @DecimalMin("0.00") BigDecimal threshold,@NotBlank @Email String recipient,Boolean enabled){}
