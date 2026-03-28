package com.lazydev.auth.model;

import com.lazydev.user.model.UserResponseDto;
import java.time.Instant;

public record AuthSessionDto(UserResponseDto user, String token, Instant expiresAt) {
}
