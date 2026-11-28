package com.example.backend.controller;
import java.time.Instant; import java.util.List; import java.util.Map;
import org.springframework.http.*; import org.springframework.security.core.annotation.AuthenticationPrincipal; import org.springframework.web.bind.annotation.*;
import com.example.backend.dto.admin.*; import com.example.backend.entity.*; import com.example.backend.service.AdminAiService; import jakarta.validation.Valid;
@RestController @RequestMapping("/api/admin/ai")
public class AdminAiController {
 private final AdminAiService service; public AdminAiController(AdminAiService service){this.service=service;}
 @GetMapping("/models") public List<AiModel> models(){return service.models();}
 @PostMapping("/models") public AiModel createModel(@Valid @RequestBody AiModelRequest r,@AuthenticationPrincipal String admin){return service.createModel(r,admin);}
 @PutMapping("/models/{id}") public AiModel updateModel(@PathVariable long id,@Valid @RequestBody AiModelRequest r,@AuthenticationPrincipal String admin){return service.updateModel(id,r,admin);}
 @DeleteMapping("/models/{id}") public ResponseEntity<Void> deleteModel(@PathVariable long id,@AuthenticationPrincipal String admin){service.deleteModel(id,admin);return ResponseEntity.noContent().build();}
 @PostMapping("/models/{id}/revoke-key") public ResponseEntity<Void> revokeKey(@PathVariable long id,@AuthenticationPrincipal String admin){service.revokeModelKey(id,admin);return ResponseEntity.noContent().build();}
 @PostMapping("/models/{id}/test") public Map<String,Object> test(@PathVariable long id,@AuthenticationPrincipal String admin){return service.testConnection(id,admin);}
 @GetMapping("/settings") public AiModuleSettings settings(){return service.getSettings();}
 @PutMapping("/settings") public AiModuleSettings updateSettings(@Valid @RequestBody AiSettingsRequest r,@AuthenticationPrincipal String admin){return service.updateSettings(r,admin);}
 @GetMapping("/profiles") public List<AiConfigProfile> profiles(){return service.profiles();}
 @PostMapping("/profiles") public AiConfigProfile createProfile(@Valid @RequestBody AiProfileRequest r,@AuthenticationPrincipal String admin){return service.createProfile(r,admin);}
 @PutMapping("/profiles/{id}") public AiConfigProfile updateProfile(@PathVariable long id,@Valid @RequestBody AiProfileRequest r,@AuthenticationPrincipal String admin){return service.updateProfile(id,r,admin);}
 @DeleteMapping("/profiles/{id}") public ResponseEntity<Void> deleteProfile(@PathVariable long id,@AuthenticationPrincipal String admin){service.deleteProfile(id,admin);return ResponseEntity.noContent().build();}
 @GetMapping("/rules") public List<AiConfigRule> rules(){return service.rules();}
 @PostMapping("/rules") public AiConfigRule createRule(@Valid @RequestBody AiRuleRequest r,@AuthenticationPrincipal String admin){return service.createRule(r,admin);}
 @PutMapping("/rules/{id}") public AiConfigRule updateRule(@PathVariable long id,@Valid @RequestBody AiRuleRequest r,@AuthenticationPrincipal String admin){return service.updateRule(id,r,admin);}
 @DeleteMapping("/rules/{id}") public ResponseEntity<Void> deleteRule(@PathVariable long id,@AuthenticationPrincipal String admin){service.deleteRule(id,admin);return ResponseEntity.noContent().build();}
 @GetMapping("/usage") public List<AiUsageLog> logs(){return service.logs();}
 @PostMapping("/usage") public AiUsageLog logUsage(@Valid @RequestBody AiUsageRequest r,@AuthenticationPrincipal String admin){return service.logUsage(r,admin);}
 @PostMapping("/usage/reset") public ResponseEntity<Void> reset(@AuthenticationPrincipal String admin){service.resetCounters(admin);return ResponseEntity.noContent().build();}
 @DeleteMapping("/usage") public Map<String,Integer> deleteOldLogs(@RequestParam Instant before,@AuthenticationPrincipal String admin){return Map.of("deleted",service.deleteOldLogs(before,admin));}
 @GetMapping("/stats") public Map<String,Object> stats(){return service.stats();}
 @GetMapping("/history") public List<AiConfigHistory> history(){return service.history();}
 @GetMapping("/alerts") public List<AiCostAlert> alerts(){return service.alerts();}
 @PostMapping("/alerts") public AiCostAlert createAlert(@Valid @RequestBody AiCostAlertRequest r,@AuthenticationPrincipal String admin){return service.createAlert(r,admin);}
 @PutMapping("/alerts/{id}") public AiCostAlert updateAlert(@PathVariable long id,@Valid @RequestBody AiCostAlertRequest r,@AuthenticationPrincipal String admin){return service.updateAlert(id,r,admin);}
 @DeleteMapping("/alerts/{id}") public ResponseEntity<Void> deleteAlert(@PathVariable long id,@AuthenticationPrincipal String admin){service.deleteAlert(id,admin);return ResponseEntity.noContent().build();}
 @GetMapping(value="/report",produces="text/csv") public ResponseEntity<byte[]> report(){return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=fitgoal-ai-usage.csv").contentType(new MediaType("text","csv")).body(service.report());}
}
