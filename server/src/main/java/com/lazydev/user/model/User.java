package com.lazydev.user.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Objects;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "users")
@NoArgsConstructor
@AllArgsConstructor
public class User {
  @Id
  @GeneratedValue(strategy = GenerationType.AUTO)
  @Getter
  private Long id;

  @Column(nullable = false, unique = true, length = 64)
  @NotBlank
  @Size(min = 3, max = 64)
  @Getter
  @Setter
  private String login;

  @Column(nullable = false, length = 64)
  @NotBlank
  @Size(min = 6, max = 64)
  @JsonIgnore
  @Getter
  @Setter
  private String password;

  @Column(nullable = false, length = 64)
  @NotBlank
  @Getter
  @Setter
  private String email;

  // @Column(nullable = false, length = 64)
  // @NotNull
  // @Getter
  // @Setter
  // private Boolean notify;

  public User(String login, String password) {
    this(login, password, "" /* , false */);
  }

  public User(String login, String password,
      String email /* , Boolean notify */) {
    this.login = login;
    this.password = password;
    this.email = email;
    // this.notify = notify;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o)
      return true;
    if (o == null || getClass() != o.getClass())
      return false;
    User user = (User) o;
    return Objects.equals(id, user.id) && Objects.equals(login, user.login)
        && Objects.equals(email, user.email);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, login, email);
  }
}
