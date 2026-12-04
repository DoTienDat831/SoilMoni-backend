package com.example.soil_manager.model.iam.service;

import com.example.soil_manager.exception.NotFoundException;
import com.example.soil_manager.model.iam.dao.IUserDao;
import com.example.soil_manager.model.iam.dto.UserResponse;
import com.example.soil_manager.model.iam.dto.UserSummaryResponse;
import com.example.soil_manager.model.iam.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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
            throw new NotFoundException("User not found");
        }

        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getPlan()
        );
    }

    private static final int MAX_SEARCH_RESULTS = 20;
    private static final int MIN_QUERY_LENGTH = 2;

    public List<UserSummaryResponse> searchByUsername(String query) {
        if (query == null) return List.of();
        String trimmed = query.trim();
        if (trimmed.length() < MIN_QUERY_LENGTH) return List.of();

        return userDao.searchByUsername(trimmed, MAX_SEARCH_RESULTS).stream()
                .map(user -> new UserSummaryResponse(user.getId(), user.getUsername()))
                .toList();
    }
}
