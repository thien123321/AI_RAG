package com.cloneai.chat;

import com.cloneai.common.security.BotApiPrincipal;
import com.cloneai.common.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/v1")
public class PublicChatController {

    private final ChatService chatService;
    private final CurrentUser currentUser;

    public PublicChatController(ChatService chatService, CurrentUser currentUser) {
        this.chatService = chatService;
        this.currentUser = currentUser;
    }

    @PostMapping("/chat")
    public ChatDtos.ChatResponse chat(@Valid @RequestBody ChatDtos.ChatRequest request) {
        BotApiPrincipal principal = currentUser.requireApiPrincipal();
        return chatService.chatForPublic(principal, request);
    }

    @PostMapping(path = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatStream(@Valid @RequestBody ChatDtos.ChatRequest request) {
        BotApiPrincipal principal = currentUser.requireApiPrincipal();
        ChatDtos.ChatResponse response = chatService.chatForPublic(principal, request);
        SseEmitter emitter = new SseEmitter(0L);
        try {
            for (String chunk : chunkText(response.answer(), 80)) {
                emitter.send(SseEmitter.event().name("message").data(new ChatDtos.ChatStreamEvent("chunk", chunk, null, false)));
            }
            emitter.send(SseEmitter.event().name("sources").data(new ChatDtos.ChatStreamEvent("sources", "", response.sources(), false)));
            emitter.send(SseEmitter.event().name("done").data(new ChatDtos.ChatStreamEvent("done", "", response.sources(), true)));
            emitter.complete();
        } catch (Exception exception) {
            emitter.completeWithError(exception);
        }
        return emitter;
    }

    private java.util.List<String> chunkText(String text, int chunkSize) {
        java.util.List<String> chunks = new java.util.ArrayList<>();
        for (int start = 0; start < text.length(); start += chunkSize) {
            int end = Math.min(text.length(), start + chunkSize);
            chunks.add(text.substring(start, end));
        }
        return chunks;
    }
}
