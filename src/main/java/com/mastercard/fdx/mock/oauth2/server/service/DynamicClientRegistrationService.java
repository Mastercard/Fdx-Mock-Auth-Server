package com.mastercard.fdx.mock.oauth2.server.service;

import com.github.openjson.JSONArray;
import com.github.openjson.JSONException;
import com.github.openjson.JSONObject;
import com.mastercard.fdx.mock.oauth2.server.common.ClientConstant;
import com.mastercard.fdx.mock.oauth2.server.common.ErrorResponse;
import com.mastercard.fdx.mock.oauth2.server.config.ApplicationProperties;
import com.mastercard.fdx.mock.oauth2.server.entity.OAuth2RegisteredClientFDX;
import com.mastercard.fdx.mock.oauth2.server.repository.OAuth2RegisteredClientRepository;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.proc.BadJOSEException;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.logging.log4j.util.Strings;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.oidc.OidcClientMetadataClaimNames;
import org.springframework.stereotype.Service;

import java.text.ParseException;
import java.net.URI;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

@Service
@Slf4j
@AllArgsConstructor
public class DynamicClientRegistrationService {

    private static final String NEW_CLIENT_REGISTER_URI = "/fdx/v6/register/";
    public static final String ERROR_INVALID_CLIENT_METADATA = "invalid_client_metadata";

    public static final String ERROR_UNAUTHORIZED = "unauthorized";

    private AuthServerService authServerService;

    private ApplicationProperties appProps;

    private AuthorizationValidatorService authorizationValidatorService;

    private ClientDeletionService clientDeletionService;

    private RegisteredClientRepository registeredClientRepository;

    @Autowired
    OAuth2RegisteredClientRepository oAuth2RegisteredClientRepository;

    public ResponseEntity<String> register(String clientRegistrationReq) throws ErrorResponse {
        try {
            var dcrRequest = parsePayload(clientRegistrationReq);
            validateRegistrationRequest(dcrRequest);
            String accessToken = getAccessToken();

            // 5. Post the Client Registration to Spring AS Install DCR register.
            ResponseEntity<String> resp = authServerService.registerClient(dcrRequest, accessToken);

            if (resp.getStatusCode().value() == 201) {
                resp = makeRegisterSuccessResponse(resp);
                var dcrResp = new JSONObject(resp.getBody());
                var client_id = dcrResp.optString(OidcClientMetadataClaimNames.CLIENT_ID);
                OAuth2RegisteredClientFDX oAuth2RegisteredClientFDX = saveClientRegistration(client_id,dcrRequest);
                oAuth2RegisteredClientFDXToJSONObject(oAuth2RegisteredClientFDX,dcrResp);
                dcrResp.put(ClientConstant.STATUS, ClientConstant.STATUS_APPROVED);
                resp = ResponseEntity.status(resp.getStatusCode()).body(dcrResp.toString());
            }
            return resp;
        }
        catch (JSONException ex) {
            log.error("Failed to validate Client payload " , ex);
            throw new ErrorResponse(ERROR_INVALID_CLIENT_METADATA, ex.getLocalizedMessage());
        }
    }
    OAuth2RegisteredClientFDX saveClientRegistration(String client_id,JSONObject clientRegistrationResponseJson) {
        OAuth2RegisteredClientFDX oAuth2RegisteredClientFDX = new OAuth2RegisteredClientFDX();
        jSONObjectToOAuth2RegisteredClientFDX(clientRegistrationResponseJson,oAuth2RegisteredClientFDX);
        oAuth2RegisteredClientFDX.setId(client_id);
        return oAuth2RegisteredClientRepository.save(oAuth2RegisteredClientFDX);
    }

    public ResponseEntity<String> modify(String clientModificationReq, String authorization, String clientId) throws ErrorResponse {
        try {
            validateAuthorization(authorization, clientId);

            var dcrRequest = parsePayload(clientModificationReq);
            validateRegistrationRequest(dcrRequest);

            RegisteredClient client = registeredClientRepository.findByClientId(clientId);
            if(client == null) {
                throw new ErrorResponse(ERROR_INVALID_CLIENT_METADATA, clientId);
            }

            RegisteredClient modifiedClient = mapModifications(client, dcrRequest);
            registeredClientRepository.save(modifiedClient);
            ResponseEntity<String> clientResponse = authServerService.getClient(clientId, authorization.replace("Bearer ", ""));
            if (clientResponse.getStatusCode() == HttpStatus.OK) {
                OAuth2RegisteredClientFDX fdxClient = oAuth2RegisteredClientRepository.findById(clientId)
                        .orElseThrow(() -> new ErrorResponse(ERROR_INVALID_CLIENT_METADATA, "Client not found: " + clientId));
                jSONObjectToOAuth2RegisteredClientFDX(dcrRequest, fdxClient);
                oAuth2RegisteredClientRepository.save(fdxClient);
                oAuth2RegisteredClientFDXToJSONObject(fdxClient,dcrRequest);
                dcrRequest.put(ClientConstant.STATUS, ClientConstant.STATUS_APPROVED);
            }
            return ResponseEntity.status(clientResponse.getStatusCode()).body(dcrRequest.toString());
        }
        catch (JSONException ex) {
            log.error("Failed to validate Client JWT " , ex);
            throw new ErrorResponse(ERROR_INVALID_CLIENT_METADATA, ex.getLocalizedMessage());
        }
    }

    private void validateAuthorization(String authorization, String clientId) throws ErrorResponse {
        try {
            authorizationValidatorService.validate(authorization, clientId);
        } catch (ParseException | BadJOSEException | JOSEException | com.nimbusds.oauth2.sdk.ParseException e) {
            throw new ErrorResponse(ERROR_UNAUTHORIZED, e.getMessage());
        }
    }

    private RegisteredClient mapModifications(RegisteredClient client, JSONObject dcrRequest) {

        RegisteredClient.Builder builder = RegisteredClient.from(client)
                .clientName(dcrRequest.getString(ClientConstant.CLIENT_NAME))
                .redirectUris(getRedirectUrlsMapping(dcrRequest));

        String scope = dcrRequest.optString(ClientConstant.SCOPE, "").trim();
        if (!scope.isEmpty()) {
            builder.scopes(scopes -> {
                scopes.clear();
                scopes.addAll(Arrays.asList(scope.split(" ")));
            });
        }
        return builder.build();
    }

    /**
     * Validates that the FDX v6.5 RecipientRequest required fields are present.
     * Per spec, client_name and redirect_uris are mandatory.
     */
    private void validateRegistrationRequest(JSONObject req) throws ErrorResponse {
        String clientName = req.optString(ClientConstant.CLIENT_NAME, "").trim();
        if (clientName.isEmpty()) {
            throw new ErrorResponse(ERROR_INVALID_CLIENT_METADATA, "client_name is required");
        }
        JSONArray redirectUris = req.optJSONArray(ClientConstant.REDIRECT_URIS);
        if (redirectUris == null || redirectUris.length() == 0) {
            throw new ErrorResponse(ERROR_INVALID_CLIENT_METADATA,
                    "redirect_uris is required and must contain at least one URI");
        }
        validateString(req, ClientConstant.CLIENT_NAME);
        validateStringArray(req, ClientConstant.REDIRECT_URIS, null);
        validateStringArray(req, "grant_types", Set.of("authorization_code", "client_credentials", "refresh_token"));
        validateStringArray(req, "response_types", Set.of("code"));
        for (String field : new String[] {"grant_types", "response_types"}) {
            if (req.has(field) && req.getJSONArray(field).length() == 0) {
                throw new ErrorResponse(ERROR_INVALID_CLIENT_METADATA, field + " must not be empty");
            }
        }
        for (Object value : redirectUris) {
            validateAbsoluteUri(ClientConstant.REDIRECT_URIS, (String) value);
            if (URI.create((String) value).getRawFragment() != null) {
                throw new ErrorResponse(ERROR_INVALID_CLIENT_METADATA, "redirect_uris must not contain fragments");
            }
        }
        validateRecipientMetadata(req);
    }

    private static void validateRecipientMetadata(JSONObject req) throws ErrorResponse {
        for (String field : new String[] {"description", "scope", "name"}) {
            validateString(req, field);
        }
        for (String field : new String[] {"client_uri", "logo_uri", "uri"}) {
            if (req.has(field)) {
                validateString(req, field);
                validateAbsoluteUri(field, req.getString(field));
            }
        }
        validateStringArray(req, "contacts", null);
        validateStringArray(req, "duration_type", Set.of("ONE_TIME", "PERSISTENT", "TIME_BOUND"));
        for (String field : new String[] {"duration_period", "lookback_period"}) {
            if (req.has(field)) {
                Object value = req.get(field);
                if (!(value instanceof Number number) || number.doubleValue() != Math.rint(number.doubleValue())
                        || number.doubleValue() < Integer.MIN_VALUE || number.doubleValue() > Integer.MAX_VALUE) {
                    throw new ErrorResponse(ERROR_INVALID_CLIENT_METADATA, field + " must be an integer");
                }
                req.put(field, ((Number) value).intValue());
            }
        }
        for (String field : new String[] {"registry_references", "intermediaries"}) {
            if (!req.has(field)) {
                continue;
            }
            JSONArray values = req.optJSONArray(field);
            if (values == null) {
                throw new ErrorResponse(ERROR_INVALID_CLIENT_METADATA, field + " must be an array");
            }
            for (Object value : values) {
                if (!(value instanceof JSONObject object)) {
                    throw new ErrorResponse(ERROR_INVALID_CLIENT_METADATA, field + " entries must be objects");
                }
                if ("intermediaries".equals(field)) {
                    validateRecipientMetadata(object);
                } else {
                    validateString(object, "registered_entity_name");
                    validateString(object, "registered_entity_id");
                    if (object.has("registry") && (!(object.get("registry") instanceof String)
                            || !Set.of("FDX", "GLEIF", "ICANN", "PRIVATE").contains(object.getString("registry")))) {
                        throw new ErrorResponse(ERROR_INVALID_CLIENT_METADATA, "Invalid registry");
                    }
                }
            }
        }
    }

    private static void validateString(JSONObject req, String field) throws ErrorResponse {
        if (req.has(field) && !(req.get(field) instanceof String)) {
            throw new ErrorResponse(ERROR_INVALID_CLIENT_METADATA, field + " must be a string");
        }
    }

    private static void validateAbsoluteUri(String field, String value) throws ErrorResponse {
        try {
            if (!URI.create(value).isAbsolute()) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException ex) {
            throw new ErrorResponse(ERROR_INVALID_CLIENT_METADATA, field + " must be an absolute URI");
        }
    }

    private static void validateStringArray(JSONObject req, String field, Set<String> allowed) throws ErrorResponse {
        if (!req.has(field)) {
            return;
        }
        JSONArray values = req.optJSONArray(field);
        if (values == null) {
            throw new ErrorResponse(ERROR_INVALID_CLIENT_METADATA, field + " must be an array");
        }
        for (Object value : values) {
            if (!(value instanceof String) || allowed != null && !allowed.contains(value)) {
                throw new ErrorResponse(ERROR_INVALID_CLIENT_METADATA, "Invalid " + field + " entry");
            }
        }
    }

    private static Consumer<Set<String>> getRedirectUrlsMapping(JSONObject dcrRequest) {
        JSONArray redirectUris = dcrRequest.getJSONArray("redirect_uris");
        Set<String> newRedirectUris = new HashSet<>(redirectUris.length());
        redirectUris.iterator().forEachRemaining((redirectUri -> newRedirectUris.add(redirectUri.toString())));

        return uris -> {
            uris.clear();
            uris.addAll(newRedirectUris);
        };
    }

    public ResponseEntity<String> get(String clientId, String dhDcrAccessToken) throws ErrorResponse {
        validateAuthorization(dhDcrAccessToken, clientId);
        ResponseEntity<String> client = authServerService.getClient(clientId, dhDcrAccessToken.replace("Bearer ", ""));
        if (client.getStatusCode() == HttpStatus.OK) {
            OAuth2RegisteredClientFDX fdxClient = oAuth2RegisteredClientRepository.findById(clientId)
                    .orElseThrow(() -> new ErrorResponse(ERROR_INVALID_CLIENT_METADATA, "Client not found: " + clientId));
            var dcrResp = new JSONObject(client.getBody());
            oAuth2RegisteredClientFDXToJSONObject(fdxClient, dcrResp);
            dcrResp.put(ClientConstant.STATUS, ClientConstant.STATUS_APPROVED);
            return ResponseEntity.status(client.getStatusCode()).body(dcrResp.toString());
        }
        return client;
    }

    private void jSONObjectToOAuth2RegisteredClientFDX(JSONObject json, OAuth2RegisteredClientFDX client) {
        client.setClientUri(json.optString(ClientConstant.CLIENT_URI));
        client.setContacts(json.optString(ClientConstant.CONTACTS));
        client.setDescription(json.optString(ClientConstant.DESCRIPTION));
        client.setDurationType(json.optString(ClientConstant.DURATION_TYPE));
        client.setDurationPeriod(json.optString(ClientConstant.DURATION_PERIOD));
        client.setLookbackPeriod(json.optString(ClientConstant.LOOKBACK_PERIOD));
        client.setLogoUri(json.optString(ClientConstant.LOGO_URI));
        client.setRegistryReferences(json.optString(ClientConstant.REGISTRY_REFERENCES));
        client.setIntermediaries(json.optString(ClientConstant.INTERMEDIARIES));
    }

    private void oAuth2RegisteredClientFDXToJSONObject(OAuth2RegisteredClientFDX client, JSONObject dcrResp) {
        if (Strings.isNotBlank(client.getClientUri())) {
            dcrResp.put(ClientConstant.CLIENT_URI, client.getClientUri());
        }
        if(null != client.getContacts() && !client.getContacts().isEmpty())
            dcrResp.put(ClientConstant.CONTACTS, new JSONArray(client.getContacts()));
        dcrResp.put(ClientConstant.DESCRIPTION, client.getDescription());
        if(null != client.getDurationType() && !client.getDurationType().isEmpty())
            dcrResp.put(ClientConstant.DURATION_TYPE, new JSONArray(client.getDurationType()));
        putIntegerField(dcrResp, ClientConstant.DURATION_PERIOD, client.getDurationPeriod());
        putIntegerField(dcrResp, ClientConstant.LOOKBACK_PERIOD, client.getLookbackPeriod());
        if (Strings.isNotBlank(client.getLogoUri())) {
            dcrResp.put(ClientConstant.LOGO_URI, client.getLogoUri());
        }
        if(null != client.getRegistryReferences() && !client.getRegistryReferences().isEmpty())
            dcrResp.put(ClientConstant.REGISTRY_REFERENCES, new JSONArray(client.getRegistryReferences()));
        if(null != client.getIntermediaries() && !client.getIntermediaries().isEmpty())
            dcrResp.put(ClientConstant.INTERMEDIARIES, new JSONArray(client.getIntermediaries()));
    }

    private static void putIntegerField(JSONObject response, String fieldName, String value) {
        if (Strings.isBlank(value)) {
            return;
        }
        response.put(fieldName, Integer.parseInt(value));
    }

    public ResponseEntity<String> delete(String clientId, String authorization) throws ErrorResponse {
        validateAuthorization(authorization, clientId);

        String deletedClientId = clientDeletionService.deleteClient(clientId);
        if (deletedClientId == null) {
            throw new ErrorResponse(ERROR_INVALID_CLIENT_METADATA, "Client not found: " + clientId);
        }
        // delete from oauth2_registered_client_details table
        oAuth2RegisteredClientRepository.deleteById(clientId);
        return ResponseEntity
                .status(HttpStatus.NO_CONTENT)
                .contentType(MediaType.APPLICATION_JSON)
                .body("");
    }

    private String getAccessToken() throws ErrorResponse {
        // 4. Get DH ADR Client Registrar Access Token
        return authServerService.getAccessToken(appProps.getDhClientId(), appProps.getDhClientSecret());
    }

    private static JSONObject parsePayload(String clientRegistrationReq) throws JSONException {
        if (Strings.isBlank(clientRegistrationReq)) {
            throw new JSONException("Request body is required");
        }
        return new JSONObject(clientRegistrationReq);
    }

    private static ResponseEntity<String> makeRegisterSuccessResponse(ResponseEntity<String> resp) {
        var dcrResp = new JSONObject(resp.getBody());

        // Alter the Reg Client Uri to reflect the DCRController path.
        var regClientUri = dcrResp.optString(OidcClientMetadataClaimNames.REGISTRATION_CLIENT_URI);
        if (Strings.isNotBlank(regClientUri)) {
            regClientUri = regClientUri.replace("/connect/register?client_id=", NEW_CLIENT_REGISTER_URI);
            dcrResp.put(OidcClientMetadataClaimNames.REGISTRATION_CLIENT_URI, regClientUri);
        }

        return ResponseEntity
                .status(resp.getStatusCode())
                .contentType(MediaType.APPLICATION_JSON)
                .body(dcrResp.toString());
    }

}
