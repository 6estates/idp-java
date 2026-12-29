package com.sixestates.example;

import com.sixestates.Idp;
import com.sixestates.type.OauthDTO;
import com.sixestates.utils.OauthUtils;

public class OauthExample {
    public static void main(String[] ignored) {
        String clientId = ExampleCredentials.clientId(null);
        String clientSecret = ExampleCredentials.clientSecret(null);
        OauthDTO oauthDTO = OauthUtils.getIDPAuthorization(clientId, clientSecret);
        Idp.initAuthorization(oauthDTO.getData().getValue());
        System.out.println("OAuth authorization acquired. Expires in "
                + oauthDTO.getData().getExpiresIn() + " seconds.");
    }
}
