package com.example.backend.controller;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.backend.dto.admin.AdminUserResponse;
import com.example.backend.dto.admin.AdminUserDetailResponse;
import com.example.backend.dto.admin.CreateAdminUserRequest;
import com.example.backend.dto.admin.ResetUserPasswordRequest;
import com.example.backend.dto.admin.UpdateAdminUserRequest;
import com.example.backend.dto.admin.UpdateUserRoleRequest;
import com.example.backend.dto.admin.UpdateUserStatusRequest;
import com.example.backend.entity.Role;
import com.example.backend.entity.UserStatus;
import com.example.backend.service.AdminUserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

	private final AdminUserService adminUserService;

	public AdminUserController(AdminUserService adminUserService) {
		this.adminUserService = adminUserService;
	}

	@GetMapping
	public Page<AdminUserResponse> listUsers(
			@RequestParam(required = false) String search,
			@RequestParam(required = false) Role role,
			@RequestParam(required = false) UserStatus status,
			@RequestParam(required = false) LocalDate createdFrom,
			@RequestParam(required = false) LocalDate createdTo,
			@RequestParam(defaultValue = "false") boolean includeArchived,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return adminUserService.findUsers(
				search, role, status, createdFrom, createdTo, includeArchived, page, size);
	}

	@PostMapping
	public AdminUserResponse createUser(
			@Valid @RequestBody CreateAdminUserRequest request,
			@AuthenticationPrincipal String actingAdminEmail) {
		return adminUserService.createUser(request, actingAdminEmail);
	}

	@GetMapping("/{id}")
	public AdminUserDetailResponse getUser(@PathVariable long id) {
		return adminUserService.getUserDetails(id);
	}

	@PutMapping("/{id}")
	public AdminUserResponse updateUser(
			@PathVariable long id,
			@Valid @RequestBody UpdateAdminUserRequest request,
			@AuthenticationPrincipal String actingAdminEmail) {
		return adminUserService.updateUser(id, request, actingAdminEmail);
	}

	@PatchMapping("/{id}/password")
	public ResponseEntity<Void> resetPassword(
			@PathVariable long id,
			@Valid @RequestBody ResetUserPasswordRequest request,
			@AuthenticationPrincipal String actingAdminEmail) {
		adminUserService.resetPassword(id, request.password(), actingAdminEmail);
		return ResponseEntity.noContent().build();
	}

	@PatchMapping("/{id}/archive")
	public AdminUserResponse archiveUser(
			@PathVariable long id,
			@AuthenticationPrincipal String actingAdminEmail) {
		return adminUserService.archiveUser(id, actingAdminEmail);
	}

	@PatchMapping("/{id}/restore")
	public AdminUserResponse restoreUser(
			@PathVariable long id,
			@AuthenticationPrincipal String actingAdminEmail) {
		return adminUserService.restoreUser(id, actingAdminEmail);
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> deleteUser(
			@PathVariable long id,
			@AuthenticationPrincipal String actingAdminEmail) {
		adminUserService.deleteUserPermanently(id, actingAdminEmail);
		return ResponseEntity.noContent().build();
	}

	@GetMapping(value = "/export", produces = "text/csv")
	public ResponseEntity<byte[]> exportUsers(
			@RequestParam(required = false) String search,
			@RequestParam(required = false) Role role,
			@RequestParam(required = false) UserStatus status,
			@RequestParam(required = false) LocalDate createdFrom,
			@RequestParam(required = false) LocalDate createdTo,
			@RequestParam(defaultValue = "false") boolean includeArchived) {
		List<AdminUserResponse> users = adminUserService.exportUsers(
				search, role, status, createdFrom, createdTo, includeArchived);
		String csv = "id,name,email,phone,role,status,archived,createdAt\r\n" + users.stream()
				.map(user -> Arrays.asList(
						csvCell(String.valueOf(user.id())),
						csvCell(user.name()),
						csvCell(user.email()),
						csvCell(user.phone()),
						csvCell(user.role().name()),
						csvCell(user.status().name()),
						csvCell(String.valueOf(user.archived())),
						csvCell(String.valueOf(user.createdAt())))
						.stream()
						.collect(Collectors.joining(",")))
				.collect(Collectors.joining("\r\n"));
		return ResponseEntity.ok()
				.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"fitgoal-users.csv\"")
				.contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
				.body(("\uFEFF" + csv).getBytes(StandardCharsets.UTF_8));
	}

	@PatchMapping("/{id}/role")
	public AdminUserResponse updateRole(
			@PathVariable long id,
			@Valid @RequestBody UpdateUserRoleRequest request,
			@AuthenticationPrincipal String actingAdminEmail) {
		return adminUserService.updateRole(id, request.role(), actingAdminEmail);
	}

	@PatchMapping("/{id}/status")
	public AdminUserResponse updateStatus(
			@PathVariable long id,
			@Valid @RequestBody UpdateUserStatusRequest request,
			@AuthenticationPrincipal String actingAdminEmail) {
		return adminUserService.updateStatus(id, request.status(), request.reason(), actingAdminEmail);
	}

	private String csvCell(String value) {
		String safeValue = value == null ? "" : value;
		String formulaProbe = safeValue.stripLeading();
		if (!formulaProbe.isEmpty() && "=+-@\t\r".indexOf(formulaProbe.charAt(0)) >= 0) {
			safeValue = "'" + safeValue;
		}
		return "\"" + safeValue.replace("\"", "\"\"") + "\"";
	}
}
