package com.sixestates.example;

import com.sixestates.Idp;
import com.sixestates.type.OauthDTO;
import com.sixestates.utils.OauthUtils;
import com.sixestates.rest.v1.crossdocmatch.CDMApi;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class CDMExample {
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
        run(run, FILE_PATH, "CDM_GROUP_100", "CBKS");
        run.finish();
    }

    static void run(ExampleRun run, Path file, String groupCode, String fileType) {
        String submittedApplicationId = run.call("Cross-document match submit", () -> {
            try (InputStream input = Files.newInputStream(file)) {
                var request = new CDMApi.CDMSubmitRequest();
                request.setHitl(false);
                request.setMatchingGroupCode(groupCode);
                var document = new CDMApi.FileParam(input, file.getFileName().toString());
                document.setDocType(fileType);
                request.addFileParam(document);
                return ExampleRun.data(CDMApi.submit(request));
            }
        });
        Integer status = run.call("Cross-document match status", () -> {
            String applicationId = ExampleRun.requireApplicationId(submittedApplicationId);
            return ExampleRun.awaitStatus(applicationId, () -> {
                int code = ExampleRun.data(CDMApi.queryStatus(applicationId));
                return ExampleRun.taskStatus(code, code < 0, "Cross-document matching did not succeed");
            }, 100);
        });
        run.call("Cross-document match ZIP export", () -> download(submittedApplicationId, status, true));
        run.call("Cross-document match Excel export", () -> download(submittedApplicationId, status, false));
    }

    private static String download(String submittedApplicationId, Integer status, boolean zip) throws IOException {
        ExampleRun.requireReady(status, 100);
        return ExampleRun.downloadedBytes(CDMApi.downloadResult(
                ExampleRun.requireApplicationId(submittedApplicationId), zip)) + " bytes";
    }
}
