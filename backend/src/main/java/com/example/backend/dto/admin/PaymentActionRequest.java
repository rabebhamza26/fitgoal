package com.example.backend.dto.admin;
import jakarta.validation.constraints.*;
public record PaymentActionRequest(@Pattern(regexp="PENDING|PAID|FAILED|REFUNDED|DISPUTED") String status,@Size(max=500) String disputeNote){}
