package com.cuotababb.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
	
	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception{
		
		http
			.csrf(csrf->csrf.disable())
			.sessionManagement(session->session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.httpBasic(basic->basic.disable())
			.formLogin(form->form.disable())
			.authorizeHttpRequests(auth->
					auth
					.requestMatchers(HttpMethod.POST,
							"/api/v1/auth/login",
							"/api/v1/auth/register",
							"/api/v1/auth/refresh",
							"/api/v1/auth/logout").permitAll()
					.requestMatchers(HttpMethod.GET,
							"/api/v1/health").permitAll()
					.anyRequest().authenticated()
					);
		return http.build();
	}
	
	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}
