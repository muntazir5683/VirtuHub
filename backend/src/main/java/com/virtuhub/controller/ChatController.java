package com.virtuhub.controller;

import com.virtuhub.dto.request.ChatMessageRequest;
import com.virtuhub.dto.response.ChatMessageResponse;
import com.virtuhub.service.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping
    public ChatMessageResponse send(@Valid @RequestBody ChatMessageRequest request) {
        return chatService.send(request);
    }

    @GetMapping("/project/{projectId}")
    public List<ChatMessageResponse> history(@PathVariable Long projectId) {
        return chatService.history(projectId);
    }
}