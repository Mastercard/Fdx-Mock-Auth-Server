/*
 * Copyright 2020-2023 the original author or authors.
 * Modified by Mastercard (2024-2026) for the FDX v6.5 mock server; see NOTICE.md for details.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.security.oauth2.server.authorization.token;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

import org.springframework.lang.Nullable;
import org.springframework.security.crypto.keygen.Base64StringKeyGenerator;
import org.springframework.security.crypto.keygen.StringKeyGenerator;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2ClientAuthenticationToken;

import static com.mastercard.fdx.mock.oauth2.server.utils.OAuth2AuthorizationRequestUtils.adjustSharingDuration;
import static com.mastercard.fdx.mock.oauth2.server.utils.OAuth2AuthorizationRequestUtils.getOAuth2AuthorizationRequest;
import static com.mastercard.fdx.mock.oauth2.server.utils.OAuth2AuthorizationRequestUtils.getSharingDuration;

/**
 * An {@link OAuth2TokenGenerator} that generates an {@link OAuth2RefreshToken}.
 *
 * <p>Based on Spring Authorization Server 1.4.3. The only FDX customization is
 * {@link #getExpiresAt(OAuth2TokenContext, Instant)}: when the authorization request
 * carries an FDX claims-sharing duration, the refresh token (which represents the
 * consent) expires at the consent expiry rather than the client's configured
 * refresh-token time-to-live.
 *
 * @author Joe Grandja
 * @since 0.2.3
 * @see OAuth2TokenGenerator
 * @see OAuth2RefreshToken
 */
public final class OAuth2RefreshTokenGenerator implements OAuth2TokenGenerator<OAuth2RefreshToken> {

	private final StringKeyGenerator refreshTokenGenerator = new Base64StringKeyGenerator(
			Base64.getUrlEncoder().withoutPadding(), 96);

	@Nullable
	@Override
	public OAuth2RefreshToken generate(OAuth2TokenContext context) {
		if (!OAuth2TokenType.REFRESH_TOKEN.equals(context.getTokenType())) {
			return null;
		}
		if (isPublicClientForAuthorizationCodeGrant(context)) {
			// Do not issue refresh token to public client
			return null;
		}

		Instant issuedAt = Instant.now();
		Instant expiresAt = getExpiresAt(context, issuedAt);
		return new OAuth2RefreshToken(this.refreshTokenGenerator.generateKey(), issuedAt, expiresAt);
	}

	/**
	 * FDX customization: if the authorization request contains an FDX claims-sharing
	 * duration, use it to determine the refresh-token (consent) expiry. Otherwise fall
	 * back to the upstream behaviour of the client's refresh-token time-to-live.
	 */
	private Instant getExpiresAt(OAuth2TokenContext context, Instant issuedAt) {
		OAuth2AuthorizationRequest authorizationRequest = getOAuth2AuthorizationRequest(context);
		if (authorizationRequest != null) {
			long sharingDuration = getSharingDuration(authorizationRequest);
			if (sharingDuration != -1) {
				OAuth2Authorization.Token<OAuth2RefreshToken> currentRefreshToken =
						context.getAuthorization().getRefreshToken();
				if (currentRefreshToken != null) {
					// Reuse the previously determined refresh-token expiry as it represents
					// the consent expiry.
					return currentRefreshToken.getToken().getExpiresAt();
				}
				return issuedAt.plus(adjustSharingDuration(sharingDuration), ChronoUnit.SECONDS);
			}
		}

		// Calculate based on the actual system refresh-token time-to-live.
		return issuedAt.plus(context.getRegisteredClient().getTokenSettings().getRefreshTokenTimeToLive());
	}

	private static boolean isPublicClientForAuthorizationCodeGrant(OAuth2TokenContext context) {
		// @formatter:off
		if (AuthorizationGrantType.AUTHORIZATION_CODE.equals(context.getAuthorizationGrantType()) &&
				(context.getAuthorizationGrant().getPrincipal() instanceof OAuth2ClientAuthenticationToken clientPrincipal)) {
			return clientPrincipal.getClientAuthenticationMethod().equals(ClientAuthenticationMethod.NONE);
		}
		// @formatter:on
		return false;
	}

}
