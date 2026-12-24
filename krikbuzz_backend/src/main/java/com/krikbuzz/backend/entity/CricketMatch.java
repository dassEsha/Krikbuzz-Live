package com.krikbuzz.backend.entity;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "cricket_matches")
public class CricketMatch {
    public static final int MAX_LEGAL_BALLS = 120; // T20

    private static final List<String> INDIA = List.of("A. Rao", "V. Mehta", "S. Iyer", "K. Nair", "R. Bose",
            "H. Gill", "J. Sethi", "M. Das", "P. Kulkarni", "T. Menon", "Y. Saini");
    private static final List<String> AUSTRALIA = List.of("B. Cole", "D. Hart", "L. Shaw", "N. Price", "O. Webb",
            "C. Lane", "F. Boyd", "G. Nash", "E. Ward", "W. Kerr", "Z. Hale");

    @Id private String id;
    private String teamA;
    private String teamB;
    private String status = "LIVE";
    private int gameNo = 1;
    private int innings = 1;
    private int runs;
    private int wickets;
    private int legalBalls;
    private int target;       // 0 during the first innings
    private int striker = 0;
    private int nonStriker = 1;
    private String battingTeam;
    private String bowlingTeam;

    protected CricketMatch() {}

    public CricketMatch(String id, String a, String b) {
        this.id = id;
        teamA = a;
        teamB = b;
        battingTeam = a;
        bowlingTeam = b;
    }

    private List<String> squad(String team) { return team.equals(teamA) ? INDIA : AUSTRALIA; }

    public String strikerName() { return squad(battingTeam).get(striker); }

    /** Five bowlers (positions 7-11) take one over each in turn. */
    public String bowlerName() { return squad(bowlingTeam).get(6 + (legalBalls / 6) % 5); }

    public void applyBall(int batRuns, int extras, boolean wicket, boolean legal) {
        runs += batRuns + extras;
        if (legal) legalBalls++;
        if (wicket) {
            wickets++;
            if (wickets < 10) striker = Math.max(striker, nonStriker) + 1;
        } else if (batRuns % 2 == 1) {
            swapEnds();
        }
        if (legal && legalBalls % 6 == 0) swapEnds();
    }

    private void swapEnds() {
        int t = striker;
        striker = nonStriker;
        nonStriker = t;
    }

    public boolean inningsOver() {
        return wickets >= 10 || legalBalls >= MAX_LEGAL_BALLS || (target > 0 && runs >= target);
    }

    /** Moves to the second innings, or starts a new game after it. */
    public void advance() {
        if (innings == 1) {
            target = runs + 1;
            innings = 2;
        } else {
            gameNo++;
            innings = 1;
            target = 0;
        }
        String t = battingTeam;
        battingTeam = innings == 1 ? teamA : bowlingTeam;
        bowlingTeam = innings == 1 ? teamB : t;
        runs = wickets = legalBalls = 0;
        striker = 0;
        nonStriker = 1;
    }

    public String getId() { return id; }
    public String getTeamA() { return teamA; }
    public String getTeamB() { return teamB; }
    public String getStatus() { return status; }
    public int getGameNo() { return gameNo; }
    public int getInnings() { return innings; }
    public int getRuns() { return runs; }
    public int getWickets() { return wickets; }
    public int getLegalBalls() { return legalBalls; }
    public int getTarget() { return target; }
    public String getBattingTeam() { return battingTeam; }
    public String getBowlingTeam() { return bowlingTeam; }
    public int getCurrentOver() { return legalBalls / 6; }
}
