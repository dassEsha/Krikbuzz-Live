package com.krikbuzz.backend.auth;

public record AuthResponse(String token, UserView user) {
}
