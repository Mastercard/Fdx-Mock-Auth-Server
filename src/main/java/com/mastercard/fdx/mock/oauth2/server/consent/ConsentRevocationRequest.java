package com.mastercard.fdx.mock.oauth2.server.consent;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ConsentRevocationRequest {

    private String reason;
    private String otherReason;
    private String initiator;
}
