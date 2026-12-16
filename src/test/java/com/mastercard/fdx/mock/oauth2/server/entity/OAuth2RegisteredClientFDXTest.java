package com.mastercard.fdx.mock.oauth2.server.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OAuth2RegisteredClientFDXTest {

    @Test
    void builderAndGetters() {
        OAuth2RegisteredClientFDX c = OAuth2RegisteredClientFDX.builder()
                .id("client-1")
                .clientUri("https://app.example.com")
                .contacts("dev@example.com")
                .description("desc")
                .durationType("TIME_BOUND")
                .durationPeriod("30")
                .lookbackPeriod("60")
                .logoUri("https://app.example.com/logo.png")
                .registryReferences("[]")
                .intermediaries("[]")
                .build();

        assertEquals("client-1", c.getId());
        assertEquals("https://app.example.com", c.getClientUri());
        assertEquals("dev@example.com", c.getContacts());
        assertEquals("desc", c.getDescription());
        assertEquals("TIME_BOUND", c.getDurationType());
        assertEquals("30", c.getDurationPeriod());
        assertEquals("60", c.getLookbackPeriod());
        assertEquals("https://app.example.com/logo.png", c.getLogoUri());
        assertEquals("[]", c.getRegistryReferences());
        assertEquals("[]", c.getIntermediaries());
        assertNotNull(c.toString());
    }

    @Test
    void noArgsConstructorAndSetters() {
        OAuth2RegisteredClientFDX c = new OAuth2RegisteredClientFDX();
        c.setId("id-2");
        c.setDurationType("PERSISTENT");
        c.setDurationPeriod(null);
        c.setLookbackPeriod("90");
        assertEquals("id-2", c.getId());
        assertEquals("PERSISTENT", c.getDurationType());
        assertNull(c.getDurationPeriod());
        assertEquals("90", c.getLookbackPeriod());
    }

    @Test
    void allArgsConstructor() {
        OAuth2RegisteredClientFDX c = new OAuth2RegisteredClientFDX(
                "id-3", "uri", "contacts", "desc", "ONE_TIME", "0",
                "0", "logo", "[]", "[]");
        assertEquals("id-3", c.getId());
        assertEquals("ONE_TIME", c.getDurationType());
        assertEquals("uri", c.getClientUri());
    }
}
