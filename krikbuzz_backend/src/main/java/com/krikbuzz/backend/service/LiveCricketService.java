package com.krikbuzz.backend.service;

import com.krikbuzz.backend.dto.response.LiveMatchDto;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Fetches real-world cricket scores from RapidAPI (Cricbuzz Cricket format).
 * Disabled automatically when RAPIDAPI_KEY is blank so local dev and tests never fail.
 * Keeps the simulated "demo" match completely untouched.
 */
@Service
public class LiveCricketService {

    public record Snapshot(
            boolean configured,
            String lastUpdated,
            String error,
            List<LiveMatchDto> matches
    ) {
    }

    private final ObjectMapper mapper;
    private final String apiUrl;
    private final String apiHost;
    private final String apiKey;
    private final RestClient restClient;
    private final AtomicReference<Snapshot> cache = new AtomicReference<>();

    public LiveCricketService(
            ObjectMapper mapper,
            RestClient.Builder restClientBuilder,
            @Value("${app.cricket.api-url:https://cricbuzz-cricket.p.rapidapi.com/matches/v1/live}") String apiUrl,
            @Value("${app.cricket.api-host:cricbuzz-cricket.p.rapidapi.com}") String apiHost,
            @Value("${app.cricket.api-key:}") String apiKey
    ) {
        this.mapper = mapper;
        this.apiUrl = apiUrl;
        this.apiHost = apiHost;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        SimpleClientHttpRequestFactory requestFactory =
                new SimpleClientHttpRequestFactory();

        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(10));

        this.restClient = restClientBuilder
                .requestFactory(requestFactory)
                .build();
        this.cache.set(new Snapshot(!this.apiKey.isEmpty(), null, null, List.of()));
    }

    public Snapshot current() {
        return cache.get();
    }

    @Scheduled(fixedDelayString = "${app.cricket.poll-ms:600000}", initialDelay = 3000)
    public void scheduledRefresh() {
        if (!apiKey.isEmpty()) {
            refresh();
        }
    }

    public synchronized Snapshot refresh() {
        if (apiKey.isEmpty()) {
            Snapshot empty = new Snapshot(false, null, "RAPIDAPI_KEY is not configured.", List.of());
            cache.set(empty);
            return empty;
        }

        try {
            String body = restClient.get()
                    .uri(apiUrl)
                    .header("x-rapidapi-key", apiKey)
                    .header("x-rapidapi-host", apiHost)
                    .retrieve()
                    .body(String.class);

            if (body == null || body.isBlank()) {
                return updateError("Empty response from cricket API.");
            }

            List<LiveMatchDto> parsed = parseResponse(body, mapper);
            Snapshot updated = new Snapshot(true, Instant.now().toString(), null, parsed);
            cache.set(updated);
            return updated;
        } catch (Exception e) {
            return updateError("Could not refresh live matches: " + e.getMessage());
        }
    }

    private Snapshot updateError(String message) {
        Snapshot previous = cache.get();
        Snapshot next = new Snapshot(
                true,
                previous.lastUpdated(),
                message,
                previous.matches()
        );
        cache.set(next);
        return next;
    }

    static List<LiveMatchDto> parseResponse(String json, ObjectMapper mapper) {
        List<LiveMatchDto> result = new ArrayList<>();
        JsonNode root = mapper.readTree(json);
        JsonNode typeMatches = root.path("typeMatches");
        if (!typeMatches.isArray()) {
            return result;
        }

        for (JsonNode typeNode : typeMatches) {
            String matchType = typeNode.path("matchType").asString("Other");
            JsonNode seriesMatches = typeNode.path("seriesMatches");
            if (!seriesMatches.isArray()) {
                continue;
            }

            for (JsonNode seriesItem : seriesMatches) {
                JsonNode wrapper = seriesItem.path("seriesAdWrapper");
                if (wrapper.isMissingNode() || wrapper.isNull()) {
                    continue;
                }
                String wrapperSeries = wrapper.path("seriesName").asString("");
                JsonNode matches = wrapper.path("matches");
                if (!matches.isArray()) {
                    continue;
                }

                for (JsonNode item : matches) {
                    JsonNode info = item.path("matchInfo");
                    if (info.isMissingNode() || info.isNull()) {
                        continue;
                    }
                    String matchId = info.path("matchId").asString("");
                    if (matchId.isEmpty()) {
                        continue;
                    }
                    JsonNode team1 = info.path("team1");
                    JsonNode team2 = info.path("team2");
                    JsonNode venue = info.path("venueInfo");
                    JsonNode score = item.path("matchScore");

                    String state = info.path("state").asString("");
                    boolean isLive = state.toLowerCase(Locale.ROOT).contains("progress")
                            || state.toLowerCase(Locale.ROOT).contains("live")
                            || state.toLowerCase(Locale.ROOT).contains("innings break")
                            || state.toLowerCase(Locale.ROOT).contains("delay")
                            || state.toLowerCase(Locale.ROOT).contains("rain");

                    result.add(new LiveMatchDto(
                            matchId,
                            matchType,
                            info.path("seriesName").asString(wrapperSeries),
                            info.path("matchDesc").asString(""),
                            info.path("matchFormat").asString(""),
                            state,
                            info.path("status").asString(""),
                            venue.path("ground").asString(""),
                            venue.path("city").asString(""),
                            team1.path("teamName").asString("Team 1"),
                            team1.path("teamSName").asString(""),
                            formatTeamScore(score.path("team1Score")),
                            team2.path("teamName").asString("Team 2"),
                            team2.path("teamSName").asString(""),
                            formatTeamScore(score.path("team2Score")),
                            isLive
                    ));
                }
            }
        }
        return result;
    }

    static String formatTeamScore(JsonNode teamScore) {
        if (teamScore == null || teamScore.isMissingNode() || teamScore.isNull()) {
            return "";
        }
        List<String> parts = new ArrayList<>();
        String inn1 = formatInnings(teamScore.path("inngs1"));
        String inn2 = formatInnings(teamScore.path("inngs2"));
        if (!inn1.isEmpty()) {
            parts.add(inn1);
        }
        if (!inn2.isEmpty()) {
            parts.add(inn2);
        }
        return String.join(" & ", parts);
    }

    static String formatInnings(JsonNode innings) {
        if (innings == null || innings.isMissingNode() || innings.isNull() || innings.path("runs").isMissingNode()) {
            return "";
        }
        int runs = innings.path("runs").asInt(0);
        int wickets = innings.path("wickets").asInt(0);
        double oversRaw = innings.path("overs").asDouble(0.0);
        String oversText = normalizeOvers(oversRaw);
        return wickets >= 10
                ? runs + " (" + oversText + ")"
                : runs + "-" + wickets + " (" + oversText + ")";
    }

    /**
     * Cricbuzz encodes completed overs as ".6" (e.g. 19.6 instead of 20.0, 8.6 instead of 9.0).
     */
    static String normalizeOvers(double oversRaw) {
        long whole = (long) Math.floor(oversRaw + 1e-9);
        int balls = (int) Math.round((oversRaw - whole) * 10.0);
        if (balls >= 6) {
            whole += balls / 6;
            balls = balls % 6;
        }
        return whole + "." + balls;
    }

    public Map<String, Object> toResponse(Snapshot s) {
        return Map.of(
                "configured", s.configured(),
                "lastUpdated", s.lastUpdated() == null ? "" : s.lastUpdated(),
                "error", s.error() == null ? "" : s.error(),
                "matches", s.matches()
        );
    }
}
