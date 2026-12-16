package com.mastercard.fdx.mock.oauth2.server.consent;

import org.springframework.lang.Nullable;

public interface CustomerConsentRepository {

    void save(CustomerConsent customerConsent);

    @Nullable
    CustomerConsent findByConsentId(String cdrArrangementId);

    @Nullable
    CustomerConsent findByAuthCode(String authCode);

	void updateCustomerConsent(String consentId, String status);

	/**
	 * Revokes an ACTIVE consent and records the revocation event atomically.
	 * @return {@code false} when the consent was no longer ACTIVE, e.g. a concurrent revocation won
	 */
	boolean updateRevocation(String consentId, String status, java.sql.Timestamp updatedDate,
	                      String reason, String otherReason, String initiator);

	/** Revocation lifecycle events of the consent, oldest first. */
	java.util.List<ConsentRevocation> findRevocations(String consentId);
}
