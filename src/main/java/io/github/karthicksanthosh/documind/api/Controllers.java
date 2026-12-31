package io.github.karthicksanthosh.documind.api;
import io.github.karthicksanthosh.documind.domain.Models.*; import io.github.karthicksanthosh.documind.security.JwtService;
import io.github.karthicksanthosh.documind.service.KnowledgeService;
import jakarta.validation.constraints.*; import org.springframework.http.*; import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder; import org.springframework.web.bind.annotation.*;
import java.util.*; import java.util.concurrent.ConcurrentHashMap;
@RestController @RequestMapping("/api") public class Controllers {
 private final Map<String,UserAccount> users=new ConcurrentHashMap<>();
 private final KnowledgeService knowledge; private final JwtService jwt; private final PasswordEncoder encoder;
 public Controllers(KnowledgeService k,JwtService j,PasswordEncoder e){knowledge=k;jwt=j;encoder=e; seed();}
 private void seed(){
  addUser("admin@documind.local","Admin@123",Set.of(Role.ADMIN),"IT");
  addUser("employee@documind.local","Employee@123",Set.of(Role.EMPLOYEE),"Engineering");
  knowledge.ingest("Remote Work Policy","Employees may work remotely up to three days per week with manager approval. Core collaboration hours are 10am to 4pm. Annual leave is 24 days per year plus public holidays.","HR",Set.of(Role.EMPLOYEE,Role.MANAGER,Role.ADMIN),"system");
  knowledge.ingest("Incident Escalation Runbook","For a production incident, page the on-call engineer, open an incident channel, and escalate to the engineering manager if unresolved within 30 minutes. Record root cause within two business days.","Engineering",Set.of(Role.EMPLOYEE,Role.MANAGER,Role.ADMIN),"system");
  knowledge.ingest("Executive Compensation Note","Confidential executive compensation bands are reviewed annually by the board.","Finance",Set.of(Role.ADMIN),"system");
 }
 private void addUser(String email,String pw,Set<Role> roles,String dept){
  users.put(email,new UserAccount(UUID.randomUUID().toString(),email,encoder.encode(pw),roles,dept));}
 public record AuthRequest(@Email String email,@NotBlank String password){}
 public record IngestRequest(@NotBlank String title,@NotBlank String content,String department,Set<Role> allowedRoles){}
 public record ChatRequest(@NotBlank String question,Integer topK){}
 @PostMapping("/auth/register") public ResponseEntity<?> register(@RequestBody AuthRequest r){
  if(users.containsKey(r.email())) return ResponseEntity.status(409).body(Map.of("error","email already registered"));
  addUser(r.email(),r.password(),Set.of(Role.EMPLOYEE),"General");
  return ResponseEntity.ok(Map.of("email",r.email(),"roles",List.of("EMPLOYEE")));
 }
 @PostMapping("/auth/login") public ResponseEntity<?> login(@RequestBody AuthRequest r){
  UserAccount u=users.get(r.email());
  if(u==null||!encoder.matches(r.password(),u.passwordHash()))
   return ResponseEntity.status(401).body(Map.of("error","invalid credentials"));
  List<String> roles=u.roles().stream().map(Enum::name).toList();
  return ResponseEntity.ok(Map.of("token",jwt.issue(u.email(),roles),"roles",roles));
 }
 @PostMapping("/documents") public DocumentRecord ingest(@RequestBody IngestRequest r,Authentication auth){
  Set<Role> roles=(r.allowedRoles()==null||r.allowedRoles().isEmpty())?Set.of(Role.EMPLOYEE,Role.MANAGER,Role.ADMIN):r.allowedRoles();
  return knowledge.ingest(r.title(),r.content(),r.department()==null?"General":r.department(),roles,auth.getName());
 }
 @GetMapping("/documents") public List<DocumentRecord> documents(Authentication auth){
  return knowledge.visibleDocuments(roles(auth));}
 @DeleteMapping("/documents/{id}") public ResponseEntity<?> delete(@PathVariable String id,Authentication auth){
  return knowledge.delete(id,roles(auth),auth.getName())?ResponseEntity.noContent().build()
   :ResponseEntity.status(403).body(Map.of("error","admin role required or document not found"));}
 @PostMapping("/chat") public KnowledgeService.ChatResult chat(@RequestBody ChatRequest r,Authentication auth){
  return knowledge.chat(r.question(),roles(auth),auth.getName(),r.topK()==null?5:r.topK());}
 @GetMapping("/audit") public List<AuditEvent> audit(){return knowledge.audit();}
 @PostMapping("/eval/run") public Map<String,Object> eval(Authentication auth){return knowledge.evaluate(roles(auth));}
 private Set<Role> roles(Authentication a){
  Set<Role> s=EnumSet.noneOf(Role.class);
  a.getAuthorities().forEach(g->s.add(Role.valueOf(g.getAuthority().replace("ROLE_","")))); return s;}
 @ExceptionHandler(IllegalArgumentException.class)
 public ResponseEntity<?> bad(IllegalArgumentException e){return ResponseEntity.badRequest().body(Map.of("error",e.getMessage()));}
}
