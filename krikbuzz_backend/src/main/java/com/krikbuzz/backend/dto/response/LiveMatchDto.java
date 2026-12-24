package com.krikbuzz.backend.dto.response;

public record LiveMatchDto(
        String matchId,
        String matchType,
        String seriesName,
        String matchDesc,
        String matchFormat,
        String state,
        String status,
        String venue,
        String city,
        String team1,
        String team1Short,
        String team1Score,
        String team2,
        String team2Short,
        String team2Score,
        boolean live
) {
}
