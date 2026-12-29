package com.sixestates.example;

import com.sixestates.Idp;
import com.sixestates.rest.v1.quota.QuotaFetcher;
import com.sixestates.type.OauthDTO;
import com.sixestates.utils.OauthUtils;

import java.util.concurrent.TimeUnit;

public class RefreshingAuthorizationExample {
    private static final long REFRESH_MARGIN_SECONDS = 60;

    private final String clientId;
    private final String clientSecret;
    private boolean initialized;
    private long expiresAtNanos;
    private long refreshAtNanos;

    public RefreshingAuthorizationExample(String clientId, String clientSecret) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    public synchronized void refreshIfNeeded() {
        long now = System.nanoTime();
        if (initialized && now - refreshAtNanos < 0) {
            return;
        }

        OauthDTO oauthDTO = OauthUtils.getIDPAuthorization(clientId, clientSecret);
        long lifetimeSeconds = oauthDTO.getData().getExpiresIn();
        if (lifetimeSeconds <= 0) {
            throw new IllegalStateException("OAuth response has no positive expiresIn value");
        }
        long lifetimeNanos = TimeUnit.SECONDS.toNanos(lifetimeSeconds);
        long marginNanos = Math.min(TimeUnit.SECONDS.toNanos(REFRESH_MARGIN_SECONDS), lifetimeNanos / 2);
        expiresAtNanos = now + lifetimeNanos;
        refreshAtNanos = expiresAtNanos - marginNanos;
        Idp.initAuthorization(oauthDTO.getData().getValue());
        initialized = true;

        System.out.println("Authorization expires at (Unix ms): " + oauthDTO.getData().getExpiration());
    }

    public synchronized long remainingSeconds() {
        if (!initialized) {
            return 0;
        }
        return Math.max(0, TimeUnit.NANOSECONDS.toSeconds(expiresAtNanos - System.nanoTime()));
    }

    public static void main(String[] ignored) {
        String idpHost = null;   // Default: https://idp-sea.6estates.com
        String oauthHost = null; // Default: https://oauth-sea.6estates.com
        Idp.setHosts(idpHost, oauthHost);

        String clientId = ExampleCredentials.clientId(null);
        String clientSecret = ExampleCredentials.clientSecret(null);
        var authorization = new RefreshingAuthorizationExample(clientId, clientSecret);

        // Call these before every IDP request that uses this authorization.
        authorization.refreshIfNeeded();
        System.out.println("Remaining seconds: " + authorization.remainingSeconds());
        System.out.println(QuotaFetcher.fetchQuota());
    }
}
