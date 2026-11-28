package com.example.backend.controller;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.backend.dto.client.ClientPasswordRequest;
import com.example.backend.dto.client.ClientProfileRequest;
import com.example.backend.dto.client.ClientRecordRequest;
import com.example.backend.dto.client.ClientAiRequest;
import com.example.backend.service.ClientAiService;
import com.example.backend.service.ClientWorkspaceService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/client")
public class ClientController {
	private final ClientWorkspaceService workspace;
	private final ClientAiService ai;
	public ClientController(ClientWorkspaceService workspace, ClientAiService ai) { this.workspace = workspace; this.ai = ai; }

	@GetMapping("/profile") public Map<String,Object> profile(@AuthenticationPrincipal String email) { return workspace.profile(email); }
	@PutMapping("/profile") public Map<String,Object> updateProfile(@AuthenticationPrincipal String email, @Valid @RequestBody ClientProfileRequest request) { return workspace.updateProfile(email, request); }
	@PutMapping("/password") @ResponseStatus(HttpStatus.NO_CONTENT) public void password(@AuthenticationPrincipal String email, @Valid @RequestBody ClientPasswordRequest request) { workspace.changePassword(email, request); }
	@DeleteMapping("/profile") @ResponseStatus(HttpStatus.NO_CONTENT) public void deactivate(@AuthenticationPrincipal String email) { workspace.deactivate(email); }

	@GetMapping("/coaches") public List<Map<String,Object>> coaches(@AuthenticationPrincipal String email, @RequestParam(required=false) String search,
		@RequestParam(required=false) String specialty, @RequestParam(required=false) BigDecimal maxPrice) { return workspace.coaches(email, search, specialty, maxPrice); }
	@GetMapping("/coaches/{coachEmail}") public Map<String,Object> coach(@AuthenticationPrincipal String email, @PathVariable String coachEmail) { return workspace.coachDetails(email, coachEmail); }
	@PostMapping("/coaches/{coachEmail}/favorite") public Map<String,Object> favorite(@AuthenticationPrincipal String email, @PathVariable String coachEmail) { return workspace.toggleFavorite(email, coachEmail); }

	@GetMapping("/records/{resource}") public List<Map<String,Object>> records(@AuthenticationPrincipal String email, @PathVariable String resource, @RequestParam(required=false) String search) { return workspace.listRecords(email, resource, search); }
	@PostMapping("/records/{resource}") public Map<String,Object> createRecord(@AuthenticationPrincipal String email, @PathVariable String resource, @Valid @RequestBody ClientRecordRequest request) { return workspace.createRecord(email, resource, request); }
	@PutMapping("/records/{resource}/{id}") public Map<String,Object> updateRecord(@AuthenticationPrincipal String email, @PathVariable String resource, @PathVariable long id, @Valid @RequestBody ClientRecordRequest request) { return workspace.updateRecord(email, resource, id, request); }
	@DeleteMapping("/records/{resource}/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteRecord(@AuthenticationPrincipal String email, @PathVariable String resource, @PathVariable long id) { workspace.deleteRecord(email, resource, id); }

	@GetMapping("/subscriptions") public List<Map<String,Object>> subscriptions(@AuthenticationPrincipal String email) { return workspace.subscriptions(email); }
	@PostMapping("/coaches/{coachEmail}/offers/{offerId}/subscribe") public Map<String,Object> subscribe(@AuthenticationPrincipal String email, @PathVariable String coachEmail, @PathVariable long offerId) { return workspace.subscribe(email, coachEmail, offerId); }
	@PatchMapping("/subscriptions/{id}/cancel") public Map<String,Object> cancelSubscription(@AuthenticationPrincipal String email, @PathVariable long id) { return workspace.cancelSubscription(email, id); }
	@GetMapping("/programs") public List<Map<String,Object>> programs(@AuthenticationPrincipal String email) { return workspace.programs(email); }
	@PostMapping("/programs/{assignmentId}/complete") public Map<String,Object> complete(@AuthenticationPrincipal String email, @PathVariable long assignmentId, @RequestBody Map<String,String> body) { return workspace.createWorkoutProgress(email, assignmentId, body.getOrDefault("sessionName", "Séance"), body.get("note"), "COMPLETED"); }

	@GetMapping("/messages") public List<Map<String,Object>> messages(@AuthenticationPrincipal String email) { return workspace.messages(email); }
	@PostMapping("/messages") public Map<String,Object> sendMessage(@AuthenticationPrincipal String email, @RequestBody Map<String,String> body) { return workspace.sendMessage(email, body.get("coachEmail"), body.get("subject"), body.get("content")); }
	@PatchMapping("/messages/{id}/read") public Map<String,Object> readMessage(@AuthenticationPrincipal String email, @PathVariable long id, @RequestParam(defaultValue="true") boolean read) { return workspace.markMessageRead(email, id, read); }
	@DeleteMapping("/messages/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteMessage(@AuthenticationPrincipal String email, @PathVariable long id) { workspace.deleteMessage(email, id); }
	@PostMapping("/ai/recommendations") public Map<String,String> recommend(@AuthenticationPrincipal String email, @Valid @RequestBody ClientAiRequest request) { return ai.recommend(email, request); }
	@PostMapping("/ai/chat") public Map<String,String> chat(@AuthenticationPrincipal String email, @Valid @RequestBody ClientAiRequest request) { return ai.chat(email, request); }
}
