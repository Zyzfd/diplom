package com.lazydev.auth.model;

public record AuthenticatedUser(Long id, String login, String email) {
}
