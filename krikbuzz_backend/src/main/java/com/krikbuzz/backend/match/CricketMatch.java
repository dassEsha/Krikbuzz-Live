package com.krikbuzz.backend.match;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "cricket_matches")
public class CricketMatch {

    @Id
    private String id;

    @Column(nullable = false)
    private String teamA;

    @Column(nullable = false)
    private String teamB;

    @Column(nullable = false)
    private String status = "LIVE";

    private int innings = 1;
    private int runs = 0;
    private int wickets = 0;
    private int legalBalls = 0;
    private String battingTeam;
    private String bowlingTeam;
    private Instant createdAt = Instant.now();

    protected CricketMatch() {
    }

    public CricketMatch(String id, String a, String b) {
        this.id = id;
        teamA = a;
        teamB = b;
        battingTeam = a;
        bowlingTeam = b;
    }

    public String getId() {
        return id;
    }

    public String getTeamA() {
        return teamA;
    }

    public String getTeamB() {
        return teamB;
    }

    public String getStatus() {
        return status;
    }

    public int getInnings() {
        return innings;
    }

    public int getRuns() {
        return runs;
    }

    public int getWickets() {
        return wickets;
    }

    public int getLegalBalls() {
        return legalBalls;
    }

    public String getBattingTeam() {
        return battingTeam;
    }

    public String getBowlingTeam() {
        return bowlingTeam;
    }

    public int getCurrentOver() {
        return legalBalls / 6;
    }

    public void applyBall(int totalRuns, boolean wicket, boolean legal) {
        runs += totalRuns;
        if (wicket) {
            wickets++;
        }
        if (legal) {
            legalBalls++;
        }
    }

    public void nextInnings() {
        innings++;
        runs = 0;
        wickets = 0;
        legalBalls = 0;
        String t = battingTeam;
        battingTeam = bowlingTeam;
        bowlingTeam = t;
    }
}
