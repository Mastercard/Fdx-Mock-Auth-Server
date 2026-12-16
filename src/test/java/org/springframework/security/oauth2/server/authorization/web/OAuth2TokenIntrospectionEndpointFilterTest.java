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
 * Verifies the FDX-customized introspection failure logging never writes
 * credential-bearing request parameters to the logs (MR !4 security finding).
 */
class OAuth2TokenIntrospectionEndpointFilterTest {

    private Logger logger;
    private ListAppender<ILoggingEvent> appender;

    @BeforeEach
    void attachAppender() {
        logger = (Logger) LoggerFactory.getLogger(OAuth2TokenIntrospectionEndpointFilter.class);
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
    void failedIntrospectionRedactsTokenAndClientCredentialsInLogs() throws Exception {
        AuthenticationManager manager = authentication -> {
            throw new OAuth2AuthenticationException(new OAuth2Error("invalid_token"));
        };
        OAuth2TokenIntrospectionEndpointFilter filter = new OAuth2TokenIntrospectionEndpointFilter(manager);

        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("demo-client", null));

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/oauth2/introspect");
        request.setServletPath("/oauth2/introspect");
        request.addParameter("token", "super-secret-access-token");
        request.addParameter("client_secret", "super-secret-client-secret");
        request.addParameter("client_assertion", "super-secret-assertion-jwt");
        request.addParameter("client_id", "demo-client");

        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        String logs = appender.list.stream()
                .map(ILoggingEvent::getFormattedMessage)
                .collect(Collectors.joining("\n"));

        // Credentials must never appear verbatim.
        assertThat(logs).doesNotContain("super-secret-access-token");
        assertThat(logs).doesNotContain("super-secret-client-secret");
        assertThat(logs).doesNotContain("super-secret-assertion-jwt");
        // Sensitive keys are present but redacted.
        assertThat(logs).contains("Key:[token]:[REDACTED]");
        assertThat(logs).contains("Key:[client_secret]:[REDACTED]");
        assertThat(logs).contains("Key:[client_assertion]:[REDACTED]");
        // Non-sensitive identifiers remain for debugging; the query string is no longer dumped.
        assertThat(logs).contains("demo-client");
        assertThat(logs).doesNotContain("Request QueryParams");
    }
}
