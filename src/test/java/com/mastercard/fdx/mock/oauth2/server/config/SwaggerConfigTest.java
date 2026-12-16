package com.mastercard.fdx.mock.oauth2.server.config;

import io.swagger.v3.oas.models.OpenAPI;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SwaggerConfigTest {

    @Test
    void springOpenAPI_isConfigured() {
        OpenAPI api = new SwaggerConfig().springOpenAPI();
        assertNotNull(api);
        assertNotNull(api.getInfo());
        assertEquals("Welcome to FDX Mock Authorization Server!", api.getInfo().getTitle());
        assertEquals("v1.0.0", api.getInfo().getVersion());
        assertEquals("Apache 2.0", api.getInfo().getLicense().getName());
        assertEquals("https://www.apache.org/licenses/LICENSE-2.0", api.getInfo().getLicense().getUrl());
        assertNotNull(api.getServers());
        assertEquals(1, api.getServers().size());
        assertNotNull(api.getComponents().getSecuritySchemes().get("apiKey"));
        assertFalse(api.getSecurity().isEmpty());
    }
}
