package com.example.backend.service;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication; import org.springframework.security.core.authority.SimpleGrantedAuthority; import org.springframework.stereotype.Service; import org.springframework.util.AntPathMatcher;
import com.example.backend.entity.*; import com.example.backend.repository.*;
@Service
public class AccessControlService {
 private static final Set<String> BUILT_INS=Set.of("users:manage","moderation:manage","billing:manage","analytics:read","ai:manage","roles:manage","home:manage");
 private final UserRepository users;private final CustomAccessRoleRepository roles;private final AccessPolicyRepository policies;private final AntPathMatcher matcher=new AntPathMatcher();
 public AccessControlService(UserRepository users,CustomAccessRoleRepository roles,AccessPolicyRepository policies){this.users=users;this.roles=roles;this.policies=policies;}
 public List<SimpleGrantedAuthority> authorities(String email,String roleName){
  User user=users.findByEmail(email).orElse(null);
  if(user==null)return List.of();
  // The ADMIN base role always grants access to the admin area and its API routes.
  if("ADMIN".equals(roleName))return baseRoleAuthorities(roleName);
  if(user.getCustomAccessRoleId()==null)return baseRoleAuthorities(roleName);

  CustomAccessRole role=roles.findById(user.getCustomAccessRoleId()).orElse(null);
  if(role==null||!role.isActive())return List.of();

  List<String> permissionKeys=Arrays.stream(role.getPermissionKeys().split(","))
    .map(String::trim).filter(k->!k.isBlank()).toList();
  if("ADMIN".equals(roleName)&&permissionKeys.isEmpty())return baseRoleAuthorities(roleName);

  List<SimpleGrantedAuthority> out=new ArrayList<>();
  if(!"ADMIN".equals(roleName))out.add(new SimpleGrantedAuthority("ROLE_"+roleName));
  permissionKeys.stream().map(SimpleGrantedAuthority::new).forEach(out::add);
  return out;
 }
 private List<SimpleGrantedAuthority> baseRoleAuthorities(String roleName){
  List<SimpleGrantedAuthority> out=new ArrayList<>();
  out.add(new SimpleGrantedAuthority("ROLE_"+roleName));
  if("ADMIN".equals(roleName))BUILT_INS.stream().map(SimpleGrantedAuthority::new).forEach(out::add);
  return out;
 }
 public boolean hasAccess(Authentication authentication,String path){if(authentication==null||!authentication.isAuthenticated())return false;Set<String> auth=authentication.getAuthorities().stream().map(a->a.getAuthority()).collect(Collectors.toSet());String required=matches(path,"/api/admin/home")?"home:manage":matches(path,"/api/admin/ai")?"ai:manage":matches(path,"/api/admin/analytics")||matches(path,"/api/admin/overview")?"analytics:read":matches(path,"/api/admin/billing")?"billing:manage":matches(path,"/api/admin/moderation")?"moderation:manage":matches(path,"/api/admin/users")?"users:manage":matches(path,"/api/admin/roles")?"roles:manage":null;List<AccessPolicy> matching=policies.findAllByEnabledTrue().stream().filter(p->matcher.match(p.getRoutePattern(),path)).sorted(Comparator.comparingInt((AccessPolicy p)->p.getRoutePattern().length()).reversed()).toList();if(!matching.isEmpty()&&matching.get(0).getEffect().equals("DENY"))return false;if(auth.contains("ROLE_ADMIN"))return true;if(required==null||!auth.contains(required))return false;return matching.isEmpty()||auth.contains(matching.get(0).getPermissionKey());}
 private boolean matches(String path,String prefix){return path.equals(prefix)||path.startsWith(prefix+"/");}
 public static Set<String> builtInPermissionKeys(){return BUILT_INS;}
}
