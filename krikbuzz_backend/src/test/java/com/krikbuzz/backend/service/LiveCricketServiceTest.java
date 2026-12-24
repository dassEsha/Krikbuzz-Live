package com.krikbuzz.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.krikbuzz.backend.dto.response.LiveMatchDto;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

class LiveCricketServiceTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void parsesCricbuzzResponseAndNormalizesCompletedOvers() {
        String sample = """
                {
                  "typeMatches": [
                    {
                      "matchType": "International",
                      "seriesMatches": [
                        { "adDetail": { "name": "skip" } },
                        {
                          "seriesAdWrapper": {
                            "seriesName": "Sri Lanka tour of India, 2026",
                            "matches": [
                              {
                                "matchInfo": {
                                  "matchId": 151657,
                                  "seriesName": "Sri Lanka tour of India, 2026",
                                  "matchDesc": "2nd T20I",
                                  "matchFormat": "T20",
                                  "state": "Complete",
                                  "status": "India won by 30 runs",
                                  "team1": { "teamName": "India", "teamSName": "IND" },
                                  "team2": { "teamName": "Sri Lanka", "teamSName": "SL" },
                                  "venueInfo": { "ground": "Barabati Stadium", "city": "Cuttack" }
                                },
                                "matchScore": {
                                  "team1Score": { "inngs1": { "runs": 191, "wickets": 8, "overs": 19.6 } },
                                  "team2Score": { "inngs1": { "runs": 161, "wickets": 7, "overs": 19.6 } }
                                }
                              }
                            ]
                          }
                        }
                      ]
                    },
                    {
                      "matchType": "Domestic",
                      "seriesMatches": [
                        {
                          "seriesAdWrapper": {
                            "seriesName": "Indian Softball Cricket League 2026",
                            "matches": [
                              {
                                "matchInfo": {
                                  "matchId": 179330,
                                  "matchDesc": "115th Match, Group D",
                                  "matchFormat": "T20",
                                  "state": "In Progress",
                                  "status": "PGF need 10 runs",
                                  "team1": { "teamName": "Hima Hawks", "teamSName": "HHNE" },
                                  "team2": { "teamName": "Punjab Golden Fighters", "teamSName": "PGF" },
                                  "venueInfo": { "ground": "Acharya Stadium", "city": "Bengaluru" }
                                },
                                "matchScore": {
                                  "team1Score": { "inngs1": { "runs": 47, "wickets": 10, "overs": 8.6 } },
                                  "team2Score": { "inngs1": { "runs": 48, "wickets": 4, "overs": 5.4 } }
                                }
                              }
                            ]
                          }
                        }
                      ]
                    }
                  ]
                }
                """;

        List<LiveMatchDto> matches = LiveCricketService.parseResponse(sample, mapper);
        assertEquals(2, matches.size());

        LiveMatchDto intl = matches.get(0);
        assertEquals("International", intl.matchType());
        assertEquals("191-8 (20.0)", intl.team1Score());
        assertEquals("161-7 (20.0)", intl.team2Score());
        assertEquals("Barabati Stadium", intl.venue());
        assertEquals("Cuttack", intl.city());
        assertFalse(intl.live());

        LiveMatchDto domestic = matches.get(1);
        assertEquals("47 (9.0)", domestic.team1Score());
        assertEquals("48-4 (5.4)", domestic.team2Score());
        assertTrue(domestic.live());
    }

    @Test
    void skipsExternalCallWhenApiKeyIsBlank() {
        LiveCricketService svc = new LiveCricketService(
                mapper,
                RestClient.builder(),
                "https://cricbuzz-cricket.p.rapidapi.com/matches/v1/live",
                "cricbuzz-cricket.p.rapidapi.com",
                ""
        );

        LiveCricketService.Snapshot snap = svc.refresh();
        assertFalse(snap.configured());
        assertTrue(snap.matches().isEmpty());
    }

    @Test
    void normalizesOversCorrectly() {
        assertEquals("20.0", LiveCricketService.normalizeOvers(19.6));
        assertEquals("9.0", LiveCricketService.normalizeOvers(8.6));
        assertEquals("5.4", LiveCricketService.normalizeOvers(5.4));
        assertEquals("0.0", LiveCricketService.normalizeOvers(0.0));
    }
}
