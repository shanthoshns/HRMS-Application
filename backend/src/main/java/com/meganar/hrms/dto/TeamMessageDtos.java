package com.meganar.hrms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/** DTOs for the team-message channel. */
public class TeamMessageDtos {

    public static class SendRequest {
        @NotBlank(message = "Message cannot be empty")
        @Size(max = 2000, message = "Message is too long")
        private String body;

        public String getBody() { return body; }
        public void setBody(String body) { this.body = body; }
    }

    public static class MessageResponse {
        private Long messageId;
        private String senderName;
        private String body;
        private LocalDateTime createdAt;

        public MessageResponse() { }

        public MessageResponse(Long messageId, String senderName, String body, LocalDateTime createdAt) {
            this.messageId = messageId;
            this.senderName = senderName;
            this.body = body;
            this.createdAt = createdAt;
        }

        public Long getMessageId() { return messageId; }
        public void setMessageId(Long messageId) { this.messageId = messageId; }
        public String getSenderName() { return senderName; }
        public void setSenderName(String senderName) { this.senderName = senderName; }
        public String getBody() { return body; }
        public void setBody(String body) { this.body = body; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }
}
