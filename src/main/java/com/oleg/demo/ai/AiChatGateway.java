package com.oleg.demo.ai;

public interface AiChatGateway {

    String ask(String systemPrompt, String contextBlock, String userMessage);
}
