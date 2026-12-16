package com.mastercard.fdx.mock.oauth2.server.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.assertFalse;
import com.mastercard.fdx.mock.oauth2.server.config.ApplicationProperties;
import com.mastercard.fdx.mock.oauth2.server.consent.ConsentGrant;
import com.mastercard.fdx.mock.oauth2.server.consent.ConsentRevocationList;
import com.mastercard.fdx.mock.oauth2.server.consent.ConsentRevocationRequest;
import com.mastercard.fdx.mock.oauth2.server.consent.CustomerConsent;
import com.mastercard.fdx.mock.oauth2.server.consent.CustomerConsentRepository;
import com.mastercard.fdx.mock.oauth2.server.exception.ConsentApiException;
import com.mastercard.fdx.mock.oauth2.server.entity.OAuth2RegisteredClientFDX;
import com.mastercard.fdx.mock.oauth2.server.repository.OAuth2RegisteredClientRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.core.AuthorizationGrantType;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConsentServiceTest {

	@Test
	void customerTokenIsBoundToConsentClientAndUser() throws Exception {
		CustomerConsent stored = new CustomerConsent();
		stored.setClientId("recipient");
		stored.setUserId("customer");
		when(customerConsentRepository.findByConsentId("consent")).thenReturn(stored);
		var claims = new com.nimbusds.jwt.JWTClaimsSet.Builder().subject("customer")
				.claim("client_id", "recipient").claim("fdxConsentId", "consent").build();
		assertDoesNotThrow(() -> consentService.authorizeConsent("consent", claims, "token"));
		for (var wrong : java.util.List.of(
				new com.nimbusds.jwt.JWTClaimsSet.Builder(claims).claim("client_id", "other").build(),
				new com.nimbusds.jwt.JWTClaimsSet.Builder(claims).subject("other").build(),
				new com.nimbusds.jwt.JWTClaimsSet.Builder(claims).claim("fdxConsentId", "other").build())) {
			assertEquals(org.springframework.http.HttpStatus.NOT_FOUND,
					assertThrows(ConsentApiException.class,
							() -> consentService.authorizeConsent("consent", wrong, "token")).getStatus());
			ConsentApiException forbidden = assertThrows(ConsentApiException.class,
					() -> consentService.authorizeConsent("consent", wrong, "token",
							org.springframework.http.HttpStatus.FORBIDDEN));
			assertEquals(org.springframework.http.HttpStatus.FORBIDDEN, forbidden.getStatus());
			assertEquals("403", forbidden.getCode());
		}
		ConsentApiException hidden = assertThrows(ConsentApiException.class, () -> consentService
				.authorizeConsent("consent", new com.nimbusds.jwt.JWTClaimsSet.Builder(claims)
						.claim("client_id", "other").build(), "token"));
		assertEquals("1107", hidden.getCode());
	}

	@Test
	void consentStatusIsLimitedToSpecValuesAndCarriesLinks() {
		long now = System.currentTimeMillis();
		java.sql.Timestamp future = new java.sql.Timestamp(now + 3_600_000);
		java.sql.Timestamp past = new java.sql.Timestamp(now - 3_600_000);
		for (var row : java.util.List.of(
				new Object[]{"ACTIVE", future, "ACTIVE"}, new Object[]{null, future, "ACTIVE"},
				new Object[]{"active", null, "ACTIVE"}, new Object[]{"ACTIVE", past, "EXPIRED"},
				new Object[]{"REVOKED", future, "REVOKED"}, new Object[]{"SUSPENDED", future, "REVOKED"})) {
			when(customerConsentRepository.findByConsentId("c1")).thenReturn(new CustomerConsent("c1", null,
					(java.sql.Timestamp) row[1], null, "user", null, (String) row[0]));
			ConsentGrant grant = consentService.getConsent("c1");
			assertEquals(row[2], grant.getStatus(), String.valueOf(row[0]));
			assertEquals("/fdx/v6/consents/c1", grant.getLinks().get(0).getHref());
			assertEquals("self", grant.getLinks().get(0).getRel());
			assertEquals("/fdx/v6/consents/c1/revocation", grant.getLinks().get(1).getHref());
			assertEquals("ACTIVE".equals(row[2]), grant.getLinks().stream()
					.anyMatch(link -> "PUT".equals(link.getAction())), "revoke link only while ACTIVE");
		}
	}

	@Test
	void expiredConsentCannotBeRevokedAndOtherReasonIsRequired() {
		when(customerConsentRepository.findByConsentId("expired")).thenReturn(new CustomerConsent("expired", null,
				new java.sql.Timestamp(System.currentTimeMillis() - 1000), null, "user", null, "ACTIVE"));
		ConsentApiException conflict = assertThrows(ConsentApiException.class,
				() -> consentService.revokeConsent("expired", new ConsentRevocationRequest()));
		assertEquals(org.springframework.http.HttpStatus.CONFLICT, conflict.getStatus());
		assertEquals("409", conflict.getCode());

		when(customerConsentRepository.findByConsentId("active")).thenReturn(new CustomerConsent("active", null,
				null, null, "user", null, "ACTIVE"));
		ConsentRevocationRequest other = new ConsentRevocationRequest();
		other.setReason("OTHER");
		other.setInitiator("INDIVIDUAL");
		ConsentApiException invalid = assertThrows(ConsentApiException.class,
				() -> consentService.revokeConsent("active", other));
		assertEquals(org.springframework.http.HttpStatus.BAD_REQUEST, invalid.getStatus());
		assertEquals("401", invalid.getCode());
		org.mockito.Mockito.verify(customerConsentRepository, org.mockito.Mockito.never())
				.updateRevocation(any(), any(), any(), any(), any(), any());

		assertEquals("1107", assertThrows(ConsentApiException.class,
				() -> consentService.getRevocation("unknown")).getCode());
	}

	@Test
	void signedCustomerTokenWithoutConsentDoesNotBecomeManagementToken() {
		var claims = new com.nimbusds.jwt.JWTClaimsSet.Builder().subject("customer")
				.claim("client_id", "recipient").build();
		assertEquals(org.springframework.http.HttpStatus.UNAUTHORIZED,
				assertThrows(ConsentApiException.class,
						() -> consentService.authorizeConsent("consent", claims, "token")).getStatus());
		org.mockito.Mockito.verifyNoInteractions(customerConsentRepository);
	}

	@Test
	void liveClientCredentialsCanOnlyManageOwnConsent() throws Exception {
		RegisteredClient client = RegisteredClient.withId("row").clientId("recipient")
				.clientAuthenticationMethod(org.springframework.security.oauth2.core.ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
				.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS).build();
		var access = new org.springframework.security.oauth2.core.OAuth2AccessToken(
				org.springframework.security.oauth2.core.OAuth2AccessToken.TokenType.BEARER, "token",
				java.time.Instant.now(), java.time.Instant.now().plusSeconds(60));
		var authorization = OAuth2Authorization.withRegisteredClient(client).principalName("recipient")
				.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS).accessToken(access).build();
		when(authorizationService.findByToken("token", OAuth2TokenType.ACCESS_TOKEN)).thenReturn(authorization);
		when(registeredClientRepository.findById("row")).thenReturn(client);
		CustomerConsent stored = new CustomerConsent();
		stored.setClientId("recipient");
		when(customerConsentRepository.findByConsentId("consent")).thenReturn(stored);
		var claims = new com.nimbusds.jwt.JWTClaimsSet.Builder().subject("recipient").build();
		assertDoesNotThrow(() -> consentService.authorizeConsent("consent", claims, "token"));
		stored.setClientId("other");
		assertEquals(org.springframework.http.HttpStatus.NOT_FOUND,
				assertThrows(ConsentApiException.class,
						() -> consentService.authorizeConsent("consent", claims, "token")).getStatus());
	}

	@Test
	void absentOptionalRevocationFieldsAreOmittedFromJson() {
		var event = new com.mastercard.fdx.mock.oauth2.server.consent.ConsentRevocation(
				"REVOKED", "USER_ACTION", null, "INDIVIDUAL", null);
		JsonNode json = new ObjectMapper().valueToTree(event);
		assertEquals("USER_ACTION", json.get("reason").asText());
		assertFalse(json.has("otherReason"));
		assertFalse(json.has("updatedTime"));
	}

	@InjectMocks
	ConsentService consentService;

	@Mock
	private CustomerConsentRepository customerConsentRepository;

	@Mock
	private ApplicationProperties appProps;

	@Mock
	private OAuth2AuthorizationService authorizationService;

	@Mock
	private OAuth2RegisteredClientRepository fdxClientRepository;

	@Mock
	private RegisteredClientRepository registeredClientRepository;

	@Test
	void testGetConsent(){
		CustomerConsent storedConsent = new CustomerConsent("consentId",
				new java.sql.Timestamp(System.currentTimeMillis()),
				new java.sql.Timestamp(System.currentTimeMillis() + 60_000), "code", "user",
				"1001,1002", "ACTIVE", null,
				"fdx:accountdetailed:read fdx:transactions:read",
				"TIME_BOUND", 30, 60, null, null, null, null);
		when(customerConsentRepository.findByConsentId(anyString())).thenReturn(storedConsent);
		ConsentGrant result = consentService.getConsent("consentId");
		assertNotNull(result);
		assertEquals("ACTIVE", result.getStatus());
		assertEquals("TIME_BOUND", result.getDurationType());
		assertEquals(30, result.getDurationPeriod());
		assertEquals(60, result.getLookbackPeriod());
		assertEquals(2, result.getResources().size());
		assertEquals("1001", result.getResources().get(0).getResourceId());
		assertEquals(java.util.List.of("ACCOUNT_DETAILED", "TRANSACTIONS"),
				result.getResources().get(0).getDataClusters());
		JsonNode json = new ObjectMapper().valueToTree(result);
		assertEquals("consentId", json.get("id").asText());
		assertEquals("ACTIVE", json.get("status").asText());
		assertEquals("ACCOUNT", json.get("resources").get(0).get("resourceType").asText());
		assertEquals("1001", json.get("resources").get(0).get("resourceId").asText());
		assertEquals("DATA_PROVIDER", json.get("parties").get(0).get("type").asText());
	}

	@Test
	void testGetConsentMapsWriteTransferScope() {
		CustomerConsent storedConsent = new CustomerConsent("consentId", null,
				new java.sql.Timestamp(System.currentTimeMillis() + 60_000), null, "user",
				"1001", "ACTIVE", null, "fdx:transfers:write", "TIME_BOUND",
				1, null, null, null, null, null);
		when(customerConsentRepository.findByConsentId("consentId")).thenReturn(storedConsent);

		ConsentGrant result = consentService.getConsent("consentId");

		assertEquals(java.util.List.of("TRANSFERS"), result.getResources().get(0).getDataClusters());
	}

	@Test
	void testGetExpiredConsentReportsExpiredStatus() {
		CustomerConsent storedConsent = new CustomerConsent("consentId", null,
				new java.sql.Timestamp(System.currentTimeMillis() - 1_000), null, "user",
				"1001", "ACTIVE", null, "fdx:accountbasic:read", "TIME_BOUND",
				1, null, null, null, null, null);
		when(customerConsentRepository.findByConsentId("consentId")).thenReturn(storedConsent);

		assertEquals("EXPIRED", consentService.getConsent("consentId").getStatus());
	}

	@Test
	void testGetRevocationForActiveConsentReturnsEmptyHistory() {
		when(customerConsentRepository.findByConsentId("consentId"))
				.thenReturn(new CustomerConsent("consentId", null, null, null, null, null, "ACTIVE"));

		assertEquals(java.util.List.of(), consentService.getRevocation("consentId").getRevocations());
	}

	@Test
	void testGetConsentIncludesV65RecipientPartyFromRegistration() {
		CustomerConsent storedConsent = new CustomerConsent("consentId", null,
				new java.sql.Timestamp(System.currentTimeMillis() + 60_000), null, null, "1001",
				"ACTIVE", "client-id", "fdx:accountbasic:read", "TIME_BOUND", 1, null,
				null, null, null, null);
		RegisteredClient client = RegisteredClient.withId("registered-id")
				.clientId("client-id")
				.clientName("Recipient App")
				.authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
				.redirectUri("https://recipient.example/callback")
				.build();
		OAuth2RegisteredClientFDX metadata = new OAuth2RegisteredClientFDX();
		metadata.setClientUri("https://recipient.example");
		metadata.setRegistryReferences(
				"[{\"registered_entity_name\":\"Recipient LLC\",\"registered_entity_id\":\"LEI123\",\"registry\":\"GLEIF\"}]");
		metadata.setIntermediaries(
				"[{\"name\":\"Open Finance Platform\",\"uri\":\"https://platform.example\","
						+ "\"registry_references\":[{\"registered_entity_name\":\"Platform LLC\","
						+ "\"registered_entity_id\":\"LEI456\",\"registry\":\"GLEIF\"}]}]");
		when(customerConsentRepository.findByConsentId("consentId")).thenReturn(storedConsent);
		when(registeredClientRepository.findByClientId("client-id")).thenReturn(client);
		when(fdxClientRepository.findById("registered-id")).thenReturn(java.util.Optional.of(metadata));

		ConsentGrant result = consentService.getConsent("consentId");

		assertEquals("DATA_RECIPIENT", result.getParties().get(0).getType());
		assertEquals("https://recipient.example", result.getParties().get(0).getHomeUri());
		assertEquals("GLEIF", result.getParties().get(0).getRegistry());
		assertEquals("Recipient LLC", result.getParties().get(0).getRegisteredEntityName());
		assertEquals("LEI123", result.getParties().get(0).getRegisteredEntityId());
		assertEquals("DATA_ACCESS_PLATFORM", result.getParties().get(1).getType());
		assertEquals("LEI456", result.getParties().get(1).getRegisteredEntityId());
	}

	@Test
	void testGetConsentNotFound(){
		assertThrows(ConsentApiException.class, () -> consentService.getConsent("consentId"));
	}

	@Test
	void testRevokeConsentNegative(){
		assertThrows(ConsentApiException.class, () ->
				consentService.revokeConsent("consentId", new ConsentRevocationRequest()));
	}

	@Test
	void testRevokeConsentRejectsInvalidReason() {
		when(customerConsentRepository.findByConsentId("consentId")).thenReturn(new CustomerConsent());
		ConsentRevocationRequest request = new ConsentRevocationRequest();
		request.setReason("USER");
		request.setInitiator("INDIVIDUAL");
		ConsentApiException exception = 		assertThrows(ConsentApiException.class, () -> consentService.revokeConsent("consentId", request));
		assertEquals(org.springframework.http.HttpStatus.BAD_REQUEST, exception.getStatus());
	}

	@Test
	void testRevokeAlreadyRevokedReturnsConflict() {
		when(customerConsentRepository.findByConsentId("consentId"))
				.thenReturn(new CustomerConsent("consentId", null, null, null, null, null,
						"REVOKED"));
		ConsentApiException exception = assertThrows(ConsentApiException.class,
				() -> consentService.revokeConsent("consentId", new ConsentRevocationRequest()));
		assertEquals(org.springframework.http.HttpStatus.CONFLICT, exception.getStatus());
		assertEquals("409", exception.getCode());
	}

	@Test
	void testRevokeConsent(){
		when(customerConsentRepository.findByConsentId(anyString()))
				.thenReturn(new CustomerConsent("consentId", null, null, "authorization-code",
						null, null, "ACTIVE"));
		OAuth2Authorization authorization = Mockito.mock(OAuth2Authorization.class);
		when(authorizationService.findByToken(anyString(), any())).thenReturn(authorization);
		when(customerConsentRepository.updateRevocation(any(), any(), any(), any(), any(), any())).thenReturn(true);
		ConsentRevocationRequest request = new ConsentRevocationRequest();
		request.setReason("OTHER");
		request.setOtherReason("Call center request");
		request.setInitiator("INDIVIDUAL");
		assertDoesNotThrow(() -> consentService.revokeConsent("consentId", request));
		verify(authorizationService).findByToken(
				org.mockito.ArgumentMatchers.eq("authorization-code"),
				org.mockito.ArgumentMatchers.eq(new OAuth2TokenType("code")));
		verify(authorizationService).remove(authorization);
		verify(customerConsentRepository).updateRevocation(
				org.mockito.ArgumentMatchers.eq("consentId"),
				org.mockito.ArgumentMatchers.eq("REVOKED"),
				any(),
				org.mockito.ArgumentMatchers.eq("OTHER"),
				org.mockito.ArgumentMatchers.eq("Call center request"),
				org.mockito.ArgumentMatchers.eq("INDIVIDUAL"));
	}

	@Test
	void losingAConcurrentRevocationReturnsConflictWithoutRemovingAuthorization() {
		when(customerConsentRepository.findByConsentId("consentId"))
				.thenReturn(new CustomerConsent("consentId", null, null, "authorization-code", null, null, "ACTIVE"));
		when(customerConsentRepository.updateRevocation(any(), any(), any(), any(), any(), any())).thenReturn(false);
		ConsentApiException conflict = assertThrows(ConsentApiException.class,
				() -> consentService.revokeConsent("consentId", new ConsentRevocationRequest()));
		assertEquals(org.springframework.http.HttpStatus.CONFLICT, conflict.getStatus());
		assertEquals("409", conflict.getCode());
		Mockito.verifyNoInteractions(authorizationService);
	}

	@Test
	void testGetRevocationHistory() {
		CustomerConsent revokedConsent = new CustomerConsent("consentId", null, null, null, null, null,
				"REVOKED", null, null, null, null, null,
				new java.sql.Timestamp(System.currentTimeMillis()), "OTHER", "Call center request", "INDIVIDUAL");
		when(customerConsentRepository.findByConsentId("consentId")).thenReturn(revokedConsent);
		when(customerConsentRepository.findRevocations("consentId")).thenReturn(java.util.List.of(
				new com.mastercard.fdx.mock.oauth2.server.consent.ConsentRevocation("REVOKED", "OTHER",
						"Call center request", "INDIVIDUAL", new java.sql.Timestamp(System.currentTimeMillis()))));
		ConsentRevocationList history = consentService.getRevocation("consentId");
		assertEquals(1, history.getRevocations().size());
		assertEquals("OTHER", history.getRevocations().get(0).getReason());
		assertEquals("Call center request", history.getRevocations().get(0).getOtherReason());
		assertEquals("INDIVIDUAL", history.getRevocations().get(0).getInitiator());
	}

}
