package com.cstudymate.vo.auth;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileVo {

    private Long userId;
    private String username;
    private String nickname;
    private String avatarUrl;
    private List<String> roles;
}
