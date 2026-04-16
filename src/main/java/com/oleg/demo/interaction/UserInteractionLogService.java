package com.oleg.demo.interaction;

import java.time.OffsetDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserInteractionLogService {

    private final UserInteractionLogRepository repository;

    public UserInteractionLogService(UserInteractionLogRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(Long chatId, InteractionDirection direction, String messageText) {
        repository.save(new UserInteractionLog(chatId, direction, messageText, OffsetDateTime.now()));
    }
}
