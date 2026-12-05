package com.prepwise.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

/**
 * Web security for the API: parent endpoints need a parent session held in a cookie.
 */
@Configuration(proxyBeanMethods = false)
class SecurityConfiguration {

	private static final String SIGN_IN_PROBLEM = "{\"status\":401,\"detail\":\"Sign in as a parent\"}";

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityContextRepository contexts) throws Exception {
		AuthenticationEntryPoint askToSignIn = (request, response, exception) -> writeSignInProblem(response);
		http.authorizeHttpRequests((requests) -> {
			requests.requestMatchers(HttpMethod.GET, "/api/csrf").permitAll();
			requests.requestMatchers(HttpMethod.POST, "/api/parent/sign-in", "/api/sign-out").permitAll();
			requests.requestMatchers("/actuator/health", "/actuator/health/**").permitAll();
			requests.requestMatchers("/error").permitAll();
			requests.requestMatchers("/api/**").hasRole("PARENT");
			requests.anyRequest().denyAll();
		});
		http.csrf((csrf) -> csrf.spa());
		http.securityContext((context) -> context.securityContextRepository(contexts));
		http.requestCache((cache) -> cache.disable());
		http.exceptionHandling((exceptions) -> exceptions.authenticationEntryPoint(askToSignIn));
		http.logout((logout) -> {
			logout.logoutUrl("/api/sign-out");
			logout.logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT));
			logout.invalidateHttpSession(true);
			logout.deleteCookies("JSESSIONID");
		});
		http.formLogin((formLogin) -> formLogin.disable());
		http.httpBasic((httpBasic) -> httpBasic.disable());
		return http.build();
	}

	@Bean
	SecurityContextRepository securityContextRepository() {
		return new HttpSessionSecurityContextRepository();
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return PasswordEncoderFactories.createDelegatingPasswordEncoder();
	}

	@Bean
	AuthenticationManager authenticationManager(UserDetailsService users, PasswordEncoder passwordEncoder) {
		DaoAuthenticationProvider provider = new DaoAuthenticationProvider(users);
		provider.setPasswordEncoder(passwordEncoder);
		return new ProviderManager(provider);
	}

	private static void writeSignInProblem(HttpServletResponse response) throws IOException {
		response.setStatus(HttpStatus.UNAUTHORIZED.value());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		response.getWriter().write(SIGN_IN_PROBLEM);
	}

}
