package com.oleg.demo.bot;

import org.springframework.stereotype.Component;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboard;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

@Component
public class TelegramMessageSender {

    private final TelegramClient telegramClient;

    public TelegramMessageSender(TelegramBotProperties properties) {
        this.telegramClient = new OkHttpTelegramClient(properties.token());
    }

    public void sendMessage(Long chatId, String text, ReplyKeyboard replyKeyboard) {
        try {
            telegramClient.execute(SendMessage.builder()
                    .chatId(chatId.toString())
                    .text(text)
                    .parseMode("HTML")
                    .replyMarkup(replyKeyboard)
                    .build());
        } catch (TelegramApiException ex) {
            throw new IllegalStateException("Failed to send Telegram message.", ex);
        }
    }
}
