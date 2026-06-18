/* (C) 2024 */
package com.tess4j.rest.service;

import com.tess4j.rest.model.User;
import com.tess4j.rest.repository.UserRepository;
import com.tess4j.rest.security.JwtUtil;
import java.time.LocalDateTime;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

  private static final Logger LOGGER = LoggerFactory.getLogger(AuthService.class);

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtUtil jwtUtil;

  public AuthService(
      UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
    this.jwtUtil = jwtUtil;
  }

  public AuthResponse register(RegisterRequest request) {
    // Check if username exists
    if (userRepository.existsByUsername(request.getUsername())) {
      return new AuthResponse(false, "Username already exists", null, null);
    }

    // Check if email exists
    if (userRepository.existsByEmail(request.getEmail())) {
      return new AuthResponse(false, "Email already registered", null, null);
    }

    // Create new user
    User user = new User();
    user.setUsername(request.getUsername());
    user.setPassword(passwordEncoder.encode(request.getPassword()));
    user.setEmail(request.getEmail());
    user.setFullName(request.getFullName());
    user.setActive(true);

    userRepository.save(user);
    LOGGER.info("User registered: {}", request.getUsername());

    String token = jwtUtil.generateToken(user.getUsername());
    return new AuthResponse(true, "Registration successful", token, user.getUsername());
  }

  public AuthResponse login(LoginRequest request) {
    Optional<User> userOpt = userRepository.findByUsername(request.getUsername());

    if (userOpt.isEmpty()) {
      return new AuthResponse(false, "Invalid username or password", null, null);
    }

    User user = userOpt.get();

    if (!user.isActive()) {
      return new AuthResponse(false, "Account is deactivated", null, null);
    }

    if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
      return new AuthResponse(false, "Invalid username or password", null, null);
    }

    // Update last login
    user.setLastLogin(LocalDateTime.now());
    userRepository.save(user);

    String token = jwtUtil.generateToken(user.getUsername());
    LOGGER.info("User logged in: {}", request.getUsername());

    return new AuthResponse(true, "Login successful", token, user.getUsername());
  }

  public UserProfileResponse getProfile(String username) {
    Optional<User> userOpt = userRepository.findByUsername(username);

    if (userOpt.isEmpty()) {
      return null;
    }

    User user = userOpt.get();
    return new UserProfileResponse(
        user.getUsername(), user.getEmail(), user.getFullName(), user.getCreatedAt());
  }

  // Request/Response classes
  public static class RegisterRequest {
    private String username;
    private String password;
    private String email;
    private String fullName;

    public String getUsername() {
      return username;
    }

    public void setUsername(String username) {
      this.username = username;
    }

    public String getPassword() {
      return password;
    }

    public void setPassword(String password) {
      this.password = password;
    }

    public String getEmail() {
      return email;
    }

    public void setEmail(String email) {
      this.email = email;
    }

    public String getFullName() {
      return fullName;
    }

    public void setFullName(String fullName) {
      this.fullName = fullName;
    }
  }

  public static class LoginRequest {
    private String username;
    private String password;

    public String getUsername() {
      return username;
    }

    public void setUsername(String username) {
      this.username = username;
    }

    public String getPassword() {
      return password;
    }

    public void setPassword(String password) {
      this.password = password;
    }
  }

  public static class AuthResponse {
    private final boolean success;
    private final String message;
    private final String token;
    private final String username;

    public AuthResponse(boolean success, String message, String token, String username) {
      this.success = success;
      this.message = message;
      this.token = token;
      this.username = username;
    }

    public boolean isSuccess() {
      return success;
    }

    public String getMessage() {
      return message;
    }

    public String getToken() {
      return token;
    }

    public String getUsername() {
      return username;
    }
  }

  public static class UserProfileResponse {
    private final String username;
    private final String email;
    private final String fullName;
    private final LocalDateTime createdAt;

    public UserProfileResponse(
        String username, String email, String fullName, LocalDateTime createdAt) {
      this.username = username;
      this.email = email;
      this.fullName = fullName;
      this.createdAt = createdAt;
    }

    public String getUsername() {
      return username;
    }

    public String getEmail() {
      return email;
    }

    public String getFullName() {
      return fullName;
    }

    public LocalDateTime getCreatedAt() {
      return createdAt;
    }
  }
}
