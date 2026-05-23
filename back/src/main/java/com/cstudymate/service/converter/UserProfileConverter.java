package com.cstudymate.service.converter;

import com.cstudymate.vo.auth.UserProfileVo;
import com.cstudymate.entity.User;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class UserProfileConverter {

    private static final TypeReference<List<String>> ROLE_LIST_TYPE = new TypeReference<>() {
    };

    private final ObjectMapper objectMapper;

    public UserProfileVo toProfile(User user) {
        return new UserProfileVo(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getAvatarUrl(),
                parseRoles(user.getRolesJson()));
    }

    private List<String> parseRoles(String rolesJson) {
        if (!StringUtils.hasText(rolesJson)) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(rolesJson, ROLE_LIST_TYPE);
        } catch (Exception exception) {
            return Collections.emptyList();
        }
    }
}
