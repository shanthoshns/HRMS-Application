package com.meganar.hrms.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * A message a team lead posts to their own team.
 *
 * Scoped by {@code managerId}: the recipients are exactly the employees whose
 * {@code manager_id} equals it. Deliberately simpler than Announcement — no title, no
 * broadcast notification — because it is a private team channel, not a company-wide post.
 */
@Entity
@Table(name = "team_messages")
public class TeamMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "message_id")
    private Long messageId;

    /** The team lead who owns this thread; recipients are their direct reports. */
    @Column(name = "manager_id", nullable = false)
    private Long managerId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sender_id")
    private Employee sender;

    @Column(name = "sender_name", length = 200)
    private String senderName;

    @Column(name = "body", columnDefinition = "text", nullable = false)
    private String body;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getMessageId() { return messageId; }
    public void setMessageId(Long messageId) { this.messageId = messageId; }
    public Long getManagerId() { return managerId; }
    public void setManagerId(Long managerId) { this.managerId = managerId; }
    public Employee getSender() { return sender; }
    public void setSender(Employee sender) { this.sender = sender; }
    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
