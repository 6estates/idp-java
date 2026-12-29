package com.sixestates.example;

import com.sixestates.Idp;
import com.sixestates.type.OauthDTO;
import com.sixestates.utils.OauthUtils;
import com.sixestates.rest.v1.CallBackSocketServer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;

public class CallBackSocketServerExample {
    private static final Path FILE_PATH = Path.of("src/main/resources/files/CBKS.pdf");

    private static final String CALLBACK_URL = "";

    public static void main(String[] ignored) {
        if (CALLBACK_URL.isBlank()) {
            throw new IllegalArgumentException("Set CALLBACK_URL in CallBackSocketServerExample");
        }
        // Set the two base URLs for your deployment before requesting OAuth authorization.
        String idpHost = null;   // Default: https://idp-sea.6estates.com
        String oauthHost = null; // Default: https://oauth-sea.6estates.com
        Idp.setHosts(idpHost, oauthHost);

        String clientId = ExampleCredentials.clientId(null);
        String clientSecret = ExampleCredentials.clientSecret(null);
        OauthDTO oauthDTO = OauthUtils.getIDPAuthorization(clientId, clientSecret);
        Idp.initAuthorization(oauthDTO.getData().getValue());
        ExampleRun run = new ExampleRun();
        run.call("Extract callback", () -> receiveCallback(FILE_PATH, CALLBACK_URL, 8080));
        run.finish();
    }

    private static String receiveCallback(Path file, String callbackUrl, int port) throws Exception {
        CallBackSocketServer server = new CallBackSocketServer("127.0.0.1", port);
        try {
            server.asynStartServer();
            String applicationId = Example.submit(file, "CBKS", callbackUrl);
            long deadline = System.nanoTime() + Duration.ofMinutes(5).toNanos();
            while (System.nanoTime() < deadline) {
                if (server.getJsonStrMap().containsKey(applicationId)) {
                    return "Received callback for " + applicationId;
                }
                Thread.sleep(1_000);
            }
            throw new IllegalStateException("Timed out waiting for callback for " + applicationId);
        } finally {
            server.stopServer();
        }
    }

    static String verifyReceiver() throws Exception {
        CallBackSocketServer server = new CallBackSocketServer("127.0.0.1", 0);
        try {
            server.asynStartServer();
            var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + server.getPort() + "/"))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(10))
                    .POST(HttpRequest.BodyPublishers.ofString("{\"data\":{\"taskId\":\"example-callback\"}}"))
                    .build();
            var response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() != 200 || !server.getJsonStrMap().containsKey("example-callback")) {
                throw new IllegalStateException("Callback listener did not accept the sample payload");
            }
            return "Sample callback received";
        } finally {
            server.stopServer();
        }
    }
}
