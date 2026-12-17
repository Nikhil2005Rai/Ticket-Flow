package com.example.demo.common;

import com.example.demo.auth.JwtAuthenticationFilter;
import com.example.demo.auth.SessionCookie;
import com.example.demo.user.UserRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.session.NullAuthenticatedSessionStrategy;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Configuration
class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, SessionCookie session, UserRepository users,
			@Value("${app.cookie-secure}") boolean secure,
			@Qualifier("handlerExceptionResolver") HandlerExceptionResolver errors) throws Exception {
		var tokens = CookieCsrfTokenRepository.withHttpOnlyFalse();
		tokens.setCookieCustomizer(cookie -> cookie.secure(secure).sameSite("Lax").path("/"));

		return http
				.logout(AbstractHttpConfigurer::disable)
				.sessionManagement(config -> config.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.csrf(csrf -> csrf.csrfTokenRepository(tokens)
						// Restoring the JWT on each request must not clear the SPA's CSRF cookie.
						.sessionAuthenticationStrategy(new NullAuthenticatedSessionStrategy())
						.csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
						.requireCsrfProtectionMatcher(request -> !HttpMethod.GET.matches(request.getMethod())))
				.addFilterBefore(new JwtAuthenticationFilter(session, users, errors),
						UsernamePasswordAuthenticationFilter.class)
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(HttpMethod.GET, "/api/health").permitAll()
						.requestMatchers("/api/auth/**").permitAll()
						.anyRequest().authenticated())
				.exceptionHandling(config -> config
						.authenticationEntryPoint((request, response, ex) -> errors.resolveException(request, response, null, ex))
						.accessDeniedHandler((request, response, ex) -> errors.resolveException(request, response, null, ex)))
				.build();
	}
}
