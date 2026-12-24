package com.krikbuzz.backend.ai;


import com.krikbuzz.backend.entity.BallDelivery;
import java.util.*;

/** All arithmetic happens here; the model only words the result. */
public final class MatchStats {
    private MatchStats() {}

    private static final class Batter { int runs, faced, fours, sixes; boolean out; }
    private static final class Bowler { int runs, legal, wickets; }

    public static String facts(List<BallDelivery> balls) {
        if (balls.isEmpty()) return "No balls have been bowled yet.";
        StringBuilder out = new StringBuilder();
        for (int innings = 1; innings <= 2; innings++) {
            Map<String, Batter> batters = new LinkedHashMap<>();
            Map<String, Bowler> bowlers = new LinkedHashMap<>();
            int runs = 0, wickets = 0, legal = 0, extras = 0;
            for (BallDelivery b : balls) {
                if (b.getInnings() != innings) continue;
                runs += b.getTotalRuns();
                extras += b.getExtras();
                Batter bat = batters.computeIfAbsent(b.getBatter(), k -> new Batter());
                Bowler bowl = bowlers.computeIfAbsent(b.getBowler(), k -> new Bowler());
                bat.runs += b.getBatsmanRuns();
                bowl.runs += b.getTotalRuns();
                if (!"wide".equals(b.getExtraType())) bat.faced++;
                if (b.getBatsmanRuns() == 4) bat.fours++;
                if (b.getBatsmanRuns() == 6) bat.sixes++;
                if (b.isLegal()) { legal++; bowl.legal++; }
                if (b.isWicket()) { wickets++; bowl.wickets++; bat.out = true; }
            }
            if (batters.isEmpty()) continue;
            out.append("Innings ").append(innings).append(": ").append(runs).append(" runs, ")
                    .append(wickets).append(" wickets, ").append(overs(legal)).append(" overs, ")
                    .append(extras).append(" extras.\n");
            int best = batters.values().stream().mapToInt(x -> x.runs).max().orElse(0);
            out.append("Top scorer: ").append(String.join(" and ", batters.entrySet().stream()
                            .filter(e -> e.getValue().runs == best).map(Map.Entry::getKey).toList()))
                    .append(" with ").append(best).append(" runs.\n");
            batters.forEach((name, x) -> out.append("Batter ").append(name).append(": ").append(x.runs)
                    .append(" runs, ").append(x.faced).append(" balls, ").append(x.fours).append(" fours, ")
                    .append(x.sixes).append(" sixes, ").append(x.out ? "out" : "not out").append(".\n"));
            bowlers.forEach((name, x) -> out.append("Bowler ").append(name).append(": ").append(x.wickets)
                    .append(" wickets, ").append(x.runs).append(" runs conceded, ")
                    .append(overs(x.legal)).append(" overs.\n"));
        }
        return out.toString();
    }

    private static String overs(int legal) { return legal / 6 + "." + legal % 6; }
}
