package com.lazydev.user.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
public class UserDto {
  @Getter
  private String login;
  @Getter
  private String password;
  @Getter
  private String email;
  @Getter
  private String anotherPassword;

  // @Getter
  // private Boolean notify;

  public UserDto(User user) {
    this.login = user.getLogin();
    this.password = user.getPassword();
    this.email = user.getEmail();
    this.anotherPassword = user.getPassword();
    // this.notify = user.getNotify();
  }
}
