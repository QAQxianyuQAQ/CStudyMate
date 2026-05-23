package com.cstudymate.common.constant;

public final class RedisKeyPrefix {

    public static final String TOKEN_BLACKLIST = "cstudy:token:blacklist:";
    public static final String LOGIN_STATE = "cstudy:login:state:";
    public static final String REFRESH_TOKEN = "cstudy:token:refresh:";
    public static final String DASHBOARD_CACHE = "cstudy:dashboard:";

    private RedisKeyPrefix() {
    }
}
