package com.virtuhub.service;

import com.virtuhub.dto.request.ChatMessageRequest;
import com.virtuhub.dto.response.ChatMessageResponse;
import com.virtuhub.exception.ApiException;
import com.virtuhub.model.entity.ChatMessage;
import com.virtuhub.model.entity.Project;
import com.virtuhub.model.entity.User;
import com.virtuhub.repository.ChatMessageRepository;
import com.virtuhub.repository.ProjectRepository;
import com.virtuhub.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Project team chat room for PM and assigned developers. */
@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatMessageRepository chatMessageRepository;
    private final ProjectRepository projectRepository;
    private final ProjectService projectService;
    private final SecurityUtils securityUtils;

    @Transactional
    public ChatMessageResponse send(ChatMessageRequest request) {
        User sender = securityUtils.currentUser();
        Project project = projectRepository.findById(request.projectId())
                .orElseThrow(() -> ApiException.notFound("Project not found"));
        projectService.ensureAccess(project);

        ChatMessage message = ChatMessage.builder()
                .project(project)
                .sender(sender)
                .content(request.content().trim())
                .build();
        return ChatMessageResponse.from(chatMessageRepository.save(message));
    }

    @Transactional(readOnly = true)
    public List<ChatMessageResponse> history(Long projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> ApiException.notFound("Project not found"));
        projectService.ensureAccess(project);
        return chatMessageRepository.findByProjectIdOrderByCreatedAtAsc(projectId).stream()
                .map(ChatMessageResponse::from)
                .toList();
    }
}