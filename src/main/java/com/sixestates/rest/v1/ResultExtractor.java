package com.sixestates.rest.v1;

import com.alibaba.fastjson.JSONException;
import com.alibaba.fastjson.JSONObject;
import com.sixestates.Idp;
import com.sixestates.exception.ApiConnectionException;
import com.sixestates.exception.ApiException;
import com.sixestates.http.HttpMethod;
import com.sixestates.http.IdpRestClient;
import com.sixestates.http.Request;
import com.sixestates.http.Response;
import com.sixestates.type.ResultDTO;
import org.apache.http.HttpHeaders;
import org.apache.http.entity.ContentType;

public class ResultExtractor {

    private ResultExtractor() {}

    /**
     * @deprecated Use {@link #extractResultByApplicationId(String)}.
     */
    @Deprecated
    public static ResultDTO extractResultByTaskid(final String applicationId) {
        return extractResultByApplicationId(applicationId);
    }

    /**
     * Query the extraction result for the application ID returned by submission.
     */
    public static ResultDTO extractResultByApplicationId(final String applicationId) {
        if (applicationId == null || applicationId.isBlank()) {
            throw new ApiException("applicationId must not be blank");
        }

        IdpRestClient client = Idp.getRestClient();
        String url = Idp.getExtractUrl().replaceFirst("/+$", "");
        Request request = new Request(HttpMethod.POST, url);
        request.addHeaderParam(HttpHeaders.CONTENT_TYPE, ContentType.APPLICATION_JSON.getMimeType());
        request.addPostParam("applicationId", applicationId);
        Response response = client.request(request);
        if (response == null) {
            throw new ApiConnectionException("Extraction result query failed: Unable to connect to server");
        }

        String body = response.getContent();
        JSONObject result;
        try {
            result = JSONObject.parseObject(body);
        } catch (JSONException e) {
            throw new ApiException("Extraction result query returned invalid JSON (HTTP "
                    + response.getStatusCode() + ")", e);
        }
        if (result == null) {
            throw new ApiException("Extraction result query returned an empty response (HTTP "
                    + response.getStatusCode() + ")");
        }

        Integer apiStatus = result.getInteger("status");
        if (!IdpRestClient.SUCCESS.test(response.getStatusCode()) || (apiStatus != null && apiStatus != 200)) {
            throw new ApiException("Extraction result query failed (HTTP " + response.getStatusCode()
                    + ", API status " + apiStatus + ", error " + result.getInteger("errorCode")
                    + "): " + result.getString("message"));
        }

        JSONObject data = result.getJSONObject("data");
        if (data == null) {
            throw new ApiException("Extraction result response did not contain data for application " + applicationId);
        }
        Integer statusCode = data.getInteger("statusCode");
        String taskStatus = data.getString("taskStatus");
        if (statusCode != null ? statusCode == 0 || statusCode == 4 || statusCode == 6
                : "Fail".equalsIgnoreCase(taskStatus) || "Invalid".equalsIgnoreCase(taskStatus)
                        || "Unreadable".equalsIgnoreCase(taskStatus)) {
            throw new ApiException("Extraction task " + applicationId + " failed (status "
                    + statusCode + "): " + data.getString("status"));
        }

        return ResultDTO.builder().taskStatus(taskStatus).statusCode(statusCode).respJson(body).build();
    }
}
