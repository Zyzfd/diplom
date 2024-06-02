package com.lazydev;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.security.web.SecurityFilterChain;

import com.lazydev.user.service.UserService;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(securedEnabled = true)
public class SecurityConfiguration {
  private final Logger log = LoggerFactory.getLogger(SecurityConfiguration.class);
  private static final String LOGIN_URL = "/user/createUser";
  private final UserService userService;

  public SecurityConfiguration(UserService userService) {
    this.userService = userService;
    createAdminOnStartup();
  }

  private void createAdminOnStartup() {
    final String admin = "admin";
    if (userService.findByLogin(admin) == null) {
      log.info("Admin user successfully created");
      userService.createUser(admin, admin, "email@email.com");
    }
  }

  @Bean
  public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http.headers().frameOptions().sameOrigin().and()
        .cors().and()
        .csrf().disable()
        .authorizeHttpRequests()
        .requestMatchers(HttpMethod.POST, LOGIN_URL).permitAll()
        .anyRequest().authenticated()
        .and()
        .formLogin()
        .loginPage(LOGIN_URL).permitAll()
        .and()
        .logout().permitAll()
        .and()
        .exceptionHandling().accessDeniedPage("/login");
    http.formLogin().defaultSuccessUrl("/index", true);
    return http.userDetailsService(userService).build();
  }

  @Bean
  public WebSecurityCustomizer webSecurityCustomizer() {
    return (web) -> web.ignoring()
        .requestMatchers("/css/**")
        .requestMatchers("/js/**")
        .requestMatchers("/templates/**")
        .requestMatchers("/webjars/**");
  }
}
