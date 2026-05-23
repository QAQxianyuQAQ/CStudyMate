package com.cstudymate.security.filter;

import com.cstudymate.common.constant.SecurityConstant;
import com.cstudymate.security.jwt.JwtUserInfo;
import com.cstudymate.security.jwt.JwtTokenProvider;
import com.cstudymate.security.jwt.TokenBlacklistService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;
    private final TokenBlacklistService tokenBlacklistService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String authorization = request.getHeader(SecurityConstant.AUTHORIZATION_HEADER);
        if (StringUtils.hasText(authorization) && authorization.startsWith(SecurityConstant.BEARER_PREFIX)) {
            String token = authorization.substring(SecurityConstant.BEARER_PREFIX.length());
            JwtUserInfo userInfo = jwtTokenProvider.parseToken(token);
            if (userInfo != null
                    && SecurityConstant.ACCESS_TOKEN_TYPE.equals(userInfo.getTokenType())
                    && !tokenBlacklistService.contains(token)) {
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                        String.valueOf(userInfo.getUserId()), null, Collections.emptyList());
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }
        filterChain.doFilter(request, response);
    }
}
