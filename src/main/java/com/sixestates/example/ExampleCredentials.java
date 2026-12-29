package com.sixestates.example;

final class ExampleCredentials {
    // Fill these in locally when running examples without environment variables.
    private static final String DEFAULT_CLIENT_ID = "xxxx";
    private static final String DEFAULT_CLIENT_SECRET = "xxxx";

    private ExampleCredentials() {}

    static String clientId(String suppliedClientId) {
        return resolve(suppliedClientId, "IDP_CLIENT_ID", DEFAULT_CLIENT_ID);
    }

    static String clientSecret(String suppliedClientSecret) {
        return resolve(suppliedClientSecret, "IDP_CLIENT_SECRET", DEFAULT_CLIENT_SECRET);
    }

    private static String resolve(String supplied, String variable, String fallback) {
        if (supplied != null && !supplied.isBlank()) {
            return supplied;
        }
        String configured = System.getenv(variable);
        return configured == null || configured.isBlank() ? fallback : configured;
    }
}
