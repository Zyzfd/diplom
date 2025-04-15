package com.lazydev.user.repository;

import com.lazydev.user.model.User;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
  public Optional<User> findOneByLoginIgnoreCase(String login);

  // public List<User> findByNotify(Boolean notify);
}
