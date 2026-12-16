package com.mastercard.fdx.mock.oauth2.server.controller;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Smoke test: both branded-SPA entry points render the Thymeleaf {@code index}
 * template (which bootstraps the React app) with HTTP 200. Uses a standalone
 * MockMvc so the assertion does not depend on the full security context.
 */
class LoginPageControllerTest {

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new LoginPageController()).build();

    @Test
    void loginRendersSpaIndexView() throws Exception {
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"));
    }

    @Test
    void rootRendersSpaIndexView() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"));
    }
}
