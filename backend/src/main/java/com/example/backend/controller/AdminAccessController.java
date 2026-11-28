package com.example.backend.controller;
import java.util.List; import java.util.Map;
import org.springframework.http.*; import org.springframework.security.core.annotation.AuthenticationPrincipal; import org.springframework.web.bind.annotation.*;
import com.example.backend.dto.admin.*; import com.example.backend.entity.*; import com.example.backend.service.AdminAccessService; import jakarta.validation.Valid;
@RestController @RequestMapping("/api/admin/roles")
public class AdminAccessController {
 private final AdminAccessService service; public AdminAccessController(AdminAccessService service){this.service=service;}
 @GetMapping public List<CustomAccessRole> roles(){return service.roles();}
 @PostMapping public CustomAccessRole createRole(@Valid @RequestBody AccessRoleRequest r){return service.createRole(r);}
 @PutMapping("/{id}") public CustomAccessRole updateRole(@PathVariable long id,@Valid @RequestBody AccessRoleRequest r){return service.updateRole(id,r);}
 @DeleteMapping("/{id}") public ResponseEntity<Void> deleteRole(@PathVariable long id){service.deleteRole(id);return ResponseEntity.noContent().build();}
 @GetMapping("/permissions") public List<PermissionDefinition> permissions(){return service.permissions();}
 @PostMapping("/permissions") public PermissionDefinition createPermission(@Valid @RequestBody PermissionDefinitionRequest r){return service.createPermission(r);}
 @PutMapping("/permissions/{id}") public PermissionDefinition updatePermission(@PathVariable long id,@Valid @RequestBody PermissionDefinitionRequest r){return service.updatePermission(id,r);}
 @DeleteMapping("/permissions/{id}") public ResponseEntity<Void> deletePermission(@PathVariable long id){service.deletePermission(id);return ResponseEntity.noContent().build();}
 @GetMapping("/matrix") public List<Map<String,Object>> matrix(){return service.matrix();}
 @GetMapping("/audit") public List<RoleAssignmentAudit> audit(){return service.history();}
 @GetMapping("/users/{userId}") public Map<String,Object> userAccess(@PathVariable long userId){return service.userAccess(userId);}
 @PostMapping("/users/{userId}/custom-role") public CustomAccessRole assign(@PathVariable long userId,@Valid @RequestBody AssignCustomRoleRequest r,@AuthenticationPrincipal String admin){return service.assign(userId,r.roleId(),admin);}
 @DeleteMapping("/users/{userId}/custom-role") public ResponseEntity<Void> revoke(@PathVariable long userId,@AuthenticationPrincipal String admin){service.revoke(userId,admin);return ResponseEntity.noContent().build();}
 @PutMapping("/users/{userId}/base-role") public ResponseEntity<Void> assignBase(@PathVariable long userId,@Valid @RequestBody AssignBaseRoleRequest r,@AuthenticationPrincipal String admin){service.assignBase(userId,r,admin);return ResponseEntity.noContent().build();}
 @GetMapping("/policies") public List<AccessPolicy> policies(){return service.policies();}
 @PostMapping("/policies") public AccessPolicy createPolicy(@Valid @RequestBody AccessPolicyRequest r){return service.createPolicy(r);}
 @PutMapping("/policies/{id}") public AccessPolicy updatePolicy(@PathVariable long id,@Valid @RequestBody AccessPolicyRequest r){return service.updatePolicy(id,r);}
 @DeleteMapping("/policies/{id}") public ResponseEntity<Void> deletePolicy(@PathVariable long id){service.deletePolicy(id);return ResponseEntity.noContent().build();}
 @PostMapping("/templates/standard") public List<CustomAccessRole> standard(){return service.standardTemplate();}
 @GetMapping(value="/export",produces="text/csv") public ResponseEntity<byte[]> export(){return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=fitgoal-role-matrix.csv").contentType(new MediaType("text","csv")).body(service.exportMatrix());}
}
