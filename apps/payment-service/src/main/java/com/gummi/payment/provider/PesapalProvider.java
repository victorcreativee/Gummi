package com.gummi.payment.provider;

import com.gummi.payment.model.Payment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Pesapal API 3.0: a hosted checkout (mobile money and cards), then a server-side status check
 * before anything is given. Endpoints and fields follow developer.pesapal.com: Auth/RequestToken,
 * URLSetup/RegisterIPN, Transactions/SubmitOrderRequest, GetTransactionStatus and RefundRequest.
 */
public class PesapalProvider implements PaymentProvider {

    private static final Logger log = LoggerFactory.getLogger(PesapalProvider.class);
    private static final ParameterizedTypeReference<Map<String, Object>> MAP = new ParameterizedTypeReference<>() {
    };
    /** Tokens last five minutes; a fresh one is asked for a minute early. */
    private static final Duration TOKEN_LIFE = Duration.ofMinutes(4);
    private static final int COMPLETED = 1;

    private final RestClient restClient;
    private final String consumerKey;
    private final String consumerSecret;
    private final String ipnUrl;
    private volatile String ipnId;
    private volatile String token;
    private volatile Instant tokenUntil = Instant.EPOCH;

    public PesapalProvider(String baseUrl, String consumerKey, String consumerSecret, String ipnUrl, String ipnId) {
        this.restClient = RestClient.builder()
                // Pesapal reads a streamed (chunked) body as empty, so requests are buffered and sent with a length.
                .requestFactory(new BufferingClientHttpRequestFactory(new SimpleClientHttpRequestFactory()))
                .baseUrl(baseUrl)
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .build();
        this.consumerKey = consumerKey;
        this.consumerSecret = consumerSecret;
        this.ipnUrl = ipnUrl;
        this.ipnId = ipnId == null || ipnId.isBlank() ? null : ipnId;
    }

    @Override
    public String name() {
        return "pesapal";
    }

    @Override
    public Checkout checkout(Payment payment, String email, String name, String redirectUrl) {
        // Pesapal's sandbox insists on all three name fields, though its docs call two optional.
        String[] names = name.trim().split("\\s+");
        String first = names[0];
        String last = names.length > 1 ? names[names.length - 1] : first;
        String middle = names.length > 2 ? String.join(" ", java.util.Arrays.copyOfRange(names, 1, names.length - 1)) : first;
        Map<String, Object> billing = new LinkedHashMap<>();
        billing.put("email_address", email);
        billing.put("first_name", first);
        billing.put("middle_name", middle);
        billing.put("last_name", last);
        billing.put("country_code", "RW");
        // The sandbox also refuses an order without an address. Gummi doesn't ask people for one, so
        // these say what it is: an online order from Rwanda. Pesapal's own page asks for card details.
        billing.put("line_1", "Online");
        billing.put("line_2", "Gummi");
        billing.put("city", "Kigali");
        billing.put("state", "Kigali");
        billing.put("postal_code", "00000");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", payment.getTxRef());
        body.put("currency", payment.getCurrency());
        body.put("amount", payment.getAmount());
        body.put("description", shorten("Gummi: " + payment.getTitle(), 100));
        body.put("callback_url", redirectUrl);
        body.put("notification_id", ipnId());
        body.put("billing_address", billing);
        Map<String, Object> response = authorized(c -> c.post().uri("/api/Transactions/SubmitOrderRequest")
                .contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(MAP));
        Object link = response.get("redirect_url");
        Object tracking = response.get("order_tracking_id");
        if (link == null || tracking == null) {
            throw new IllegalStateException("Pesapal didn't start the payment" + reason(response));
        }
        return new Checkout(String.valueOf(link), String.valueOf(tracking));
    }

    @Override
    public Verified verify(String trackingId, String txRef) {
        if (trackingId == null || trackingId.isBlank()) return new Verified(false, txRef, null, 0, null);
        Map<String, Object> data = authorized(c -> c.get()
                .uri(uri -> uri.path("/api/Transactions/GetTransactionStatus").queryParam("orderTrackingId", trackingId).build())
                .retrieve().body(MAP));
        int code = data.get("status_code") instanceof Number n ? n.intValue() : -1;
        double amount = data.get("amount") instanceof Number n ? n.doubleValue() : 0;
        // The confirmation code is what a refund needs later, so it's kept as the provider's transaction id.
        Object confirmation = data.get("confirmation_code");
        return new Verified(code == COMPLETED && confirmation != null, String.valueOf(data.get("merchant_reference")),
                confirmation == null ? null : String.valueOf(confirmation), amount, String.valueOf(data.get("currency")));
    }

    @Override
    public String refund(Payment payment) {
        // Mobile money can only be refunded in full, so Gummi always refunds the whole amount.
        Map<String, Object> body = Map.of(
                "confirmation_code", payment.getProviderTxId(),
                "amount", String.valueOf(payment.getAmount()),
                "username", "Gummi",
                "remarks", shorten("Gummi refund: " + payment.getTitle(), 100));
        Map<String, Object> response = authorized(c -> c.post().uri("/api/Transactions/RefundRequest")
                .contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(MAP));
        if (!"200".equals(String.valueOf(response.get("status")))) {
            throw new IllegalStateException("Pesapal didn't accept the refund" + reason(response));
        }
        return "Pesapal is sending the money back, which can take a few days.";
    }

    /** Pesapal sends payment notices to an address registered once; its id goes on every order. */
    private String ipnId() {
        if (ipnId != null) return ipnId;
        synchronized (this) {
            if (ipnId != null) return ipnId;
            Map<String, Object> response = authorized(c -> c.post().uri("/api/URLSetup/RegisterIPN")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("url", ipnUrl, "ipn_notification_type", "GET"))
                    .retrieve().body(MAP));
            Object id = response.get("ipn_id");
            if (id == null) throw new IllegalStateException("Pesapal didn't register Gummi's notice address" + reason(response));
            ipnId = String.valueOf(id);
            log.info("Pesapal notices go to {}", ipnUrl);
            return ipnId;
        }
    }

    private String token() {
        if (token != null && Instant.now().isBefore(tokenUntil)) return token;
        synchronized (this) {
            if (token != null && Instant.now().isBefore(tokenUntil)) return token;
            Map<String, Object> response = call(() -> restClient.post().uri("/api/Auth/RequestToken")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("consumer_key", consumerKey, "consumer_secret", consumerSecret))
                    .retrieve().body(MAP));
            Object fresh = response.get("token");
            if (fresh == null) throw new IllegalStateException("Pesapal didn't accept Gummi's keys" + reason(response));
            token = String.valueOf(fresh);
            tokenUntil = Instant.now().plus(TOKEN_LIFE);
            return token;
        }
    }

    private Map<String, Object> authorized(Function<RestClient, Map<String, Object>> request) {
        String bearer = token();
        RestClient client = restClient.mutate().defaultHeader("Authorization", "Bearer " + bearer).build();
        return call(() -> request.apply(client));
    }

    private static Map<String, Object> call(java.util.function.Supplier<Map<String, Object>> request) {
        try {
            Map<String, Object> response = request.get();
            return response == null ? Map.of() : response;
        } catch (RestClientResponseException e) {
            throw new IllegalStateException("Pesapal said: " + e.getStatusCode().value());
        }
    }

    /** Pesapal's own explanation, which never contains the keys. */
    private static String reason(Map<String, Object> response) {
        if (response.get("error") instanceof Map<?, ?> error && error.get("message") != null) return ": " + error.get("message");
        if (response.get("message") != null) return ": " + response.get("message");
        return ".";
    }

    private static String shorten(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }
}
