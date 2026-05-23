package com.cstudymate.security.jwt;

import com.cstudymate.common.constant.SecurityConstant;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "jwt")
public class JwtProperties {

    private String secret;
    private Long expiration = SecurityConstant.DEFAULT_EXPIRES_IN_SECONDS;
}
