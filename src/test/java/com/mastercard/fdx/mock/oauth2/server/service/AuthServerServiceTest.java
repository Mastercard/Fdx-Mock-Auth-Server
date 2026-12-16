package com.mastercard.fdx.mock.oauth2.server.service;

import com.github.openjson.JSONObject;
import com.mastercard.fdx.mock.oauth2.server.common.ErrorResponse;
import com.mastercard.fdx.mock.oauth2.server.config.ApplicationProperties;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthServerServiceTest {

    private HttpServer server;
    private AuthServerService service;

    @BeforeEach
    void setUp() throws Exception {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.start();
        int port = server.getAddress().getPort();

        ApplicationProperties props = new ApplicationProperties();
        ReflectionTestUtils.setField(props, "serverPort", String.valueOf(port));

        service = new AuthServerService();
        ReflectionTestUtils.setField(service, "appProps", props);
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private void stub(String path, int status, String body) {
        server.createContext(path, exchange -> {
            byte[] out = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, out.length == 0 ? -1 : out.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(out);
            }
        });
    }

    @Test
    void registerClientReturnsBody() {
        stub("/connect/register", 200, "{\"client_id\":\"abc\"}");
        ResponseEntity<String> response = service.registerClient(new JSONObject().put("a", "b"), "token");
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody().contains("abc"));
    }

    @Test
    void getAccessTokenReturnsToken() throws ErrorResponse {
        stub("/oauth2/token", 200, "{\"access_token\":\"my-token\"}");
        assertEquals("my-token", service.getAccessToken("client", "secret"));
    }

    @Test
    void getAccessTokenThrowsOnError() {
        stub("/oauth2/token", 401, "unauthorized");
        assertThrows(Exception.class, () -> service.getAccessToken("client", "secret"));
    }

    @Test
    void getClientReturnsBody() {
        stub("/connect/register", 200, "{\"client_id\":\"xyz\"}");
        ResponseEntity<String> response = service.getClient("xyz", "token");
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody().contains("xyz"));
    }

    @Test
    void getClientHandlesClientError() {
        stub("/connect/register", 404, "{\"error\":\"not_found\"}");
        ResponseEntity<String> response = service.getClient("missing", "token");
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertTrue(response.getBody().contains("not_found"));
    }
}
