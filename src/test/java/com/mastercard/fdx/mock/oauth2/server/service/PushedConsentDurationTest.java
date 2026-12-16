package com.mastercard.fdx.mock.oauth2.server.service;

import com.mastercard.fdx.mock.oauth2.server.par.PushAuthorizationRequestData;
import com.mastercard.fdx.mock.oauth2.server.par.PushAuthorizationRequestRepository;
import com.mastercard.fdx.mock.oauth2.server.utils.RemoteJWKSSetHelper;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PushedConsentDurationTest {
    @Test
    void signedAndOuterRarSurviveParStorageIncludingAbsentDefault() throws Exception {
        var key = new RSAKeyGenerator(2048).keyID("duration-unit").generate();
        var clients = mock(RegisteredClientRepository.class);
        var requests = mock(PushAuthorizationRequestRepository.class);
        var jwks = mock(RemoteJWKSSetHelper.class);
        RegisteredClient client = RegisteredClient.withId("id").clientId("client")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("http://localhost/callback")
                .clientSettings(ClientSettings.builder().jwkSetUrl("http://localhost/jwks").build()).build();
        when(clients.findByClientId("client")).thenReturn(client);
        when(jwks.getRemoteJWKSet(anyString())).thenReturn(new ImmutableJWKSet<>(new JWKSet(key.toPublicJWK())));
        var service = new PushedAuthorizationRequestService();
        ReflectionTestUtils.setField(service, "registeredClientRepository", clients);
        ReflectionTestUtils.setField(service, "pushAuthorizationRequestRepository", requests);
        ReflectionTestUtils.setField(service, "remoteJWKSSetHelper", jwks);
        for (boolean inClaims : new boolean[] {true, false}) {
            var detail = List.of(Map.of("type", "fdx_v1.0",
                    "consentRequest", Map.of("durationType", "PERSISTENT", "lookbackPeriod", 60)));
            var claims = new JWTClaimsSet.Builder().issuer("client").audience("http://localhost")
                    .expirationTime(new Date(System.currentTimeMillis() + 60000))
                    .claim("client_id", "client").claim("response_type", "code")
                    .claim("redirect_uri", "http://localhost/callback");
            if (inClaims) claims.claim("authorization_details", detail);
            var jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.PS256).keyID(key.getKeyID()).build(), claims.build());
            jwt.sign(new RSASSASigner(key));
            String body = "client_id=client&request=" + jwt.serialize();
            if (!inClaims) body += "&authorization_details=" + java.net.URLEncoder.encode(
                    new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(detail),
                    java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(service.processPAR(body).indicatesSuccess());
        }
        var captured = org.mockito.ArgumentCaptor.forClass(PushAuthorizationRequestData.class);
        verify(requests, times(2)).save(captured.capture());
        for (var request : captured.getAllValues()) {
            assertTrue(request.getAuthorizationDetails().startsWith("["));
            assertEquals("PERSISTENT", com.mastercard.fdx.mock.oauth2.server.consent.ConsentDurationRequest
                    .fromForm(request.getRequestParams()).durationType());
        }
    }

    @Test
    void invalidRarRejectedBeforeSavingOrDefaulting() {
        var requests = mock(PushAuthorizationRequestRepository.class);
        var service = new PushedAuthorizationRequestService();
        ReflectionTestUtils.setField(service, "pushAuthorizationRequestRepository", requests);
        String invalid = "[{\"type\":\"fdx_v1.0\",\"consentRequest\":{\"durationType\":\"invalid\"}}]";
        var response = service.processPAR("client_id=client&response_type=code&authorization_details="
                + java.net.URLEncoder.encode(invalid, java.nio.charset.StandardCharsets.UTF_8));
        assertFalse(response.indicatesSuccess());
        assertEquals("invalid_request", response.toErrorResponse().getErrorObject().getCode());
        verifyNoInteractions(requests);
    }
}
