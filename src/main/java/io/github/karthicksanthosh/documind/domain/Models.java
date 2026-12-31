package io.github.karthicksanthosh.documind.domain;
import java.time.Instant; import java.util.*;
public final class Models {
 private Models(){}
 public enum Role{ADMIN,MANAGER,EMPLOYEE,VIEWER}
 public record UserAccount(String id,String email,String passwordHash,Set<Role> roles,String department){}
 public record DocumentRecord(String id,String title,String department,Set<Role> allowedRoles,String owner,Instant createdAt,int chunkCount){}
 public record Chunk(String id,String documentId,String title,String text,double[] embedding,Set<Role> allowedRoles,String department){}
 public record Citation(String documentId,String title,String excerpt,double score){}
 public record AuditEvent(Instant at,String actor,String action,String detail){}
}
