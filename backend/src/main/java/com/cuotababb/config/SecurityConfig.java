package com.cuotababb.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.cuotababb.security.JwtService;

import jakarta.servlet.http.HttpServletResponse;

import com.cuotababb.security.JwtAuthenticationFilter;

@Configuration
public class SecurityConfig {
	
	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http,JwtService jwtService) throws Exception{
		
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
					)
			.exceptionHandling(ex -> ex.authenticationEntryPoint(
			        (request, response, authException) -> response.sendError(HttpServletResponse.SC_UNAUTHORIZED)))
			.addFilterBefore(new JwtAuthenticationFilter(jwtService), UsernamePasswordAuthenticationFilter.class) ;
		return http.build();
	}
	
	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}
