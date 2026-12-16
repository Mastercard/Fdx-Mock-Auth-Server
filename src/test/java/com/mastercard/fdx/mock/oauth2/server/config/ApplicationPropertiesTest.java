package com.mastercard.fdx.mock.oauth2.server.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ApplicationPropertiesTest {

    @Test
    void gettersAndSetters() {
        ApplicationProperties p = new ApplicationProperties();
        p.setDriverClassName("org.h2.Driver");
        p.setJdbcUrl("jdbc:h2:mem:test");
        p.setUsernamePath("user/path");
        p.setPasswordPath("pass/path");
        p.setDialect("org.hibernate.dialect.H2Dialect");
        p.setConnectionTimeout(1000);
        p.setPrepStmtCacheSize(250);
        p.setPrepStmtCacheSqlLimit(2048);
        p.setIdleTimeout(30000);
        p.setUseServerPrepStmts(true);
        p.setCachePrepStmts(true);
        p.setRemoteJWKSetDefaultHttpConnectTimeout(5000);
        p.setRemoteJWKSetDefaultHttpReadTimeout(5000);
        p.setDhClientId("client-1");
        p.setDhClientSecret("secret");
        p.setAuthServerBaseUrl("http://localhost:8080");
        p.setAuthServerBaseSecureUrl("https://localhost:8443");
        p.setMockResServerBaseUrl("http://localhost:9090");
        p.setMockResServerUserUrl("http://localhost:9090/user");
        p.setConsentUri("http://localhost:8080/consent");
        p.setServerPort("8080");
        p.setResourceServerAuthCode("auth-code");
        p.setAuthServerJwksUriPath("/oauth2/jwks");

        assertEquals("org.h2.Driver", p.getDriverClassName());
        assertEquals("jdbc:h2:mem:test", p.getJdbcUrl());
        assertEquals("user/path", p.getUsernamePath());
        assertEquals("pass/path", p.getPasswordPath());
        assertEquals("org.hibernate.dialect.H2Dialect", p.getDialect());
        assertEquals(1000, p.getConnectionTimeout());
        assertEquals(250, p.getPrepStmtCacheSize());
        assertEquals(2048, p.getPrepStmtCacheSqlLimit());
        assertEquals(30000, p.getIdleTimeout());
        assertTrue(p.isUseServerPrepStmts());
        assertTrue(p.isCachePrepStmts());
        assertEquals(5000, p.getRemoteJWKSetDefaultHttpConnectTimeout());
        assertEquals(5000, p.getRemoteJWKSetDefaultHttpReadTimeout());
        assertEquals("client-1", p.getDhClientId());
        assertEquals("secret", p.getDhClientSecret());
        assertEquals("http://localhost:8080", p.getAuthServerBaseUrl());
        assertEquals("https://localhost:8443", p.getAuthServerBaseSecureUrl());
        assertEquals("http://localhost:9090", p.getMockResServerBaseUrl());
        assertEquals("http://localhost:9090/user", p.getMockResServerUserUrl());
        assertEquals("http://localhost:8080/consent", p.getConsentUri());
        assertEquals("8080", p.getServerPort());
        assertEquals("auth-code", p.getResourceServerAuthCode());
        assertEquals("/oauth2/jwks", p.getAuthServerJwksUriPath());
    }
}
