package com.example.soil_manager.rest.impl;

import com.example.soil_manager.model.iam.dto.LoginRequest;
import com.example.soil_manager.model.iam.dto.LoginResponse;
import com.example.soil_manager.model.iam.dto.RegisterRequest;
import com.example.soil_manager.model.iam.dto.UserResponse;
import com.example.soil_manager.model.iam.service.AuthService;
import com.example.soil_manager.rest.AuthRest;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthRestImpl implements AuthRest {
    private final AuthService authService;

    public AuthRestImpl(AuthService authService) {
        this.authService = authService;
    }

    @Override public UserResponse register(RegisterRequest request) { return authService.register(request); }
    @Override public LoginResponse login(LoginRequest request) { return authService.login(request); }
    @Override public UserResponse currentUser() { return authService.getCurrentUser(); }
}
