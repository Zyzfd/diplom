package com.lazydev.user.service;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.lazydev.user.model.User;
import com.lazydev.user.repository.UserRepository;
import com.lazydev.util.validation.ValidatorUtil;

import jakarta.validation.ValidationException;

@Service
public class UserService implements UserDetailsService {
  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final ValidatorUtil validatorUtil;

  public UserService(UserRepository userRepository,
      PasswordEncoder passwordEncoder,
      ValidatorUtil validatorUtil) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
    this.validatorUtil = validatorUtil;
  }

  public User findByLogin(String login) {
    return userRepository.findOneByLoginIgnoreCase(login);
  }

  public User createUser(String login, String password, String email) {
    if (findByLogin(login) != null) {
      throw new ValidationException(String.format("User '%s' already exists", login));
    }
    final User user = new User(login, passwordEncoder.encode(password), email);
    validatorUtil.validate(user);
    return userRepository.save(user);
  }

  @Override
  public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
    final User userEntity = findByLogin(username);
    if (userEntity == null) {
      throw new UsernameNotFoundException(username);
    }
    return new org.springframework.security.core.userdetails.User(
        userEntity.getLogin(), userEntity.getPassword(), null);
  }
}
