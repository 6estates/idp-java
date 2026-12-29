package com.sixestates.example;

import com.sixestates.Idp;
import com.sixestates.type.OauthDTO;
import com.sixestates.utils.OauthUtils;
import com.sixestates.rest.v1.ExtractSubmitter;
import com.sixestates.rest.v1.ResultExtractor;
import com.sixestates.type.FileInfo;
import com.sixestates.type.TaskDTO;
import com.sixestates.type.TaskInfo;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class Example {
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
        run(run, FILE_PATH, "CBKS");
        run.finish();
    }

    static void run(ExampleRun run, Path file, String fileType) {
        String submittedApplicationId = run.call("Extract submit", () -> submit(file, fileType, null));
        run.call("Extract result", () -> {
            String applicationId = ExampleRun.requireApplicationId(submittedApplicationId);
            // This endpoint returns the task status and extraction result together.
            return ExampleRun.awaitStatus(applicationId, () -> {
                var result = ResultExtractor.extractResultByApplicationId(applicationId);
                Integer code = result.getStatusCode();
                return code != null ? code.toString() : result.getTaskStatus();
            }, status -> "2".equals(status) || "3".equals(status) || "9".equals(status)
                    || "Done".equalsIgnoreCase(status));
        });
    }

    static String submit(Path file, String fileType, String callbackUrl) throws IOException {
        try (InputStream input = Files.newInputStream(file)) {
            TaskInfo task = TaskInfo.builder()
                    .fileInfos(List.of(new FileInfo(file.getFileName().toString(), input)))
                    .fileType(fileType)
                    .hitl(false)
                    .callback(callbackUrl)
                    .build();
            TaskDTO response = ExtractSubmitter.submit(task);
            if (response.getStatus() != 200 || response.getData() == null || response.getData().isBlank()) {
                throw new IllegalStateException("Status " + response.getStatus() + ", error "
                        + response.getErrorCode() + ": " + response.getMessage());
            }
            return response.getData();
        }
    }
}
