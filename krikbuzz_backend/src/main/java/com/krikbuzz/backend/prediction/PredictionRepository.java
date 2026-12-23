package com.krikbuzz.backend.prediction;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PredictionRepository extends JpaRepository<Prediction, Long> {

    boolean existsByUserIdAndMatchIdAndInningsAndOverNumber(
            Long uid,
            String mid,
            int innings,
            int over
    );

    List<Prediction> findByMatchIdAndInningsAndOverNumber(String mid, int innings, int over);

    List<Prediction> findByMatchId(String mid);
}
