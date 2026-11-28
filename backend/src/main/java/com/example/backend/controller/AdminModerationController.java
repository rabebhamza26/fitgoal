package com.example.backend.controller;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.example.backend.dto.admin.ModerationReportRequest;
import com.example.backend.dto.admin.ModerationTermRequest;
import com.example.backend.dto.admin.ModerationUpdateRequest;
import com.example.backend.entity.ModerationReport;
import com.example.backend.entity.ModerationTerm;
import com.example.backend.entity.ModerationAction;
import com.example.backend.service.AdminModerationService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/moderation")
public class AdminModerationController {
	private final AdminModerationService service;
	public AdminModerationController(AdminModerationService service){this.service=service;}
	@GetMapping("/reports") public List<ModerationReport> list(@RequestParam(required=false) String type,@RequestParam(required=false) String status,@RequestParam(required=false) String severity){return service.list(type,status,severity);}
	@PostMapping("/reports") public ModerationReport create(@Valid @RequestBody ModerationReportRequest request,@AuthenticationPrincipal String admin){return service.create(request,admin);}
	@GetMapping("/reports/{id}") public ModerationReport get(@PathVariable long id){return service.get(id);}
	@PatchMapping("/reports/{id}") public ModerationReport update(@PathVariable long id,@Valid @RequestBody ModerationUpdateRequest request,@AuthenticationPrincipal String admin){return service.update(id,request,admin);}
	@GetMapping("/reports/{id}/history") public List<ModerationAction> history(@PathVariable long id){return service.history(id);}
	@DeleteMapping("/reports/closed") public ResponseEntity<Void> cleanClosed(){service.cleanClosed();return ResponseEntity.noContent().build();}
	@DeleteMapping("/reports/{id}") public ResponseEntity<Void> delete(@PathVariable long id,@AuthenticationPrincipal String admin){service.delete(id,admin);return ResponseEntity.noContent().build();}
	@PostMapping("/reports/{id}/sanction") public ResponseEntity<Void> sanction(@PathVariable long id,@RequestParam String type,@AuthenticationPrincipal String admin){service.sanction(id,type,admin);return ResponseEntity.noContent().build();}
	@GetMapping("/terms") public List<ModerationTerm> terms(){return service.terms();}
	@PostMapping("/terms") public ModerationTerm createTerm(@Valid @RequestBody ModerationTermRequest request){return service.createTerm(request);}
	@DeleteMapping("/terms/{id}") public ResponseEntity<Void> deleteTerm(@PathVariable long id){service.deleteTerm(id);return ResponseEntity.noContent().build();}
	@GetMapping("/stats") public Map<String,Object> stats(){return service.stats();}
	@GetMapping(value="/export",produces="text/csv") public ResponseEntity<byte[]> export(){return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=fitgoal-moderation.csv").contentType(new MediaType("text","csv")).body(service.exportCsv());}
}
