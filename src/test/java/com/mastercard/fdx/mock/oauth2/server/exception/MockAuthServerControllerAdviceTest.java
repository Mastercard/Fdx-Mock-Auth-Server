package com.mastercard.fdx.mock.oauth2.server.exception;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mastercard.fdx.mock.oauth2.server.common.Error;
import com.mastercard.fdx.mock.oauth2.server.common.FdxError;
import jakarta.validation.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingRequestHeaderException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MockAuthServerControllerAdviceTest {

	@InjectMocks
	private MockAuthServerControllerAdvice mockAuthServerControllerAdvice;

	@Test
	void testHandleUnknownExceptions(){
		ResponseEntity<Error> res = mockAuthServerControllerAdvice.handleUnknownExceptions(null, new ApiException(HttpStatus.BAD_REQUEST, ""));
		assertNotNull(res);
		assertEquals(500, res.getStatusCode().value());
	}

	@Test
	void testHandleValidationExceptions(){
		ResponseEntity<Error> res = mockAuthServerControllerAdvice.handleValidationExceptions(null, new ValidationException(""));
		assertNotNull(res);
		assertEquals(404, res.getStatusCode().value());
	}

	@Test
	void testHandleSecurityException(){
		ResponseEntity<Error> res = mockAuthServerControllerAdvice.handleSecurityException(null, new SecurityException(""));
		assertNotNull(res);
		assertEquals(401, res.getStatusCode().value());
	}

	@Test
	void testConsentErrorsUseFdxErrorShapeAndStatus() {
		ResponseEntity<FdxError> res = mockAuthServerControllerAdvice.handleConsentApiException(
				null, new ConsentApiException(HttpStatus.CONFLICT, "CONFLICT", "Consent already revoked"));

		assertEquals(HttpStatus.CONFLICT, res.getStatusCode());
		assertEquals("CONFLICT", res.getBody().getCode());
		assertEquals("Consent already revoked", res.getBody().getMessage());
		JsonNode json = new ObjectMapper().valueToTree(res.getBody());
		assertEquals("CONFLICT", json.get("code").asText());
		assertEquals("Consent already revoked", json.get("message").asText());
		assertNull(json.get("debugMessage"));
	}

	@Test
	void testMissingAuthorizationReturnsUnauthorizedFdxError() {
		MissingRequestHeaderException ex = mock(MissingRequestHeaderException.class);
		when(ex.getHeaderName()).thenReturn("Authorization");
		when(ex.getStackTrace()).thenReturn(new StackTraceElement[0]);
		ResponseEntity<?> res = mockAuthServerControllerAdvice.handleMissingRequestHeaderException(
				null, ex);

		assertEquals(HttpStatus.UNAUTHORIZED, res.getStatusCode());
		assertEquals("UNAUTHORIZED", ((FdxError) res.getBody()).getCode());

		var consentRequest = new org.springframework.mock.web.MockHttpServletRequest("PUT",
				"/fdx/v6/consents/consent-1/revocation");
		ResponseEntity<?> consent = mockAuthServerControllerAdvice.handleMissingRequestHeaderException(
				consentRequest, ex);
		assertEquals(HttpStatus.UNAUTHORIZED, consent.getStatusCode());
		assertEquals("603", ((FdxError) consent.getBody()).getCode());
	}

}
