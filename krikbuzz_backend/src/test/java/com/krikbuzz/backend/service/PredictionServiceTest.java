package com.krikbuzz.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.krikbuzz.backend.entity.AppUser;
import com.krikbuzz.backend.entity.BallDelivery;
import com.krikbuzz.backend.entity.CricketMatch;
import com.krikbuzz.backend.entity.Prediction;
import com.krikbuzz.backend.entity.Role;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.MatchRepository;
import com.krikbuzz.backend.repository.PredictionRepository;
import com.krikbuzz.backend.repository.UserRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PredictionServiceTest {

    private PredictionRepository predictions;
    private MatchRepository matches;
    private BallRepository balls;
    private UserRepository users;
    private PredictionService service;

    @BeforeEach
    void setUp() {
        predictions = mock(PredictionRepository.class);
        matches = mock(MatchRepository.class);
        balls = mock(BallRepository.class);
        users = mock(UserRepository.class);
        service = new PredictionService(predictions, matches, balls, users, new MatchLock());
    }

    @Test
    void rejectsInvalidBucket() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.create(1L, "demo", 1, 1, "99")
        );
    }

    @Test
    void locksCurrentOverWhenAnyBallIncludingWideHasBeenBowled() {
        CricketMatch match = new CricketMatch("demo", "India", "Australia");
        when(matches.findById("demo")).thenReturn(Optional.of(match));
        when(balls.existsByMatchIdAndGameNoAndInningsAndOverNumber("demo", 1, 1, 1)).thenReturn(true);

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> service.create(1L, "demo", 1, 1, "6-10")
        );
        assertEquals("Predict only the next over: 2", ex.getMessage());
    }

    @Test
    void rejectsDuplicatePredictionForSameOver() {
        CricketMatch match = new CricketMatch("demo", "India", "Australia");
        when(matches.findById("demo")).thenReturn(Optional.of(match));
        when(balls.existsByMatchIdAndGameNoAndInningsAndOverNumber("demo", 1, 1, 1)).thenReturn(false);
        when(predictions.existsByUserIdAndMatchIdAndGameNoAndInningsAndOverNumber(1L, "demo", 1, 1, 1))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.create(1L, "demo", 1, 1, "6-10")
        );
    }

    @Test
    void scoresExactAdjacentAndMissBucketsAndBuildsSortedLeaderboard() {
        CricketMatch match = new CricketMatch("demo", "India", "Australia");
        BallDelivery b1 = new BallDelivery(match, 1, 4, null, false);
        BallDelivery b2 = new BallDelivery(match, 2, 4, null, false);
        // Total = 8 runs -> bucket "6-10"
        when(balls.findByMatchIdAndGameNoAndInningsAndOverNumber("demo", 1, 1, 1))
                .thenReturn(List.of(b1, b2));

        Prediction exact = new Prediction(1L, "demo", 1, 1, 1, "6-10");
        Prediction adjacent = new Prediction(2L, "demo", 1, 1, 1, "11+");
        Prediction wrong = new Prediction(3L, "demo", 1, 1, 1, "0-5");
        // Score 8 -> exact "6-10" = 10; "0-5" is adjacent to "6-10" = 3; "11+" is adjacent to "6-10" = 3
        when(predictions.findByMatchIdAndGameNoAndInningsAndOverNumber("demo", 1, 1, 1))
                .thenReturn(List.of(exact, adjacent, wrong));
        when(predictions.save(any(Prediction.class))).thenAnswer(inv -> inv.getArgument(0));

        service.scoreOver("demo", 1, 1, 1);

        assertEquals(10, exact.getPoints());
        assertEquals(3, adjacent.getPoints());
        assertEquals(3, wrong.getPoints());

        // Check zero points when actual is "0-5" (4 runs) and prediction is "11+"
        BallDelivery low = new BallDelivery(match, 3, 4, null, false);
        Prediction far = new Prediction(4L, "demo", 1, 1, 2, "11+");
        when(balls.findByMatchIdAndGameNoAndInningsAndOverNumber("demo", 1, 1, 2))
                .thenReturn(List.of(low));
        when(predictions.findByMatchIdAndGameNoAndInningsAndOverNumber("demo", 1, 1, 2))
                .thenReturn(List.of(far));

        service.scoreOver("demo", 1, 1, 2);
        assertEquals(0, far.getPoints());

        // Leaderboard ordering and name lookup
        when(predictions.findByMatchId("demo")).thenReturn(List.of(exact, adjacent, far));
        when(users.findById(1L)).thenReturn(Optional.of(new AppUser("a@t.com", "pw", "Alice", Role.FAN)));
        when(users.findById(2L)).thenReturn(Optional.of(new AppUser("b@t.com", "pw", "Bob", Role.FAN)));
        when(users.findById(4L)).thenReturn(Optional.empty());

        List<Map<String, Object>> board = service.leaderboard("demo");
        assertEquals(3, board.size());
        assertEquals("Alice", board.get(0).get("name"));
        assertEquals(10, board.get(0).get("points"));
        assertEquals("Fan", board.get(2).get("name"));
        assertEquals(0, board.get(2).get("points"));
    }
}
