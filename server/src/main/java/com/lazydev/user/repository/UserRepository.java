package com.lazydev.user.repository;

import com.lazydev.user.model.User;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
  public Optional<User> findOneByLoginIgnoreCase(String login);
}
