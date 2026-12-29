package com.sixestates.example;

import com.sixestates.Idp;
import com.sixestates.type.OauthDTO;
import com.sixestates.utils.OauthUtils;
import com.sixestates.rest.v1.SyncCardExtractor;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class SyncCardExample {
    private static final Path FILE_PATH = Path.of("src/main/resources/files/sync_card.pdf");

    public static void main(String[] ignored) {
        String clientId = ExampleCredentials.clientId(null);
        String clientSecret = ExampleCredentials.clientSecret(null);
        OauthDTO oauthDTO = OauthUtils.getIDPAuthorization(clientId, clientSecret);
        Idp.initAuthorization(oauthDTO.getData().getValue());
        ExampleRun run = new ExampleRun();
        run(run, FILE_PATH, "NPWP");
        run.finish();
    }

    static void run(ExampleRun run, Path file, String cardType) {
        run.call("Sync card extract", () -> {
            try (InputStream input = Files.newInputStream(file)) {
                var request = new SyncCardExtractor.CardExtractionRequest(
                        input, file.getFileName().toString(), cardType);
                return ExampleRun.data(SyncCardExtractor.extract(request)).getApplicationId();
            }
        });
    }
}
