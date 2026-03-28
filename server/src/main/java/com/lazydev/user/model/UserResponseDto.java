package com.lazydev.user.model;

public record UserResponseDto(Long id, String login, String email) {
  public static UserResponseDto from(User user) {
    return new UserResponseDto(user.getId(), user.getLogin(), user.getEmail());
  }
}
