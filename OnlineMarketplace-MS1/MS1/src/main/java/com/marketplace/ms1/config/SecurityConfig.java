package com.marketplace.ms1.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(
            ServerHttpSecurity http) {

        return http
                .csrf(csrf -> csrf.disable())

                .authorizeExchange(exchanges -> exchanges

                        // Public endpoints
                        .pathMatchers(
                                "/login",
                                "/css/**",
                                "/js/**",
                                "/images/**"
                        ).permitAll()

                        // Dashboard: ADMIN, SELLER and CUSTOMER
                        .pathMatchers("/dashboard").authenticated()

                        // ADMIN can manage all sellers
                        .pathMatchers("/api/sellers/**").hasRole("ADMIN")
                        .pathMatchers("/sellers/**").hasRole("ADMIN")

                        // SELLER profile endpoints
                        .pathMatchers("/api/seller/profile/**").hasRole("SELLER")
                        .pathMatchers("/seller/profile/**").hasRole("SELLER")

                        // PRODUCTS (Role 2): any logged-in user can view, ADMIN or SELLER can change
                        .pathMatchers(HttpMethod.GET, "/api/products/**", "/products/**").authenticated()
                        .pathMatchers("/api/products/**", "/products/**").hasAnyRole("ADMIN", "SELLER")

                     // CUSTOMERS (Role 3): ADMIN manages customer profiles.
                        .pathMatchers("/api/customers/**").hasRole("ADMIN")
                        .pathMatchers("/customers/**").hasRole("ADMIN")

                        // ORDERS (Role 4): ADMIN manages orders; CUSTOMER accounts may place and view them
                        .pathMatchers("/api/orders/**", "/orders/**").hasAnyRole("ADMIN", "CUSTOMER")
                        
                        // All other requests require authentication
                        .anyExchange().authenticated()
                )

                .formLogin(form -> form
                        .loginPage("/login")
                        .authenticationSuccessHandler(
                                (webFilterExchange, authentication) -> {

                                    var response = webFilterExchange
                                            .getExchange()
                                            .getResponse();

                                    response.setStatusCode(
                                            org.springframework.http.HttpStatus.SEE_OTHER
                                    );

                                    response.getHeaders().setLocation(
                                            java.net.URI.create("/dashboard")
                                    );

                                    return response.setComplete();
                                }
                        )
                )

                // HTTP Basic login for service-to-service calls (MS2 -> MS1) and Postman.
                // Browsers still use the form login above.
                .httpBasic(Customizer.withDefaults())

                .logout(logout -> logout.logoutUrl("/logout"))

                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
