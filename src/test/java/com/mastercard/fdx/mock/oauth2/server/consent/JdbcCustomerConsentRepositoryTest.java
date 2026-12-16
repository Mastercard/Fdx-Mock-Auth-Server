package com.mastercard.fdx.mock.oauth2.server.consent;

import com.mastercard.fdx.mock.oauth2.server.utils.DateTimeHelper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;

import java.sql.Timestamp;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcCustomerConsentRepositoryTest {

    private static final String CONSENT_SCHEMA_SQL_RESOURCE = "scripts/sql/customer-consent.sql";

    private EmbeddedDatabase db;
    private JdbcOperations jdbcOperations;
    private JdbcCustomerConsentRepository jdbcCustomerConsentRepository;

    private static EmbeddedDatabase createDb(String schema) {
        // @formatter:off
        return new EmbeddedDatabaseBuilder()
                .generateUniqueName(true)
                .setType(EmbeddedDatabaseType.H2)
                .setScriptEncoding("UTF-8")
                .addScript(schema)
                .build();
        // @formatter:on
    }

    @BeforeEach
    public void setUp() {
        this.db = createDb(CONSENT_SCHEMA_SQL_RESOURCE);
        this.jdbcOperations = new JdbcTemplate(this.db);
        this.jdbcCustomerConsentRepository = new JdbcCustomerConsentRepository(this.jdbcOperations);
    }

    //----------------------------------------------------------------------------------------

    @AfterEach
    public void tearDown() {
        this.db.shutdown();
    }

    @Test
    void testFindByConsentId_NonExisting() {
        CustomerConsent customerConsent = jdbcCustomerConsentRepository.findByConsentId("Consent_ID1");
        assertNull(customerConsent);
    }

    @Test
    void persistentExpirationRemainsNullAcrossInsertAndUpdate() {
        CustomerConsent consent = new CustomerConsent("persistent", DateTimeHelper.now(), null,
                "persistent-code", "user", "account", "ACTIVE");
        consent.setDurationType("PERSISTENT");
        jdbcCustomerConsentRepository.save(consent);
        assertNull(jdbcCustomerConsentRepository.findByAuthCode("persistent-code").getEndDate());
        assertEquals("PERSISTENT", jdbcCustomerConsentRepository.findByConsentId("persistent").getDurationType());
        jdbcCustomerConsentRepository.save(consent);
        assertNull(jdbcCustomerConsentRepository.findByConsentId("persistent").getEndDate());
    }

    @Test
    void testFindByConsentId_Existing() {
        Timestamp now = DateTimeHelper.now();
        CustomerConsent exp = getCustomerConsent(now);
        CustomerConsent res = jdbcCustomerConsentRepository.findByConsentId("Consent_ID1");
        assertNotNull(res);
        assertEquals(exp.getConsentId(), res.getConsentId());
        assertEquals(exp.getAuthCode(), res.getAuthCode());
        assertEquals(exp.getEndDate(), res.getEndDate());
        assertEquals(exp.getUserId(), res.getUserId());
        assertEquals(exp.getAccountIds(), res.getAccountIds());
    }

    @Test
    void testFindByAuthCode_NonExisting() {
        CustomerConsent customerConsent = jdbcCustomerConsentRepository.findByAuthCode("AUTH_CODE");
        assertNull(customerConsent);
    }

    //----------------------------------------------------------------------------------------

    @Test
    void testFindByAuthCode_Existing() {
        Timestamp now = DateTimeHelper.now();
        CustomerConsent exp = getCustomerConsent(now);
        CustomerConsent res = jdbcCustomerConsentRepository.findByAuthCode("AUTH_CODE");
        assertNotNull(res);
        assertEquals(exp.getConsentId(), res.getConsentId());
        assertEquals(exp.getAuthCode(), res.getAuthCode());
        assertEquals(exp.getEndDate(), res.getEndDate());
        assertEquals(exp.getUserId(), res.getUserId());
        assertEquals(exp.getAccountIds(), res.getAccountIds());
    }

    private CustomerConsent getCustomerConsent(Timestamp now) {
        CustomerConsent exp = new CustomerConsent(
                "Consent_ID1", now, now, "AUTH_CODE", "USER_ID", "ACC1,ACC2", "Active");
        jdbcCustomerConsentRepository.save(exp);
        return exp;
    }

    @Test
    void testSave_Existing() {
        Timestamp now = DateTimeHelper.now();
        CustomerConsent exp = getCustomerConsent(now);
        CustomerConsent exp2 = new CustomerConsent(
                "Consent_ID1", now, now, "AUTH_CODE2", "USER_ID2", "ACC1,ACC3", "Active");
        jdbcCustomerConsentRepository.save(exp2);
        CustomerConsent res = jdbcCustomerConsentRepository.findByConsentId(exp.getConsentId());
        assertNotNull(res);
        assertEquals(exp2.getConsentId(), res.getConsentId());
        assertEquals(exp2.getAuthCode(), res.getAuthCode());
        assertEquals(exp2.getEndDate(), res.getEndDate());
        assertEquals(exp2.getUserId(), res.getUserId());
        assertEquals(exp2.getAccountIds(), res.getAccountIds());
        assertEquals("ACTIVE", res.getStatus());
        assertNotNull(res.getUpdatedDate());
    }

    @Test
    void testUpdateRevocationStoresRevocationDetails() {
        Timestamp now = DateTimeHelper.now();
        getCustomerConsent(now);
        assertTrue(jdbcCustomerConsentRepository.updateRevocation(
                "Consent_ID1", "REVOKED", now, "OTHER", "Call center request", "INDIVIDUAL"));
        assertFalse(jdbcCustomerConsentRepository.updateRevocation(
                "Consent_ID1", "REVOKED", now, "USER_ACTION", null, "DATA_RECIPIENT"),
                "an already revoked consent must not transition or record a second event");

        CustomerConsent revoked = jdbcCustomerConsentRepository.findByConsentId("Consent_ID1");
        assertEquals("REVOKED", revoked.getStatus());
        assertEquals(now, revoked.getUpdatedDate());
        assertEquals("OTHER", revoked.getRevocationReason());
        assertEquals("Call center request", revoked.getRevocationOtherReason());
        assertEquals("INDIVIDUAL", revoked.getRevocationInitiator());

        var events = jdbcCustomerConsentRepository.findRevocations("Consent_ID1");
        assertEquals(1, events.size());
        assertEquals("REVOKED", events.get(0).getStatus());
        assertEquals("OTHER", events.get(0).getReason());
        assertEquals("Call center request", events.get(0).getOtherReason());
        assertEquals("INDIVIDUAL", events.get(0).getInitiator());
        assertEquals(now, events.get(0).getUpdatedTime());
        assertEquals(0, jdbcCustomerConsentRepository.findRevocations("unknown").size());
    }

    @Test
    void testSaveAndLoadV65ConsentMetadata() {
        Timestamp now = DateTimeHelper.now();
        CustomerConsent consent = new CustomerConsent(
                "Consent_V65", now, new Timestamp(now.getTime() + 86_400_000L),
                "AUTH_CODE_V65", "USER_ID", "ACC1,ACC2", "ACTIVE",
                "client-id", "fdx:accountbasic:read fdx:transactions:read",
                "TIME_BOUND", 1, 30, null, null, null, null);

        jdbcCustomerConsentRepository.save(consent);

        CustomerConsent loaded = jdbcCustomerConsentRepository.findByConsentId("Consent_V65");
        assertEquals("client-id", loaded.getClientId());
        assertEquals(consent.getScopes(), loaded.getScopes());
        assertEquals("TIME_BOUND", loaded.getDurationType());
        assertEquals(1, loaded.getDurationPeriod());
        assertEquals(30, loaded.getLookbackPeriod());
    }
}