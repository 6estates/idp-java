package com.sixestates.example;

import com.sixestates.Idp;
import com.sixestates.exception.ApiException;
import com.sixestates.type.OauthDTO;
import com.sixestates.utils.OauthUtils;

import java.nio.file.Files;
import java.nio.file.Path;

public class AllApisExample {
    private static final Path FILE_PATH = Path.of("src/main/resources/files/CBKS.pdf");

    private static final String HITL_APPLICATION_ID = null;

    public static void main(String[] ignored) {
        // Set the two base URLs for your deployment before requesting OAuth authorization.
        String idpHost = null;   // Default: https://idp-sea.6estates.com
        String oauthHost = null; // Default: https://oauth-sea.6estates.com
        String clientId = ExampleCredentials.clientId(null);
        String clientSecret = ExampleCredentials.clientSecret(null);
        run(clientId, clientSecret, idpHost, oauthHost, FILE_PATH, HITL_APPLICATION_ID);
    }

    public static void run(String clientId, String clientSecret) {
        run(clientId, clientSecret, null, null);
    }

    public static void run(String clientId, String clientSecret, String idpHost, String oauthHost) {
        run(clientId, clientSecret, idpHost, oauthHost, FILE_PATH, null);
    }

    public static void run(String clientId, String clientSecret, String idpHost, String oauthHost,
                           Path file, String hitlApplicationId) {
        if (!Files.isRegularFile(file) || !Files.isReadable(file)) {
            throw new IllegalArgumentException("Pass a readable input file. Current path: " + file);
        }
        if (idpHost != null || oauthHost != null) {
            Idp.setHosts(idpHost != null ? idpHost : Idp.getIdpHost(),
                    oauthHost != null ? oauthHost : Idp.getOauthHost());
        }
        clientId = ExampleCredentials.clientId(clientId);
        clientSecret = ExampleCredentials.clientSecret(clientSecret);
        try {
            OauthDTO oauthDTO = OauthUtils.getIDPAuthorization(clientId, clientSecret);
            Idp.initAuthorization(oauthDTO.getData().getValue());
        } catch (ApiException exception) {
            if (exception.getMessage() != null && exception.getMessage().contains("client not registered")) {
                throw new IllegalStateException(
                        "OAuth client is not registered at " + Idp.getOauthSafeUrl()
                                + ". Pass the registered OAuth host and matching credentials to AllApisExample.run.",
                        exception);
            }
            throw exception;
        }

        ExampleRun run = new ExampleRun();
        QuotaExample.run(run);
        Example.run(run, file, "CBKS");
        ExtHistoryExample.run(run, hitlApplicationId);
        SyncCardExample.run(run, file, "NPWP");
        SplitExtExample.run(run, file, 17);
        DocAgentExample.run(run, file, "MYTE");
        FaasExample.run(run, file);
        CDMExample.run(run, file, "CDM_GROUP_100", "CBKS");
        DigitizationExample.run(run, file);
        FsAgentExample.run(run, file);
        AIChatExample.run(run, AIChatExample.DEFAULT_MODEL);
        run.call("Local callback receiver", CallBackSocketServerExample::verifyReceiver);
        run.finish();
    }
}
