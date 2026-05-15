package com.cloneai.chat;

import com.cloneai.common.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
public class ChatController {

    private final ChatService chatService;
    private final CurrentUser currentUser;

    public ChatController(ChatService chatService, CurrentUser currentUser) {
        this.chatService = chatService;
        this.currentUser = currentUser;
    }

    @PostMapping("/api/bots/{botId}/chat")
    public ChatDtos.ChatResponse dashboardChat(@PathVariable UUID botId, @Valid @RequestBody ChatDtos.ChatRequest request) {
        return chatService.chatForDashboard(currentUser.require().userId(), botId, request);
    }
}

