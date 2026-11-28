package com.example.soil_manager.rest;
import com.example.soil_manager.model.iam.dto.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
@RequestMapping("/api/auth")
public interface AuthRest {
 @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
 UserResponse register(@Valid @RequestBody RegisterRequest request);
 @PostMapping("/login") LoginResponse login(@Valid @RequestBody LoginRequest request);
 @GetMapping("/me") UserResponse currentUser();
}
