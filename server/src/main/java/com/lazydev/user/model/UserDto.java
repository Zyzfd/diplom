package com.lazydev.user.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
public class UserDto {
  @Getter
  private String login;
  @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
  @Getter
  private String password;
  @Getter
  private String email;
  @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
  @Getter
  private String anotherPassword;

  // @Getter
  // private Boolean notify;

  public UserDto(User user) {
    this.login = user.getLogin();
    this.email = user.getEmail();
    // this.notify = user.getNotify();
  }
}
