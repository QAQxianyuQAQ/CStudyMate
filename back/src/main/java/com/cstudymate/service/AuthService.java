package com.cstudymate.service;

import com.cstudymate.dto.auth.LoginRequest;
import com.cstudymate.dto.auth.RefreshTokenRequest;
import com.cstudymate.vo.auth.LoginResponse;
import com.cstudymate.vo.auth.UserProfileVo;

public interface AuthService {

    LoginResponse login(LoginRequest request);

    LoginResponse refresh(RefreshTokenRequest request);

    void logout(Long userId, String authorization);

    UserProfileVo getCurrentUser(Long userId);
}
