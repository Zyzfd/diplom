package com.lazydev.user.model;

public class UserLoginDto {
  private String login;
  private String password;

  public UserLoginDto() {
  }

  public UserLoginDto(String login, String password) {
    this.login = login;
    this.password = password;
  }

  public String getLogin() {
    return this.login;
  }

  public String getPassword() {
    return this.password;
  }
}
