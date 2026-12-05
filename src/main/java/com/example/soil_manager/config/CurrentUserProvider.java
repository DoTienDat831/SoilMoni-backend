package com.example.soil_manager.config;

import com.example.soil_manager.exception.UnauthorizedException;
import com.example.soil_manager.model.iam.dao.IUserDao;
import com.example.soil_manager.model.iam.entity.User;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class CurrentUserProvider {

    private final IUserDao userDao;

    public CurrentUserProvider(IUserDao userDao) {
        this.userDao = userDao;
    }

    public User requireUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new UnauthorizedException("Authentication required");
        }
        String email = authentication.getName().trim().toLowerCase(Locale.ROOT);
        User user = userDao.getByEmail(email);
        if (user == null) {
            throw new UnauthorizedException("User not found");
        }
        return user;
    }

    public Long requireUserId() {
        return requireUser().getId();
    }
}
