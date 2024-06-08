package com.lazydev.user.service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.lazydev.PasswordEncoder;
import com.lazydev.user.model.User;
import com.lazydev.user.repository.LoginNotFoundException;
import com.lazydev.user.repository.LoginPasswordFailedException;
import com.lazydev.user.repository.UserRepository;
import com.lazydev.util.validation.ValidatorUtil;

import jakarta.validation.ValidationException;

@Service
public class UserService {
  private final UserRepository userRepository;
  private final ValidatorUtil validatorUtil;

  public UserService(UserRepository userRepository,
      ValidatorUtil validatorUtil) {
    this.userRepository = userRepository;
    this.validatorUtil = validatorUtil;
  }

  public List<User> getAllUsers() {
    return userRepository.findAll();
  }

  public Optional<User> findByLogin(String login) {
    return userRepository.findOneByLoginIgnoreCase(login);

  }

  public String findByLoginPassword(String login, String password) {
    User user = userRepository.findOneByLoginIgnoreCase(login)
        .orElseThrow(() -> new LoginNotFoundException(login));
    if (Objects.equals(PasswordEncoder.decrypt(user.getPassword()), password)) {
      return user.getEmail();
    } else {
      throw new LoginPasswordFailedException(login, password);
    }
  }

  public User createUser(String login, String password, String email) {
    if (findByLogin(login).isPresent()) {
      throw new ValidationException(String.format("User '%s' already exists", login));
    }
    final User user = new User(login, PasswordEncoder.encrypt(password), email);
    validatorUtil.validate(user);
    return userRepository.save(user);
  }
}
