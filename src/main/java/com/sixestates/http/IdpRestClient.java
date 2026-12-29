package com.sixestates.http;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.sixestates.exception.AuthenticationException;

import org.apache.http.client.config.RequestConfig;
import org.apache.http.config.SocketConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Predicate;
import java.util.Map;
import java.util.List;

public class IdpRestClient {

    public static final int HTTP_STATUS_CODE_CREATED = 201;
    public static final int HTTP_STATUS_CODE_NO_CONTENT = 204;
    public static final int HTTP_STATUS_CODE_OK = 200;
    public static final Predicate<Integer> SUCCESS = i -> i != null && i >= 200 && i < 400;

    private final ObjectMapper objectMapper;
    private final String authorization;
    private final HttpClient httpClient;
    private static final Logger logger = LoggerFactory.getLogger(IdpRestClient.class);

    /**
     * Create an IDP client with default HTTP settings.
     *
     * @param authorization OAuth 2.0 Authorization header value
     */
    public IdpRestClient(final String authorization) {
        this(authorization, new NetworkHttpClient());
    }

    /**
     * Create an IDP client with custom HTTP settings.
     *
     * @param authorization OAuth 2.0 Authorization header value
     * @param requestConfig HTTP request configuration
     * @param socketConfig HTTP socket configuration
     */
    public IdpRestClient(final String authorization, final RequestConfig requestConfig, final SocketConfig socketConfig) {
        this(authorization, new NetworkHttpClient(requestConfig, socketConfig));
    }

    private IdpRestClient(final String authorization, final HttpClient httpClient) {
        if (authorization == null || authorization.isBlank()) {
            throw new AuthenticationException("Authorization must not be blank");
        }
        this.authorization = authorization;
        this.objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        this.httpClient = httpClient;
    }

    /**
     * Make a request to Idp.
     *
     * @param request request to make
     * @return Response object
     */
    public Response request(final Request request) {
        request.setAuthorization(authorization);
        logRequest(request);
        Response response = httpClient.reliableRequest(request);

        if (logger.isDebugEnabled()) {
            logger.debug("status code: {}", response.getStatusCode());
            org.apache.http.Header[] responseHeaders = response.getHeaders();
            logger.debug("response headers:");
            for (int i = 0; i < responseHeaders.length; i++) {
                logger.debug("responseHeader: {}", responseHeaders[i]);
            }
        }

        return response;
    }

    public ObjectMapper getObjectMapper() {
        return objectMapper;
    }

    public HttpClient getHttpClient() {
        return httpClient;
    }



    /**
     * Logging debug information about HTTP request.
     */
    public void logRequest(final Request request) {
        if (logger.isDebugEnabled()) {
            logger.debug("-- BEGIN Idp API Request --");
            logger.debug("request method: " + request.getMethod());
            logger.debug("request URL: " + request.constructURL().toString());
            final Map<String, List<String>> headerParams = request.getHeaderParams();


            if (headerParams != null && !headerParams.isEmpty()) {
                logger.debug("header parameters: ");
                for (String key : headerParams.keySet()) {
                    if (!key.toLowerCase().contains("authorization")) {
                        logger.debug(key + ": " + headerParams.get(key));
                    }
                }
            }

            logger.debug("-- END Idp API Request --");
        }
    }

}

