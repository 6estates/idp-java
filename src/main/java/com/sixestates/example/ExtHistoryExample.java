package com.sixestates.example;

import com.sixestates.Idp;
import com.sixestates.type.OauthDTO;
import com.sixestates.utils.OauthUtils;
import com.sixestates.rest.v1.ExtractHistoryQuerier;
import com.sixestates.rest.v1.TaskToHitlConverter;
import com.sixestates.type.faas.HistoryQueryParams;
import com.sixestates.type.faas.HistoryQueryParamsBuilder;

public class ExtHistoryExample {
    private static final String HITL_APPLICATION_ID = null;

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
        run(run, HITL_APPLICATION_ID);
        run.finish();
    }

    static void run(ExampleRun run, String hitlApplicationId) {
        run.call("Extract history", () -> {
            HistoryQueryParams query = HistoryQueryParamsBuilder.aHistoryQueryParams()
                    .withPage(1)
                    .withLimit(1)
                    .withSortColumn("create_time")
                    .withSortOrder("descending")
                    .build();
            ExtractHistoryQuerier.HistoryTaskListResponse response = ExtractHistoryQuerier.query(query);
            if (!response.isSuccessful() || response.getData() == null) {
                throw new IllegalStateException(response.getMessage());
            }
            return response.getData().getTotal() + " matching tasks";
        });

        convertToHitl(run, hitlApplicationId);
    }

    static void convertToHitl(ExampleRun run, String hitlApplicationId) {
        run.call("Convert task to HITL", () -> {
            String applicationId = ExampleRun.requireApplicationId(hitlApplicationId);
            var request = new TaskToHitlConverter.HitlConversionRequest(applicationId);
            var result = ExampleRun.data(TaskToHitlConverter.convert(request));
            if (!Boolean.TRUE.equals(result.getSuccess())) {
                throw new IllegalStateException(result.getMessage());
            }
            return applicationId;
        });
    }
}
