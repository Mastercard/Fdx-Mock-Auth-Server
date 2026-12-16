# NOTICE

FDX Mock Authorization Server
Copyright (c) 2024-2026 Mastercard

This product is licensed under the Apache License, Version 2.0 (see
[LICENSE.md](LICENSE.md)).

This product includes software developed as part of the
**Spring Security** and **Spring Authorization Server** projects.

    Copyright 2020-2024 the original author or authors.

Licensed under the Apache License, Version 2.0 (the "License"); you may not use
these files except in compliance with the License. You may obtain a copy of the
License at https://www.apache.org/licenses/LICENSE-2.0

## Forked / modified upstream source files

For FDX v6.5 mock-server customization, this repository contains **copied and
modified** source files from the upstream project below. These files live under
`src/main/java/org/springframework/...` and intentionally shadow the packaged
library classes on the classpath. Each file is a copy of the pristine upstream
source for the version resolved by this build, with only the FDX-specific changes
re-applied on top, and retains the original Apache License, Version 2.0 header
plus a "Modified by Mastercard" notice (Apache License 2.0, section 4(b)).
Any divergence from upstream is a local modification made for this mock server and
is **not** endorsed by the original authors.

Upstream version referenced (aligned to the version resolved by this build):

- Spring Authorization Server — `org.springframework.security:spring-security-oauth2-authorization-server:1.4.3`

### From Spring Authorization Server (1.4.3)

- `org/springframework/security/oauth2/server/authorization/authentication/OAuth2AuthorizationCodeAuthenticationProvider.java`
- `org/springframework/security/oauth2/server/authorization/authentication/OAuth2AuthorizationCodeRequestAuthenticationProvider.java`
- `org/springframework/security/oauth2/server/authorization/authentication/OAuth2AuthorizationConsentAuthenticationProvider.java`
- `org/springframework/security/oauth2/server/authorization/authentication/OAuth2RefreshTokenAuthenticationProvider.java`
- `org/springframework/security/oauth2/server/authorization/authentication/OAuth2TokenIntrospectionAuthenticationProvider.java`
- `org/springframework/security/oauth2/server/authorization/config/annotation/web/configurers/OAuth2ConfigurerUtils.java`
- `org/springframework/security/oauth2/server/authorization/jackson2/LongMixin.java`
- `org/springframework/security/oauth2/server/authorization/jackson2/OAuth2AuthorizationServerJackson2Module.java`
- `org/springframework/security/oauth2/server/authorization/oidc/OidcProviderConfiguration.java`
- `org/springframework/security/oauth2/server/authorization/oidc/OidcProviderMetadataClaimNames.java`
- `org/springframework/security/oauth2/server/authorization/oidc/authentication/OidcClientConfigurationAuthenticationProvider.java`
- `org/springframework/security/oauth2/server/authorization/token/OAuth2RefreshTokenGenerator.java`
- `org/springframework/security/oauth2/server/authorization/web/OAuth2AuthorizationEndpointFilter.java`
- `org/springframework/security/oauth2/server/authorization/web/OAuth2TokenIntrospectionEndpointFilter.java`

---

The full text of the Apache License, Version 2.0 is available at
https://www.apache.org/licenses/LICENSE-2.0
