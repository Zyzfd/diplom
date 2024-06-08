package com.lazydev.user.repository;

public class LoginNotFoundException extends RuntimeException {
  public LoginNotFoundException(String login) {
    super(String.format("User with login [%s] is not found", login));
  }
}
