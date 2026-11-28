package com.example.backend.dto.admin;
import java.time.Instant; import jakarta.validation.constraints.*;
public record SubscriptionRequest(@NotBlank @Email @Size(max=254) String customerEmail,@Email @Size(max=254) String coachEmail,@NotNull Long planId,Instant startsAt,@Size(max=40) String discountCode,@Size(max=1000) String billingAddress){}
