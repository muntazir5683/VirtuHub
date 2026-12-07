package com.virtuhub.repository;

import com.virtuhub.model.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByRecipientIdOrderByCreatedAtDesc(Long recipientId);
    List<Notification> findByRecipientIdAndReadFlagFalseOrderByCreatedAtDesc(Long recipientId);
    long countByRecipientIdAndReadFlagFalse(Long recipientId);
}