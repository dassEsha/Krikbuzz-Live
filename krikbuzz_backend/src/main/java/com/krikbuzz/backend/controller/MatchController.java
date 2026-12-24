package com.krikbuzz.backend.controller;
import com.krikbuzz.backend.entity.BallDelivery;
import com.krikbuzz.backend.entity.CricketMatch;
import com.krikbuzz.backend.repository.BallRepository;
import com.krikbuzz.backend.repository.MatchRepository;
import com.krikbuzz.backend.simulator.MatchSimulator;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController @RequestMapping("/api/matches")
public class MatchController {
    private final MatchRepository matches;private final BallRepository balls;private final MatchSimulator simulator;
    public MatchController(MatchRepository m,BallRepository b,MatchSimulator s){matches=m;balls=b;simulator=s;}
    @GetMapping public List<Map<String,Object>> all(){return matches.findAll().stream().map(this::view).toList();}
    @GetMapping("/{id}/balls") public Map<String,Object> getBalls(@PathVariable String id,@RequestParam(defaultValue="0") long since){
        if(!matches.existsById(id))throw new NoSuchElementException("Match not found");
        return Map.of("balls",balls.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(id,since).stream().map(BallDelivery::toMessage).toList());
    }
    @PostMapping("/{id}/simulate") public Map<String,Object> simulate(@PathVariable String id){return Map.of("ball",simulator.deliver(id).toMessage());}
    private Map<String,Object> view(CricketMatch m){double overs=m.getLegalBalls()/6+(m.getLegalBalls()%6)/10.0;double rr=m.getLegalBalls()==0?0:(double)m.getRuns()*6/m.getLegalBalls();return Map.of("id",m.getId(),"teamA",m.getTeamA(),"teamB",m.getTeamB(),"status",m.getStatus(),"innings",m.getInnings(),"battingTeam",m.getBattingTeam(),"runs",m.getRuns(),"wickets",m.getWickets(),"overs",overs,"runRate",Math.round(rr*100.0)/100.0);}
}
