package com.mastercard.fdx.mock.oauth2.server.service;

import com.mastercard.fdx.mock.oauth2.server.config.ApplicationProperties;
import com.mastercard.fdx.mock.oauth2.server.common.FdxDataCluster;
import com.mastercard.fdx.mock.oauth2.server.consent.ConsentGrantResource;
import com.mastercard.fdx.mock.oauth2.server.consent.ConsentGrant;
import com.mastercard.fdx.mock.oauth2.server.consent.ConsentRevocationList;
import com.mastercard.fdx.mock.oauth2.server.consent.ConsentRevocationRequest;
import com.mastercard.fdx.mock.oauth2.server.consent.CustomerConsent;
import com.mastercard.fdx.mock.oauth2.server.consent.CustomerConsentRepository;
import com.mastercard.fdx.mock.oauth2.server.consent.HateoasLink;
import com.mastercard.fdx.mock.oauth2.server.consent.Party;
import com.mastercard.fdx.mock.oauth2.server.entity.OAuth2RegisteredClientFDX;
import com.mastercard.fdx.mock.oauth2.server.exception.ConsentApiException;
import com.mastercard.fdx.mock.oauth2.server.repository.OAuth2RegisteredClientRepository;
import com.github.openjson.JSONArray;
import com.github.openjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@Slf4j
public class ConsentService {

	public static final String INVALID_INPUT = "401";
	public static final String AUTHENTICATION_FAILED = "603";
	public static final String FORBIDDEN = "403";
	public static final String NOT_FOUND = "1107";
	public static final String CONFLICT = "409";
	private static final String CONSENTS_PATH = "/fdx/v6/consents/";

	@Autowired
	private CustomerConsentRepository customerConsentRepository;

	@Autowired
	private ApplicationProperties appProps;

	@Autowired
	private OAuth2AuthorizationService authorizationService;

	@Autowired
	private RegisteredClientRepository registeredClientRepository;

	@Autowired
	private OAuth2RegisteredClientRepository fdxClientRepository;

	public void authorizeConsent(String consentId, com.nimbusds.jwt.JWTClaimsSet claims, String token)
			throws java.text.ParseException {
		authorizeConsent(consentId, claims, token, HttpStatus.NOT_FOUND);
	}

	/**
	 * Verifies the caller may access the consent. {@code deniedStatus} is the response used when the consent
	 * exists but belongs to another client or customer: reads answer 404, while revocation answers 403 as
	 * listed by the FDX v6.5 Consent API.
	 */
	public void authorizeConsent(String consentId, com.nimbusds.jwt.JWTClaimsSet claims, String token,
			HttpStatus deniedStatus) throws java.text.ParseException {
		String clientId = claims.getStringClaim("client_id");
		if (clientId == null && claims.getAudience() != null && claims.getAudience().size() == 1) {
			clientId = claims.getAudience().get(0);
		}
		String boundConsent = claims.getStringClaim("fdxConsentId");
		boolean managementToken = false;
		if (boundConsent == null || boundConsent.isBlank()) {
			OAuth2Authorization authorization = authorizationService.findByToken(token, OAuth2TokenType.ACCESS_TOKEN);
			managementToken = authorization != null && authorization.getAccessToken() != null
					&& authorization.getAccessToken().isActive()
					&& org.springframework.security.oauth2.core.AuthorizationGrantType.CLIENT_CREDENTIALS
							.equals(authorization.getAuthorizationGrantType());
			if (!managementToken) {
				throw new ConsentApiException(HttpStatus.UNAUTHORIZED, AUTHENTICATION_FAILED, "Consent binding is required");
			}
			RegisteredClient client = registeredClientRepository.findById(authorization.getRegisteredClientId());
			clientId = client == null ? null : client.getClientId();
		}
		CustomerConsent consent = getCustomerConsent(consentId);
		if (clientId == null || !clientId.equals(consent.getClientId())
				|| !managementToken && (!consentId.equals(boundConsent)
						|| !java.util.Objects.equals(consent.getUserId(), claims.getSubject()))) {
			if (deniedStatus == HttpStatus.FORBIDDEN) {
				throw new ConsentApiException(HttpStatus.FORBIDDEN, FORBIDDEN, "Forbidden");
			}
			throw new ConsentApiException(HttpStatus.NOT_FOUND, NOT_FOUND, "Data not found for request parameters");
		}
	}

	public ConsentGrant getConsent(String consentId) {
		CustomerConsent customerConsent = getCustomerConsent(consentId);
		ConsentGrant consentGrant = new ConsentGrant();
		consentGrant.setId(customerConsent.getConsentId());
		consentGrant.setStatus(getConsentStatus(customerConsent));
		consentGrant.setCreatedTime(customerConsent.getCreatedDate());
		consentGrant.setExpirationTime(customerConsent.getEndDate());
		consentGrant.setUpdatedTime(customerConsent.getUpdatedDate());
		consentGrant.setDurationType(customerConsent.getDurationType());
		consentGrant.setDurationPeriod(customerConsent.getDurationPeriod());
		consentGrant.setLookbackPeriod(customerConsent.getLookbackPeriod());
		consentGrant.setResources(createResources(customerConsent));
		consentGrant.setParties(createParties(customerConsent));
		consentGrant.setLinks(createLinks(customerConsent.getConsentId(), consentGrant.getStatus()));
		return consentGrant;
	}

	public void revokeConsent(String consentId, ConsentRevocationRequest request) {
		CustomerConsent customerConsent = getCustomerConsent(consentId);
		String status = getConsentStatus(customerConsent);
		if (!"ACTIVE".equals(status)) {
			throw new ConsentApiException(HttpStatus.CONFLICT, CONFLICT, "Consent is already " + status);
		}
		validateRevocationRequest(request);
		if (!customerConsentRepository.updateRevocation(consentId, "REVOKED", new Timestamp(System.currentTimeMillis()),
				request.getReason(), request.getOtherReason(), request.getInitiator())) {
			throw new ConsentApiException(HttpStatus.CONFLICT, CONFLICT, "Consent is already REVOKED");
		}
		OAuth2Authorization authorization = authorizationService.findByToken(
				customerConsent.getAuthCode(), new OAuth2TokenType(OAuth2ParameterNames.CODE));
		// Revocation is idempotent per FDX v6.5: if the authorization code has already
		// been exchanged (or otherwise no longer resolvable) we still mark the consent
		// revoked rather than failing.
		if (authorization != null) {
			authorizationService.remove(authorization);
		}
	}

	public ConsentRevocationList getRevocation(String consentId) {
		getCustomerConsent(consentId);
		return new ConsentRevocationList(new ArrayList<>(customerConsentRepository.findRevocations(consentId)));
	}

	private CustomerConsent getCustomerConsent(String consentId){
		CustomerConsent customerConsent = customerConsentRepository.findByConsentId(consentId);
		if(customerConsent == null)
			throw new ConsentApiException(HttpStatus.NOT_FOUND, NOT_FOUND, "Data not found for request parameters");
		return customerConsent;
	}

	private void validateRevocationRequest(ConsentRevocationRequest request) {
		if (request == null) {
			throw new ConsentApiException(HttpStatus.BAD_REQUEST, INVALID_INPUT, "Revocation request is required");
		}
		if (request.getReason() != null && !Set.of("BUSINESS_RULE", "OTHER", "SECURITY_EVENT", "USER_ACTION")
				.contains(request.getReason())) {
			throw new ConsentApiException(HttpStatus.BAD_REQUEST, INVALID_INPUT, "Invalid revocation reason");
		}
		if ("OTHER".equals(request.getReason())
				&& (request.getOtherReason() == null || request.getOtherReason().isBlank())) {
			throw new ConsentApiException(HttpStatus.BAD_REQUEST, INVALID_INPUT,
					"otherReason is required when reason is OTHER");
		}
		if (request.getInitiator() != null && !Set.of("DATA_ACCESS_PLATFORM", "DATA_PROVIDER", "DATA_RECIPIENT",
				"INDIVIDUAL", "MERCHANT", "TOKEN_ISSUER", "VENDOR").contains(request.getInitiator())) {
			throw new ConsentApiException(HttpStatus.BAD_REQUEST, INVALID_INPUT, "Invalid revocation initiator");
		}
	}

	private static List<HateoasLink> createLinks(String consentId, String status) {
		List<HateoasLink> links = new ArrayList<>();
		links.add(new HateoasLink(CONSENTS_PATH + consentId, "GET", "self", null));
		links.add(new HateoasLink(CONSENTS_PATH + consentId + "/revocation", "GET", "revocation-history", null));
		if ("ACTIVE".equals(status)) {
			links.add(new HateoasLink(CONSENTS_PATH + consentId + "/revocation", "PUT", "revoke", null));
		}
		return links;
	}

	private Party createDP(){
		Party dp = new Party();
		dp.setName("FDX mock bank");
		dp.setType("DATA_PROVIDER");
		dp.setHomeUri(appProps.getAuthServerBaseSecureUrl());
		dp.setLogoUri(appProps.getAuthServerBaseSecureUrl());
		dp.setRegistry("FDX");
		dp.setRegisteredEntityName("FDX mock bank");
		dp.setRegisteredEntityId("54321FDX001DP001");
		return dp;
	}

	private String getConsentStatus(CustomerConsent customerConsent) {
		String stored = customerConsent.getStatus() == null ? "ACTIVE"
				: customerConsent.getStatus().toUpperCase(Locale.ROOT);
		if (!"ACTIVE".equals(stored)) {
			// ConsentGrantStatus only allows ACTIVE, EXPIRED and REVOKED; any other stored state fails closed.
			return "REVOKED";
		}
		if (customerConsent.getEndDate() != null
				&& customerConsent.getEndDate().before(new Timestamp(System.currentTimeMillis()))) {
			return "EXPIRED";
		}
		return "ACTIVE";
	}

	private List<ConsentGrantResource> createResources(CustomerConsent customerConsent) {
		if (customerConsent.getScopes() == null) {
			return null;
		}
		Set<String> scopes = new HashSet<>(Arrays.asList(customerConsent.getScopes().trim().split("\\s+")));
		List<String> dataClusters = Arrays.stream(FdxDataCluster.values())
				.filter(cluster -> scopes.contains(cluster.getScope())
						|| (cluster == FdxDataCluster.NOTIFICATIONS
						&& (scopes.contains("fdx:notifications:publish")
						|| scopes.contains("fdx:notifications:subscribe")))
						|| (cluster == FdxDataCluster.TRANSFERS
						&& scopes.contains("fdx:transfers:write")))
				.map(Enum::name)
				.toList();
		if (dataClusters.isEmpty()) {
			return null;
		}
		List<ConsentGrantResource> resources = new ArrayList<>();
		List<String> customerClusters = dataClusters.stream()
				.filter(cluster -> Set.of("CUSTOMER_CONTACT", "CUSTOMER_PERSONAL", "SOCIAL_SECURITY_NUMBER")
						.contains(cluster))
				.toList();
		List<String> accountClusters = dataClusters.stream()
				.filter(cluster -> !Set.of("CUSTOMER_CONTACT", "CUSTOMER_PERSONAL", "SOCIAL_SECURITY_NUMBER")
						.contains(cluster))
				.toList();
		if (!customerClusters.isEmpty() && customerConsent.getUserId() != null) {
			resources.add(new ConsentGrantResource("CUSTOMER", customerConsent.getUserId(), customerClusters));
		}
		if (!accountClusters.isEmpty() && customerConsent.getAccountIds() != null) {
			resources.addAll(Arrays.stream(customerConsent.getAccountIds().split(","))
				.filter(accountId -> !accountId.isBlank())
				.map(accountId -> new ConsentGrantResource("ACCOUNT", accountId.trim(), accountClusters))
				.toList());
		}
		return resources;
	}

	private List<Party> createParties(CustomerConsent customerConsent) {
		List<Party> parties = new ArrayList<>();
		if (customerConsent.getClientId() != null
				&& registeredClientRepository != null && fdxClientRepository != null) {
			RegisteredClient registeredClient = registeredClientRepository.findByClientId(customerConsent.getClientId());
			if (registeredClient != null) {
				OAuth2RegisteredClientFDX metadata = fdxClientRepository.findById(registeredClient.getId()).orElse(null);
				if (metadata != null) {
					Party recipient = createRecipient(registeredClient, metadata);
					if (recipient != null) {
						parties.add(recipient);
					}
					parties.addAll(createIntermediaries(metadata));
				}
			}
		}
		parties.add(createDP());
		return parties;
	}

	private Party createRecipient(RegisteredClient registeredClient, OAuth2RegisteredClientFDX metadata) {
		if (metadata.getClientUri() == null || metadata.getClientUri().isBlank()) {
			return null;
		}
		Party recipient = new Party();
		recipient.setName(registeredClient.getClientName());
		recipient.setType("DATA_RECIPIENT");
		recipient.setHomeUri(metadata.getClientUri());
		recipient.setLogoUri(metadata.getLogoUri());
		recipient.setRegistry("FDX");
		recipient.setRegisteredEntityName(registeredClient.getClientName());
		recipient.setRegisteredEntityId(registeredClient.getClientId());
		if (metadata.getRegistryReferences() != null && !metadata.getRegistryReferences().isBlank()) {
			JSONArray references = new JSONArray(metadata.getRegistryReferences());
			if (references.length() > 0) {
				JSONObject reference = references.getJSONObject(0);
				recipient.setRegistry(reference.optString("registry", "FDX"));
				recipient.setRegisteredEntityName(reference.optString(
						"registered_entity_name", registeredClient.getClientName()));
				recipient.setRegisteredEntityId(reference.optString(
						"registered_entity_id", registeredClient.getClientId()));
			}
		}
		return recipient;
	}

	private List<Party> createIntermediaries(OAuth2RegisteredClientFDX metadata) {
		if (metadata.getIntermediaries() == null || metadata.getIntermediaries().isBlank()) {
			return List.of();
		}
		JSONArray intermediaries = new JSONArray(metadata.getIntermediaries());
		List<Party> parties = new ArrayList<>();
		for (int i = 0; i < intermediaries.length(); i++) {
			JSONObject intermediary = intermediaries.getJSONObject(i);
			String name = intermediary.optString("name");
			String homeUri = intermediary.optString("uri");
			JSONArray references = intermediary.optJSONArray("registry_references");
			if (name.isBlank() || homeUri.isBlank() || references == null || references.length() == 0) {
				continue;
			}
			JSONObject reference = references.getJSONObject(0);
			String registry = reference.optString("registry");
			String entityName = reference.optString("registered_entity_name");
			String entityId = reference.optString("registered_entity_id");
			if (registry.isBlank() || entityName.isBlank() || entityId.isBlank()) {
				continue;
			}
			Party party = new Party();
			party.setName(name);
			party.setType("DATA_ACCESS_PLATFORM");
			party.setHomeUri(homeUri);
			party.setLogoUri(intermediary.optString("logo_uri", null));
			party.setRegistry(registry);
			party.setRegisteredEntityName(entityName);
			party.setRegisteredEntityId(entityId);
			parties.add(party);
		}
		return parties;
	}
}
