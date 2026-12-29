package com.sixestates;


import com.sixestates.exception.AuthenticationException;
import com.sixestates.http.IdpRestClient;

import java.net.URI;



/**
 * Singleton class to initialize Idp environment.
 */
public class Idp {

    public static final String VERSION = "8.2.12";
    public static final String JAVA_VERSION = Runtime.version().toString();

    private static final String DEFAULT_IDP_HOST = "https://idp-sea.6estates.com";
    private static final String DEFAULT_OAUTH_HOST = "https://oauth-sea.6estates.com";

    private static String authorization;
    private static String idpHost = DEFAULT_IDP_HOST;
    private static String oauthHost = DEFAULT_OAUTH_HOST;
    private static String submitUrl;
    private static String toHitlUrl;
    private static String extractUrl;
    private static String oauthSafeUrl;
    private static String lang;
    private static IdpRestClient restClient;
    private static String faasAnalysisUrl;

    private static String faasAnalysisStatusUrl;

    private static String faasAnalysisExportUrl;
    private static String faasAnalysisResultUrl;
    private static String faasAnalysisAdditionUrl;
    private static String splitExtractionUrl;

    private static String cDMSubmitUrl;
    private static String cDMStatusUrl;
    private static String cDMExportZipUrl;
    private static String cDMExportExcelUrl;

    private static String digitizationUrl;
    private static String digitizationStatusUrl;
    private static String digitizationExportUrl;

    private static String fsAgentSubmitUrl;
    private static String fsAgentStatusUrl;
    private static String fsAgentExportUrl;

    private static String splitExtractionStatusUrl;

    private static String splitExtractionDownloadUrl;

    private static String quotaUrl;

    private static String documentAgentAnalysisUrl;

    private static String documentAgentStatusUrl;

    private static String documentAgentExportUrl;

    private static String syncCardExtractionUrl;

    private Idp() {}

    /**
     * Configure the IDP and OAuth base URLs before requesting OAuth authorization.
     * A null or blank value selects the default for that service.
     */
    public static synchronized void setHosts(final String idpHost, final String oauthHost) {
        String resolvedIdpHost = resolveHost(idpHost, DEFAULT_IDP_HOST);
        String resolvedOauthHost = resolveHost(oauthHost, DEFAULT_OAUTH_HOST);
        Idp.idpHost = resolvedIdpHost;
        Idp.oauthHost = resolvedOauthHost;
    }

    /** Set the IDP base URL, or pass null or blank to restore its default. */
    public static synchronized void setIdpHost(final String idpHost) {
        Idp.idpHost = resolveHost(idpHost, DEFAULT_IDP_HOST);
    }

    public static synchronized String getIdpHost() {
        return idpHost;
    }

    /** Set the OAuth base URL, or pass null or blank to restore its default. */
    public static synchronized void setOauthHost(final String oauthHost) {
        Idp.oauthHost = resolveHost(oauthHost, DEFAULT_OAUTH_HOST);
    }

    public static synchronized String getOauthHost() {
        return oauthHost;
    }

    private static String resolveHost(final String host, final String defaultHost) {
        if (host == null || host.isBlank()) {
            return defaultHost;
        }

        String baseUrl = host.strip().replaceFirst("/+$", "");
        URI uri = URI.create(baseUrl);
        String scheme = uri.getScheme();
        if (uri.getHost() == null || uri.getRawUserInfo() != null || uri.getRawQuery() != null
                || uri.getRawFragment() != null || !("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme))) {
            throw new IllegalArgumentException("Expected an absolute HTTP(S) base URL without credentials, query, or fragment");
        }
        return baseUrl;
    }

    private static String idpUrl(final String override, final String path) {
        return override != null ? override : idpHost + "/customer" + path;
    }

    public static synchronized String getFsAgentSubmitUrl() {
        return idpUrl(fsAgentSubmitUrl, "/extraction/fs_agent/analysis");
    }

    public static synchronized void setFsAgentSubmitUrl(String fsAgentSubmitUrl) {
        Idp.fsAgentSubmitUrl = fsAgentSubmitUrl;
    }

    public static synchronized String getFsAgentStatusUrl() {
        return idpUrl(fsAgentStatusUrl, "/extraction/fs_agent/analysis/status");
    }

    public static synchronized void setFsAgentStatusUrl(String fsAgentStatusUrl) {
        Idp.fsAgentStatusUrl = fsAgentStatusUrl;
    }

    public static synchronized String getFsAgentExportUrl() {
        return idpUrl(fsAgentExportUrl, "/extraction/fs_agent/analysis/export");
    }

    public static synchronized void setFsAgentExportUrl(String fsAgentExportUrl) {
        Idp.fsAgentExportUrl = fsAgentExportUrl;
    }

    public static synchronized String getcDMStatusUrl() {
        return idpUrl(cDMStatusUrl, "/extraction/cross_document_match/status");
    }

    public static synchronized String getDigitizationUrl() {
        return idpUrl(digitizationUrl, "/extraction/digitization");
    }

    public static synchronized void setDigitizationUrl(String digitizationUrl) {
        Idp.digitizationUrl = digitizationUrl;
    }

    public static synchronized String getDigitizationStatusUrl() {
        return idpUrl(digitizationStatusUrl, "/extraction/digitization/status");
    }

    public static synchronized void setDigitizationStatusUrl(String digitizationStatusUrl) {
        Idp.digitizationStatusUrl = digitizationStatusUrl;
    }

    public static synchronized String getDigitizationExportUrl() {
        return idpUrl(digitizationExportUrl, "/extraction/digitization/export");
    }

    public static synchronized void setDigitizationExportUrl(String digitizationExportUrl) {
        Idp.digitizationExportUrl = digitizationExportUrl;
    }

    public static synchronized void setcDMStatusUrl(String cDMStatusUrl) {
        Idp.cDMStatusUrl = cDMStatusUrl;
    }

    public static synchronized String getcDMExportZipUrl() {
        return idpUrl(cDMExportZipUrl, "/extraction/cross_document_match/export/zip");
    }

    public static synchronized void setcDMExportZipUrl(String cDMExportZipUrl) {
        Idp.cDMExportZipUrl = cDMExportZipUrl;
    }

    public static synchronized String getcDMExportExcelUrl() {
        return idpUrl(cDMExportExcelUrl, "/extraction/cross_document_match/export/excel");
    }

    public static synchronized void setcDMExportExcelUrl(String cDMExportExcelUrl) {
        Idp.cDMExportExcelUrl = cDMExportExcelUrl;
    }

    public static synchronized String getcDMSubmitUrl() {
        return idpUrl(cDMSubmitUrl, "/extraction/cross_document_match/analysis");
    }

    public static synchronized void setcDMSubmitUrl(String cDMSubmitUrl) {
        Idp.cDMSubmitUrl = cDMSubmitUrl;
    }

    public static synchronized void setSyncCardExtractionUrl(final String syncCardExtractionUrl) {
        Idp.syncCardExtractionUrl = syncCardExtractionUrl;
    }

    public static synchronized String getSyncCardExtractionUrl() {
        return idpUrl(syncCardExtractionUrl, "/extraction/fields/sync/cards");
    }

    public static synchronized void setDocumentAgentExportUrl(final String documentAgentExportUrl) {
        Idp.documentAgentExportUrl = documentAgentExportUrl;
    }

    public static synchronized String getDocumentAgentExportUrl() {
        return idpUrl(documentAgentExportUrl, "/extraction/doc_agent/analysis/export");
    }

    public static synchronized void setDocumentAgentStatusUrl(final String documentAgentStatusUrl) {
        Idp.documentAgentStatusUrl = documentAgentStatusUrl;
    }

    public static synchronized String getDocumentAgentStatusUrl() {
        return idpUrl(documentAgentStatusUrl, "/extraction/doc_agent/status");
    }

    public static synchronized void setDocumentAgentAnalysisUrl(final String documentAgentAnalysisUrl) {
        Idp.documentAgentAnalysisUrl = documentAgentAnalysisUrl;
    }

    public static synchronized String getDocumentAgentAnalysisUrl() {
        return idpUrl(documentAgentAnalysisUrl, "/extraction/doc_agent/analysis");
    }

    public static synchronized void setQuotaUrl(final String quotaUrl) {
        Idp.quotaUrl = quotaUrl;
    }

    public static synchronized String getQuotaUrl() {
        return idpUrl(quotaUrl, "/extraction/quota");
    }

    public static synchronized void setSplitExtractionDownloadUrl(final String splitExtractionDownloadUrl) {
        Idp.splitExtractionDownloadUrl = splitExtractionDownloadUrl;
    }

    public static synchronized String getSplitExtractionDownloadUrl() {
        return idpUrl(splitExtractionDownloadUrl, "/extraction/split/ext/download/zip");
    }

    public static synchronized void setSplitExtractionStatusUrl(final String splitExtractionStatusUrl) {
        Idp.splitExtractionStatusUrl = splitExtractionStatusUrl;
    }

    public static synchronized String getSplitExtractionStatusUrl() {
        return idpUrl(splitExtractionStatusUrl, "/extraction/split/ext/status");
    }

    public static synchronized void setSplitExtractionUrl(final String splitExtractionUrl) {
        Idp.splitExtractionUrl = splitExtractionUrl;
    }

    public static synchronized String getSplitExtractionUrl() {
        return idpUrl(splitExtractionUrl, "/extraction/split/ext/fields/async");
    }

    public static synchronized void setFaasAnalysisAdditionUrl(final String faasAnalysisAdditionUrl) {
        Idp.faasAnalysisAdditionUrl = faasAnalysisAdditionUrl;
    }

    public static synchronized String getFaasAnalysisAdditionUrl() {
        return idpUrl(faasAnalysisAdditionUrl, "/extraction/faas/analysis/addition");
    }

    public static synchronized void setFaasAnalysisResultUrl(final String faasAnalysisResultUrl) {
        Idp.faasAnalysisResultUrl = faasAnalysisResultUrl;
    }

    public static synchronized String getFaasAnalysisResultUrl() {
        return idpUrl(faasAnalysisResultUrl, "/extraction/faas/analysis/result/");
    }

    public static synchronized void setFaasAnalysisExportUrl(final String faasAnalysisExportUrl) {
        Idp.faasAnalysisExportUrl = faasAnalysisExportUrl;
    }

    public static synchronized String getFaasAnalysisExportUrl() {
        return idpUrl(faasAnalysisExportUrl, "/extraction/faas/analysis/export");
    }

    public static synchronized void setFaasAnalysisStatusUrl(final String faasAnalysisStatusUrl) {
        Idp.faasAnalysisStatusUrl = faasAnalysisStatusUrl;
    }

    public static synchronized String getFaasAnalysisStatusUrl() {
        return idpUrl(faasAnalysisStatusUrl, "/extraction/faas/analysis/status");
    }

    public static synchronized void setFaasAnalysisUrl(final String faasAnalysisUrl) {
        Idp.faasAnalysisUrl = faasAnalysisUrl;
    }

    public static synchronized String getFaasAnalysisUrl() {
        return idpUrl(faasAnalysisUrl, "/extraction/faas/analysis");
    }

    public static synchronized void setToHitlUrl(final String toHitlUrl) {
        Idp.toHitlUrl = toHitlUrl;
    }

    public static synchronized String getToHitlUrl() {
        return idpUrl(toHitlUrl, "/extraction/task/to_hitl");
    }

    /**
     * Initialize the Idp environment with an OAuth 2.0 Authorization header value.
     *
     * @param authorization Authorization value returned by OauthUtils.getIDPAuthorization
     */
    public static synchronized void initAuthorization(final String authorization) {
        Idp.setAuthorization(authorization);
    }

    /**
     * Set the OAuth 2.0 Authorization header value.
     *
     * @param authorization Authorization value returned by OauthUtils.getIDPAuthorization
     * @throws AuthenticationException if authorization is null or blank
     */
    public static synchronized void setAuthorization(final String authorization) {
        if (authorization == null || authorization.isBlank()) {
            throw new AuthenticationException("Authorization must not be blank");
        }

        if (!authorization.equals(Idp.authorization)) {
            Idp.restClient = null;
        }

        Idp.authorization = authorization;
    }

    /**
     * Set the lang.
     *
     * @param lang Lang to make request
     */
    public static synchronized void setLang(final String lang) {
        Idp.lang = lang;
    }

    public static synchronized void setSubmitUrl(final String submitUrl) {
        Idp.submitUrl = submitUrl;
    }

    public static synchronized void setExtractUrl(final String extractUrl) {
        Idp.extractUrl = extractUrl;
    }

    public static synchronized String getSubmitUrl() {return idpUrl(submitUrl, "/extraction/fields/async");}

    public static synchronized String getExtractUrl() {return idpUrl(extractUrl, "/extraction/field/async/result");}

    public static synchronized String getOauthSafeUrl() {
        return oauthSafeUrl != null ? oauthSafeUrl : oauthHost + "/api/token";
    }

    public static synchronized void setOauthSafeUrl(String oauthSafeUrl) {
        Idp.oauthSafeUrl = oauthSafeUrl;
    }


    /**
     * Returns (and initializes if needed) the Idp REST client.
     *
     * @return the Idp REST client
     * @throws AuthenticationException if OAuth authorization has not been initialized
     */
    public static synchronized IdpRestClient getRestClient() {
        if (Idp.restClient == null) {
            if (Idp.authorization == null) {
                throw new AuthenticationException("Call Idp.initAuthorization before using the IDP API");
            }
            Idp.restClient = new IdpRestClient(Idp.authorization);
        }

        return Idp.restClient;
    }

    /**
     * Use a custom rest client.
     *
     * @param restClient rest client to use
     */
    public static synchronized void setRestClient(final IdpRestClient restClient) {
        Idp.restClient = restClient;
    }

    public static synchronized String getAIChatUrl() {
        return idpHost + "/customer/extraction/ai/chat";
    }

    public static synchronized String getHistoryListUrl() {
        return idpHost + "/customer/extraction/history/list";
    }
}
