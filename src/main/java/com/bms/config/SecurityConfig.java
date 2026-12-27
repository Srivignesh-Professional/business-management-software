package com.bms.config;
import com.bms.auth.*;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

@Configuration
public class SecurityConfig {
  @Bean PasswordEncoder passwordEncoder(){ return new BCryptPasswordEncoder(); }
  @Bean SecurityFilterChain chain(HttpSecurity http, AppUserRepository repo, AuthService auth) throws Exception {
    http.authorizeHttpRequests(a -> a
        .requestMatchers("/login", "/error", "/css/**", "/js/**", "/fonts/**", "/img/**", "/favicon", "/actuator/health").permitAll()
        .requestMatchers("/super/**").hasRole("SUPERADMIN")
        .requestMatchers("/admin/**").hasRole("ADMIN")
        .requestMatchers("/me/**").hasRole("EMPLOYEE")
        .anyRequest().authenticated())
      .formLogin(f -> f.loginPage("/login").usernameParameter("loginId").defaultSuccessUrl("/", true).permitAll())
      .logout(l -> l.logoutSuccessUrl("/login?out").invalidateHttpSession(true))
      .headers(h -> h.contentSecurityPolicy(c -> c.policyDirectives("default-src 'self'; img-src 'self' data:; style-src 'self' 'unsafe-inline'; font-src 'self' data:; script-src 'self'; frame-ancestors 'none'")))
      .addFilterAfter(new StatusCheckFilter(repo, auth), AnonymousAuthenticationFilter.class);
    return http.build();   // CSRF stays on by default
  }
}
