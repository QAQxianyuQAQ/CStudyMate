package com.cstudymate.common.constant;

public final class SecurityConstant {

    public static final String AUTHORIZATION_HEADER = "Authorization";
    public static final String BEARER_PREFIX = "Bearer ";
    public static final long DEFAULT_EXPIRES_IN_SECONDS = 7200L;
    public static final String TOKEN_TYPE = "Bearer";
    public static final String TOKEN_CLAIM_USER_ID = "userId";
    public static final String TOKEN_CLAIM_USERNAME = "username";
    public static final String TOKEN_CLAIM_TYPE = "type";
    public static final String ACCESS_TOKEN_TYPE = "access";
    public static final String REFRESH_TOKEN_TYPE = "refresh";
    public static final String TOKEN_CLAIM_EXPIRES_AT = "expiresAt";
    public static final String TOKEN_CLAIM_ISSUED_AT = "issuedAt";
    public static final String TOKEN_CLAIM_NONCE = "nonce";

    private SecurityConstant() {
    }
}
