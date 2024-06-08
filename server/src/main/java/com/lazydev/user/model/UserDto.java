package com.lazydev.user.model;

public class UserDto {
  private String login;
  private String password;
  private String email;
  private String anotherPassword;

  public UserDto() {
  }

  public UserDto(String login, String password, String email, String newPassword) {
    this.login = login;
    this.password = password;
    this.email = email;
    this.anotherPassword = newPassword;
  }

  public UserDto(User user) {
    this.login = user.getLogin();
    this.password = user.getPassword();
    this.email = user.getEmail();
    this.anotherPassword = user.getPassword();
  }

  public String getLogin() {
    return this.login;
  }

  public String getPassword() {
    return this.password;
  }

  public String getEmail() {
    return this.email;
  }

  public String getAnotherPassword() {
    return this.anotherPassword;
  }
}
