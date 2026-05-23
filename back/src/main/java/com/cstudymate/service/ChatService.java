package com.cstudymate.service;

import com.cstudymate.common.result.PageResult;
import com.cstudymate.dto.chat.ChatRequest;
import com.cstudymate.vo.chat.ChatHistoryItemVo;
import com.cstudymate.vo.chat.ChatResponse;

public interface ChatService {

    ChatResponse ask(Long userId, ChatRequest request);

    PageResult<ChatHistoryItemVo> listHistory(Long userId, Integer pageNo, Integer pageSize, String keyword);
}
