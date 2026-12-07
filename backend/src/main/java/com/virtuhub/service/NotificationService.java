package com.virtuhub.service;

import com.virtuhub.dto.response.NotificationResponse;
import com.virtuhub.exception.ApiException;
import com.virtuhub.model.entity.Notification;
import com.virtuhub.model.entity.User;
import com.virtuhub.model.enums.NotificationType;
import com.virtuhub.repository.NotificationRepository;
import com.virtuhub.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Creates and lists deadline / flag notifications only. */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final SecurityUtils securityUtils;

    @Transactional
    public void notify(User recipient, NotificationType type, String title, String message, String reference) {
        if (type != NotificationType.DEADLINE && type != NotificationType.FLAG) {
            throw ApiException.badRequest("Only DEADLINE and FLAG notifications are supported");
        }
        notificationRepository.save(Notification.builder()
                .recipient(recipient)
                .type(type)
                .title(title)
                .message(message)
                .reference(reference)
                .build());
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> myNotifications() {
        Long userId = securityUtils.currentPrincipal().getId();
        return notificationRepository.findByRecipientIdOrderByCreatedAtDesc(userId).stream()
                .map(NotificationResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount() {
        return notificationRepository.countByRecipientIdAndReadFlagFalse(securityUtils.currentPrincipal().getId());
    }

    @Transactional
    public NotificationResponse markRead(Long id) {
        Notification n = notificationRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Notification not found"));
        if (!n.getRecipient().getId().equals(securityUtils.currentPrincipal().getId())) {
            throw ApiException.forbidden("Not your notification");
        }
        n.setReadFlag(true);
        return NotificationResponse.from(n);
    }

    @Transactional
    public void markAllRead() {
        Long userId = securityUtils.currentPrincipal().getId();
        notificationRepository.findByRecipientIdAndReadFlagFalseOrderByCreatedAtDesc(userId)
                .forEach(n -> n.setReadFlag(true));
    }
}