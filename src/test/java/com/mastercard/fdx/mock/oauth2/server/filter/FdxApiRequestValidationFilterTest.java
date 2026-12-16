package com.mastercard.fdx.mock.oauth2.server.filter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FdxApiRequestValidationFilterTest {

    private final FdxApiRequestValidationFilter filter =
            new FdxApiRequestValidationFilter(new ObjectMapper());

    @Test
    void rejectsMissingInteractionId() throws Exception {
        MockHttpServletRequest request = request();
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertEquals(400, response.getStatus());
        assertNull(chain.getRequest());
        JsonNode body = new ObjectMapper().readTree(response.getContentAsString());
        assertEquals("401", body.get("code").asText());
    }

    @Test
    void rejectsMalformedInteractionId() throws Exception {
        MockHttpServletRequest request = request();
        request.addHeader("x-fapi-interaction-id", "not-a-uuid");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertEquals(400, response.getStatus());
        JsonNode body = new ObjectMapper().readTree(response.getContentAsString());
        assertEquals("401", body.get("code").asText());
    }

    @Test
    void echoesValidInteractionId() throws Exception {
        String interactionId = "c770aef3-6784-41f7-8e0e-ff5f97bddb3a";
        MockHttpServletRequest request = request();
        request.addHeader("x-fapi-interaction-id", interactionId);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertTrue(chain.getRequest() != null);
        assertEquals(interactionId, response.getHeader("x-fapi-interaction-id"));
    }

    @Test
    void nonConsentFdxPathsKeepTheirExistingInteractionIdErrorCode() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setServletPath("/fdx/v6/register");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertEquals(400, response.getStatus());
        assertEquals("INVALID_INTERACTION_ID",
                new ObjectMapper().readTree(response.getContentAsString()).get("code").asText());
    }

    private static MockHttpServletRequest request() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setServletPath("/fdx/v6/consents/test");
        return request;
    }
}
