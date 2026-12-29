package com.sixestates.example;

import com.sixestates.Idp;
import com.sixestates.type.OauthDTO;
import com.sixestates.utils.OauthUtils;
import com.sixestates.rest.v1.digitization.DigitizationApi;
import com.sixestates.rest.v1.model.DigitizationResultRequest;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class DigitizationExample {
    private static final Path FILE_PATH = Path.of("src/main/resources/files/CBKS.pdf");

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
        run(run, FILE_PATH);
        run.finish();
    }

    static void run(ExampleRun run, Path file) {
        String submittedApplicationId = run.call("Digitization submit", () -> {
            try (InputStream input = Files.newInputStream(file)) {
                return ExampleRun.data(DigitizationApi.submit(input, file.getFileName().toString()));
            }
        });
        Integer status = run.call("Digitization status", () -> {
            String applicationId = ExampleRun.requireApplicationId(submittedApplicationId);
            return ExampleRun.awaitStatus(applicationId, () -> {
                int code = ExampleRun.data(DigitizationApi.queryStatus(applicationId));
                return ExampleRun.taskStatus(code, code < 0, "Digitization did not succeed");
            }, 100);
        });
        run.call("Digitization export", () -> {
            ExampleRun.requireReady(status, 100);
            String applicationId = ExampleRun.requireApplicationId(submittedApplicationId);
            var request = new DigitizationResultRequest(applicationId, 1);
            return ExampleRun.downloadedBytes(DigitizationApi.downloadResult(request)) + " bytes";
        });
    }
}
