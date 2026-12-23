package com.krikbuzz.backend.ball;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BallRepository extends JpaRepository<BallDelivery, Long> {

    Optional<BallDelivery> findTopByMatchIdOrderBySeqDesc(String matchId);

    List<BallDelivery> findByMatchIdAndSeqGreaterThanAndSeqLessThanEqualOrderBySeqAsc(
            String matchId,
            long since,
            long through
    );

    List<BallDelivery> findByMatchIdAndSeqGreaterThanOrderBySeqAsc(String matchId, long since);

    List<BallDelivery> findByMatchIdAndInningsAndOverNumberOrderBySeqAsc(
            String matchId,
            int innings,
            int overNumber
    );
}
