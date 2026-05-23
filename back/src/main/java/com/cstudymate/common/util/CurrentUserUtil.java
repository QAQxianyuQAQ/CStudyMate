package com.cstudymate.common.util;

import com.cstudymate.common.enums.ErrorCode;
import com.cstudymate.common.exception.BizException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentUserUtil {

    private CurrentUserUtil() {
    }

    public static Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof Long userId) {
            return userId;
        }
        if (principal instanceof String userIdText && userIdText.matches("\\d+")) {
            return Long.valueOf(userIdText);
        }
        throw new BizException(ErrorCode.UNAUTHORIZED);
    }
}
