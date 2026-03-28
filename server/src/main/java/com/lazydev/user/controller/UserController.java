package com.lazydev.user.controller;

import com.lazydev.auth.filter.AdminApiAuthFilter;
import com.lazydev.auth.model.AuthSessionDto;
import com.lazydev.auth.model.AuthenticatedUser;
import com.lazydev.auth.service.AuthTokenService;
import com.lazydev.user.model.User;
import com.lazydev.user.model.UserDto;
import com.lazydev.user.model.UserLoginDto;
import com.lazydev.user.model.UserResponseDto;
import com.lazydev.user.service.UserService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RestController;

@RequestMapping("/user")
@RestController
@RequiredArgsConstructor
@Log4j2
public class UserController {
  private final UserService userService;
  private final AuthTokenService authTokenService;

  @GetMapping("/")
  public List<UserResponseDto> getUsers() {
    log.debug("Return all users");
    return userService.getAllUsers().stream()
        .map(UserResponseDto::from)
        .toList();
  }

  @PostMapping("/login")
  public AuthSessionDto userLogin(@RequestBody @Valid UserLoginDto login) {
    log.debug("Login user login: {}", login);
    User user = userService.findByLoginPassword(login.getLogin(),
        login.getPassword());
    return authTokenService.issueSession(user);
  }

  @PostMapping("/create")
  public UserResponseDto createUser(@RequestBody @Valid UserDto user) {
    log.debug("Create user: {}", user);
    return UserResponseDto.from(userService.createUser(user.getLogin(), user.getPassword(),
        user.getEmail(), user.getAnotherPassword()));
  }

  @PutMapping("/update")
  public UserResponseDto updateUser(@RequestBody @Valid UserDto user,
      @RequestAttribute(AdminApiAuthFilter.AUTHENTICATED_USER_ATTRIBUTE)
      AuthenticatedUser authenticatedUser) {
    log.debug("Update user: {}", user);
    return UserResponseDto.from(userService.updateUser(authenticatedUser.id(),
        user.getLogin(), user.getPassword(),
        user.getEmail(), user.getAnotherPassword()));
  }
}
