package com.sixestates.example;

import com.sixestates.Idp;
import com.sixestates.type.OauthDTO;
import com.sixestates.utils.OauthUtils;
import com.sixestates.rest.v1.quota.QuotaFetcher;

public class QuotaExample {
    public static void main(String[] ignored) {
        // Set the two base URLs for your deployment before requesting OAuth authorization.
        String idpHost = null;   // Default: https://idp-sea.6estates.com
        String oauthHost = null; // Default: https://oauth-sea.6estates.com
        Idp.setHosts(idpHost, oauthHost);

        String clientId = ExampleCredentials.clientId(null);
        String clientSecret = ExampleCredentials.clientSecret(null);
        OauthDTO oauthDTO = OauthUtils.getIDPAuthorization(clientId, clientSecret);
        Idp.initAuthorization(oauthDTO.getData().getValue());
        ExampleRun run = new ExampleRun();
        run(run);
        run.finish();
    }

    static void run(ExampleRun run) {
        run.call("Quota", () -> ExampleRun.data(QuotaFetcher.fetchQuota()).getQuota());
    }
}
