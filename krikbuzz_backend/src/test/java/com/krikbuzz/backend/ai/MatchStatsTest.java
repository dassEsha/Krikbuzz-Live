package com.krikbuzz.backend.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.krikbuzz.backend.entity.BallDelivery;
import com.krikbuzz.backend.entity.CricketMatch;
import java.util.List;
import org.junit.jupiter.api.Test;

class MatchStatsTest {

    @Test
    void returnsMessageWhenNoBallsBowled() {
        assertEquals("No balls have been bowled yet.", MatchStats.facts(List.of()));
    }

    @Test
    void computesBattingBowlingExtrasAndTiedTopScorers() {
        CricketMatch match = new CricketMatch("demo", "India", "Australia");

        // Ball 1: A. Rao hits 4
        BallDelivery b1 = new BallDelivery(match, 1, 4, null, false);
        match.applyBall(4, b1.getExtras(), b1.isWicket(), b1.isLegal());

        // Ball 2: Wide (not faced by batter, adds 1 extra)
        BallDelivery b2 = new BallDelivery(match, 2, 0, "wide", false);
        match.applyBall(0, b2.getExtras(), b2.isWicket(), b2.isLegal());

        // Ball 3: A. Rao hits 6 (total 10 in 2 legal balls faced)
        BallDelivery b3 = new BallDelivery(match, 3, 6, null, false);
        match.applyBall(6, b3.getExtras(), b3.isWicket(), b3.isLegal());

        // Ball 4: A. Rao takes 1 (rotates strike to V. Mehta)
        BallDelivery b4 = new BallDelivery(match, 4, 1, null, false);
        match.applyBall(1, b4.getExtras(), b4.isWicket(), b4.isLegal());

        // Ball 5: V. Mehta bowled
        BallDelivery b5 = new BallDelivery(match, 5, 0, null, true);
        match.applyBall(0, b5.getExtras(), b5.isWicket(), b5.isLegal());

        String facts = MatchStats.facts(List.of(b1, b2, b3, b4, b5));

        assertTrue(facts.contains("Innings 1: 12 runs, 1 wickets, 0.4 overs, 1 extras."));
        assertTrue(facts.contains("Top scorer: A. Rao with 11 runs."));
        assertTrue(facts.contains("Batter A. Rao: 11 runs, 3 balls, 1 fours, 1 sixes, not out."));
        assertTrue(facts.contains("Batter V. Mehta: 0 runs, 1 balls, 0 fours, 0 sixes, out."));
        assertTrue(facts.contains("Bowler F. Boyd: 1 wickets, 12 runs conceded, 0.4 overs."));
    }
}
