package com.mastercard.fdx.mock.oauth2.server.model.request;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RecipientModelsTest {

    private RegistryReference sampleRegistry() {
        RegistryReference r = new RegistryReference();
        r.setRegisteredEntityName("Acme Bank");
        r.setRegisteredEntityId("ENT-123");
        r.setRegistry("GLEIF");
        return r;
    }

    private Intermediary sampleIntermediary() {
        Intermediary i = new Intermediary();
        i.setName("Aggregator");
        i.setDescription("desc");
        i.setUri("https://inter.example.com");
        i.setLogoUri("https://inter.example.com/logo.png");
        i.setContacts(List.of("ops@inter.example.com"));
        i.setRegistryReferences(List.of(sampleRegistry()));
        return i;
    }

    private RecipientApp sampleApp() {
        RecipientApp a = new RecipientApp();
        a.setClientName("Test Client");
        a.setDescription("A test recipient");
        a.setRedirectUris(Set.of("https://app.example.com/cb"));
        a.setLogoUri("https://app.example.com/logo.png");
        a.setClientUri("https://app.example.com");
        a.setContacts(List.of("dev@example.com"));
        a.setScope("openid fdx:accountbasic:read");
        a.setDurationType(List.of("TIME_BOUND"));
        a.setDurationPeriod(30);
        a.setLookbackPeriod(60);
        a.setRegistryReferences(List.of(sampleRegistry()));
        a.setIntermediaries(List.of(sampleIntermediary()));
        return a;
    }

    @Test
    void registryReference_gettersSettersEqualsHashCodeToString() {
        RegistryReference a = sampleRegistry();
        RegistryReference b = sampleRegistry();
        assertEquals("Acme Bank", a.getRegisteredEntityName());
        assertEquals("ENT-123", a.getRegisteredEntityId());
        assertEquals("GLEIF", a.getRegistry());
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotNull(a.toString());
        b.setRegistry("OTHER");
        assertNotEquals(a, b);
        assertNotEquals(a, null);
        assertNotEquals(a, "string");
        assertEquals(a, a);
    }

    @Test
    void intermediary_gettersSettersEqualsHashCodeToString() {
        Intermediary a = sampleIntermediary();
        Intermediary b = sampleIntermediary();
        assertEquals("Aggregator", a.getName());
        assertEquals("desc", a.getDescription());
        assertEquals("https://inter.example.com", a.getUri());
        assertEquals("https://inter.example.com/logo.png", a.getLogoUri());
        assertEquals(List.of("ops@inter.example.com"), a.getContacts());
        assertEquals(1, a.getRegistryReferences().size());
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotNull(a.toString());
        b.setName("Changed");
        assertNotEquals(a, b);
        assertNotEquals(a, null);
        assertEquals(a, a);
    }

    @Test
    void recipientApp_gettersSettersEqualsHashCodeToString() {
        RecipientApp a = sampleApp();
        RecipientApp b = sampleApp();
        assertEquals("Test Client", a.getClientName());
        assertEquals("A test recipient", a.getDescription());
        assertEquals(Set.of("https://app.example.com/cb"), a.getRedirectUris());
        assertEquals("https://app.example.com/logo.png", a.getLogoUri());
        assertEquals("https://app.example.com", a.getClientUri());
        assertEquals(List.of("dev@example.com"), a.getContacts());
        assertEquals("openid fdx:accountbasic:read", a.getScope());
        assertEquals(List.of("TIME_BOUND"), a.getDurationType());
        assertEquals(30, a.getDurationPeriod());
        assertEquals(60, a.getLookbackPeriod());
        assertEquals(1, a.getRegistryReferences().size());
        assertEquals(1, a.getIntermediaries().size());
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotNull(a.toString());
        b.setClientName("Other");
        assertNotEquals(a, b);
        assertNotEquals(a, null);
        assertNotEquals(a, new Object());
        assertEquals(a, a);
    }

    @Test
    void recipientApp_emptyObjectDefaults() {
        RecipientApp a = new RecipientApp();
        assertNull(a.getClientName());
        assertNull(a.getRedirectUris());
        assertNotNull(a.toString());
        assertEquals(new RecipientApp(), new RecipientApp());
    }
}
