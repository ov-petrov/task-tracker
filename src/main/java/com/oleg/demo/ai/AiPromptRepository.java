package com.oleg.demo.ai;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiPromptRepository extends JpaRepository<AiPrompt, Long> {

    Optional<AiPrompt> findByCodeAndActiveTrue(String code);
}
