package com.sixestates.example;

import com.sixestates.Idp;
import com.sixestates.exception.IdpException;
import com.sixestates.type.OauthDTO;
import com.sixestates.utils.OauthUtils;
import com.sixestates.rest.v1.ai.AIChatApi;

public class AIChatExample {
    static final String DEFAULT_MODEL = "model_6e_ext_v5_6_l";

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
        run(run, DEFAULT_MODEL);
        run.finish();
    }

    static void run(ExampleRun run, String model) {
        run.call("AI chat completion", () -> {
            var request = new AIChatApi.ChatCompletionRequest(model);
            request.addMessage("user", "Reply with a short greeting.");
            request.setMaxTokens(100);
            try {
                var response = ExampleRun.data(AIChatApi.createChatCompletion(request));
                if (response.getChoices() == null || response.getChoices().isEmpty()) {
                    throw new IllegalStateException("The response did not contain any choices");
                }
                return response.getChoices().size() + " choices";
            } catch (IdpException | IllegalStateException exception) {
                throw new IllegalStateException("model=" + model + ": " + exception.getMessage(), exception);
            }
        });
    }
}
