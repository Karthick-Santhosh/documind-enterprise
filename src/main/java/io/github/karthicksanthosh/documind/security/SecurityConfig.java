package io.github.karthicksanthosh.documind.security;
import jakarta.servlet.*; import jakarta.servlet.http.*;
import org.springframework.context.annotation.*; import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.stereotype.Component; import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException; import java.util.*;
@Configuration public class SecurityConfig {
 @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
 @Bean SecurityFilterChain chain(HttpSecurity http,JwtFilter jwt)throws Exception{
  return http.csrf(c->c.disable()).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
   .authorizeHttpRequests(a->a.requestMatchers("/api/auth/**","/","/index.html","/actuator/health").permitAll()
    .requestMatchers("/api/audit/**","/api/eval/**").hasRole("ADMIN")
    .anyRequest().authenticated())
   .addFilterBefore(jwt,UsernamePasswordAuthenticationFilter.class).build();
 }
 @Component static class JwtFilter extends OncePerRequestFilter{
  private final JwtService jwt; JwtFilter(JwtService j){jwt=j;}
  protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)
   throws ServletException,IOException{
   String h=req.getHeader("Authorization");
   if(h!=null&&h.startsWith("Bearer ")){
    jwt.verify(h.substring(7)).ifPresent(claims->{
     var auths=Arrays.stream(claims.getOrDefault("roles","").split(",")).filter(s->!s.isBlank())
      .map(r->new SimpleGrantedAuthority("ROLE_"+r)).toList();
     SecurityContextHolder.getContext().setAuthentication(
      new UsernamePasswordAuthenticationToken(claims.get("sub"),null,auths));
    });
   }
   chain.doFilter(req,res);
  }
 }
}
