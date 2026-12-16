package com.mastercard.fdx.mock.oauth2.server.utils;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

import java.util.HashMap;
import java.util.Map;

public class RequestWrapper extends HttpServletRequestWrapper {

    private final Map<String, String[]> requestParams = new HashMap<>();

    public RequestWrapper(HttpServletRequest request) {
        super(request);

        this.requestParams.putAll(request.getParameterMap());
    }

    @Override
    public Map<String, String[]> getParameterMap() {
        return requestParams;
    }

    @Override
    public String getParameter(String name) {
        String[] values = requestParams.get(name);
        return values == null || values.length == 0 ? null : values[0];
    }

    @Override
    public String[] getParameterValues(String name) {
        return requestParams.get(name);
    }

    @Override
    public java.util.Enumeration<String> getParameterNames() {
        return java.util.Collections.enumeration(requestParams.keySet());
    }

    /**
     * Rebuilds the query string from the (possibly injected) parameter map so that downstream
     * Spring Authorization Server parsing, which only retains a parameter when its key is a
     * substring of {@link HttpServletRequest#getQueryString()}, keeps parameters injected by the
     * authorize filters (e.g. {@code authorization_details} forwarded from a PAR request).
     */
    @Override
    public String getQueryString() {
        if (!"GET".equalsIgnoreCase(getMethod()) || requestParams.isEmpty()) {
            return super.getQueryString();
        }
        StringBuilder query = new StringBuilder();
        for (Map.Entry<String, String[]> entry : requestParams.entrySet()) {
            String encodedKey = java.net.URLEncoder.encode(entry.getKey(), java.nio.charset.StandardCharsets.UTF_8);
            String[] values = entry.getValue();
            if (values == null || values.length == 0) {
                if (query.length() > 0) {
                    query.append('&');
                }
                query.append(encodedKey);
                continue;
            }
            for (String value : values) {
                if (query.length() > 0) {
                    query.append('&');
                }
                query.append(encodedKey).append('=')
                        .append(java.net.URLEncoder.encode(value == null ? "" : value,
                                java.nio.charset.StandardCharsets.UTF_8));
            }
        }
        return query.toString();
    }
}
