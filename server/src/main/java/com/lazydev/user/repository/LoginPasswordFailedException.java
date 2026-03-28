package com.lazydev.user.repository;

public class LoginPasswordFailedException extends RuntimeException {
  public LoginPasswordFailedException() {
    super("Invalid login or password");
  }
}
