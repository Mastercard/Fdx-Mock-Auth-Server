package com.mastercard.fdx.mock.oauth2.server.controller;

import com.mastercard.fdx.mock.oauth2.server.common.ErrorResponse;
import com.mastercard.fdx.mock.oauth2.server.consent.ConsentGrant;
import com.mastercard.fdx.mock.oauth2.server.consent.ConsentRevocationList;
import com.mastercard.fdx.mock.oauth2.server.consent.ConsentRevocationRequest;
import com.mastercard.fdx.mock.oauth2.server.exception.ConsentApiException;
import com.mastercard.fdx.mock.oauth2.server.exception.MockAuthServerControllerAdvice;
import com.mastercard.fdx.mock.oauth2.server.service.AuthorizationValidatorService;
import com.mastercard.fdx.mock.oauth2.server.service.ConsentService;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.proc.BadJOSEException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.text.ParseException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ConsentControllerTest {

    @Mock
    ConsentService consentService;

    @Mock
    AuthorizationValidatorService authorizationValidatorService;

    @InjectMocks
    ConsentController consentController;

    @Test
    void testValidRequest() throws ErrorResponse {
        when(consentService.getConsent(anyString())).thenReturn(new ConsentGrant());
        ResponseEntity<ConsentGrant> res = consentController.getConsent("BLAH", "Auth");
        assertEquals(HttpStatus.OK, res.getStatusCode());
    }

    @Test
    void testInvalidRequest() throws ErrorResponse {
        when(consentService.getConsent(anyString())).thenThrow(new SecurityException("Invalid auth token"));
        assertThrows(SecurityException.class, () -> consentController.getConsent("BLAH", "Auth"));
    }

    @Test
    void testValidRevokeConsent() throws ErrorResponse {
        doNothing().when(consentService).revokeConsent(anyString(), org.mockito.ArgumentMatchers.any());
        ResponseEntity<Void> res = consentController.revokeConsent("BLAH", "Auth", new ConsentRevocationRequest());
        assertEquals(HttpStatus.NO_CONTENT, res.getStatusCode());
    }

    @Test
    void testGetRevocation() throws ErrorResponse {
        when(consentService.getRevocation(anyString())).thenReturn(new ConsentRevocationList());
        ResponseEntity<ConsentRevocationList> res = consentController.getRevocation("BLAH", "Auth");
        assertEquals(HttpStatus.OK, res.getStatusCode());
    }

    @Test
    void testInValidRequest() throws ErrorResponse, BadJOSEException, ParseException, JOSEException,
            com.nimbusds.oauth2.sdk.ParseException {
        doThrow(ParseException.class).when(authorizationValidatorService).validateConsentAccess(anyString(), anyString());
        assertThrows(ConsentApiException.class, () -> consentController.getConsent("BLAH", "Auth"));
    }

    @Test
    void testInValidRevokeConsent() throws ErrorResponse, BadJOSEException, ParseException, JOSEException,
            com.nimbusds.oauth2.sdk.ParseException {
        doThrow(ParseException.class).when(authorizationValidatorService)
                .validateConsentAccess(anyString(), anyString(), org.mockito.ArgumentMatchers.eq(HttpStatus.FORBIDDEN));
        ConsentApiException ex = assertThrows(ConsentApiException.class,
                () -> consentController.revokeConsent("BLAH", "Auth", new ConsentRevocationRequest()));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
        assertEquals("603", ex.getCode());
    }

    @Test
    void wrongRecipientCannotReadConsentHistoryOrMutateConsent() throws Exception {
        doThrow(new ConsentApiException(HttpStatus.NOT_FOUND, "1107", "Data not found for request parameters"))
                .when(authorizationValidatorService).validateConsentAccess("Bearer other", "consent");
        doThrow(new ConsentApiException(HttpStatus.FORBIDDEN, "403", "Forbidden"))
                .when(authorizationValidatorService).validateConsentAccess("Bearer other", "consent", HttpStatus.FORBIDDEN);
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ConsentApiException.class,
                () -> consentController.getConsent("consent", "Bearer other")).getStatus());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ConsentApiException.class,
                () -> consentController.getRevocation("consent", "Bearer other")).getStatus());
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ConsentApiException.class,
                () -> consentController.revokeConsent("consent", "Bearer other", new ConsentRevocationRequest())).getStatus());
        verifyNoInteractions(consentService);
    }

    @Test
    void malformedRevocationJsonReturnsBadRequestFdxError() throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(consentController)
                .setControllerAdvice(new MockAuthServerControllerAdvice()).build();
        mvc.perform(put("/fdx/v6/consents/consent-1/revocation")
                        .header("Authorization", "Bearer test")
                        .contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("401"))
                .andExpect(jsonPath("$.message").value("A valid JSON revocation request is required"));
        verifyNoInteractions(consentService, authorizationValidatorService);
    }

    @Test
    void missingRevocationJsonReturnsBadRequestFdxError() throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(consentController)
                .setControllerAdvice(new MockAuthServerControllerAdvice()).build();
        mvc.perform(put("/fdx/v6/consents/consent-1/revocation")
                        .header("Authorization", "Bearer test")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("401"));
        verifyNoInteractions(consentService, authorizationValidatorService);
    }
}