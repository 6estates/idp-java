package com.sixestates.example;

import com.sixestates.Idp;
import com.sixestates.exception.IdpException;
import com.sixestates.type.OauthDTO;
import com.sixestates.utils.OauthUtils;
import com.sixestates.rest.v1.docAgent.DocumentAgentExporter;
import com.sixestates.rest.v1.docAgent.DocumentAgentStatusFetcher;
import com.sixestates.rest.v1.docAgent.DocumentAgentSubmitter;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class DocAgentExample {
    private static final Path FILE_PATH = Path.of("src/main/resources/files/docagent.pdf");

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
        run(run, FILE_PATH, "MYTE");
        run.finish();
    }

    static void run(ExampleRun run, Path file, String flowCode) {
        String submittedApplicationId = run.call("Document Agent submit", () -> {
            try (InputStream input = Files.newInputStream(file)) {
                var request = new DocumentAgentSubmitter.DocumentAgentRequest(
                        flowCode, input, file.getFileName().toString());
                return ExampleRun.data(DocumentAgentSubmitter.submit(request));
            } catch (IdpException | IllegalStateException e) {
                throw new IllegalStateException("flowCode=" + flowCode + ": " + e.getMessage(), e);
            }
        });
        Integer status = run.call("Document Agent status", () -> {
            String applicationId = ExampleRun.requireApplicationId(submittedApplicationId);
            return ExampleRun.awaitStatus(applicationId, () -> {
                var task = ExampleRun.data(DocumentAgentStatusFetcher.fetchStatus(applicationId));
                return ExampleRun.taskStatus(task.getStatusCode(), task.isFailed(), task.getErrorMsg());
            }, 11);
        });
        run.call("Document Agent export", () -> {
            ExampleRun.requireReady(status, 11);
            return DocumentAgentExporter.exportResult(
                    ExampleRun.requireApplicationId(submittedApplicationId)).length + " bytes";
        });
    }
}
