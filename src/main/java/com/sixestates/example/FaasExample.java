package com.sixestates.example;

import com.sixestates.Idp;
import com.sixestates.type.OauthDTO;
import com.sixestates.utils.OauthUtils;
import com.sixestates.rest.v1.FaasAnalysisAdder;
import com.sixestates.rest.v1.FaasAnalysisExporter;
import com.sixestates.rest.v1.FaasAnalysisResultFetcher;
import com.sixestates.rest.v1.FaasAnalysisStatusFetcher;
import com.sixestates.rest.v1.FaasAnalysisSubmitter;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class FaasExample {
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
        String submittedApplicationId = run.call("FaaS submit", () -> submit(file));
        Integer status = run.call("FaaS status", () -> {
            String applicationId = ExampleRun.requireApplicationId(submittedApplicationId);
            return ExampleRun.awaitStatus(applicationId, () -> {
                var analysis = ExampleRun.data(FaasAnalysisStatusFetcher.fetchStatus(applicationId));
                return ExampleRun.taskStatus(analysis.getAnalysisStatusCode(), analysis.isFailed(),
                        analysis.getAnalysisErrorMsg());
            }, 2);
        });
        run.call("FaaS result", () -> {
            ExampleRun.requireReady(status, 2);
            ExampleRun.data(FaasAnalysisResultFetcher.fetchResult(
                    ExampleRun.requireApplicationId(submittedApplicationId)));
            return "Result received";
        });
        run.call("FaaS export", () -> {
            ExampleRun.requireReady(status, 2);
            return FaasAnalysisExporter.exportResult(
                    ExampleRun.requireApplicationId(submittedApplicationId)).length + " bytes";
        });
        run.call("FaaS add file", () -> {
            ExampleRun.requireReady(status, 2);
            String applicationId = ExampleRun.requireApplicationId(submittedApplicationId);
            try (InputStream input = Files.newInputStream(file)) {
                var request = new FaasAnalysisAdder.FileAdditionRequest(
                        applicationId, input, file.getFileName().toString());
                request.setHitl("false");
                return ExampleRun.data(FaasAnalysisAdder.addFiles(request));
            }
        });
    }

    private static String submit(Path file) throws IOException {
        String fileName = file.getFileName().toString();
        if (fileName.toLowerCase(Locale.ROOT).endsWith(".zip")) {
            return submitZip(file, fileName);
        }
        Path archive = Files.createTempFile("idp-faas-", ".zip");
        try {
            try (ZipOutputStream output = new ZipOutputStream(Files.newOutputStream(archive))) {
                output.putNextEntry(new ZipEntry(fileName));
                Files.copy(file, output);
                output.closeEntry();
            }
            return submitZip(archive, fileName + ".zip");
        } finally {
            Files.deleteIfExists(archive);
        }
    }

    private static String submitZip(Path archive, String fileName) throws IOException {
        try (InputStream input = Files.newInputStream(archive)) {
            var request = new FaasAnalysisSubmitter.FaasAnalysisRequest(input, fileName, "2", 0);
            request.setHitl("false");
            return ExampleRun.data(FaasAnalysisSubmitter.submit(request));
        }
    }
}
