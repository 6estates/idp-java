package com.sixestates.example;

import com.sixestates.Idp;
import com.sixestates.enums.SplitAndExtStatusEnum;
import com.sixestates.exception.IdpException;
import com.sixestates.type.OauthDTO;
import com.sixestates.utils.OauthUtils;
import com.sixestates.rest.v1.splitext.SplitExtractionDownloader;
import com.sixestates.rest.v1.splitext.SplitExtractionStatusFetcher;
import com.sixestates.rest.v1.splitext.SplitExtractionSubmitter;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class SplitExtExample {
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
        run(run, FILE_PATH, 17);
        run.finish();
    }

    static void run(ExampleRun run, Path file, int groupId) {
        String submittedApplicationId = run.call("Split extraction submit", () -> {
            try (InputStream input = Files.newInputStream(file)) {
                var request = new SplitExtractionSubmitter.SplitExtractionRequest(
                        input, file.getFileName().toString(), groupId);
                request.setReqFrom(1);
                request.setHitl(false);
                request.setExtractMode(0);
                request.setDetectMode(1);
                try {
                    return ExampleRun.data(SplitExtractionSubmitter.submit(request));
                } catch (IdpException | IllegalStateException e) {
                    throw new IllegalStateException("groupId=" + groupId + ", detectMode="
                            + request.getDetectMode() + ": " + e.getMessage(), e);
                }
            }
        });
        Integer status = run.call("Split extraction status", () -> {
            String applicationId = ExampleRun.requireApplicationId(submittedApplicationId);
            return ExampleRun.awaitStatus(applicationId, () -> {
                int code;
                try {
                    code = ExampleRun.data(SplitExtractionStatusFetcher.fetchStatus(applicationId));
                } catch (IdpException | IllegalStateException e) {
                    throw new IllegalStateException("applicationId=" + applicationId + ": " + e.getMessage(), e);
                }
                if (code < 0) {
                    String reason = failureReason(code);
                    throw new IllegalStateException("applicationId=" + applicationId + ", status=" + code
                            + " (" + reason + "). Check that the detection group supports the uploaded document.");
                }
                return code;
            }, SplitAndExtStatusEnum.Success.getValue());
        });
        run.call("Split extraction download", () -> {
            ExampleRun.requireReady(status, SplitAndExtStatusEnum.Success.getValue());
            return SplitExtractionDownloader.downloadResult(
                    ExampleRun.requireApplicationId(submittedApplicationId)).length + " bytes";
        });
    }

    private static String failureReason(int status) {
        switch (status) {
            case -10:
                return SplitAndExtStatusEnum.Extraction_Failed.getMsg();
            case -20:
                return SplitAndExtStatusEnum.Invalid.getMsg();
            case -21:
            case -12:
                return SplitAndExtStatusEnum.Unreadable.getMsg();
            default:
                return "Split extraction failed";
        }
    }
}
