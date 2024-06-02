package com.lazydev.user.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lazydev.user.model.User;
import com.lazydev.user.service.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/user")
public class UserController {
  private final UserService userService;

  public UserController(UserService userService) {
    this.userService = userService;
  }

  @PostMapping("/createUser")
  public User getUsers(@RequestBody @Valid User user) {
    return userService.createUser(user.getLogin(), user.getPassword(), user.getEmail());
  }
}
