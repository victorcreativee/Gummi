package com.gummi.payment.provider;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Optional;

/**
 * Which provider takes the money. GUMMI_PAYMENT_PROVIDER picks one by name; otherwise whichever
 * has keys, Flutterwave first. No keys means no payments, unless test mode is switched on locally.
 */
@Configuration
public class ProviderConfig {

    private static final Logger log = LoggerFactory.getLogger(ProviderConfig.class);

    @Bean
    public ProviderChoice paymentProvider(
            @Value("${gummi.payments.flutterwave.secret-key:}") String secretKey,
            @Value("${gummi.payments.flutterwave.base-url}") String baseUrl,
            @Value("${gummi.payments.pesapal.consumer-key:}") String pesapalKey,
            @Value("${gummi.payments.pesapal.consumer-secret:}") String pesapalSecret,
            @Value("${gummi.payments.pesapal.env:sandbox}") String pesapalEnv,
            @Value("${gummi.payments.pesapal.ipn-id:}") String pesapalIpnId,
            @Value("${gummi.payments.provider:}") String chosen,
            @Value("${gummi.payments.test-mode:false}") boolean testMode,
            @Value("${gummi.web-url}") String webUrl,
            @Value("${gummi.api-url}") String apiUrl
    ) {
        boolean flutterwave = !secretKey.isBlank();
        boolean pesapal = !pesapalKey.isBlank() && !pesapalSecret.isBlank();
        String name = chosen.trim().toLowerCase();
        if (name.equals("pesapal") && !pesapal) log.warn("Payments: Pesapal chosen but its keys are missing.");
        if (name.equals("flutterwave") && !flutterwave) log.warn("Payments: Flutterwave chosen but its key is missing.");
        if (pesapal && (name.equals("pesapal") || (!name.equals("flutterwave") && !flutterwave))) {
            boolean live = pesapalEnv.trim().equalsIgnoreCase("live");
            log.info("Payments: Pesapal ({})", live ? "live" : "sandbox");
            return new ProviderChoice(Optional.of(new PesapalProvider(
                    live ? "https://pay.pesapal.com/v3" : "https://cybqa.pesapal.com/pesapalv3",
                    pesapalKey, pesapalSecret, pesapalNoticeUrl(apiUrl), pesapalIpnId)));
        }
        if (flutterwave && !name.equals("pesapal")) {
            log.info("Payments: Flutterwave ({} key)", secretKey.startsWith("FLWSECK_TEST") ? "test" : "live");
            return new ProviderChoice(Optional.of(new FlutterwaveProvider(baseUrl, secretKey)));
        }
        if (testMode) {
            log.warn("Payments: LOCAL TEST MODE. No money moves. Never run this on a server.");
            return new ProviderChoice(Optional.of(new TestProvider(webUrl)));
        }
        log.warn("Payments: switched off. Add Pesapal or Flutterwave keys to take payments.");
        return new ProviderChoice(Optional.empty());
    }

    /**
     * Pesapal only accepts a public notice address. A computer running Gummi locally has none, so it
     * registers a stand-in on Gummi's own domain; payments are still confirmed when the buyer comes
     * back and by the check every two minutes, which both ask Pesapal directly.
     */
    static String pesapalNoticeUrl(String apiUrl) {
        String url = apiUrl.replaceAll("/+$", "") + "/api/payments/webhook/pesapal";
        boolean local = url.matches("(?i)^https?://(localhost|127\\.0\\.0\\.1|\\[::1]|0\\.0\\.0\\.0|[^/]*\\.local|[^/]*\\.test)([:/].*)?$");
        if (!local) return url;
        log.info("Payments: Gummi isn't on a public address, so Pesapal's notices can't reach it. Payments are checked directly instead.");
        return "https://gummiapp.com/api/payments/webhook/pesapal";
    }
}
