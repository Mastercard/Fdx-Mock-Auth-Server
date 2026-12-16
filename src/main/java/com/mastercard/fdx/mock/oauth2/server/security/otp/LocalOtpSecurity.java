package com.mastercard.fdx.mock.oauth2.server.security.otp;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Component;

@Component
@Profile("local")
public class LocalOtpSecurity {

    private final DemoOtpService otp;
    private final AuthenticationConfiguration authenticationConfiguration;

    public LocalOtpSecurity(DemoOtpService otp, AuthenticationConfiguration authenticationConfiguration) {
        this.otp = otp;
        this.authenticationConfiguration = authenticationConfiguration;
    }

    public void configure(HttpSecurity http) throws Exception {
        var repository = new HttpSessionSecurityContextRepository();
        var filter = new PasswordFilter(authenticationConfiguration.getAuthenticationManager(), otp, repository);
        filter.setSecurityContextRepository(repository);
        filter.setSessionAuthenticationStrategy(new ChangeSessionIdAuthenticationStrategy());
        filter.setAuthenticationSuccessHandler(new SavedRequestAwareAuthenticationSuccessHandler());
        filter.setAuthenticationFailureHandler(new SimpleUrlAuthenticationFailureHandler("/login?error"));
        // Calling csrf() again replaces the global csrf().disable() from
        // DefaultSecurityConfig.applySecurity() for this chain, re-enabling CSRF but
        // scoped to the OTP mutation endpoints only (POST /login/otp/**). All other
        // requests remain CSRF-exempt, preserving existing API behaviour.
        http.formLogin(form -> form.disable())
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(
                        new LoginUrlAuthenticationEntryPoint("/login")))
                .csrf(csrf -> csrf.requireCsrfProtectionMatcher(request ->
                        "POST".equals(request.getMethod())
                                && request.getServletPath().startsWith("/login/otp/")))
                .addFilterAt(filter, UsernamePasswordAuthenticationFilter.class);
    }

    private static class PasswordFilter extends UsernamePasswordAuthenticationFilter {
        private final DemoOtpService otp;
        private final HttpSessionSecurityContextRepository repository;

        PasswordFilter(AuthenticationManager manager, DemoOtpService otp,
                       HttpSessionSecurityContextRepository repository) {
            super(manager);
            this.otp = otp;
            this.repository = repository;
        }

        @Override
        public Authentication attemptAuthentication(HttpServletRequest request, HttpServletResponse response) {
            otp.clear(request.getSession(false));
            SecurityContextHolder.clearContext();
            repository.saveContext(SecurityContextHolder.createEmptyContext(), request, response);
            Authentication result = super.attemptAuthentication(request, response);
            if (!DemoOtpService.USERNAME.equals(result.getName())) {
                return result;
            }
            // Returning null here is the documented Spring Security contract for a
            // multi-stage authentication: AbstractAuthenticationProcessingFilter treats
            // a null result as "authentication not complete", so it does NOT persist the
            // SecurityContext or invoke the success handler. We rotate the session,
            // open the OTP challenge and redirect to /login/otp ourselves; the password
            // step alone therefore never yields an authenticated session for this user.
            new ChangeSessionIdAuthenticationStrategy().onAuthentication(result, request, response);
            otp.start(request.getSession());
            response.setStatus(HttpServletResponse.SC_FOUND);
            response.setHeader("Location", request.getContextPath() + "/login/otp");
            return null;
        }
    }
}
