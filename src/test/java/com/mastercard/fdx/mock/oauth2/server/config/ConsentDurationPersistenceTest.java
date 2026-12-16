package com.mastercard.fdx.mock.oauth2.server.config;

import com.mastercard.fdx.mock.oauth2.server.consent.CustomerConsent;
import com.mastercard.fdx.mock.oauth2.server.consent.CustomerConsentRepository;
import com.mastercard.fdx.mock.oauth2.server.repository.OAuth2RegisteredClientRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationCode;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2AuthorizationCodeRequestAuthenticationToken;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ConsentDurationPersistenceTest {
    private CustomerConsent save(String type, Integer period, boolean endDate) {
        AuthorizationServerConfig config = new AuthorizationServerConfig();
        CustomerConsentRepository consents = mock(CustomerConsentRepository.class);
        OAuth2AuthorizationService authorizations = mock(OAuth2AuthorizationService.class);
        ApplicationContext app = mock(ApplicationContext.class);
        when(app.getBean(OAuth2AuthorizationService.class)).thenReturn(authorizations);
        OAuth2RegisteredClientRepository clients = mock(OAuth2RegisteredClientRepository.class);
        when(clients.findById("client")).thenReturn(Optional.empty());
        ReflectionTestUtils.setField(config, "appCtx", app);
        ReflectionTestUtils.setField(config, "customerConsentRepository", consents);
        ReflectionTestUtils.setField(config, "fdxClientRepository", clients);
        String metadata = "[{\"type\":\"fdx_v1.0\",\"consentRequest\":{\"durationType\":\"" + type
                + "\",\"lookbackPeriod\":60" + (period == null ? "" : ",\"durationPeriod\":" + period) + "}}]";
        OAuth2AuthorizationRequest original = OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri("http://localhost/oauth2/authorize").clientId("client")
                .redirectUri("http://localhost/callback").scopes(Set.of("openid"))
                .additionalParameters(Map.of("authorization_details", metadata)).build();
        RegisteredClient client = RegisteredClient.withId("id").clientId("client")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE).redirectUri("http://localhost/callback")
                .scope("openid").build();
        var principal = new UsernamePasswordAuthenticationToken("user", "unused");
        var code = new OAuth2AuthorizationCode("code", Instant.now(), Instant.now().plusSeconds(60));
        var authorization = OAuth2Authorization.withRegisteredClient(client).principalName("user")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .attribute(OAuth2AuthorizationRequest.class.getName(), original).token(code).build();
        when(authorizations.findByToken(eq("code"), any())).thenReturn(authorization);
        var authenticated = new OAuth2AuthorizationCodeRequestAuthenticationToken("http://localhost/oauth2/authorize",
                "client", principal, code, "http://localhost/callback", "state", Set.of("openid"));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addParameter("consentId", "consent");
        request.addParameter("accountIds", "account");
        request.addParameter("client_id", "client");
        request.addParameter("durationType", "INVALID_MUTABLE_FORM_VALUE");
        if (endDate) request.addParameter("endDate", Long.toString(System.currentTimeMillis() + 365 * 86400000L));
        ReflectionTestUtils.invokeMethod(config, "saveCustomerConsentDetails", request, authenticated, authenticated);
        ArgumentCaptor<CustomerConsent> saved = ArgumentCaptor.forClass(CustomerConsent.class);
        verify(consents).save(saved.capture());
        return saved.getValue();
    }

    @Test
    void persistentUsesOriginatingRequestNotFormOrBoundedUiDate() {
        CustomerConsent saved = save("PERSISTENT", null, true);
        assertEquals("PERSISTENT", saved.getDurationType());
        assertNull(saved.getEndDate());
        assertNull(saved.getDurationPeriod());
        assertEquals(60, saved.getLookbackPeriod());
        assertNull(save("PERSISTENT", null, false).getEndDate());
    }

    @Test
    void timeBoundCannotExceedRequestedDays() {
        CustomerConsent saved = save("TIME_BOUND", 30, true);
        assertEquals("TIME_BOUND", saved.getDurationType());
        assertEquals(30, saved.getDurationPeriod());
        assertEquals(30 * 86400000L, saved.getEndDate().getTime() - saved.getCreatedDate().getTime());
    }

    @Test
    void oneTimeRetainsExistingFiveMinuteWindow() {
        CustomerConsent saved = save("ONE_TIME", null, true);
        assertEquals("ONE_TIME", saved.getDurationType());
        assertNull(saved.getDurationPeriod());
        assertEquals(300000L, saved.getEndDate().getTime() - saved.getCreatedDate().getTime());
    }
}
