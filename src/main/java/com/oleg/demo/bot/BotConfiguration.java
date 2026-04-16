package com.oleg.demo.bot;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import com.oleg.demo.ai.AiModelProperties;

@Configuration
@EnableConfigurationProperties({TelegramBotProperties.class, AiModelProperties.class})
public class BotConfiguration {
}
