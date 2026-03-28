package com.lazydev.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lazydev.auth.service.AuthTokenService;
import com.lazydev.user.model.User;
import com.lazydev.user.model.UserResponseDto;
import com.lazydev.user.repository.LoginNotFoundException;
import com.lazydev.user.repository.UserRepository;
import com.lazydev.user.service.UserService;
import lombok.SneakyThrows;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class UserControllerTest {

  @Autowired
  private MockMvc mvc;

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private UserService userService;

  @Autowired
  private AuthTokenService authTokenService;

  @Autowired
  private ObjectMapper objectMapper;

  @Container
  private static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(
      DockerImageName
          .parse("harbor.zyzf.space/dockerhub/library/postgres:16-alpine")
          .asCompatibleSubstituteFor("postgres"));

  @DynamicPropertySource
  static void configureProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", postgres::getJdbcUrl);
    registry.add("spring.datasource.username", postgres::getUsername);
    registry.add("spring.datasource.password", postgres::getPassword);
    registry.add("spring.jpa.generate-ddl", () -> true);
    registry.add("auth.token.secret", () -> "test-auth-token-secret");
    registry.add("auth.user-password-legacy-secret", () -> "Uw9xxtLxgpDtFqDH");
  }

  private String bearerTokenFor(String login) {
    User user = userRepository.findOneByLoginIgnoreCase(login)
        .orElseGet(() -> userService.createUser(login, "password", "email@email.com", "password"));
    return "Bearer " + authTokenService.issueToken(user);
  }

  @SneakyThrows
  MvcResult requestCreateUser() {
    return mvc.perform(post("http://localhost:8080/user/create")
        .contentType(MediaType.APPLICATION_JSON)
        .accept(MediaType.APPLICATION_JSON).content(
            "{\"login\": \"login\", \"email\": \"email@email.com\", \"password\":"
                + " \"password\", \"anotherPassword\": \"password\", \"notify\": false}"))
        .andExpect(status().is2xxSuccessful()).andReturn();
  }

  @Test
  @SneakyThrows
  void createUser() {
    MvcResult result = requestCreateUser();
    User user = userRepository.findOneByLoginIgnoreCase("login")
        .orElseThrow(() -> new LoginNotFoundException("login"));

    assertThat(result.getResponse().getContentAsString())
        .isEqualTo(objectMapper.writeValueAsString(UserResponseDto.from(user)));
    assertThat(result.getResponse().getContentAsString()).doesNotContain("password");

    userRepository.deleteAll();
  }

  @Test
  @SneakyThrows
  void getAllUsers() {
    requestCreateUser();
    var result = mvc.perform(get("http://localhost:8080/user/")
        .header("Authorization", bearerTokenFor("login")))
        .andExpect(status().is2xxSuccessful()).andReturn();

    var users = userRepository.findAll();

    assertThat(users).isNotEmpty();
    assertThat(result.getResponse().getContentAsString())
        .isEqualTo(objectMapper.writeValueAsString(
            users.stream().map(UserResponseDto::from).toList()));
    assertThat(result.getResponse().getContentAsString()).doesNotContain("password");

    userRepository.deleteAll();
  }

  @Test
  @SneakyThrows
  void loginUser() {
    requestCreateUser();
    var result = mvc
        .perform(post("http://localhost:8080/user/login")
            .contentType(MediaType.APPLICATION_JSON)
            .accept(MediaType.APPLICATION_JSON)
            .content("{\"login\": \"login\", \"password\": \"password\"}"))
        .andExpect(status().is2xxSuccessful()).andReturn();

    JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());

    assertThat(response.path("user").path("login").asText()).isEqualTo("login");
    assertThat(response.path("user").path("email").asText()).isEqualTo("email@email.com");
    assertThat(response.path("user").has("password")).isFalse();
    assertThat(response.path("token").asText()).isNotBlank();
    assertThat(response.path("expiresAt").asText()).isNotBlank();

    userRepository.deleteAll();
  }

  @Test
  @SneakyThrows
  void updateUser() {
    requestCreateUser();
    var result = mvc.perform(put("http://localhost:8080/user/update")
        .header("Authorization", bearerTokenFor("login"))
        .contentType(MediaType.APPLICATION_JSON)
        .accept(MediaType.APPLICATION_JSON).content(
            "{\"login\": \"login\", \"email\": \"email@email.com1\", \"password\":"
                + " \"password\", \"anotherPassword\": \"password1\", \"notify\":"
                + " false}"))
        .andExpect(status().is2xxSuccessful()).andReturn();

    User user = userRepository.findOneByLoginIgnoreCase("login")
        .orElseThrow(() -> new LoginNotFoundException("login"));

    assertThat(result.getResponse().getContentAsString())
        .isEqualTo(objectMapper.writeValueAsString(UserResponseDto.from(user)));
    assertThat(user.getPassword()).startsWith("$2");
    assertThat(result.getResponse().getContentAsString()).doesNotContain("password");

    userRepository.deleteAll();
  }

  @Test
  @SneakyThrows
  void getUsersRequiresAuth() {
    requestCreateUser();
    mvc.perform(get("http://localhost:8080/user/"))
        .andExpect(status().isUnauthorized());

    userRepository.deleteAll();
  }
}
