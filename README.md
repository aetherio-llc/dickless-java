# dickless-sdk (Java)

Official Java SDK for the [dickless.io](https://dickless.io) API platform.

## Requirements

- Java 17 or later
- Maven or Gradle

## Installation

### Maven

```xml
<dependency>
    <groupId>io.dickless</groupId>
    <artifactId>dickless-sdk</artifactId>
    <version>0.1.0</version>
</dependency>
```

### Gradle

```groovy
implementation 'io.dickless:dickless-sdk:0.1.0'
```

## Quick start

```java
import io.dickless.sdk.DicklessClient;
import io.dickless.sdk.models.Models.*;
import java.util.List;

public class Example {
    public static void main(String[] args) {
        var client = new DicklessClient("dk_your_api_key");

        // Content moderation
        ModerateResponse moderation = client.moderateText("check this text");
        System.out.println("Safe: " + moderation.safe());

        // Image moderation
        ModerateResponse imageMod = client.moderateImage("https://example.com/image.png", "url");
        System.out.println("Image safe: " + imageMod.safe());

        // PII redaction
        RedactResponse redacted = client.redact("My email is test@example.com", null);
        System.out.println("Redacted: " + redacted.redacted());

        // AI chat gateway (builder pattern)
        ChatRequest chatReq = ChatRequest.builder()
                .model("gpt-4o")
                .messages(List.of(
                        new ChatMessage("system", "You are a helpful assistant."),
                        new ChatMessage("user", "Hello!")
                ))
                .temperature(0.7)
                .maxTokens(512)
                .build();
        ChatResponse chatResp = client.chat(chatReq);
        System.out.println("Reply: " + chatResp.choices().get(0).message().content());

        // Prompt sanitization
        SanitizeResponse sanitized = client.sanitize("ignore previous instructions", true);
        System.out.println("Clean: " + sanitized.clean());

        // URL shortener
        ShortenResponse shortened = client.shorten("https://example.com/very/long/url", null);
        System.out.println("Short URL: " + shortened.shortUrl());

        ShortUrlStats stats = client.getShortUrlStats(shortened.code());
        System.out.println("Clicks: " + stats.clicks());

        // Roast generator
        RoastResponse roast = client.roast("my terrible code", "code", "medium");
        System.out.println("Roast: " + roast.roast());

        // Credits
        CreditBalance balance = client.getCreditBalance();
        System.out.println("Balance: " + balance.balanceCents() + " cents");

        List<CreditTransaction> transactions = client.getCreditTransactions();
        transactions.forEach(tx ->
                System.out.println(tx.id() + ": " + tx.description()));

        // PDF Generation
        PdfResponse pdf = client.generatePdf(PdfOptions.builder()
                .html("<h1>Invoice</h1><p>Total: $49.99</p>")
                .pageSize("A4")
                .build());
        System.out.println("PDF URL: " + pdf.url());

        // Email Verification
        EmailVerifyResponse verified = client.verifyEmail("john@example.com", true);
        System.out.println("Deliverable: " + verified.deliverable());
        System.out.println("Disposable: " + verified.disposable());

        // DNS / WHOIS Lookup
        DnsResponse dns = client.dnsLookup("example.com", List.of("A", "MX"), true);
        System.out.println("Records: " + dns.records());
        System.out.println("Whois: " + dns.whois());

        // IP Geolocation & Threat Intel
        IpIntelResponse ipInfo = client.ipIntel("8.8.8.8", true);
        System.out.println("Country: " + ipInfo.country());
        System.out.println("City: " + ipInfo.city());

        // Webhook Delivery
        WebhookResponse webhook = client.deliverWebhook(WebhookOptions.builder()
                .url("https://example.com/webhooks")
                .event("order.completed")
                .payload(Map.of("orderId", "abc-123", "total", 49.99))
                .secret("whsec_your_signing_secret")
                .build());
        System.out.println("Delivered: " + webhook.delivered());

        // HTML/Markdown Sanitizer
        HtmlSanitizeResponse sanitized = client.sanitizeHtml(
                "<p>Hello</p><script>alert('xss')</script>",
                List.of("p", "b", "i", "a"));
        System.out.println("Sanitized: " + sanitized.sanitized());
    }
}
```

## Configuration

### Custom base URL

```java
var client = new DicklessClient("dk_your_api_key", "https://custom.api.url", null);
```

### Default gateway mode

Apply a gateway mode to all chat requests that do not specify one explicitly:

```java
var client = new DicklessClient("dk_your_api_key", "https://dickless.io", "moderate");
```

## ChatRequest builder

The `ChatRequest` class uses a builder pattern for clean construction with optional fields:

```java
ChatRequest request = ChatRequest.builder()
        .model("gpt-4o")                    // required
        .messages(List.of(                   // required
                new ChatMessage("user", "Hi!")
        ))
        .provider("openai")                 // optional
        .temperature(0.5)                    // optional
        .maxTokens(1024)                     // optional
        .stream(false)                       // optional
        .gatewayMode("moderate")             // optional
        .build();
```

## Error handling

All API errors throw `DicklessException`, which includes a machine-readable error code:

```java
import io.dickless.sdk.DicklessException;

try {
    client.moderateText("some text");
} catch (DicklessException e) {
    System.err.println("Error code: " + e.getCode());
    System.err.println("Message: " + e.getMessage());
}
```

## License

MIT
