package com.example.soil_manager.rest;

import com.example.soil_manager.model.iam.dto.UserResponse;
import com.example.soil_manager.model.iam.dto.UserSummaryResponse;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RequestMapping("/api/users")
public interface UserRest {
 @GetMapping("/me") UserResponse getMyProfile(Authentication authentication);
 @GetMapping("/search")
 List<UserSummaryResponse> search(@RequestParam(defaultValue = "") String q);
}
