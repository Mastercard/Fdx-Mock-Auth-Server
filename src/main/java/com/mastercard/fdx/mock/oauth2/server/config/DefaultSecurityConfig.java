package com.mastercard.fdx.mock.oauth2.server.config;

import static com.mastercard.fdx.mock.oauth2.server.common.ApplicationConstant.DEFAULT_TOKEN_REVOCATION_ENDPOINT_URI;
import static com.mastercard.fdx.mock.oauth2.server.common.ApplicationConstant.OAUTH2_INTROSPECT_URI;
import static com.mastercard.fdx.mock.oauth2.server.common.ApplicationConstant.OAUTH2_PAR_URI;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.authentication.AuthenticationEventPublisher;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

import com.mastercard.fdx.mock.oauth2.server.filter.FdxApiRequestValidationFilter;
import com.mastercard.fdx.mock.oauth2.server.security.user.FdxUserDetailsManager;
import com.mastercard.fdx.mock.oauth2.server.security.otp.LocalOtpSecurity;

import lombok.extern.slf4j.Slf4j;

@Configuration
@EnableWebSecurity
@Slf4j
public class DefaultSecurityConfig {

    @Bean
    SecurityFilterChain localSecurityFilterChain(HttpSecurity http, FdxApiRequestValidationFilter fdxApiRequestValidationFilter,
            ObjectProvider<LocalOtpSecurity> otpSecurity) throws Exception {
        allowH2(http); //Since, using H2 as database.
        // Present only under the local profile (see LocalOtpSecurity @Profile). When
        // present it re-applies CSRF protection scoped to the /login/otp/** POSTs,
        // overriding the global csrf().disable() in applySecurity() for those paths only.
        LocalOtpSecurity otp = otpSecurity.getIfAvailable();
        applySecurity(http, fdxApiRequestValidationFilter, otp != null);
        if (otp != null) {
            otp.configure(http);
        }
        return http.build();
    }

    /**
     * Below method configs which endpoints doesn't require formLogin.
     * @param http
     * @throws Exception
     */
    private static void applySecurity(HttpSecurity http, FdxApiRequestValidationFilter fdxApiRequestValidationFilter,
                                     boolean localOtp) throws Exception {

        http
            .authorizeRequests(authorizeRequests -> {
                if (localOtp) {
                    authorizeRequests.requestMatchers("/login/otp", "/login/otp/**").permitAll();
                }
                authorizeRequests
                    .requestMatchers("/health", "/startupStatus", "/shutdown", "/client/register", "/client/register/**", "/swagger-ui/index.html", "/v3/api-docs",
                            "/callback", "/callback/requests",
                            OAUTH2_PAR_URI, DEFAULT_TOKEN_REVOCATION_ENDPOINT_URI, "/error", "/favicon.ico",
                            OAUTH2_INTROSPECT_URI,"/introspect",
                            // Branded login page + its static assets must be reachable while unauthenticated.
                            "/login", "/assets/**", "/manifest.json", "/robots.txt", "/logo192.png", "/logo512.png",
                            "/connect/register","/connect/register/**", "/add-accounts", "/fdx/v6/register", "/fdx/v6/register/**", "/fdx/v6/**").permitAll()
                    .anyRequest().authenticated();
            })
                // CSRF is intentionally disabled: this is a mock/sandbox auth server (see the
                // README "Disclaimer / Scope"), and the OAuth2 authorization-code flow it drives
                // is protected by the per-request `state` parameter and PKCE
                // (code_challenge / code_verifier) rather than session CSRF tokens. The login and
                // consent form POSTs are bound to that server-side authorization request. The
                // local OTP demo re-enables CSRF for its own challenge mutations. Not for
                // production use.
                .csrf((csrf) -> csrf.disable())
                .addFilterBefore(fdxApiRequestValidationFilter, AuthorizationFilter.class)
                .formLogin(form -> form.loginPage("/login").permitAll())
                .headers((headers) ->
                        headers.httpStrictTransportSecurity(hstsConfig -> hstsConfig.maxAgeInSeconds(31536000).includeSubDomains(true)));
    }

    /**
     * Below config allows h2 login after deployment. Since it is mock, access is enabled.
     * @param http
     * @throws Exception
     */
    private static void allowH2(HttpSecurity http) throws Exception {
        http.authorizeRequests()
                .requestMatchers("/h2/**")
                .permitAll()
                .and()
                .headers()
                .frameOptions()
                .sameOrigin();
    }

    @Bean
    public static PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }


    @Bean
    @Profile("!local")
    UserDetailsService fdxUsers() {
        return new FdxUserDetailsManager();
    }

    @Bean
    @Profile("local")
    UserDetailsService localUsers() {
        UserDetails user = User.withUsername("fdxuser")
                .password("password")
                .roles("USER")
                .passwordEncoder(new BCryptPasswordEncoder()::encode)
                .build();
        UserDetails otpUser = User.withUsername("fdxotpuser")
                .password(passwordEncoder().encode("password"))
                .roles("USER")
                .build();
        return new InMemoryUserDetailsManager(user, otpUser);
    }

    @Bean
    AuthenticationEventPublisher myPublisher() {
        return new AuthenticationEventPublisher() {

            @Override
            public void publishAuthenticationSuccess(Authentication authentication) {
                log.info("Authentication Success: " + authentication.getName());
            }

            @Override
            public void publishAuthenticationFailure(AuthenticationException ex, Authentication authentication) {
                log.error("Authentication Failure: " + ex.getLocalizedMessage(), ex);
            }
        };

    }

}
