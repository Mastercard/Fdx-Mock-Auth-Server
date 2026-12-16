package com.mastercard.fdx.mock.oauth2.server.consent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jwt.JWTParser;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * FDX RAR consentRequest metadata, independent of recipient registration preferences.
 */
public record ConsentDurationRequest(String durationType, Integer durationPeriod, Integer lookbackPeriod) {
    public static final String AUTHORIZATION_DETAILS = "authorization_details";
    private static final ObjectMapper JSON = new ObjectMapper()
            .enable(com.fasterxml.jackson.core.JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
            .enable(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    // When no authorization_details is present we fall back to a TIME_BOUND
    // consent with a null period, matching FDX v6.5's default consent duration
    // semantics (not ONE_TIME and not open-ended PERSISTENT).
    public static final ConsentDurationRequest DEFAULT = new ConsentDurationRequest("TIME_BOUND", null, null);

    public static ConsentDurationRequest from(OAuth2AuthorizationRequest request) {
        return from(request.getAdditionalParameters());
    }

    public static ConsentDurationRequest fromForm(String body) {
        return from(formParameters(body));
    }

    public static String authorizationDetailsFromForm(String body) {
        Map<String, Object> parameters = formParameters(body);
        from(parameters);
        try {
            Object value = parameters.get(AUTHORIZATION_DETAILS);
            if (value == null && parameters.get("request") != null) {
                JsonNode details = requestDetails(parameters.get("request"));
                return details == null ? "[]" : JSON.writeValueAsString(details);
            }
            return value == null ? "[]" : JSON.writeValueAsString(read(value));
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid authorization_details or request object", e);
        }
    }

    private static Map<String, Object> formParameters(String body) {
        Map<String, Object> parameters = new java.util.HashMap<>();
        for (String pair : body.split("&")) {
            String[] parts = pair.split("=", 2);
            String key = java.net.URLDecoder.decode(parts[0], java.nio.charset.StandardCharsets.UTF_8);
            if (!AUTHORIZATION_DETAILS.equals(key) && !"request".equals(key)) continue;
            String value = parts.length == 2
                    ? java.net.URLDecoder.decode(parts[1], java.nio.charset.StandardCharsets.UTF_8) : "";
            if (parameters.putIfAbsent(key, value) != null) {
                throw new IllegalArgumentException("Duplicate " + key);
            }
        }
        return parameters;
    }

    public static ConsentDurationRequest from(Map<String, Object> parameters) {
        try {
            JsonNode outer = read(parameters.get(AUTHORIZATION_DETAILS));
            JsonNode inner = requestDetails(parameters.get("request"));

            ConsentDurationRequest outerDuration = parse(outer);
            ConsentDurationRequest innerDuration = parse(inner);
            if (outerDuration != null && innerDuration != null && !outerDuration.equals(innerDuration)) {
                throw new IllegalArgumentException("Conflicting authorization_details consentRequest metadata");
            }
            return innerDuration != null ? innerDuration : outerDuration != null ? outerDuration : DEFAULT;
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid authorization_details or request object", e);
        }
    }

    public static boolean hasFdxConsentRequest(Map<String, Object> parameters) {
        from(parameters);
        try {
            if (parse(read(parameters.get(AUTHORIZATION_DETAILS))) != null) return true;
            return parse(requestDetails(parameters.get("request"))) != null;
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid authorization_details or request object", e);
        }
    }

    private static JsonNode read(Object value) throws Exception {
        if (value == null) return null;
        return value instanceof String text ? JSON.readTree(text) : JSON.valueToTree(value);
    }

    private static JsonNode requestDetails(Object request) throws Exception {
        if (request == null) return null;
        String serialized = request.toString();
        // Intentional: this mock only parses the request-object JWT structurally
        // to read its claims. The signature is deliberately NOT verified here
        // (the production authorization server performs full signature validation).
        JWTParser.parse(serialized).getJWTClaimsSet();
        JsonNode payload = JSON.readTree(java.util.Base64.getUrlDecoder().decode(serialized.split("\\.")[1]));
        JsonNode details = payload.get(AUTHORIZATION_DETAILS);
        if (details != null && !details.isArray()) {
            throw new IllegalArgumentException("Request object authorization_details must be a JSON array");
        }
        return details;
    }

    private static ConsentDurationRequest parse(JsonNode details) {
        if (details == null) return null;
        if (!details.isArray()) throw new IllegalArgumentException("authorization_details must be a JSON array");
        ConsentDurationRequest result = null;
        for (JsonNode detail : details) {
            if (!detail.isObject() || !detail.path("type").isTextual()) {
                throw new IllegalArgumentException("Each authorization detail requires a string type");
            }
            if (!"fdx_v1.0".equals(detail.path("type").asText())) continue;
            JsonNode consent = detail.get("consentRequest");
            if (consent == null || !consent.isObject()) {
                throw new IllegalArgumentException("fdx_v1.0 authorization detail requires consentRequest");
            }
            JsonNode type = consent.get("durationType");
            String durationType = "TIME_BOUND";
            if (type != null) {
                if (!type.isTextual() || !Set.of("ONE_TIME", "PERSISTENT", "TIME_BOUND").contains(type.asText())) {
                    throw new IllegalArgumentException("Invalid consentRequest.durationType");
                }
                durationType = type.asText();
            }
            Integer period = positiveInteger(consent, "durationPeriod");
            Integer lookback = positiveInteger(consent, "lookbackPeriod");
            if (period != null && !"TIME_BOUND".equals(durationType)) {
                throw new IllegalArgumentException("durationPeriod is only supported for TIME_BOUND consent");
            }
            ConsentDurationRequest current = new ConsentDurationRequest(durationType, period, lookback);
            if (result != null && !result.equals(current)) {
                throw new IllegalArgumentException("Conflicting FDX consentRequest metadata");
            }
            result = current;
        }
        return result;
    }

    private static Integer positiveInteger(JsonNode consent, String field) {
        JsonNode value = consent.get(field);
        if (value == null) return null;
        if (!value.isIntegralNumber() || !value.canConvertToInt() || value.intValue() <= 0) {
            throw new IllegalArgumentException("consentRequest." + field + " must be a positive integer in days");
        }
        return value.intValue();
    }

    public long sharingSeconds(long selectedSeconds) {
        if ("PERSISTENT".equals(durationType)) return selectedSeconds;
        if ("ONE_TIME".equals(durationType)) {
            return com.mastercard.fdx.mock.oauth2.server.utils.OAuth2AuthorizationRequestUtils.ONE_TIME_CONTENT_SHARING_DURATION;
        }
        if (durationPeriod == null) return selectedSeconds;
        return Math.min(selectedSeconds, TimeUnit.DAYS.toSeconds(durationPeriod));
    }
}
