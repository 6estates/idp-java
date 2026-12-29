package com.sixestates.example;

import com.sixestates.Idp;
import com.sixestates.type.OauthDTO;
import com.sixestates.utils.OauthUtils;
import com.sixestates.http.IdpRestClient;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.config.SocketConfig;

public class CustomHTTPClientExample {
    public static void main(String[] ignored) {
        String clientId = ExampleCredentials.clientId(null);
        String clientSecret = ExampleCredentials.clientSecret(null);
        OauthDTO oauthDTO = OauthUtils.getIDPAuthorization(clientId, clientSecret);
        Idp.initAuthorization(oauthDTO.getData().getValue());

        RequestConfig requestConfig = RequestConfig.custom()
                .setConnectTimeout(10_000)
                .setConnectionRequestTimeout(30_000)
                .setSocketTimeout(60_000)
                .build();
        SocketConfig socketConfig = SocketConfig.custom().setSoTimeout(60_000).build();
        Idp.setRestClient(new IdpRestClient(oauthDTO.getData().getValue(), requestConfig, socketConfig));

        ExampleRun run = new ExampleRun();
        QuotaExample.run(run);
        run.finish();
    }
}
