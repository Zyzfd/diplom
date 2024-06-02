package com.lazydev.user.repository;

import com.lazydev.user.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
  User findOneByLoginIgnoreCase(String login);
}
