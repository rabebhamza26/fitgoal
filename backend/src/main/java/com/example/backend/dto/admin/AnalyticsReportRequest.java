package com.example.backend.dto.admin;
import java.time.LocalDate; import jakarta.validation.constraints.*;
public record AnalyticsReportRequest(@NotNull LocalDate from,@NotNull LocalDate to,@NotBlank @Size(max=300) String metrics){}
