package com.healthai.health.service;
import com.healthai.health.dto.*;
import com.healthai.health.entity.User;
import com.healthai.health.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.Locale;
@Service
public class UserService {
 private final UserRepository users; private final PasswordEncoder encoder; private final JwtService jwt;
 public UserService(UserRepository users,PasswordEncoder encoder,JwtService jwt){this.users=users;this.encoder=encoder;this.jwt=jwt;}
 private String email(String e){return e.strip().toLowerCase(Locale.ROOT);}
 public ApiResponse registerUser(RegisterRequest r){
  if(r.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Password exceeds 72 UTF-8 bytes");
  if(users.findByEmail(email(r.email())).isPresent())throw new ResponseStatusException(HttpStatus.CONFLICT,"Email already exists");
  User u=new User();u.setName(r.name().strip());u.setEmail(email(r.email()));u.setPassword(encoder.encode(r.password()));u.setPhone(r.phone());
  u.setAge(r.age());u.setBloodGroup(r.bloodGroup());u.setAllergies(r.allergies());u.setConditions(r.conditions());users.save(u);
  return new ApiResponse(true,"Registration Successful");
 }
 public LoginResponse loginUser(LoginRequest r){
  User u=users.findByEmail(email(r.email())).orElse(null);
  if(u==null || r.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72 || !encoder.matches(r.password(),u.getPassword()))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid email or password");
  return new LoginResponse(true,"Login Successful",jwt.generateToken(u.getEmail()));
 }
 public UserProfileResponse getProfile(String email){return view(users.findByEmail(email).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found")));}
 static UserProfileResponse view(User u){return new UserProfileResponse(u.getName(),u.getEmail(),u.getPhone(),u.getBloodGroup(),u.getAllergies(),u.getConditions(),u.getAge(),u.dateOfBirth,u.emergencyContactName,u.emergencyContactPhone);}
 @Transactional public UserProfileResponse update(User principal,UpdateProfileRequest r){
  User u=users.findById(principal.getId()).orElseThrow();
  if(r.name()!=null){if(r.name().isBlank())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Name required");u.setName(r.name().strip());}
  if(r.phone()!=null)u.setPhone(r.phone());if(r.age()!=null)u.setAge(r.age());if(r.dateOfBirth()!=null){u.dateOfBirth=r.dateOfBirth();u.setAge(java.time.Period.between(r.dateOfBirth(),java.time.LocalDate.now()).getYears());}
  if(r.bloodGroup()!=null)u.setBloodGroup(r.bloodGroup());if(r.allergies()!=null)u.setAllergies(r.allergies());if(r.conditions()!=null)u.setConditions(r.conditions());
  if(r.emergencyContactName()!=null)u.emergencyContactName=r.emergencyContactName();if(r.emergencyContactPhone()!=null)u.emergencyContactPhone=r.emergencyContactPhone();return view(u);
 }
}
