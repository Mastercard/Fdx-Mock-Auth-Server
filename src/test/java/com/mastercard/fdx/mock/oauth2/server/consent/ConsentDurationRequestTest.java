package com.mastercard.fdx.mock.oauth2.server.consent;

import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConsentDurationRequestTest {
    private String details(String fields) {
        return "[{\"type\":\"fdx_v1.0\",\"consentRequest\":{" + fields + "}}]";
    }

    @Test
    void exactEnumsAndDayPeriods() {
        for (String type : List.of("ONE_TIME", "PERSISTENT", "TIME_BOUND")) {
            assertEquals(type, ConsentDurationRequest.from(Map.of("authorization_details",
                    details("\"durationType\":\"" + type + "\""))).durationType());
        }
        var duration = ConsentDurationRequest.from(Map.of("authorization_details",
                details("\"durationType\":\"TIME_BOUND\",\"durationPeriod\":30,\"lookbackPeriod\":60")));
        assertEquals(30, duration.durationPeriod());
        assertEquals(60, duration.lookbackPeriod());
        assertEquals(30 * 86400L, duration.sharingSeconds(365 * 86400L));
        assertEquals(86400L, duration.sharingSeconds(86400L));
    }

    @Test
    void absentMetadataKeepsBoundedDefault() {
        assertEquals(ConsentDurationRequest.DEFAULT, ConsentDurationRequest.from(Map.of()));
        assertEquals(ConsentDurationRequest.DEFAULT,
                ConsentDurationRequest.from(Map.of("authorization_details", "[]")));
        assertEquals(ConsentDurationRequest.DEFAULT,
                ConsentDurationRequest.from(Map.of("authorization_details", details(""))));
    }

    @Test
    void rejectsInvalidAndUnreadMetadata() {
        for (String invalid : List.of("{}", "null", "\"bad\"", "[{}]", "not-json", "[] []",
                details("\"durationType\":\"persistent\""), details("\"durationType\":123"),
                details("\"durationType\":null"), details("\"durationPeriod\":0"),
                details("\"durationType\":\"ONE_TIME\",\"durationType\":\"PERSISTENT\""),
                details("\"durationPeriod\":1.5"), details("\"durationPeriod\":\"30\""),
                details("\"lookbackPeriod\":-1"), details("\"durationType\":\"PERSISTENT\",\"durationPeriod\":30"),
                "[{\"type\":\"fdx_v1.0\"}]")) {
            assertThrows(IllegalArgumentException.class,
                    () -> ConsentDurationRequest.from(Map.of("authorization_details", invalid)), invalid);
        }
    }

    @Test
    void signedRequestClaimsAndOuterDetailsMustAgree() throws Exception {
        String outer = details("\"durationType\":\"PERSISTENT\",\"lookbackPeriod\":60");
        Object claim = new com.fasterxml.jackson.databind.ObjectMapper().readValue(outer, List.class);
        String request = new PlainJWT(new JWTClaimsSet.Builder().claim("authorization_details", claim).build()).serialize();
        assertEquals("PERSISTENT", ConsentDurationRequest.from(Map.of("request", request)).durationType());
        assertEquals("PERSISTENT", ConsentDurationRequest.from(Map.of("request", request,
                "authorization_details", outer)).durationType());
        assertThrows(IllegalArgumentException.class, () -> ConsentDurationRequest.from(Map.of("request", request,
                "authorization_details", details("\"durationType\":\"ONE_TIME\""))));
        String form = "client_id=client&request=" + request;
        assertEquals(new com.fasterxml.jackson.databind.ObjectMapper().readTree(outer),
                new com.fasterxml.jackson.databind.ObjectMapper().readTree(
                        ConsentDurationRequest.authorizationDetailsFromForm(form)));
        assertEquals("[]", ConsentDurationRequest.authorizationDetailsFromForm("client_id=client"));
    }

    @Test
    void conflictingEntriesAndDuplicateFormFieldsRejected() {
        String first = details("\"durationType\":\"ONE_TIME\"");
        String second = details("\"durationType\":\"PERSISTENT\"");
        assertThrows(IllegalArgumentException.class, () -> ConsentDurationRequest.from(Map.of("authorization_details",
                first.substring(0, first.length() - 1) + "," + second.substring(1))));
        assertThrows(IllegalArgumentException.class,
                () -> ConsentDurationRequest.fromForm("authorization_details=[]&authorization_details=[]"));
    }
}
