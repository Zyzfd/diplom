package com.lazydev.user.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
public class UserLoginDto {
  @Getter
  private String login;
  @Getter
  private String password;
}
