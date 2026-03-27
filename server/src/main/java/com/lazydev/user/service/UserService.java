package com.lazydev.user.service;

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
  private final UserPasswordService userPasswordService;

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
  public User updateUser(Long userId, String login, String password, String email,
      String newPassword /* , Boolean notify */) {
    User user = userRepository.findById(userId)
        .orElseThrow(() -> new LoginNotFoundException(String.valueOf(userId)));
    if (!userPasswordService.matches(user, password)) {
      log.warn("User update rejected: userId={}, reason=invalid-current-password", userId);
      throw new LoginPasswordFailedException();
    }
    userPasswordService.upgradeLegacyPassword(user, password);
    if (StringUtils.hasText(login)
        && !user.getLogin().equalsIgnoreCase(login.trim())) {
      String normalizedLogin = login.trim();
      userRepository.findOneByLoginIgnoreCase(normalizedLogin)
          .filter(existing -> !Objects.equals(existing.getId(), userId))
          .ifPresent(existing -> {
            throw new ValidationException(
                String.format("User '%s' already exists", normalizedLogin));
          });
      user.setLogin(normalizedLogin);
    }
    if (StringUtils.hasText(newPassword)) {
      user.setPassword(userPasswordService.hash(newPassword));
    }
    if (StringUtils.hasText(email)) {
      user.setEmail(email.trim());
    }
    // user.setNotify(notify);
    validatorUtil.validate(user);
    userRepository.save(user);
    log.info("User updated: login={}, email={}", user.getLogin(), user.getEmail());
    return user;
  }

  @Transactional
  public User findByLoginPassword(String login, String password) {
    Optional<User> userOptional = userRepository.findOneByLoginIgnoreCase(login);
    if (userOptional.isEmpty() || !userPasswordService.matches(userOptional.get(), password)) {
      log.warn("User login failed: login={}", login);
      throw new LoginPasswordFailedException();
    }
    User user = userOptional.get();
    if (userPasswordService.upgradeLegacyPassword(user, password)) {
      userRepository.save(user);
    }
    log.info("User login succeeded: login={}", login);
    return user;
  }

  @Transactional
  public User createUser(String login, String password, String email,
      String confirmPassword /* , Boolean notify */) {
    String normalizedLogin = login == null ? null : login.trim();
    String normalizedEmail = email == null ? null : email.trim();
    if (findByLogin(normalizedLogin).isPresent()) {
      throw new ValidationException(
          String.format("User '%s' already exists", normalizedLogin));
    }
    if (!Objects.equals(password, confirmPassword)) {
      throw new ValidationException("Passwords do not match");
    }
    final User user = new User(normalizedLogin, userPasswordService.hash(password),
        normalizedEmail /* , notify */);
    validatorUtil.validate(user);
    User saved = userRepository.save(user);
    log.info("User created: login={}, email={}", saved.getLogin(), saved.getEmail());
    return saved;
  }
}
