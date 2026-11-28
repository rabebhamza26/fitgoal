package com.example.backend.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.backend.dto.coach.CoachProfileRequest;
import com.example.backend.dto.coach.CoachClientOption;
import com.example.backend.dto.coach.CoachRecordRequest;
import com.example.backend.dto.coach.CoachAiGenerationRequest;
import com.example.backend.service.CoachAiGenerationService;
import com.example.backend.service.CoachWorkspaceService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/coach")
public class CoachController {
	private final CoachWorkspaceService workspace;
	private final CoachAiGenerationService aiGeneration;

	public CoachController(CoachWorkspaceService workspace, CoachAiGenerationService aiGeneration) {
		this.workspace = workspace;
		this.aiGeneration = aiGeneration;
	}

	@GetMapping("/profile")
	public Map<String, Object> profile(@AuthenticationPrincipal String email) { return workspace.profile(email); }

	@PutMapping("/profile")
	public Map<String, Object> updateProfile(@AuthenticationPrincipal String email, @Valid @RequestBody CoachProfileRequest request) {
		return workspace.updateProfile(email, request);
	}

	@DeleteMapping("/profile")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deactivate(@AuthenticationPrincipal String email) { workspace.deactivate(email); }

	@GetMapping("/summary")
	public Map<String, Object> summary(@AuthenticationPrincipal String email) { return workspace.summary(email); }

	@GetMapping("/available-clients")
	public List<CoachClientOption> availableClients(@AuthenticationPrincipal String email) {
		return workspace.availableClients(email);
	}

	@PostMapping("/ai/generate")
	public Map<String, String> generate(@AuthenticationPrincipal String email, @Valid @RequestBody CoachAiGenerationRequest request) {
		return aiGeneration.generate(email, request);
	}

	@GetMapping("/{resource}")
	public List<Map<String, Object>> list(@AuthenticationPrincipal String email, @PathVariable String resource,
			@RequestParam(required = false) String search, @RequestParam(required = false) String clientEmail) {
		return workspace.list(email, resource, search, clientEmail);
	}

	@PostMapping("/{resource}")
	public Map<String, Object> create(@AuthenticationPrincipal String email, @PathVariable String resource,
			@Valid @RequestBody CoachRecordRequest request) {
		return workspace.create(email, resource, request);
	}

	@PutMapping("/{resource}/{id}")
	public Map<String, Object> update(@AuthenticationPrincipal String email, @PathVariable String resource,
			@PathVariable long id, @Valid @RequestBody CoachRecordRequest request) {
		return workspace.update(email, resource, id, request);
	}

	@PostMapping("/{resource}/{id}/duplicate")
	public Map<String, Object> duplicate(@AuthenticationPrincipal String email, @PathVariable String resource,
			@PathVariable long id) {
		return workspace.duplicate(email, resource, id);
	}

	@DeleteMapping("/{resource}/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@AuthenticationPrincipal String email, @PathVariable String resource, @PathVariable long id) {
		workspace.delete(email, resource, id);
	}
}
