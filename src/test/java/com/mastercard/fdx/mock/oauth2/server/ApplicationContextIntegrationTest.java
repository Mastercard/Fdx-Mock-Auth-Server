package com.mastercard.fdx.mock.oauth2.server;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Boots the full Spring application context so that the security, authorization
 * server, datasource and swagger configuration beans are instantiated and
 * counted by coverage.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("dev")
class ApplicationContextIntegrationTest {

    @Autowired
    private ApplicationContext context;

    @Test
    void contextLoads() {
        assertNotNull(context);
        assertTrue(context.getBeanDefinitionCount() > 0);
        assertNotNull(context.getBean(
                com.mastercard.fdx.mock.oauth2.server.config.AuthorizationServerConfig.class));
        assertNotNull(context.getBean(
                com.mastercard.fdx.mock.oauth2.server.config.DefaultSecurityConfig.class));
        assertNotNull(context.getBean(
                com.mastercard.fdx.mock.oauth2.server.config.H2DbConfig.class));
        assertTrue(context.getBeansOfType(
                com.mastercard.fdx.mock.oauth2.server.security.otp.DemoOtpService.class).isEmpty());
        assertTrue(context.getBeansOfType(
                com.mastercard.fdx.mock.oauth2.server.controller.DemoOtpController.class).isEmpty());
    }
}
