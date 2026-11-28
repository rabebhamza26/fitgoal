package com.example.backend.dto.admin;
import jakarta.validation.constraints.*;
public record SubscriptionChangeRequest(@Pattern(regexp="ACTIVE|CANCELLED|EXPIRED") String status,@Min(-3650) @Max(3650) Integer adjustDays,@Size(max=1000) String reason,Boolean refund){}
