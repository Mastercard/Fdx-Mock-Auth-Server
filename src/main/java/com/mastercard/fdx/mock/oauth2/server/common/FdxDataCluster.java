package com.mastercard.fdx.mock.oauth2.server.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum FdxDataCluster {
	ACCOUNT_BASIC("fdx:accountbasic:read"),
	ACCOUNT_DETAILED("fdx:accountdetailed:read"),
	ACCOUNT_PAYMENTS("fdx:accountpayments:read"),
	BALANCES("fdx:balances:read"),
	BILLS("fdx:bills:read"),
	CUSTOMER_CONTACT("fdx:customercontact:read"),
	CUSTOMER_PERSONAL("fdx:customerpersonal:read"),
	IMAGES("fdx:images:read"),
	INVESTMENTS("fdx:investments:read"),
	NOTIFICATIONS("fdx:notifications:subscribe"),
	PAYMENT_SUPPORT("fdx:paymentsupport:read"),
	REWARDS("fdx:rewards:read"),
	SCHEDULED_PAYMENTS("fdx:scheduledpayments:read"),
	SOCIAL_SECURITY_NUMBER("fdx:socialsecurity:read"),
	STATEMENTS("fdx:statements:read"),
	TAX("fdx:tax:read"),
	TERMS_AND_CONDITIONS("fdx:termsconditions:read"),
	TRANSACTIONS("fdx:transactions:read"),
	TRANSFERS("fdx:transfers:read");

	String scope;
}
