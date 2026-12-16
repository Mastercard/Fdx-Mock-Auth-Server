package com.mastercard.fdx.mock.oauth2.server.filter;

import com.mastercard.fdx.mock.oauth2.server.common.ApplicationConstant;
import com.mastercard.fdx.mock.oauth2.server.par.PushAuthorizationRequestData;
import com.mastercard.fdx.mock.oauth2.server.par.PushAuthorizationRequestRepository;
import com.mastercard.fdx.mock.oauth2.server.utils.PushAuthorizationRequestTestUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.stubbing.Answer;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Timestamp;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(MockitoExtension.class)
class PARInjectAuthorizeParamsFilterTest {

    @Mock
    PushAuthorizationRequestRepository parRepo;

    @InjectMocks
    PARInjectAuthorizeParamsFilter filter;

    @Test
    void testFilter_InvalidRequestUri() {
        HttpServletRequest request = generatePARAuthorizeRequest("CLIENT_ID", "REQUEST_URI");

        HttpServletResponse response = Mockito.mock(HttpServletResponse.class);
        FilterChain filterChain = Mockito.mock(FilterChain.class);

        OAuth2AuthorizationException ex = assertThrows(
                OAuth2AuthorizationException.class,
                () -> filter.doFilterInternal(request, response, filterChain));
        assertEquals("[INVALID_REQUEST_URI] Provided RequestUri: [REQUEST_URI] was not found.", ex.getMessage());
    }

    @Test
    void testFilter_ExpiredRequestUri() {
        HttpServletRequest request = generatePARAuthorizeRequest("CLIENT_ID", "REQUEST_URI");

        HttpServletResponse response = Mockito.mock(HttpServletResponse.class);
        FilterChain filterChain = Mockito.mock(FilterChain.class);
        //Mockito.doNothing().when(filterChain).doFilter(Mockito.any(), Mockito.any());

        PushAuthorizationRequestData parData = new PushAuthorizationRequestData(
                "REQUEST_URI", 90, new Timestamp(System.currentTimeMillis() - 500), "PARAM1=VAL1", "auth");
        Mockito.when(parRepo.findByRequestUri(Mockito.anyString())).thenReturn(parData);

        OAuth2AuthorizationException ex = assertThrows(
                OAuth2AuthorizationException.class,
                () -> filter.doFilterInternal(request, response, filterChain));
        assertEquals("[EXPIRED_PAR_REQUEST] Provided requestUri has expired.", ex.getMessage());
    }

    @Test
    void testFilter_ValidRequestUri() throws ServletException, IOException {
        HttpServletRequest request = generatePARAuthorizeRequest("CLIENT_ID", "REQUEST_URI");

        HttpServletResponse response = Mockito.mock(HttpServletResponse.class);
        FilterChain filterChain = Mockito.mock(FilterChain.class);
        Mockito.doNothing().when(filterChain).doFilter(Mockito.any(), Mockito.any());

        PushAuthorizationRequestData parData = new PushAuthorizationRequestData(
                "REQUEST_URI",
                90,
                new Timestamp(System.currentTimeMillis() + 90000),
                PushAuthorizationRequestTestUtils.generateValidPARPostData(),
                "auth");
        Mockito.when(parRepo.findByRequestUri(Mockito.anyString())).thenReturn(parData);

        filter.doFilterInternal(request, response, filterChain);
        Mockito.verify(filterChain, Mockito.times(1)).doFilter(Mockito.any(), Mockito.any());
    }

    @Test
    void storedOuterRarInjectedEvenWhenRequestObjectOmitsIt() throws Exception {
        HttpServletRequest request = generatePARAuthorizeRequest("CLIENT_ID", "REQUEST_URI");
        HttpServletResponse response = Mockito.mock(HttpServletResponse.class);
        FilterChain chain = Mockito.mock(FilterChain.class);
        String details = "[{\"type\":\"fdx_v1.0\",\"consentRequest\":{\"durationType\":\"PERSISTENT\",\"lookbackPeriod\":60}}]";
        PushAuthorizationRequestData data = new PushAuthorizationRequestData(90,
                PushAuthorizationRequestTestUtils.generateValidPARPostData() + "&authorization_details="
                        + java.net.URLEncoder.encode(details, java.nio.charset.StandardCharsets.UTF_8));
        Mockito.when(parRepo.findByRequestUri("REQUEST_URI")).thenReturn(data);
        filter.doFilterInternal(request, response, chain);
        var forwarded = org.mockito.ArgumentCaptor.forClass(jakarta.servlet.ServletRequest.class);
        Mockito.verify(chain).doFilter(forwarded.capture(), Mockito.any());
        assertEquals("PERSISTENT", com.mastercard.fdx.mock.oauth2.server.consent.ConsentDurationRequest
                .from(java.util.Map.of("authorization_details",
                        forwarded.getValue().getParameter("authorization_details"))).durationType());
    }

    private HttpServletRequest generatePARAuthorizeRequest(String clientId, String requestUri) {
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        Mockito.when(request.getServletPath()).thenReturn(ApplicationConstant.DEFAULT_AUTHORIZATION_ENDPOINT_URI);
        Mockito.when(request.getMethod()).thenReturn("GET");

        String[] clientIds = {clientId};
        String[] requestUris = {requestUri};
        Map<String, String[]> paramMap = Map.of(
                OAuth2ParameterNames.CLIENT_ID, clientIds,
                ApplicationConstant.OAUTH2_PARAM_REQUEST_URI, requestUris);
        Mockito.when(request.getParameterMap()).thenReturn(paramMap);
        return request;
    }
}
