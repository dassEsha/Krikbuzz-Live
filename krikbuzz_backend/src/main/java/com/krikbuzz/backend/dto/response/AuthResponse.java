package com.krikbuzz.backend.dto.response;

public record AuthResponse(String token, UserView user) {
}
