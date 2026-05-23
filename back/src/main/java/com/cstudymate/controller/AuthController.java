package com.cstudymate.controller;

import com.cstudymate.common.result.ApiResponse;
import com.cstudymate.common.constant.SecurityConstant;
import com.cstudymate.common.util.CurrentUserUtil;
import com.cstudymate.dto.auth.LoginRequest;
import com.cstudymate.dto.auth.RefreshTokenRequest;
import com.cstudymate.service.AuthService;
import com.cstudymate.vo.auth.LoginResponse;
import com.cstudymate.vo.auth.UserProfileVo;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success(authService.login(request));
    }

    @PostMapping("/refresh")
    public ApiResponse<LoginResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ApiResponse.success(authService.refresh(request));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(
            @RequestHeader(value = SecurityConstant.AUTHORIZATION_HEADER, required = false) String authorization) {
        authService.logout(CurrentUserUtil.getCurrentUserId(), authorization);
        return ApiResponse.success();
    }

    @GetMapping("/me")
    public ApiResponse<Map<String, UserProfileVo>> me() {
        UserProfileVo user = authService.getCurrentUser(CurrentUserUtil.getCurrentUserId());
        return ApiResponse.success(Map.of("user", user));
    }
}
