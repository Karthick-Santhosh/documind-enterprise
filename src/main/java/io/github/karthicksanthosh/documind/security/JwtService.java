package io.github.karthicksanthosh.documind.security;
import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Service;
import javax.crypto.Mac; import javax.crypto.spec.SecretKeySpec; import java.nio.charset.StandardCharsets;
import java.time.Instant; import java.util.*;
@Service public class JwtService {
 private final byte[] secret;
 public JwtService(@Value("${documind.jwt.secret:dev-only-change-me-in-production-32chars}")String s){
  secret=s.getBytes(StandardCharsets.UTF_8);}
 public String issue(String email,Collection<String> roles){
  long exp=Instant.now().plusSeconds(8*3600).getEpochSecond();
  String header=b64("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
  String payload=b64("{\"sub\":\""+email+"\",\"roles\":\""+String.join(",",roles)+"\",\"exp\":"+exp+"}");
  String data=header+"."+payload; return data+"."+sign(data);
 }
 public Optional<Map<String,String>> verify(String token){
  try{
   String[] p=token.split("\\."); if(p.length!=3||!sign(p[0]+"."+p[1]).equals(p[2])) return Optional.empty();
   String json=new String(Base64.getUrlDecoder().decode(p[1]),StandardCharsets.UTF_8);
   Map<String,String> m=new HashMap<>();
   for(String kv:json.replaceAll("[{}\"]","").split(",")){String[] a=kv.split(":",2);m.put(a[0],a[1]);}
   if(Long.parseLong(m.get("exp"))<Instant.now().getEpochSecond()) return Optional.empty();
   return Optional.of(m);
  }catch(Exception e){return Optional.empty();}
 }
 private String sign(String d){
  try{Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(secret,"HmacSHA256"));
   return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(d.getBytes(StandardCharsets.UTF_8)));}
  catch(Exception e){throw new IllegalStateException(e);}
 }
 private String b64(String s){return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));}
}
