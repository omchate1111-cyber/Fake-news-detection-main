package com.healthai.health.service;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
@Service
public class JwtService {
 private final SecretKey key;
 public JwtService(@Value("${health.jwt.secret}") String secret) {
  key=Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
 }
 public String generateToken(String email) {
  return Jwts.builder().setSubject(email).setIssuedAt(new Date())
   .setExpiration(new Date(System.currentTimeMillis()+3600000)).signWith(key,SignatureAlgorithm.HS256).compact();
 }
 public String extractEmail(String token) {
  return Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody().getSubject();
 }
}
