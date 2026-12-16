CREATE TABLE customer_consent (
    consent_id varchar(100) NOT NULL,
    auth_code varchar(1000) NOT NULL,
    created_date TIMESTAMP NOT NULL,
    end_date TIMESTAMP,
    user_id varchar(100) NOT NULL,
    account_ids varchar(1000),
    status varchar(100) NOT NULL,
    client_id varchar(100),
    scopes varchar(5000),
    duration_type varchar(100),
    duration_period integer,
    lookback_period integer,
    updated_date TIMESTAMP,
    revocation_reason varchar(100),
    revocation_other_reason varchar(1000),
    revocation_initiator varchar(100),
    PRIMARY KEY (consent_id)
);

CREATE INDEX customer_consent_auth_code ON customer_consent(auth_code);
CREATE INDEX customer_consent_user_id ON customer_consent(user_id);

CREATE TABLE consent_revocation_event (
    id bigint AUTO_INCREMENT NOT NULL,
    consent_id varchar(100) NOT NULL,
    status varchar(100) NOT NULL,
    reason varchar(100),
    other_reason varchar(1000),
    initiator varchar(100),
    updated_time TIMESTAMP NOT NULL,
    PRIMARY KEY (id)
);

CREATE INDEX consent_revocation_event_consent_id ON consent_revocation_event(consent_id);