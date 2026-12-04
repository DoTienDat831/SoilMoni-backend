package com.example.soil_manager.model.iam.service;

import com.example.soil_manager.config.JwtService;
import com.example.soil_manager.exception.ConflictException;
import com.example.soil_manager.exception.NotFoundException;
import com.example.soil_manager.exception.UnauthorizedException;
import com.example.soil_manager.model.iam.dao.IUserDao;
import com.example.soil_manager.model.iam.dto.LoginRequest;
import com.example.soil_manager.model.iam.dto.LoginResponse;
import com.example.soil_manager.model.iam.dto.RegisterRequest;
import com.example.soil_manager.model.iam.dto.UserResponse;
import com.example.soil_manager.model.iam.entity.User;
import com.example.soil_manager.model.iam.enums.UserTypes;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service // class thuộc tầng service
@Transactional
public class AuthService {

    // dependency của AuthService
    private final IUserDao userDao; // truy cập database
    private final PasswordEncoder passwordEncoder; // hash mật khẩu trước khi lưu
    private final AuthenticationManager authenticationManager; // xác thực thông tin đăng nhập
    private final JwtService jwtService; // tạo JWT Token, Token được frontend sử dụng trong các request tiếp theo để chứng minh người dùng đã đăng nhập.

    public AuthService(
            IUserDao userDao,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService
    ) {
        this.userDao = userDao;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    // Register
    public UserResponse register(RegisterRequest request) {
        // Chuẩn hóa username và email, kiểm tra tồn tại
        String username = request.username().trim().toLowerCase(java.util.Locale.ROOT);
        String email = normalizeEmail(request.email());
        if (userDao.getByUsername(username) != null) {
            throw new ConflictException("Username is already used");
        }

        if (userDao.getByEmail(email) != null) {
            throw new ConflictException("Email is already used");
        }

        User user = User.builder()
                .username(username)
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName() == null ? null : request.fullName().trim())
                .enable(true) // kích hoạt tài khoản
                .plan(UserTypes.FREE) // mọi tài khoản mới bắt đầu ở gói Free
                .build(); // hoàn thành tạo user

        userDao.save(user); // lưu user vào database

        return new UserResponse( // trả về những trường frontend cần thiết
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getPlan());
    }

    // Login feature
    public LoginResponse login(LoginRequest request) {
        String email = normalizeEmail(request.email());

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        email,
                        request.password()
                )
        );

        User user = userDao.getByEmail(email); // Lấy user từ db

        if (user == null) { // kiểm tra
            throw new NotFoundException("User not found");
        }

        return new LoginResponse(jwtService.generateToken(user),
                        "Bearer", // token type
                                toUserResponse(user)); // tạo response
    }

    //
    public UserResponse getCurrentUser() {
        var authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new UnauthorizedException("Authentication required");
        }

        User user = userDao.getByEmail(normalizeEmail(authentication.getName()));

        if (user == null) {
            throw new UnauthorizedException("User not found");
        }

        return toUserResponse(user);
    }

    private UserResponse toUserResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getPlan());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
