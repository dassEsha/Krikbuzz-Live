package com.krikbuzz.backend.repository;

import com.krikbuzz.backend.entity.Prediction;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PredictionRepository extends JpaRepository<Prediction, Long> {
    boolean existsByUserIdAndMatchIdAndGameNoAndInningsAndOverNumber(Long uid, String mid, int game, int innings, int over);
    List<Prediction> findByMatchIdAndGameNoAndInningsAndOverNumber(String mid, int game, int innings, int over);
    List<Prediction> findByMatchId(String mid);
}
