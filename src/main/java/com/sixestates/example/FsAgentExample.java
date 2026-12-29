package com.sixestates.example;

import com.sixestates.Idp;
import com.sixestates.exception.IdpException;
import com.sixestates.type.OauthDTO;
import com.sixestates.utils.OauthUtils;
import com.sixestates.rest.v1.fsagent.FsAgentApi;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class FsAgentExample {
    private static final Path FILE_PATH = Path.of("src/main/resources/files/CBKS.pdf");
    private static final String EXPORT_APPLICATION_ID = "FSA243746127483005725";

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
        String submittedApplicationId = run.call("FS Agent submit", () -> {
            try (InputStream input = Files.newInputStream(file)) {
                var request = new FsAgentApi.FsAgentRequest(input, file.getFileName().toString());
                request.setHitl(false);
                return ExampleRun.data(FsAgentApi.submit(request));
            }
        });
        run.call("FS Agent status", () -> {
            String applicationId = ExampleRun.requireApplicationId(submittedApplicationId);
            try {
                var task = ExampleRun.data(FsAgentApi.queryStatus(applicationId));
                Integer statusCode = task.getStatusCode();
                if (statusCode == null) {
                    throw new IllegalStateException("The status response did not include statusCode");
                }
                return "applicationId=" + applicationId + ", statusCode=" + statusCode
                        + ", taskStatus=" + task.getStatus();
            } catch (IdpException | IllegalStateException exception) {
                throw new IllegalStateException("applicationId=" + applicationId + ": "
                        + exception.getMessage(), exception);
            }
        });
        run.call("FS Agent export", () -> "applicationId=" + EXPORT_APPLICATION_ID + ", "
                + ExampleRun.downloadedBytes(FsAgentApi.downloadResult(EXPORT_APPLICATION_ID)) + " bytes");
    }
}
