package com.mcmxciillan.axon.service;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mcmxciillan.axon.model.Notification;
import com.mcmxciillan.axon.repository.NotificationRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notifications;

    private static final Pattern MENTION = Pattern.compile("@([A-Za-z0-9_\\-\\.]+)");

    public Page<Notification> listForUser(String username, int page, int size) {
        return notifications.findByUsernameOrderByCreatedAtDesc(username, PageRequest.of(page, size));
    }

    public long unreadCount(String username) {
        return notifications.countByUsernameAndReadAtIsNull(username);
    }

    @Transactional
    public void createMentions(String caseId, String noteId, String author, String content) {
        if (content == null || content.isBlank())
            return;
        Matcher m = MENTION.matcher(content);
        Set<String> users = new HashSet<>();
        while (m.find()) {
            String u = m.group(1);
            if (u != null && !u.equals(author))
                users.add(u);
        }
        if (users.isEmpty())
            return;
        String preview = content.length() > 80 ? content.substring(0, 77) + "..." : content;
        users.forEach(u -> notifications.save(Notification.mention(u, caseId, noteId, author, preview)));
    }
}
