package com.example.backend.dto.admin;
import jakarta.validation.constraints.*;
public record GatewayRequest(@NotBlank @Size(max=60) String name,@NotBlank @Size(max=20) String provider,@NotBlank @Pattern(regexp="[A-Z]{3}") String currency,boolean enabled){}
