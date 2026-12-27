package com.rice.trade.security;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;

public class ApiRequestLogFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(ApiRequestLogFilter.class);

    private final ObjectMapper objectMapper;

    public ApiRequestLogFilter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/")
                || "OPTIONS".equalsIgnoreCase(request.getMethod());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        ContentCachingRequestWrapper wrappedRequest = new ContentCachingRequestWrapper(request);
        try {
            filterChain.doFilter(wrappedRequest, response);
        } finally {
            writeRequestLog(wrappedRequest);
        }
    }

    private void writeRequestLog(ContentCachingRequestWrapper request) {
        try {
            log.info(
                    "API request params method={} path={} query={} body={}",
                    request.getMethod(),
                    request.getRequestURI(),
                    toJson(requestParameters(request)),
                    toJson(requestBody(request))
            );
        } catch (RuntimeException ex) {
            log.warn("Failed to write API request params log", ex);
        }
    }

    private Map<String, Object> requestParameters(HttpServletRequest request) {
        Map<String, Object> parameters = new LinkedHashMap<>();
        request.getParameterMap().forEach((key, values) -> {
            if (values == null || values.length == 0) {
                parameters.put(key, "");
            } else if (values.length == 1) {
                parameters.put(key, values[0]);
            } else {
                parameters.put(key, Arrays.asList(values));
            }
        });
        return parameters;
    }

    private Object requestBody(ContentCachingRequestWrapper request) {
        String body = new String(request.getContentAsByteArray(), requestCharset(request));
        if (body.isBlank()) {
            return Map.of();
        }

        String contentType = request.getContentType();
        if (contentType != null && contentType.toLowerCase(Locale.ROOT).contains("json")) {
            try {
                return objectMapper.readTree(body);
            } catch (JsonProcessingException ignored) {
                return body;
            }
        }

        return body;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            return String.valueOf(value);
        }
    }

    private Charset requestCharset(HttpServletRequest request) {
        String encoding = request.getCharacterEncoding();
        if (encoding == null || encoding.isBlank()) {
            return StandardCharsets.UTF_8;
        }

        try {
            return Charset.forName(encoding);
        } catch (RuntimeException ex) {
            return StandardCharsets.UTF_8;
        }
    }
}
