package com.example.soil_manager.model.iam.service;

import com.example.soil_manager.model.iam.dao.IUserDao;
import com.example.soil_manager.model.iam.dto.UserResponse;
import com.example.soil_manager.model.iam.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final IUserDao userDao;

    public UserService(IUserDao userDao) {
        this.userDao = userDao;
    }

    public UserResponse getProfileByEmail(String email) {
        User user = userDao.getByEmail(email);

        if (user == null) {
            throw new IllegalArgumentException("User not found");
        }

        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getPlan()
        );
    }

    public java.util.List<UserResponse> searchByUsername(String query) {
        if (query == null || query.isBlank()) return java.util.List.of();
        return userDao.searchByUsername(query.trim()).stream()
                .map(user -> new UserResponse(user.getId(), user.getUsername(),
                        user.getEmail(), user.getFullName(), user.getPlan()))
                .toList();
    }
}
