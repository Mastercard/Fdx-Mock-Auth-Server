package com.mastercard.fdx.mock.oauth2.server.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LocalOtpUserTest {
    @Test
    void existingLocalUserRemainsAvailable() {
        var users = new DefaultSecurityConfig().localUsers();
        assertEquals("fdxuser", users.loadUserByUsername("fdxuser").getUsername());
        assertTrue(DefaultSecurityConfig.passwordEncoder().matches("password",
                users.loadUserByUsername("fdxuser").getPassword()));
    }

    @Test
    void demoUserIsAvailableWithoutConfigurationWithBcrypt() {
        var users = new DefaultSecurityConfig().localUsers();
        assertNotNull(users.loadUserByUsername("fdxuser"));
        var demo = users.loadUserByUsername("fdxotpuser");
        assertNotEquals("password", demo.getPassword());
        assertTrue(DefaultSecurityConfig.passwordEncoder().matches("password", demo.getPassword()));
    }
}
