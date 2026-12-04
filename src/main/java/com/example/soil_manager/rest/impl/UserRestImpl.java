package com.example.soil_manager.rest.impl;

import com.example.soil_manager.model.iam.dto.UserResponse;
import com.example.soil_manager.model.iam.dto.UserSummaryResponse;
import com.example.soil_manager.model.iam.service.UserService;
import com.example.soil_manager.rest.UserRest;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class UserRestImpl implements UserRest {
    private final UserService userService;

    public UserRestImpl(UserService userService) {
        this.userService = userService;
    }

    @Override
    public UserResponse getMyProfile(Authentication authentication) {
        return userService.getProfileByEmail(authentication.getName());
    }

    @Override
    public List<UserSummaryResponse> search(String q) {
        return userService.searchByUsername(q);
    }
}
