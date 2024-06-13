package com.lazydev.user.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Objects;

@Entity
@Table(name = "users")
public class User {
  @Id
  @GeneratedValue(strategy = GenerationType.AUTO)
  private Long id;
  @Column(nullable = false, unique = true, length = 64)
  @NotBlank
  @Size(min = 3, max = 64)
  private String login;
  @Column(nullable = false, length = 64)
  @NotBlank
  @Size(min = 6, max = 64)
  private String password;
  @Column(nullable = false, length = 64)
  @NotBlank
  private String email;

  public User() {
  }

  public User(String login, String password) {
    this(login, password, "");
  }

  public User(String login, String password, String email) {
    this.login = login;
    this.password = password;
    this.email = email;
  }

  public Long getId() {
    return id;
  }

  public String getLogin() {
    return login;
  }

  public void setLogin(String login) {
    this.login = login;
  }

  public String getPassword() {
    return password;
  }

  public void setPassword(String password) {
    this.password = password;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o)
      return true;
    if (o == null || getClass() != o.getClass())
      return false;
    User user = (User) o;
    return Objects.equals(id, user.id) && Objects.equals(login, user.login) && Objects.equals(email, user.email);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, login, email);
  }
}
