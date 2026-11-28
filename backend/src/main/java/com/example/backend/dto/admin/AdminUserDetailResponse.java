package com.example.backend.dto.admin;

import java.util.List;

public record AdminUserDetailResponse(AdminUserResponse user, List<AdminAuditLogResponse> auditHistory) {
}
