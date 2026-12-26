package sharedClasses;

import java.io.Serializable;

public class SendMessageRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private int chatId;
    private String messageText;

    public SendMessageRequest(int chatId, String messageText) {
        this.chatId = chatId;
        this.messageText = messageText;
    }

    public int getChatId() {
        return chatId;
    }

    public String getMessageText() {
        return messageText;
    }
}