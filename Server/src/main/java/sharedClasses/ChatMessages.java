package sharedClasses;

import java.io.Serializable;
import java.time.LocalDateTime;

public class ChatMessages implements Serializable {

    private static final long serialVersionUID = 1L;

    private int messageId;
    private int chatId;
    private int senderId;
    private String messageText;
    private LocalDateTime sentAt;

    public ChatMessages(int messageId, int chatId,
            int senderId, String messageText,
            LocalDateTime sentAt) {

        this.messageId = messageId;
        this.chatId = chatId;
        this.senderId = senderId;
        this.messageText = messageText;
        this.sentAt = sentAt;
    }

    public int getMessageId() {
        return messageId;
    }

    public int getChatId() {
        return chatId;
    }

    public int getSenderId() {
        return senderId;
    }

    public String getMessageText() {
        return messageText;
    }

    public LocalDateTime getSentAt() {
        return sentAt;
    }
}