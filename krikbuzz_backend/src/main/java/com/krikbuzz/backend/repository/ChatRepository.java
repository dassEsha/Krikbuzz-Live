package com.krikbuzz.backend.repository;

import java.util.List;

import com.krikbuzz.backend.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatRepository extends JpaRepository<ChatMessage, Long> {
    List<ChatMessage> findTop50ByMatchIdOrderByIdDesc(String matchId);
}

