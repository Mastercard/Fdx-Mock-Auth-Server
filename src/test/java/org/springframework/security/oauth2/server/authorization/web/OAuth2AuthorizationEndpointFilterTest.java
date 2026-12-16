package org.springframework.security.oauth2.server.authorization.web;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;

import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies the FDX-customized authorization failure logging never writes
 * credential-bearing request parameters to the logs (MR !4 security finding,
 * parallel to {@link OAuth2TokenIntrospectionEndpointFilterTest}).
 */
class OAuth2AuthorizationEndpointFilterTest {

    private Logger logger;
    private ListAppender<ILoggingEvent> appender;

    @BeforeEach
    void attachAppender() {
        logger = (Logger) LoggerFactory.getLogger(OAuth2AuthorizationEndpointFilter.class);
        appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    void detach() {
        logger.detachAppender(appender);
        SecurityContextHolder.clearContext();
    }

    @Test
    void failedAuthorizationRedactsCredentialsAndCodeInLogs() throws Exception {
        AuthenticationManager manager = authentication -> {
            throw new OAuth2AuthenticationException(new OAuth2Error("invalid_request"));
        };
        OAuth2AuthorizationEndpointFilter filter = new OAuth2AuthorizationEndpointFilter(manager);

        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("demo-user", null));

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/oauth2/authorize");
        request.setServletPath("/oauth2/authorize");
        request.addParameter("response_type", "code");
        request.addParameter("client_id", "demo-client");
        request.addParameter("client_secret", "super-secret-client-secret");
        request.addParameter("client_assertion", "super-secret-assertion-jwt");
        request.addParameter("code", "super-secret-authorization-code");
        request.addParameter("token", "super-secret-token");

        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        String logs = appender.list.stream()
                .map(ILoggingEvent::getFormattedMessage)
                .collect(Collectors.joining("\n"));

        // Credentials and the authorization code must never appear verbatim.
        assertThat(logs).doesNotContain("super-secret-client-secret");
        assertThat(logs).doesNotContain("super-secret-assertion-jwt");
        assertThat(logs).doesNotContain("super-secret-authorization-code");
        assertThat(logs).doesNotContain("super-secret-token");
        // Sensitive keys are present but redacted.
        assertThat(logs).contains("Key:[client_secret]:[REDACTED]");
        assertThat(logs).contains("Key:[client_assertion]:[REDACTED]");
        assertThat(logs).contains("Key:[code]:[REDACTED]");
        assertThat(logs).contains("Key:[token]:[REDACTED]");
        // Non-sensitive identifiers remain for debugging; the query string is no longer dumped.
        assertThat(logs).contains("demo-client");
        assertThat(logs).doesNotContain("Request QueryParams");
    }
}
