package com.sixestates.utils;

import com.alibaba.fastjson.JSON;
import com.sixestates.Idp;
import com.sixestates.exception.ApiConnectionException;
import com.sixestates.exception.AuthenticationException;
import com.sixestates.type.CreateTokenVO;
import com.sixestates.type.OauthDTO;
import java.util.HashMap;

public class OauthUtils {
    public static OauthDTO getIDPAuthorization(String clientId, String clientSecret) {
        if (clientId == null || clientId.isBlank() || clientSecret == null || clientSecret.isBlank()) {
            throw new AuthenticationException("OAuth client ID and client secret must not be blank");
        }

        CreateTokenVO createTokenVO = new CreateTokenVO();
        createTokenVO.setClientId(clientId);
        long timestamp = System.currentTimeMillis();
        createTokenVO.setTimestamp(timestamp);
        createTokenVO.setSignature(generateSignature(clientId, clientSecret, timestamp));

        String result = HttpClientUtil.postStr(Idp.getOauthSafeUrl(), new HashMap<>(), JSON.toJSONString(createTokenVO));
        return convert(result);
    }

    private static OauthDTO convert(String result) {
        OauthDTO oauthDTO = null;
        try {
            oauthDTO = JSON.parseObject(result, OauthDTO.class);
        }catch (Exception e) {
            System.out.println("Response err."+e);
            throw new ApiConnectionException("The IDP Authorization is error, please re-send the request to get new IDP Authorization.");
        }

        if (oauthDTO == null || oauthDTO.getData() == null) {
            throw new ApiConnectionException("The IDP Authorization is error, please re-send the request to get new IDP Authorization.");
        }

        if(oauthDTO.getData().isExpired()) {
            throw new AuthenticationException("This IDP Authorization is expired, please re-send the request to get new IDP Authorization.");
        }
        return oauthDTO;
    }

    private static String generateSignature(String clientId, String clientSecret, Long timestamp) {
        try {
            return EncryptUtil.buildSHA256Str(clientId + clientSecret + timestamp);
        } catch (Exception e) {
            throw new RuntimeException("build encrypt signature error", e);
        }
    }

}
