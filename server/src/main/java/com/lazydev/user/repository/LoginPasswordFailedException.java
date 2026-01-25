package com.lazydev.user.repository;

public class LoginPasswordFailedException extends RuntimeException {
  public LoginPasswordFailedException(String login, String password) {
    super(String.format("User with login [%s] and password [%s] is not found",
        login, password));
  }
}
