package com.mastercard.fdx.mock.oauth2.server.security.otp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "aurora.datasource.jdbcUrl=jdbc:h2:mem:otp-integration;DB_CLOSE_DELAY=-1"
})
@ActiveProfiles("local")
@AutoConfigureMockMvc
class DemoOtpLoginIntegrationTest {
    private static final String CONTEXT = HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired DemoOtpService otp;
    @Autowired RegisteredClientRepository clients;

    private MockHttpSession login() throws Exception {
        var result = mvc.perform(post("/login").servletPath("/login")
                        .param("username", DemoOtpService.USERNAME).param("password", "password"))
                .andExpect(status().isFound()).andExpect(redirectedUrl("/login/otp")).andReturn();
        var session = (MockHttpSession) result.getRequest().getSession(false);
        assertNotNull(session);
        assertNull(session.getAttribute(CONTEXT));
        return session;
    }

    private JsonNode challenge(MockHttpSession session) throws Exception {
        return json.readTree(mvc.perform(get("/login/otp/challenge").servletPath("/login/otp/challenge")
                        .session(session)).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andReturn().getResponse().getContentAsString());
    }

    private MvcResult verify(MockHttpSession session, JsonNode view, String code) throws Exception {
        return mvc.perform(post("/login/otp/verify").servletPath("/login/otp/verify").session(session)
                .param(view.get("csrfParameter").asText(), view.get("csrfToken").asText()).param("code", code))
                .andExpect(status().isFound()).andReturn();
    }

    @Test
    void demoPasswordDoesNotAuthenticateAndOtpCompletesLoginWithSessionRotation() throws Exception {
        var session = login();
        var view = challenge(session);
        assertTrue(view.at("/challenge/code").asText().matches("[0-9]{6}"));
        String oldId = session.getId();
        assertEquals("/", verify(session, view, view.at("/challenge/code").asText()).getResponse().getRedirectedUrl());
        assertNotEquals(oldId, session.getId());
        var context = (SecurityContext) session.getAttribute(CONTEXT);
        assertTrue(context.getAuthentication().isAuthenticated());
        assertEquals(DemoOtpService.USERNAME, context.getAuthentication().getName());
        assertNull(context.getAuthentication().getCredentials());
        assertNull(otp.status(session));
    }

    @Test
    void pendingUserCannotReadConsentAccountsOrProtectedHome() throws Exception {
        var session = login();
        mvc.perform(get("/consent/accounts").servletPath("/consent/accounts").session(session))
                .andExpect(status().isFound()).andExpect(redirectedUrl("http://localhost/login"));
        mvc.perform(get("/").session(session))
                .andExpect(status().isFound());
        assertNull(session.getAttribute(CONTEXT));
    }

    @Test
    void incorrectCodeDoesNotAuthenticateAndExhaustionRequiresLogin() throws Exception {
        var session = login();
        var view = challenge(session);
        for (int i = 0; i < 4; i++) {
            assertEquals("/login/otp?error=incorrect", verify(session, view, "bad").getResponse().getRedirectedUrl());
            assertNull(session.getAttribute(CONTEXT));
        }
        assertEquals("/login?otp=restart", verify(session, view, "bad").getResponse().getRedirectedUrl());
        assertNull(otp.status(session));
    }

    @Test
    void challengeMutationsRequireCsrf() throws Exception {
        var session = login();
        for (String action : new String[] {"verify", "resend", "cancel"}) {
            mvc.perform(post("/login/otp/" + action).servletPath("/login/otp/" + action)
                    .session(session).param("code", otp.status(session).code())).andExpect(status().isForbidden());
        }
        assertNotNull(otp.status(session));
        assertNull(session.getAttribute(CONTEXT));
    }

    @Test
    void resendCooldownAndCancelAreExplicit() throws Exception {
        var session = login();
        var view = challenge(session);
        mvc.perform(post("/login/otp/resend").servletPath("/login/otp/resend").session(session)
                        .param(view.get("csrfParameter").asText(), view.get("csrfToken").asText()))
                .andExpect(status().isTooManyRequests()).andExpect(jsonPath("$.error").value("cooldown"));
        mvc.perform(post("/login/otp/cancel").servletPath("/login/otp/cancel").session(session)
                        .param(view.get("csrfParameter").asText(), view.get("csrfToken").asText()))
                .andExpect(redirectedUrl("/login"));
        mvc.perform(get("/login/otp/challenge").servletPath("/login/otp/challenge").session(session))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.error").value("restart"));
    }

    @Test
    void existingLocalUserRemainsPasswordOnly() throws Exception {
        var result = mvc.perform(post("/login").servletPath("/login")
                        .param("username", "fdxuser").param("password", "password"))
                .andExpect(redirectedUrl("/")).andReturn();
        var session = (MockHttpSession) result.getRequest().getSession(false);
        var context = (SecurityContext) session.getAttribute(CONTEXT);
        assertEquals("fdxuser", context.getAuthentication().getName());
        assertNull(otp.status(session));
    }

    @Test
    void badPasswordAndFreshLoginCannotReuseOldChallenge() throws Exception {
        var session = login();
        mvc.perform(post("/login").servletPath("/login").session(session)
                        .param("username", DemoOtpService.USERNAME).param("password", "wrong"))
                .andExpect(redirectedUrl("/login?error"));
        assertNull(otp.status(session));
        assertNull(session.getAttribute(CONTEXT));
    }

    @Test
    void differentSessionCannotAccessChallenge() throws Exception {
        login();
        mvc.perform(get("/login/otp/challenge").servletPath("/login/otp/challenge"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/login/otp").servletPath("/login/otp"))
                .andExpect(redirectedUrl("/login?otp=restart"));
    }

    @Test
    void originalAuthorizationRequestIsPreservedThroughOtp() throws Exception {
        var session = new MockHttpSession();
        var original = get("/oauth2/authorize").servletPath("/oauth2/authorize").session(session)
                .queryParam("client_id", "demo-client").queryParam("state", "original-state")
                .queryParam("code_challenge", "original-pkce").queryParam("code_challenge_method", "S256")
                .queryParam("response_type", "code").buildRequest(session.getServletContext());
        var cache = new HttpSessionRequestCache();
        cache.saveRequest(original, new org.springframework.mock.web.MockHttpServletResponse());
        String saved = cache.getRequest(original, new org.springframework.mock.web.MockHttpServletResponse())
                .getRedirectUrl();
        mvc.perform(post("/login").servletPath("/login").session(session)
                        .param("username", DemoOtpService.USERNAME).param("password", "password"))
                .andExpect(redirectedUrl("/login/otp"));
        var view = challenge(session);
        assertEquals(saved, verify(session, view, view.at("/challenge/code").asText()).getResponse().getRedirectedUrl());
        assertTrue(saved.contains("original-state"));
        assertTrue(saved.contains("original-pkce"));
    }

    @Test
    void actualOAuthChainRequiresOtpBeforeConsentAndResumesOriginalRequest() throws Exception {
        String clientId = "otp-client-" + java.util.UUID.randomUUID();
        clients.save(RegisteredClient.withId(clientId).clientId(clientId)
                .clientAuthenticationMethod(ClientAuthenticationMethod.NONE)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("http://localhost/callback")
                .scope("openid").scope("fdx:accountbasic:read")
                .clientSettings(ClientSettings.builder().requireProofKey(true)
                        .requireAuthorizationConsent(true).build()).build());
        var session = new MockHttpSession();
        var authorization = get("/oauth2/authorize").servletPath("/oauth2/authorize").session(session)
                .accept(org.springframework.http.MediaType.TEXT_HTML)
                .queryParam("client_id", clientId).queryParam("response_type", "code")
                .queryParam("redirect_uri", "http://localhost/callback")
                .queryParam("scope", "openid fdx:accountbasic:read").queryParam("state", "original-state")
                .queryParam("code_challenge", "abcdefghijklmnopqrstuvwxyz0123456789ABCDEFG")
                .queryParam("code_challenge_method", "S256");
        mvc.perform(authorization).andExpect(status().isFound())
                .andExpect(redirectedUrl("http://localhost/login"));
        mvc.perform(post("/login").servletPath("/login").session(session)
                        .param("username", DemoOtpService.USERNAME).param("password", "password"))
                .andExpect(redirectedUrl("/login/otp"));
        mvc.perform(authorization).andExpect(redirectedUrl("http://localhost/login"));
        assertNull(session.getAttribute(CONTEXT));
        var view = challenge(session);
        String target = verify(session, view, view.at("/challenge/code").asText())
                .getResponse().getRedirectedUrl();
        assertNotNull(target);
        assertTrue(target.contains("original-state"));
        assertTrue(target.contains("code_challenge="));
        var consentRedirect = mvc.perform(authorization).andExpect(status().isFound()).andReturn()
                .getResponse().getRedirectedUrl();
        assertNotNull(consentRedirect);
        assertTrue(consentRedirect.startsWith("http://localhost:8080/consent?"), consentRedirect);
        assertFalse(consentRedirect.contains("code="), consentRedirect);
    }
}
