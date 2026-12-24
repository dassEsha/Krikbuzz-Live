package com.krikbuzz.backend.repository;

import com.krikbuzz.backend.entity.CricketMatch;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MatchRepository extends JpaRepository<CricketMatch, String> {
}
