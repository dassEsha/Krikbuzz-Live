package com.krikbuzz.backend.repository;

import java.util.*;

import com.krikbuzz.backend.entity.BallDelivery;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BallRepository extends JpaRepository<BallDelivery, Long> {
    Optional<BallDelivery> findTopByMatchIdOrderBySeqDesc(String matchId);
    List<BallDelivery> findByMatchIdAndSeqGreaterThanOrderBySeqAsc(String matchId, long since);
    List<BallDelivery> findByMatchIdAndGameNoOrderBySeqAsc(String matchId, int gameNo);
    List<BallDelivery> findByMatchIdAndGameNoAndInningsAndOverNumber(String matchId, int gameNo, int innings, int over);
    boolean existsByMatchIdAndGameNoAndInningsAndOverNumber(String matchId, int gameNo, int innings, int over);
}
