package com.krikbuzz.backend.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CricketMatchTest {

    @Test
    void tracksRunsLegalBallsExtrasAndOverSwap() {
        CricketMatch match = new CricketMatch("demo", "India", "Australia");
        assertEquals("A. Rao", match.strikerName());
        assertEquals("F. Boyd", match.bowlerName());

        // Single rotates strike
        match.applyBall(1, 0, false, true);
        assertEquals(1, match.getRuns());
        assertEquals(1, match.getLegalBalls());
        assertEquals("V. Mehta", match.strikerName());

        // Wide adds extra run without incrementing legalBalls
        match.applyBall(0, 1, false, false);
        assertEquals(2, match.getRuns());
        assertEquals(1, match.getLegalBalls());

        // Finish over (5 more legal dot balls) -> rotates strike & switches bowler
        for (int i = 0; i < 5; i++) {
            match.applyBall(0, 0, false, true);
        }
        assertEquals(6, match.getLegalBalls());
        assertEquals(1, match.getCurrentOver());
        assertEquals("A. Rao", match.strikerName());
        assertEquals("G. Nash", match.bowlerName());
    }

    @Test
    void bringsInNextBatterOnWicketAndEndsInningsAtTenWickets() {
        CricketMatch match = new CricketMatch("demo", "India", "Australia");

        match.applyBall(0, 0, true, true);
        assertEquals(1, match.getWickets());
        assertEquals("S. Iyer", match.strikerName());

        for (int i = 0; i < 9; i++) {
            match.applyBall(0, 0, true, true);
        }
        assertEquals(10, match.getWickets());
        assertTrue(match.inningsOver());
    }

    @Test
    void advancesToSecondInningsSetsTargetAndLoopsToNextGame() {
        CricketMatch match = new CricketMatch("demo", "India", "Australia");
        match.applyBall(4, 0, false, true);
        match.applyBall(6, 0, false, true);

        match.advance();
        assertEquals(1, match.getGameNo());
        assertEquals(2, match.getInnings());
        assertEquals(11, match.getTarget());
        assertEquals("Australia", match.getBattingTeam());
        assertEquals("India", match.getBowlingTeam());
        assertEquals(0, match.getRuns());
        assertEquals(0, match.getWickets());
        assertEquals(0, match.getLegalBalls());
        assertFalse(match.inningsOver());

        // Chasing team reaches target -> innings over
        match.applyBall(6, 0, false, true);
        match.applyBall(6, 0, false, true);
        assertTrue(match.inningsOver());

        // Advance loops to game 2, innings 1
        match.advance();
        assertEquals(2, match.getGameNo());
        assertEquals(1, match.getInnings());
        assertEquals(0, match.getTarget());
        assertEquals("India", match.getBattingTeam());
        assertEquals("Australia", match.getBowlingTeam());
    }

    @Test
    void endsInningsAtMaxLegalBalls() {
        CricketMatch match = new CricketMatch("demo", "India", "Australia");
        for (int i = 0; i < CricketMatch.MAX_LEGAL_BALLS; i++) {
            match.applyBall(0, 0, false, true);
        }
        assertEquals(CricketMatch.MAX_LEGAL_BALLS, match.getLegalBalls());
        assertTrue(match.inningsOver());
    }
}
