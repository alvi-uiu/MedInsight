/* (C) 2024 */
package com.tess4j.rest.controller;

import com.tess4j.rest.service.AuthService;
import com.tess4j.rest.service.AuthService.AuthResponse;
import com.tess4j.rest.service.AuthService.LoginRequest;
import com.tess4j.rest.service.AuthService.RegisterRequest;
import com.tess4j.rest.service.AuthService.UserProfileResponse;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

  private final AuthService authService;

  public AuthController(AuthService authService) {
    this.authService = authService;
  }

  @PostMapping("/register")
  public ResponseEntity<AuthResponse> register(@RequestBody RegisterRequest request) {
    AuthResponse response = authService.register(request);
    if (response.isSuccess()) {
      return ResponseEntity.ok(response);
    } else {
      return ResponseEntity.badRequest().body(response);
    }
  }

  @PostMapping("/login")
  public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest request) {
    AuthResponse response = authService.login(request);
    if (response.isSuccess()) {
      return ResponseEntity.ok(response);
    } else {
      return ResponseEntity.status(401).body(response);
    }
  }

  @GetMapping("/profile")
  public ResponseEntity<?> getProfile() {
    String username = SecurityContextHolder.getContext().getAuthentication().getName();
    UserProfileResponse profile = authService.getProfile(username);

    if (profile == null) {
      return ResponseEntity.status(404).body(Map.of("error", "User not found"));
    }

    return ResponseEntity.ok(profile);
  }

  @GetMapping("/validate")
  public ResponseEntity<Map<String, Object>> validateToken() {
    String username = SecurityContextHolder.getContext().getAuthentication().getName();
    return ResponseEntity.ok(
        Map.of("valid", true, "username", username, "message", "Token is valid"));
  }
}
