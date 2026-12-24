package com.krikbuzz.backend.entity;

import jakarta.persistence.*;
import java.util.LinkedHashMap;
import java.util.Map;

@Entity
@Table(name = "ball_deliveries", uniqueConstraints = @UniqueConstraint(columnNames = {"match_id", "seq"}))
public class BallDelivery {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "match_id", nullable = false) private String matchId;
    private long seq;
    private int gameNo;
    private int innings;
    private int overNumber;
    private int ballInOver;
    private int batsmanRuns;
    private int extras;
    private int totalRuns;
    private boolean wicket;
    private boolean legal;
    private String extraType;
    private String dismissal;
    private String batter;
    private String bowler;
    private int scoreRuns;
    private int scoreWickets;
    private int scoreLegalBalls;
    @Column(length = 1000) private String commentary;

    protected BallDelivery() {}

    /** Call before match.applyBall so names and ball number describe this delivery. */
    public BallDelivery(CricketMatch m, long seq, int batRuns, String extraType, boolean wicket) {
        matchId = m.getId();
        this.seq = seq;
        gameNo = m.getGameNo();
        innings = m.getInnings();
        overNumber = m.getLegalBalls() / 6 + 1;
        ballInOver = m.getLegalBalls() % 6 + 1;
        batsmanRuns = batRuns;
        this.extraType = extraType;
        extras = extraType == null ? 0 : 1;
        totalRuns = batRuns + extras;
        legal = extraType == null;
        this.wicket = wicket;
        dismissal = wicket ? "bowled" : null;
        batter = m.strikerName();
        bowler = m.bowlerName();
    }

    public void recordScore(CricketMatch m) {
        scoreRuns = m.getRuns();
        scoreWickets = m.getWickets();
        scoreLegalBalls = m.getLegalBalls();
    }

    /** One shape for both REST and WebSocket, with type and seq at the top level. */
    public Map<String, Object> toMessage() {
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("type", "ball");
        v.put("seq", seq);
        v.put("game", gameNo);
        v.put("innings", innings);
        v.put("over", overNumber);
        v.put("ball", ballInOver);
        v.put("batter", batter);
        v.put("bowler", bowler);
        v.put("runs", totalRuns);
        v.put("batsmanRuns", batsmanRuns);
        v.put("extras", extras);
        v.put("extraType", extraType);
        v.put("wicket", wicket);
        v.put("legal", legal);
        v.put("score", Map.of("runs", scoreRuns, "wickets", scoreWickets, "legalBalls", scoreLegalBalls));
        v.put("commentary", commentary == null ? "" : commentary);
        return v;
    }

    public Long getId() { return id; }
    public String getMatchId() { return matchId; }
    public long getSeq() { return seq; }
    public int getGameNo() { return gameNo; }
    public int getInnings() { return innings; }
    public int getOverNumber() { return overNumber; }
    public int getBallInOver() { return ballInOver; }
    public int getBatsmanRuns() { return batsmanRuns; }
    public int getExtras() { return extras; }
    public int getTotalRuns() { return totalRuns; }
    public boolean isWicket() { return wicket; }
    public boolean isLegal() { return legal; }
    public String getExtraType() { return extraType; }
    public String getBatter() { return batter; }
    public String getBowler() { return bowler; }
    public void setCommentary(String c) { commentary = c; }
}
