package com.mastercard.fdx.mock.oauth2.server.utils;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RequestWrapperTest {

    @Test
    void testRequestParamUpdate() {

        String[] aData = {"a1"};
        String[] bData = {"b1", "b2"};
        String[] cData = {"c1", "c2", "c3"};
        String[] xData = {"x1", "x2", "x3", "x4"};

        Map<String, String[]> stringMap = Map.of("a", aData, "b", bData, "c", cData);

        HttpServletRequest req = Mockito.mock(HttpServletRequest.class);
        Mockito.when(req.getParameterMap()).thenReturn(stringMap);

        // Confirm we have mock  that mimics the fact we CANNOT alter the MAP from getParameterMap()
        var map = req.getParameterMap();
        UnsupportedOperationException ex = assertThrows(UnsupportedOperationException.class, () -> map.put("x", xData));
        assertNotNull(ex);

        // Wrap it and confirm we have original values and can update / add params
        RequestWrapper reqWrap = new RequestWrapper(req);
        assertEquals(3, reqWrap.getParameterMap().size());
        assertArrayEquals(aData, reqWrap.getParameterMap().get("a"));
        assertArrayEquals(bData, reqWrap.getParameterMap().get("b"));
        assertArrayEquals(cData, reqWrap.getParameterMap().get("c"));

        reqWrap.getParameterMap().put("x", xData);
        assertEquals(4, reqWrap.getParameterMap().size());
        assertArrayEquals(xData, reqWrap.getParameterMap().get("x"));
    }

    @Test
    void getQueryStringReflectsInjectedParamsForGetRequests() {
        HttpServletRequest req = Mockito.mock(HttpServletRequest.class);
        Mockito.when(req.getMethod()).thenReturn("GET");
        Mockito.when(req.getParameterMap()).thenReturn(Map.of("request_uri", new String[]{"urn:par:1"}));
        Mockito.when(req.getQueryString()).thenReturn("request_uri=urn%3Apar%3A1");

        RequestWrapper reqWrap = new RequestWrapper(req);
        // Inject a non-standard parameter (as the authorize filters do for PAR authorization_details)
        reqWrap.getParameterMap().put("authorization_details",
                new String[]{"[{\"type\":\"fdx_v1.0\"}]"});

        String queryString = reqWrap.getQueryString();
        // Spring Authorization Server only keeps a parameter when its key is a substring of the
        // query string, so an injected parameter must be reflected here to survive downstream parsing.
        assertTrue(queryString.contains("authorization_details"));
        assertTrue(queryString.contains("request_uri"));
    }

    @Test
    void getQueryStringDefersToOriginalForNonGetRequests() {
        HttpServletRequest req = Mockito.mock(HttpServletRequest.class);
        Mockito.when(req.getMethod()).thenReturn("POST");
        Mockito.when(req.getParameterMap()).thenReturn(Map.of("grant_type", new String[]{"client_credentials"}));
        Mockito.when(req.getQueryString()).thenReturn(null);

        RequestWrapper reqWrap = new RequestWrapper(req);

        // POST form parameters must not leak into the query string, otherwise the token endpoint
        // would treat body parameters (e.g. grant_type) as query parameters and reject the request.
        assertNull(reqWrap.getQueryString());
    }

}
