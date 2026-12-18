package com.healthai.health.filter;
import com.healthai.health.repository.UserRepository;
import com.healthai.health.service.JwtService;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.util.List;
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
 private final JwtService jwt; private final UserRepository users;
 public JwtAuthenticationFilter(JwtService jwt,UserRepository users){this.jwt=jwt;this.users=users;}
 @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain) throws ServletException,IOException {
  String h=req.getHeader("Authorization");
  if(h!=null && h.startsWith("Bearer ")) {
   try {users.findByEmail(jwt.extractEmail(h.substring(7))).ifPresent(u->SecurityContextHolder.getContext().setAuthentication(
    UsernamePasswordAuthenticationToken.authenticated(u,null,List.of(new SimpleGrantedAuthority("ROLE_USER")))));}
   catch(io.jsonwebtoken.JwtException | IllegalArgumentException e){SecurityContextHolder.clearContext();}
  }
  chain.doFilter(req,res);
 }
}
