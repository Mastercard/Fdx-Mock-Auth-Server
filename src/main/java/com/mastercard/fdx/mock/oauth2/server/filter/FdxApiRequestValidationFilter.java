package com.mastercard.fdx.mock.oauth2.server.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mastercard.fdx.mock.oauth2.server.common.FdxError;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
public class FdxApiRequestValidationFilter extends OncePerRequestFilter {

    private static final String FDX_API_PREFIX = "/fdx/v6/";
    private static final String INTERACTION_ID = "x-fapi-interaction-id";

    private final ObjectMapper objectMapper;

    public FdxApiRequestValidationFilter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getServletPath().startsWith(FDX_API_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String interactionId = request.getHeader(INTERACTION_ID);
        if (!isUuid(interactionId)) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(response.getOutputStream(),
                    new FdxError(request.getServletPath().startsWith("/fdx/v6/consents/") ? "401" : "INVALID_INTERACTION_ID",
                            "A valid x-fapi-interaction-id UUID is required", null));
            return;
        }

        response.setHeader(INTERACTION_ID, interactionId);
        filterChain.doFilter(request, response);
    }

    // NOTE: This x-fapi-interaction-id UUID check is intentionally duplicated in the
    // resource server's FdxApiInteractionIdInterceptor. The two modules are separate
    // repositories with no shared library; keep both implementations in sync.
    private static boolean isUuid(String value) {
        if (value == null || value.length() != 36) {
            return false;
        }
        try {
            return UUID.fromString(value).toString().equalsIgnoreCase(value);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
