package com.cstudymate.security.jwt;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class JwtUserInfo {

    private Long userId;
    private String username;
    private String tokenType;
    private Long expiresAt;
}
