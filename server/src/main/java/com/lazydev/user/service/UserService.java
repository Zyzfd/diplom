package com.lazydev.user.service;

import com.lazydev.PasswordEncoder;
import com.lazydev.user.model.User;
import com.lazydev.user.repository.LoginNotFoundException;
import com.lazydev.user.repository.LoginPasswordFailedException;
import com.lazydev.user.repository.UserRepository;
import com.lazydev.util.validation.ValidatorUtil;
import jakarta.transaction.Transactional;
import jakarta.validation.ValidationException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Log4j2
public class UserService {
  private final UserRepository userRepository;
  private final ValidatorUtil validatorUtil;

  @Transactional
  public List<User> getAllUsers() {
    return userRepository.findAll();
  }

  // @Transactional
  // public List<User> getUsersByNotify(Boolean notify) {
  // return userRepository.findByNotify(notify);
  // }

  @Transactional
  public Optional<User> findByLogin(String login) {
    return userRepository.findOneByLoginIgnoreCase(login);
  }

  @Transactional
  public User updateUser(String login, String password, String email,
      String newPassword /* , Boolean notify */) {
    User user = userRepository.findOneByLoginIgnoreCase(login)
        .orElseThrow(() -> new LoginNotFoundException(login));
    if (!Objects.equals(PasswordEncoder.decrypt(user.getPassword()),
        password)) {
      log.warn("User update rejected: login={}, reason=invalid-current-password", login);
      throw new LoginPasswordFailedException(login, password);
    }
    if (StringUtils.hasText(login)) {
      user.setLogin(login);
    }
    if (StringUtils.hasText(newPassword)) {
      user.setPassword(PasswordEncoder.encrypt(newPassword));
    }
    if (StringUtils.hasText(email)) {
      user.setEmail(email);
    }
    // user.setNotify(notify);
    validatorUtil.validate(user);
    userRepository.save(user);
    log.info("User updated: login={}, email={}", user.getLogin(), user.getEmail());
    return user;
  }

  @Transactional
  public User findByLoginPassword(String login, String password) {
    User user = userRepository.findOneByLoginIgnoreCase(login)
        .orElseThrow(() -> new LoginNotFoundException(login));
    if (Objects.equals(PasswordEncoder.decrypt(user.getPassword()), password)) {
      log.info("User login succeeded: login={}", login);
      return user;
    } else {
      log.warn("User login failed: login={}", login);
      throw new LoginPasswordFailedException(login, password);
    }
  }

  @Transactional
  public User createUser(String login, String password, String email,
      String confirmPassword /* , Boolean notify */) {
    if (findByLogin(login).isPresent()) {
      throw new ValidationException(
          String.format("User '%s' already exists", login));
    }
    if (!Objects.equals(password, confirmPassword)) {
      throw new LoginPasswordFailedException(login, password);
    }
    final User user = new User(login, PasswordEncoder.encrypt(password),
        email /* , notify */);
    validatorUtil.validate(user);
    User saved = userRepository.save(user);
    log.info("User created: login={}, email={}", saved.getLogin(), saved.getEmail());
    return saved;
  }
}
