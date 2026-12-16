package com.mastercard.fdx.mock.oauth2.server.customizer;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.server.authorization.oidc.OidcProviderConfiguration;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OidcProviderConfigurationCustomizerTest {

    @Test
    void accept_customizesEndpointsScopesAndAlgorithms() {
        String base = "https://auth.example.com";
        OidcProviderConfigurationCustomizer customizer = new OidcProviderConfigurationCustomizer(base);

        OidcProviderConfiguration.Builder builder = OidcProviderConfiguration.builder()
                .issuer(base)
                .authorizationEndpoint(base + "/oauth2/authorize")
                .jwkSetUrl(base + "/oauth2/jwks")
                .responseType("code")
                .subjectType("public");

        customizer.accept(builder);

        OidcProviderConfiguration config = builder.build();

        assertEquals(base + "/fdx/v6/register", config.getClientRegistrationEndpoint().toString());
        assertEquals(base + "/oauth2/v1/token", config.getTokenEndpoint().toString());
        assertNotNull(config.getTokenIntrospectionEndpoint());
        assertNotNull(config.getTokenRevocationEndpoint());

        List<String> idTokenAlgs = config.getIdTokenSigningAlgorithms();
        assertTrue(idTokenAlgs.contains("PS256"));
        assertEquals(1, idTokenAlgs.size());

        assertTrue(config.getScopes().contains("client.create"));
        assertTrue(config.getScopes().contains("client.read"));
    }
}
