package com.oleg.demo.interaction;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserInteractionLogRepository extends JpaRepository<UserInteractionLog, Long> {

    List<UserInteractionLog> findByChatIdOrderByCreatedAtDesc(Long chatId, Pageable pageable);
}
