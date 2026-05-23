package com.cstudymate.controller;

import com.cstudymate.common.result.ApiResponse;
import com.cstudymate.common.result.PageResult;
import com.cstudymate.common.util.CurrentUserUtil;
import com.cstudymate.dto.chat.ChatRequest;
import com.cstudymate.service.ChatService;
import com.cstudymate.vo.chat.ChatHistoryItemVo;
import com.cstudymate.vo.chat.ChatResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping
    public ApiResponse<ChatResponse> ask(@Valid @RequestBody ChatRequest request) {
        return ApiResponse.success(chatService.ask(CurrentUserUtil.getCurrentUserId(), request));
    }

    @GetMapping("/history")
    public ApiResponse<PageResult<ChatHistoryItemVo>> history(
            @RequestParam(defaultValue = "1") Integer pageNo,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.success(chatService.listHistory(CurrentUserUtil.getCurrentUserId(), pageNo, pageSize, keyword));
    }
}
