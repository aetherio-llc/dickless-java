package io.dickless.sdk.models;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * All model types used by the dickless.io Java SDK, grouped in a single
 * container class for convenience. Import with {@code import static
 * io.dickless.sdk.models.Models.*;} or {@code import
 * io.dickless.sdk.models.Models.*;}.
 */
public final class Models {

    private Models() {}

    // -- Content Moderation --------------------------------------------------

    /** A single moderation classification result. */
    public record ModerationCategory(String label, double confidence, boolean flagged) {}

    /** Result returned by the text and image moderation endpoints. */
    public record ModerateResponse(boolean safe, List<ModerationCategory> categories, double overallScore) {}

    // -- PII Redaction -------------------------------------------------------

    /** Describes a single PII entity that was redacted from text. */
    public record RedactedEntity(String type, String original, int start, int end) {}

    /** Result returned by the PII redaction endpoint. */
    public record RedactResponse(String redacted, List<RedactedEntity> entities, int entityCount) {}

    // -- AI Chat Gateway -----------------------------------------------------

    /** A single message in a chat conversation. */
    public record ChatMessage(String role, String content) {}

    /** A single completion choice returned by the chat endpoint. */
    public record ChatChoice(
            ChatMessage message,
            @SerializedName("finish_reason") String finishReason) {}

    /** Token consumption for a chat completion. */
    public record ChatUsage(
            @SerializedName("prompt_tokens") int promptTokens,
            @SerializedName("completion_tokens") int completionTokens,
            @SerializedName("total_tokens") int totalTokens) {}

    /** Result returned by the chat completion endpoint. */
    public record ChatResponse(String id, String model, String provider, List<ChatChoice> choices, ChatUsage usage) {}

    // -- Prompt Sanitization -------------------------------------------------

    /** Character range of a detected threat within the input. */
    public record ThreatSpan(int start, int end) {}

    /** A single prompt-injection or jailbreak threat. */
    public record DetectedThreat(String type, String pattern, double confidence, ThreatSpan span) {}

    /** Result returned by the prompt sanitization endpoint. */
    public record SanitizeResponse(boolean clean, String sanitized, double threatScore, List<DetectedThreat> threats) {}

    // -- URL Shortener -------------------------------------------------------

    /** Result returned when creating a shortened URL. */
    public record ShortenResponse(String code, String shortUrl, String targetUrl, String qrCode) {}

    /** Analytics for a shortened URL. */
    public record ShortUrlStats(String code, String targetUrl, int clicks, String createdAt) {}

    // -- Roast Generator -----------------------------------------------------

    /** Result returned by the roast generation endpoint. */
    public record RoastResponse(String roast, String type, String severity) {}

    // -- Credits -------------------------------------------------------------

    /** Current credit balance for an account. */
    public record CreditBalance(int balanceCents, int lifetimePurchasedCents, int lifetimeUsedCents, String lastToppedUp) {}

    /** A single credit ledger entry. */
    public record CreditTransaction(
            String id,
            String type,
            int amountCents,
            int balanceAfterCents,
            String description,
            String aiProvider,
            String model,
            Integer tokensUsed,
            String createdAt) {}

    // -- Chat Request (builder pattern) --------------------------------------

    /**
     * Configures a chat completion request. Use {@link ChatRequest#builder()} to
     * construct instances via the builder pattern.
     *
     * <pre>{@code
     * ChatRequest req = ChatRequest.builder()
     *         .model("gpt-4o")
     *         .messages(List.of(new ChatMessage("user", "Hi!")))
     *         .temperature(0.7)
     *         .build();
     * }</pre>
     */
    public static final class ChatRequest {

        private String model;
        private List<ChatMessage> messages;
        private String provider;
        private Double temperature;
        @SerializedName("max_tokens")
        private Integer maxTokens;
        private Boolean stream;
        @SerializedName("gateway_mode")
        private String gatewayMode;

        private ChatRequest() {}

        public String getModel() { return model; }
        public List<ChatMessage> getMessages() { return messages; }
        public String getProvider() { return provider; }
        public Double getTemperature() { return temperature; }
        public Integer getMaxTokens() { return maxTokens; }
        public Boolean getStream() { return stream; }
        public String getGatewayMode() { return gatewayMode; }

        /**
         * Sets the gateway mode. Used by {@code DicklessClient} to apply the
         * default gateway mode when none is specified on the request.
         */
        public void setGatewayMode(String gatewayMode) { this.gatewayMode = gatewayMode; }

        /** Returns a new builder for constructing a {@code ChatRequest}. */
        public static Builder builder() { return new Builder(); }

        public static final class Builder {

            private final ChatRequest req = new ChatRequest();

            private Builder() {}

            public Builder model(String model) {
                req.model = model;
                return this;
            }

            public Builder messages(List<ChatMessage> messages) {
                req.messages = messages;
                return this;
            }

            public Builder provider(String provider) {
                req.provider = provider;
                return this;
            }

            public Builder temperature(double temperature) {
                req.temperature = temperature;
                return this;
            }

            public Builder maxTokens(int maxTokens) {
                req.maxTokens = maxTokens;
                return this;
            }

            public Builder stream(boolean stream) {
                req.stream = stream;
                return this;
            }

            public Builder gatewayMode(String gatewayMode) {
                req.gatewayMode = gatewayMode;
                return this;
            }

            /**
             * Builds the {@code ChatRequest}. Throws {@code IllegalStateException}
             * if {@code model} or {@code messages} are missing.
             */
            public ChatRequest build() {
                if (req.model == null || req.model.isBlank()) {
                    throw new IllegalStateException("model is required");
                }
                if (req.messages == null || req.messages.isEmpty()) {
                    throw new IllegalStateException("messages is required and must not be empty");
                }
                return req;
            }
        }
    }

    // -- Validation ----------------------------------------------------------

    /** Result returned by the validation endpoint. */
    public record ValidateResponse(boolean valid, String type, String value, List<String> errors) {}

    // -- OCR -----------------------------------------------------------------

    /** Result returned by the OCR endpoint. */
    public record OcrResponse(String text, double confidence, String language, int pageCount) {}

    // -- Translation ---------------------------------------------------------

    /** Result returned by the translation endpoint. */
    public record TranslateResponse(String translatedText, String detectedLanguage, String targetLanguage, String model) {}

    // -- Screenshot ----------------------------------------------------------

    /** Result returned by the screenshot endpoint. */
    public record ScreenshotResponse(String image, String format, int width, int height, String url) {}

    // -- Sentiment Analysis --------------------------------------------------

    /** Result returned by the sentiment analysis endpoint. */
    public record SentimentResponse(String sentiment, double score, double positive, double negative, double neutral) {}

    // -- Summarization -------------------------------------------------------

    /** Result returned by the summarization endpoint. */
    public record SummarizeResponse(String summary, int originalLength, int summaryLength, String format) {}

    // -- Internal API envelope -----------------------------------------------

    /**
     * Generic response envelope used by every dickless.io API endpoint.
     * Not intended for direct use by SDK consumers.
     */
    public static final class ApiResponse<T> {
        private boolean success;
        private T data;
        private ApiError error;

        public boolean isSuccess() { return success; }
        public T getData() { return data; }
        public ApiError getError() { return error; }
    }

    /** Structured error information from the API. */
    public record ApiError(String code, String message) {}
}
