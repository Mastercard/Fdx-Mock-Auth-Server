package com.mastercard.fdx.mock.oauth2.server.consent;

import org.springframework.jdbc.core.ArgumentPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementSetter;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.SqlParameterValue;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.Assert;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class JdbcCustomerConsentRepository implements CustomerConsentRepository {

    // @formatter:off
    private static final String COLUMN_NAMES = "consent_id, auth_code, created_date, end_date, user_id, account_ids, status, "
            + "client_id, scopes, duration_type, duration_period, lookback_period, updated_date, revocation_reason, "
            + "revocation_other_reason, revocation_initiator";
    // @formatter:on

    private static final String TABLE_NAME = "customer_consent";

    private static final String LOAD_CUSTOMER_CONSENT_SQL = "SELECT " + COLUMN_NAMES + " FROM " + TABLE_NAME + " WHERE ";
    private static final String AUTH_CODE_FILTER = LOAD_CUSTOMER_CONSENT_SQL + "auth_code = ?";
    private static final String CUSTOMER_CONSENT_ID_FILTER = LOAD_CUSTOMER_CONSENT_SQL + "consent_id = ?";

    // @formatter:off
    private static final String INSERT_CUSTOMER_CONSENT_SQL = "INSERT INTO " + TABLE_NAME
            + "(" + COLUMN_NAMES + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String UPDATE_CUSTOMER_CONSENT_SQL = "UPDATE " + TABLE_NAME
            + " SET auth_code = ?,end_date = ?,user_id = ?,account_ids = ?,client_id = ?,scopes = ?,"
            + "duration_type = ?,duration_period = ?,lookback_period = ?,status = 'ACTIVE',"
            + "updated_date = CURRENT_TIMESTAMP, revocation_reason = NULL, revocation_other_reason = NULL,"
            + "revocation_initiator = NULL WHERE consent_id = ?";

    private static final String UPDATE_STATUS_SQL = "UPDATE " + TABLE_NAME
            + " SET status = ? WHERE consent_id = ?";

    private static final String UPDATE_REVOCATION_SQL = "UPDATE " + TABLE_NAME
            + " SET status = ?, updated_date = ?, revocation_reason = ?, revocation_other_reason = ?,"
            + " revocation_initiator = ? WHERE consent_id = ? AND UPPER(status) = 'ACTIVE'";

    private static final String INSERT_REVOCATION_EVENT_SQL = "INSERT INTO consent_revocation_event"
            + " (consent_id, status, reason, other_reason, initiator, updated_time) VALUES (?, ?, ?, ?, ?, ?)";

    private static final String LOAD_REVOCATION_EVENTS_SQL = "SELECT status, reason, other_reason, initiator,"
            + " updated_time FROM consent_revocation_event WHERE consent_id = ? ORDER BY id";
    // @formatter:on

    private final RowMapper<CustomerConsent> customerConsentRowMapper = new CustomerConsentRowMapper();

    private final JdbcOperations jdbcOperations;

    private final TransactionTemplate transactionTemplate;

    public JdbcCustomerConsentRepository(JdbcOperations jdbcOperations) {
        Assert.notNull(jdbcOperations, "jdbcOperations cannot be null");
        this.jdbcOperations = jdbcOperations;
        this.transactionTemplate = jdbcOperations instanceof JdbcTemplate template && template.getDataSource() != null
                ? new TransactionTemplate(new DataSourceTransactionManager(template.getDataSource()))
                : null;
    }

    @Override
    public void save(CustomerConsent customerConsent) {
        Assert.notNull(customerConsent, "customerConsent cannot be null");
        if(findByConsentId(customerConsent.getConsentId()) != null) {
            updateCustomerConsent(customerConsent);
        } else {
            insertCustomerConsent(customerConsent);
        }
    }

    @Override
    public CustomerConsent findByConsentId(String consentId) {
        Assert.hasText(consentId, "customerConsentId cannot be empty");
        return findBy(CUSTOMER_CONSENT_ID_FILTER, consentId);
    }

    @Override
    public CustomerConsent findByAuthCode(String authCode) {
        Assert.hasText(authCode, "authCode cannot be empty");
        return findBy(AUTH_CODE_FILTER, authCode);
    }

    private void updateCustomerConsent(CustomerConsent customerConsent) {
        List<SqlParameterValue> parameters = new ArrayList<>();
        parameters.add(new SqlParameterValue(Types.VARCHAR, customerConsent.getAuthCode()));
        parameters.add(new SqlParameterValue(Types.TIMESTAMP, customerConsent.getEndDate()));
        parameters.add(new SqlParameterValue(Types.VARCHAR, customerConsent.getUserId()));
        parameters.add(new SqlParameterValue(Types.VARCHAR, customerConsent.getAccountIds()));
        parameters.add(new SqlParameterValue(Types.VARCHAR, customerConsent.getClientId()));
        parameters.add(new SqlParameterValue(Types.VARCHAR, customerConsent.getScopes()));
        parameters.add(new SqlParameterValue(Types.VARCHAR, customerConsent.getDurationType()));
        parameters.add(new SqlParameterValue(Types.INTEGER, customerConsent.getDurationPeriod()));
        parameters.add(new SqlParameterValue(Types.INTEGER, customerConsent.getLookbackPeriod()));
        parameters.add(new SqlParameterValue(Types.VARCHAR, customerConsent.getConsentId()));
        PreparedStatementSetter pss = new ArgumentPreparedStatementSetter(parameters.toArray());
        this.jdbcOperations.update(UPDATE_CUSTOMER_CONSENT_SQL, pss);
    }

    private void insertCustomerConsent(CustomerConsent customerConsent) {
        List<SqlParameterValue> parameters = new ArrayList<>();
        parameters.add(new SqlParameterValue(Types.VARCHAR, customerConsent.getConsentId()));
        parameters.add(new SqlParameterValue(Types.VARCHAR, customerConsent.getAuthCode()));
        parameters.add(new SqlParameterValue(Types.TIMESTAMP, customerConsent.getCreatedDate()));
        parameters.add(new SqlParameterValue(Types.TIMESTAMP, customerConsent.getEndDate()));
        parameters.add(new SqlParameterValue(Types.VARCHAR, customerConsent.getUserId()));
        parameters.add(new SqlParameterValue(Types.VARCHAR, customerConsent.getAccountIds()));
        parameters.add(new SqlParameterValue(Types.VARCHAR, "ACTIVE"));
        parameters.add(new SqlParameterValue(Types.VARCHAR, customerConsent.getClientId()));
        parameters.add(new SqlParameterValue(Types.VARCHAR, customerConsent.getScopes()));
        parameters.add(new SqlParameterValue(Types.VARCHAR, customerConsent.getDurationType()));
        parameters.add(new SqlParameterValue(Types.INTEGER, customerConsent.getDurationPeriod()));
        parameters.add(new SqlParameterValue(Types.INTEGER, customerConsent.getLookbackPeriod()));
        parameters.add(new SqlParameterValue(Types.TIMESTAMP, customerConsent.getUpdatedDate()));
        parameters.add(new SqlParameterValue(Types.VARCHAR, customerConsent.getRevocationReason()));
        parameters.add(new SqlParameterValue(Types.VARCHAR, customerConsent.getRevocationOtherReason()));
        parameters.add(new SqlParameterValue(Types.VARCHAR, customerConsent.getRevocationInitiator()));
        PreparedStatementSetter pss = new ArgumentPreparedStatementSetter(parameters.toArray());
        this.jdbcOperations.update(INSERT_CUSTOMER_CONSENT_SQL, pss);
    }

    public void updateCustomerConsent(String consentId, String status) {
        List<SqlParameterValue> parameters = new ArrayList<>();
        parameters.add(new SqlParameterValue(Types.VARCHAR, status));
        parameters.add(new SqlParameterValue(Types.VARCHAR, consentId));
        PreparedStatementSetter pss = new ArgumentPreparedStatementSetter(parameters.toArray());
        this.jdbcOperations.update(UPDATE_STATUS_SQL, pss);
    }

    @Override
    public boolean updateRevocation(String consentId, String status, java.sql.Timestamp updatedDate,
                                String reason, String otherReason, String initiator) {
        List<SqlParameterValue> parameters = new ArrayList<>();
        parameters.add(new SqlParameterValue(Types.VARCHAR, status));
        parameters.add(new SqlParameterValue(Types.TIMESTAMP, updatedDate));
        parameters.add(new SqlParameterValue(Types.VARCHAR, reason));
        parameters.add(new SqlParameterValue(Types.VARCHAR, otherReason));
        parameters.add(new SqlParameterValue(Types.VARCHAR, initiator));
        parameters.add(new SqlParameterValue(Types.VARCHAR, consentId));
        PreparedStatementSetter pss = new ArgumentPreparedStatementSetter(parameters.toArray());
        Boolean revoked = inTransaction(() -> {
            // Only an ACTIVE consent can transition, so concurrent revocations record a single event.
            if (this.jdbcOperations.update(UPDATE_REVOCATION_SQL, pss) != 1) {
                return false;
            }
            this.jdbcOperations.update(INSERT_REVOCATION_EVENT_SQL, consentId, status, reason, otherReason, initiator,
                    updatedDate);
            return true;
        });
        return Boolean.TRUE.equals(revoked);
    }

    private <T> T inTransaction(java.util.function.Supplier<T> work) {
        return transactionTemplate == null ? work.get() : transactionTemplate.execute(status -> work.get());
    }

    @Override
    public List<ConsentRevocation> findRevocations(String consentId) {
        return jdbcOperations.query(LOAD_REVOCATION_EVENTS_SQL, (rs, rowNum) -> new ConsentRevocation(
                rs.getString("status"), rs.getString("reason"), rs.getString("other_reason"),
                rs.getString("initiator"), rs.getTimestamp("updated_time")), consentId);
    }

    private CustomerConsent findBy(final String filter, Object... args) {
        List<CustomerConsent> result = jdbcOperations.query(
                filter, this.customerConsentRowMapper, args);
        return !result.isEmpty() ? result.get(0) : null;
    }

    public static class CustomerConsentRowMapper implements RowMapper<CustomerConsent> {

        @Override
        public CustomerConsent mapRow(ResultSet rs, int rowNum) throws SQLException {
            return new CustomerConsent(
                    rs.getString("consent_id"),
                    rs.getTimestamp("created_date"),
                    rs.getTimestamp("end_date"),
                    rs.getString("auth_code"),
                    rs.getString("user_id"),
                    rs.getString("account_ids"),
                    rs.getString("status"),
                    rs.getString("client_id"),
                    rs.getString("scopes"),
                    rs.getString("duration_type"),
                    (Integer) rs.getObject("duration_period"),
                    (Integer) rs.getObject("lookback_period"),
                    rs.getTimestamp("updated_date"),
                    rs.getString("revocation_reason"),
                    rs.getString("revocation_other_reason"),
                    rs.getString("revocation_initiator"));
        }
    }
}
