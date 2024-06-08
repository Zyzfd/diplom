package com.lazydev.user.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lazydev.user.model.User;
import com.lazydev.user.model.UserLoginDto;
import com.lazydev.user.service.UserService;

import jakarta.validation.Valid;

@RequestMapping("/user")
@RestController
public class UserController {
  private final UserService userService;

  public UserController(UserService userService) {
    this.userService = userService;
  }

  @GetMapping("/")
  public List<User> getUsers() {
    return userService.getAllUsers();
  }

  @PostMapping("/login")
  public String userLogin(@RequestBody @Valid UserLoginDto login) {
    return userService.findByLoginPassword(login.getLogin(), login.getPassword());
  }

  @PostMapping("/createUser")
  public User createUser(@RequestBody @Valid User user) {
    return userService.createUser(user.getLogin(), user.getPassword(), user.getEmail());
  }
}
