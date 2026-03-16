package com.akash.uberinspiredcabservice.config;

import com.stripe.Stripe;
import jakarta.annotation.PostConstruct;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * Stripe Payment Gateway Configuration.
 *
 * To use Stripe, set your secret key:
 *   export STRIPE_SECRET_KEY=sk_test_your_key_here
 *
 * Or update application.yml:
 *   app.stripe.secret-key: PASTE_YOUR_KEY_HERE
 */
@Configuration
public class StripeConfig {

    private static final Logger logger = LogManager.getLogger(StripeConfig.class);

    // =====================================================================
    // STRIPE SECRET KEY — Replace this with your actual Stripe secret key
    // Or set the STRIPE_SECRET_KEY environment variable
    // =====================================================================
    public static final String STRIPE_SECRET_KEY = "PASTE_YOUR_KEY_HERE";

    @Value("${app.stripe.secret-key:PASTE_YOUR_KEY_HERE}")
    private String stripeSecretKey;

    @Value("${app.stripe.webhook-secret:PASTE_YOUR_WEBHOOK_SECRET_HERE}")
    private String stripeWebhookSecret;

    @Value("${app.stripe.currency:usd}")
    private String currency;

    @PostConstruct
    public void init() {
        Stripe.apiKey = stripeSecretKey;
        logger.info("Stripe Payment Gateway initialized. Key configured: {}",
                stripeSecretKey.startsWith("sk_") ? "YES (live/test key)" : "NO (placeholder — payments disabled)");
    }

    public String getWebhookSecret() {
        return stripeWebhookSecret;
    }

    public String getCurrency() {
        return currency;
    }
}
