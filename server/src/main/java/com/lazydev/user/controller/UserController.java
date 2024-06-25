package com.lazydev.user.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lazydev.user.model.User;
import com.lazydev.user.model.UserDto;
import com.lazydev.user.model.UserLoginDto;
import com.lazydev.user.service.UserService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;

@RequestMapping("/user")
@RestController
@RequiredArgsConstructor
@Log4j2
public class UserController {
  private final UserService userService;

  @GetMapping("/")
  public List<User> getUsers() {
    log.debug("Return all users");
    return userService.getAllUsers();
  }

  @PostMapping("/login")
  public User userLogin(@RequestBody @Valid UserLoginDto login) {
    log.debug("Login user login: {}", login);
    return userService.findByLoginPassword(login.getLogin(), login.getPassword());
  }

  @PostMapping("/create")
  public User createUser(@RequestBody @Valid UserDto user) {
    log.debug("Create user: {}", user);
    return userService.createUser(user.getLogin(), user.getPassword(), user.getEmail(), user.getAnotherPassword(),
        user.getNotify());
  }

  @PutMapping("/update")
  public User updateUser(@RequestBody @Valid UserDto user) {
    log.debug("Update user: {}", user);
    return userService.updateUser(user.getLogin(), user.getPassword(), user.getEmail(), user.getAnotherPassword(),
        user.getNotify());
  }
}
