package com.example.soil_manager.rest;

import com.example.soil_manager.model.iam.dto.UserResponse;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RequestMapping("/api/users")
public interface UserRest {
 @GetMapping("/me") UserResponse getMyProfile(Authentication authentication);
 @GetMapping("/search") List<UserResponse> search(@RequestParam(defaultValue = "") String q);
}
