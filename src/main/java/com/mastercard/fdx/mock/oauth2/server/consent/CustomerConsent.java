package com.mastercard.fdx.mock.oauth2.server.consent;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.sql.Timestamp;

@Setter
@Getter
@NoArgsConstructor
public class CustomerConsent {

    private String consentId;
    private Timestamp createdDate;
    private Timestamp endDate;
    private String authCode;
    private String userId;
    private String accountIds;
    private String status;
    private String clientId;
    private String scopes;
    private String durationType;
    private Integer durationPeriod;
    private Integer lookbackPeriod;
    private Timestamp updatedDate;
    private String revocationReason;
    private String revocationOtherReason;
    private String revocationInitiator;

    public CustomerConsent(String consentId, Timestamp createdDate, Timestamp endDate, String authCode,
                           String userId, String accountIds, String status) {
        this(consentId, createdDate, endDate, authCode, userId, accountIds, status,
                null, null, null, null, null, null, null, null, null);
    }

    public CustomerConsent(String consentId, Timestamp createdDate, Timestamp endDate, String authCode,
                           String userId, String accountIds, String status, String clientId, String scopes,
                           String durationType, Integer durationPeriod, Integer lookbackPeriod,
                           Timestamp updatedDate, String revocationReason, String revocationOtherReason,
                           String revocationInitiator) {
        this.consentId = consentId;
        this.createdDate = createdDate;
        this.endDate = endDate;
        this.authCode = authCode;
        this.userId = userId;
        this.accountIds = accountIds;
        this.status = status;
        this.clientId = clientId;
        this.scopes = scopes;
        this.durationType = durationType;
        this.durationPeriod = durationPeriod;
        this.lookbackPeriod = lookbackPeriod;
        this.updatedDate = updatedDate;
        this.revocationReason = revocationReason;
        this.revocationOtherReason = revocationOtherReason;
        this.revocationInitiator = revocationInitiator;
    }

}
