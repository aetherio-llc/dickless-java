package io.dickless.sdk;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import io.dickless.sdk.models.Models.*;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Client for the dickless.io API platform.
 *
 * <pre>{@code
 * var client = new DicklessClient("dk_your_api_key");
 * var result = client.moderateText("some text");
 * }</pre>
 */
public class DicklessClient {

    private static final String DEFAULT_BASE_URL = "https://dickless.io";

    private final String apiKey;
    private final String baseUrl;
    private final String defaultGatewayMode;
    private final HttpClient http;
    private final Gson gson;

    /**
     * Creates a client with the given API key, using the default base URL and no
     * default gateway mode.
     */
    public DicklessClient(String apiKey) {
        this(apiKey, DEFAULT_BASE_URL, null);
    }

    /**
     * Creates a client with full configuration.
     *
     * @param apiKey             the API key (required)
     * @param baseUrl            the API base URL (e.g. "https://dickless.io")
     * @param defaultGatewayMode optional default gateway mode applied to chat requests
     */
    public DicklessClient(String apiKey, String baseUrl, String defaultGatewayMode) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("apiKey must not be null or blank");
        }
        this.apiKey = apiKey;
        this.baseUrl = baseUrl != null ? baseUrl : DEFAULT_BASE_URL;
        this.defaultGatewayMode = defaultGatewayMode;
        this.http = HttpClient.newHttpClient();
        this.gson = new GsonBuilder().create();
    }

    // -----------------------------------------------------------------------
    // Internal HTTP plumbing
    // -----------------------------------------------------------------------

    private <T> T request(String method, String path, Object body, TypeToken<T> typeToken) {
        try {
            HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json");

            if ("GET".equalsIgnoreCase(method)) {
                reqBuilder.GET();
            } else if ("POST".equalsIgnoreCase(method)) {
                String json = body != null ? gson.toJson(body) : "{}";
                reqBuilder.POST(HttpRequest.BodyPublishers.ofString(json));
            } else if ("PUT".equalsIgnoreCase(method)) {
                String json = body != null ? gson.toJson(body) : "{}";
                reqBuilder.PUT(HttpRequest.BodyPublishers.ofString(json));
            } else if ("DELETE".equalsIgnoreCase(method)) {
                reqBuilder.DELETE();
            } else {
                String json = body != null ? gson.toJson(body) : "{}";
                reqBuilder.method(method, HttpRequest.BodyPublishers.ofString(json));
            }

            HttpResponse<String> response = http.send(reqBuilder.build(),
                    HttpResponse.BodyHandlers.ofString());

            // Two-step parse: Gson does not resolve nested generics through
            // TypeToken easily, so we parse the envelope as a raw Map, check
            // success, then re-serialise the "data" portion into the target type.
            var rawEnvelope = gson.fromJson(response.body(),
                    new TypeToken<Map<String, Object>>() {}.getType());

            @SuppressWarnings("unchecked")
            Map<String, Object> envelopeMap = (Map<String, Object>) rawEnvelope;

            Boolean success = envelopeMap.get("success") instanceof Boolean b ? b : false;

            if (!success) {
                String errorCode = "UNKNOWN";
                String errorMessage = "Request failed with status " + response.statusCode();
                Object errorObj = envelopeMap.get("error");
                if (errorObj instanceof Map<?, ?> errorMap) {
                    Object c = errorMap.get("code");
                    Object m = errorMap.get("message");
                    if (c != null) errorCode = c.toString();
                    if (m != null) errorMessage = m.toString();
                }
                throw new DicklessException(errorMessage, errorCode);
            }

            // Re-serialise the "data" field and deserialise it as T
            String dataJson = gson.toJson(envelopeMap.get("data"));
            return gson.fromJson(dataJson, typeToken.getType());

        } catch (DicklessException e) {
            throw e;
        } catch (IOException e) {
            throw new DicklessException("Network error: " + e.getMessage(), "NETWORK_ERROR");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new DicklessException("Request interrupted: " + e.getMessage(), "INTERRUPTED");
        } catch (Exception e) {
            throw new DicklessException("Unexpected error: " + e.getMessage(), "UNEXPECTED_ERROR");
        }
    }

    // -----------------------------------------------------------------------
    // Content Moderation
    // -----------------------------------------------------------------------

    /**
     * Analyses text content and returns moderation results.
     */
    public ModerateResponse moderateText(String text) {
        Map<String, Object> body = Map.of("text", text);
        return request("POST", "/api/v1/moderate/text", body,
                new TypeToken<>() {});
    }

    /**
     * Analyses an image and returns moderation results.
     *
     * @param image  a URL or base64-encoded string
     * @param format "url" or "base64"
     */
    public ModerateResponse moderateImage(String image, String format) {
        Map<String, Object> body = Map.of("image", image, "format", format);
        return request("POST", "/api/v1/moderate/image", body,
                new TypeToken<>() {});
    }

    // -----------------------------------------------------------------------
    // PII Redaction
    // -----------------------------------------------------------------------

    /**
     * Removes personally identifiable information from text.
     *
     * @param text     the text to redact
     * @param entities optional list of entity types to target; pass null for API defaults
     */
    public RedactResponse redact(String text, List<String> entities) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("text", text);
        if (entities != null && !entities.isEmpty()) {
            body.put("entities", entities);
        }
        return request("POST", "/api/v1/redact", body,
                new TypeToken<>() {});
    }

    // -----------------------------------------------------------------------
    // AI Chat Gateway
    // -----------------------------------------------------------------------

    /**
     * Sends a chat completion request through the dickless.io gateway. If the
     * request has no gateway mode set and the client was constructed with a
     * default gateway mode, it is applied automatically.
     */
    public ChatResponse chat(ChatRequest chatRequest) {
        if ((chatRequest.getGatewayMode() == null || chatRequest.getGatewayMode().isBlank())
                && defaultGatewayMode != null && !defaultGatewayMode.isBlank()) {
            chatRequest.setGatewayMode(defaultGatewayMode);
        }
        return request("POST", "/api/v1/ai/chat", chatRequest,
                new TypeToken<>() {});
    }

    // -----------------------------------------------------------------------
    // Prompt Sanitization
    // -----------------------------------------------------------------------

    /**
     * Checks a prompt for injection attacks and other threats.
     *
     * @param prompt the prompt text to analyse
     * @param strict when true, stricter detection rules are applied
     */
    public SanitizeResponse sanitize(String prompt, boolean strict) {
        Map<String, Object> body = Map.of("prompt", prompt, "strict", strict);
        return request("POST", "/api/v1/sanitize", body,
                new TypeToken<>() {});
    }

    // -----------------------------------------------------------------------
    // URL Shortener
    // -----------------------------------------------------------------------

    /**
     * Creates a short URL.
     *
     * @param url        the target URL to shorten
     * @param customCode optional custom short code; pass null for auto-generated
     */
    public ShortenResponse shorten(String url, String customCode) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("url", url);
        if (customCode != null && !customCode.isBlank()) {
            body.put("customCode", customCode);
        }
        return request("POST", "/api/v1/shorten", body,
                new TypeToken<>() {});
    }

    /**
     * Returns click analytics for a shortened URL.
     */
    public ShortUrlStats getShortUrlStats(String code) {
        return request("GET", "/api/v1/shorten/" + code + "/stats", null,
                new TypeToken<>() {});
    }

    // -----------------------------------------------------------------------
    // Roast Generator
    // -----------------------------------------------------------------------

    /**
     * Generates a humorous roast of the supplied text.
     *
     * @param text     the text to roast
     * @param type     optional roast type; pass null for API default
     * @param severity optional severity; pass null for API default
     */
    public RoastResponse roast(String text, String type, String severity) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("text", text);
        if (type != null && !type.isBlank()) {
            body.put("type", type);
        }
        if (severity != null && !severity.isBlank()) {
            body.put("severity", severity);
        }
        return request("POST", "/api/v1/roast", body,
                new TypeToken<>() {});
    }

    // -----------------------------------------------------------------------
    // Validation
    // -----------------------------------------------------------------------

    /**
     * Validate a value against a given type.
     *
     * @param type  the validation type (e.g. "email", "url", "phone")
     * @param value the value to validate
     * @param deep  optional deep validation flag; pass null for API default
     */
    public ValidateResponse validate(String type, String value, Boolean deep) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", type);
        body.put("value", value);
        if (deep != null) {
            body.put("deep", deep);
        }
        return request("POST", "/api/v1/validate", body,
                new TypeToken<>() {});
    }

    // -----------------------------------------------------------------------
    // OCR
    // -----------------------------------------------------------------------

    /**
     * Extract text from an image using OCR.
     *
     * @param image    image URL or base64-encoded string
     * @param format   optional image format hint; pass null for API default
     * @param language optional language hint; pass null for API default
     */
    public OcrResponse ocr(String image, String format, String language) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("image", image);
        if (format != null && !format.isBlank()) {
            body.put("format", format);
        }
        if (language != null && !language.isBlank()) {
            body.put("language", language);
        }
        return request("POST", "/api/v1/ocr", body,
                new TypeToken<>() {});
    }

    // -----------------------------------------------------------------------
    // Translation
    // -----------------------------------------------------------------------

    /**
     * Translate text to a target language.
     *
     * @param text  the text to translate
     * @param to    target language code (e.g. "es", "fr", "de")
     * @param from  optional source language code; pass null for auto-detection
     * @param model optional translation model; pass null for API default
     */
    public TranslateResponse translate(String text, String to, String from, String model) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("text", text);
        body.put("to", to);
        if (from != null && !from.isBlank()) {
            body.put("from", from);
        }
        if (model != null && !model.isBlank()) {
            body.put("model", model);
        }
        return request("POST", "/api/v1/translate", body,
                new TypeToken<>() {});
    }

    // -----------------------------------------------------------------------
    // Screenshot
    // -----------------------------------------------------------------------

    /**
     * Capture a screenshot of a web page.
     *
     * @param url      the URL to capture
     * @param format   optional image format (e.g. "png", "jpeg"); pass null for API default
     * @param width    optional viewport width; pass null for API default
     * @param height   optional viewport height; pass null for API default
     * @param fullPage optional full-page capture flag; pass null for API default
     * @param waitFor  optional wait time in milliseconds; pass null for API default
     */
    public ScreenshotResponse screenshot(String url, String format, Integer width, Integer height,
                                          Boolean fullPage, Integer waitFor) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("url", url);
        if (format != null && !format.isBlank()) {
            body.put("format", format);
        }
        if (width != null) {
            body.put("width", width);
        }
        if (height != null) {
            body.put("height", height);
        }
        if (fullPage != null) {
            body.put("fullPage", fullPage);
        }
        if (waitFor != null) {
            body.put("waitFor", waitFor);
        }
        return request("POST", "/api/v1/screenshot", body,
                new TypeToken<>() {});
    }

    // -----------------------------------------------------------------------
    // Sentiment Analysis
    // -----------------------------------------------------------------------

    /**
     * Analyse text for sentiment.
     *
     * @param text        the text to analyse
     * @param granularity optional granularity (e.g. "sentence", "paragraph"); pass null for API default
     */
    public SentimentResponse sentiment(String text, String granularity) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("text", text);
        if (granularity != null && !granularity.isBlank()) {
            body.put("granularity", granularity);
        }
        return request("POST", "/api/v1/sentiment", body,
                new TypeToken<>() {});
    }

    // -----------------------------------------------------------------------
    // Summarization
    // -----------------------------------------------------------------------

    /**
     * Summarize text or a web page.
     *
     * @param text      optional text to summarize
     * @param url       optional URL to summarize
     * @param maxLength optional maximum length of the summary; pass null for API default
     * @param format    optional output format; pass null for API default
     */
    public SummarizeResponse summarize(String text, String url, Integer maxLength, String format) {
        Map<String, Object> body = new LinkedHashMap<>();
        if (text != null && !text.isBlank()) {
            body.put("text", text);
        }
        if (url != null && !url.isBlank()) {
            body.put("url", url);
        }
        if (maxLength != null) {
            body.put("maxLength", maxLength);
        }
        if (format != null && !format.isBlank()) {
            body.put("format", format);
        }
        return request("POST", "/api/v1/summarize", body,
                new TypeToken<>() {});
    }

    // -----------------------------------------------------------------------
    // Credits
    // -----------------------------------------------------------------------

    /**
     * Returns the current credit balance for the authenticated account.
     */
    public CreditBalance getCreditBalance() {
        return request("GET", "/api/v1/ai/manage/credits/balance", null,
                new TypeToken<>() {});
    }

    /**
     * Returns the credit transaction history for the authenticated account.
     */
    public List<CreditTransaction> getCreditTransactions() {
        return request("GET", "/api/v1/ai/manage/credits/transactions", null,
                new TypeToken<>() {});
    }
}
