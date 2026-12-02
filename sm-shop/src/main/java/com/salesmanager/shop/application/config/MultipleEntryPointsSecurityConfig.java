package com.salesmanager.shop.application.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationEntryPoint;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;

import com.salesmanager.shop.admin.security.UserAuthenticationSuccessHandler;
import com.salesmanager.shop.store.controller.customer.facade.CustomerFacade;
import com.salesmanager.shop.store.security.AuthenticationTokenFilter;
import com.salesmanager.shop.store.security.ServicesAuthenticationSuccessHandler;
import com.salesmanager.shop.store.security.admin.JWTAdminAuthenticationProvider;
import com.salesmanager.shop.store.security.admin.JWTAdminServicesImpl;
import com.salesmanager.shop.store.security.customer.JWTCustomerAuthenticationProvider;
import com.salesmanager.shop.store.security.services.CredentialsService;
import com.salesmanager.shop.store.security.services.CredentialsServiceImpl;

/**
 * Main entry point for security - admin - customer - auth - private - services
 * Refactored for Spring Security 6 (Spring Boot 3.x)
 */
@Configuration
@EnableWebSecurity
public class MultipleEntryPointsSecurityConfig {

	private static final String API_VERSION = "/api/v*";

	@Bean
	public AuthenticationTokenFilter authenticationTokenFilter() {
		return new AuthenticationTokenFilter();
	}
	
	@Bean
	public CredentialsService credentialsService() {
		return new CredentialsServiceImpl();
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	public UserAuthenticationSuccessHandler userAuthenticationSuccessHandler() {
		return new UserAuthenticationSuccessHandler();
	}

	@Bean
	public ServicesAuthenticationSuccessHandler servicesAuthenticationSuccessHandler() {
		return new ServicesAuthenticationSuccessHandler();
	}

	@Bean
	public CustomerFacade customerFacade() {
		return new com.salesmanager.shop.store.controller.customer.facade.CustomerFacadeImpl();
	}

	@Bean
	public WebSecurityCustomizer webSecurityCustomizer() {
		return (web) -> web.ignoring().requestMatchers(
				"/",
				"/error",
				"/resources/**",
				"/static/**",
				"/services/public/**",
				"/swagger-ui.html",
				"/swagger-ui/**",
				"/v3/api-docs/**"
		);
	}

	@Bean(name = "jwtAdminAuthenticationManager")
	@Primary
	public AuthenticationManager jwtAdminAuthenticationManager(
			JWTAdminServicesImpl jwtUserDetailsService,
			PasswordEncoder passwordEncoder) {
		JWTAdminAuthenticationProvider provider = new JWTAdminAuthenticationProvider();
		provider.setUserDetailsService(jwtUserDetailsService);
		provider.setJwtAdminDetailsService(jwtUserDetailsService);
		provider.setPasswordEncoder(passwordEncoder);
		return new ProviderManager(java.util.Collections.singletonList(provider));
	}

	@Bean(name = {"jwtCustomerAuthenticationManager", "customerAuthenticationManager"})
	public AuthenticationManager jwtCustomerAuthenticationManager(
			@Qualifier("jwtCustomerDetailsService") UserDetailsService jwtCustomerDetailsService,
			PasswordEncoder passwordEncoder) {
		JWTCustomerAuthenticationProvider provider = new JWTCustomerAuthenticationProvider();
		provider.setUserDetailsService(jwtCustomerDetailsService);
		provider.setJwtCustomerDetailsService(jwtCustomerDetailsService);
		provider.setPasswordEncoder(passwordEncoder);
		return new ProviderManager(java.util.Collections.singletonList(provider));
	}

	/**
	 * shop / customer
	 */
	@Bean
	@Order(1)
	public SecurityFilterChain customerFilterChain(HttpSecurity http) throws Exception {
		http
			.securityMatcher("/shop/**")
			.csrf(csrf -> csrf.disable())
			.authorizeHttpRequests(auth -> auth
				.requestMatchers(
					"/shop/",
					"/shop/**",
					"/shop/customer/logon*",
					"/shop/customer/registration*",
					"/shop/customer/logout*",
					"/shop/customer/customLogon*",
					"/shop/customer/denied*"
				).permitAll()
				.requestMatchers("/shop/customer/**").hasRole("AUTH_CUSTOMER")
				.anyRequest().authenticated()
			)
			.httpBasic(basic -> basic.authenticationEntryPoint(shopAuthenticationEntryPoint()))
			.logout(logout -> logout
				.logoutUrl("/shop/customer/logout")
				.logoutSuccessUrl("/shop/")
				.invalidateHttpSession(true)
				.deleteCookies("JSESSIONID")
			)
			.exceptionHandling(exceptions -> exceptions.accessDeniedPage("/shop/"));

		return http.build();
	}

	@Bean
	public AuthenticationEntryPoint shopAuthenticationEntryPoint() {
		BasicAuthenticationEntryPoint entryPoint = new BasicAuthenticationEntryPoint();
		entryPoint.setRealmName("shop-realm");
		return entryPoint;
	}

	/**
	 * services api v0
	 */
	@Bean
	@Order(2)
	public SecurityFilterChain servicesApiFilterChain(HttpSecurity http, ServicesAuthenticationSuccessHandler servicesAuthenticationSuccessHandler) throws Exception {
		http
			.securityMatcher("/services/**")
			.csrf(csrf -> csrf.disable())
			.authorizeHttpRequests(auth -> auth
				.requestMatchers("/services/public/**").permitAll()
				.requestMatchers("/services/private/**").hasRole("AUTH")
				.anyRequest().authenticated()
			)
			.httpBasic(basic -> basic.authenticationEntryPoint(servicesAuthenticationEntryPoint()))
			.formLogin(form -> form.successHandler(servicesAuthenticationSuccessHandler));

		return http.build();
	}

	@Bean
	public AuthenticationEntryPoint servicesAuthenticationEntryPoint() {
		BasicAuthenticationEntryPoint entryPoint = new BasicAuthenticationEntryPoint();
		entryPoint.setRealmName("rest-customer-realm");
		return entryPoint;
	}

	/**
	 * api - private
	 */
	@Bean
	@Order(5)
	public SecurityFilterChain userApiFilterChain(HttpSecurity http, AuthenticationTokenFilter authenticationTokenFilter) throws Exception {
		http
			.securityMatcher(API_VERSION + "/private/**")
			.csrf(csrf -> csrf.disable())
			.authorizeHttpRequests(auth -> auth
				.requestMatchers(API_VERSION + "/private/login*", API_VERSION + "/private/refresh").permitAll()
				.requestMatchers(HttpMethod.OPTIONS, API_VERSION + "/private/**").permitAll()
				.requestMatchers(API_VERSION + "/private/**").hasRole("AUTH")
				.anyRequest().authenticated()
			)
			.httpBasic(basic -> basic.authenticationEntryPoint(apiAdminAuthenticationEntryPoint()))
			.addFilterAfter(authenticationTokenFilter, BasicAuthenticationFilter.class);

		return http.build();
	}

	@Bean
	public AuthenticationEntryPoint apiAdminAuthenticationEntryPoint() {
		BasicAuthenticationEntryPoint entryPoint = new BasicAuthenticationEntryPoint();
		entryPoint.setRealmName("api-admin-realm");
		return entryPoint;
	}

	/**
	 * customer api
	 */
	@Bean
	@Order(6)
	public SecurityFilterChain customerApiFilterChain(HttpSecurity http, AuthenticationTokenFilter authenticationTokenFilter) throws Exception {
		http
			.securityMatcher(API_VERSION + "/auth/**")
			.csrf(csrf -> csrf.disable())
			.authorizeHttpRequests(auth -> auth
				.requestMatchers(API_VERSION + "/auth/refresh", API_VERSION + "/auth/login", API_VERSION + "/auth/register").permitAll()
				.requestMatchers(HttpMethod.OPTIONS, API_VERSION + "/auth/**").permitAll()
				.requestMatchers(API_VERSION + "/auth/**").hasRole("AUTH_CUSTOMER")
				.anyRequest().authenticated()
			)
			.httpBasic(basic -> basic.authenticationEntryPoint(apiCustomerAuthenticationEntryPoint()))
			.addFilterAfter(authenticationTokenFilter, BasicAuthenticationFilter.class);

		return http.build();
	}

	@Bean
	public AuthenticationEntryPoint apiCustomerAuthenticationEntryPoint() {
		BasicAuthenticationEntryPoint entryPoint = new BasicAuthenticationEntryPoint();
		entryPoint.setRealmName("api-customer-realm");
		return entryPoint;
	}

}
