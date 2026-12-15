/**
 * MIT License
 *
 * Copyright (c) [2024] Zuora, Inc.
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package com.zuora.sample;

import static spark.Spark.port;
import static spark.Spark.post;
import static spark.Spark.staticFiles;

import com.zuora.ZuoraClient;
import com.zuora.model.*;

import com.google.gson.Gson;
import spark.utils.StringUtils;

import java.math.BigDecimal;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Map;


public class Server {

    private static Gson gson = new Gson();


    public static void main(String[] args) {
        /*
         * OAuth client credentials are read from environment variables. Never hardcode them in this file.
         * ZUORA_ENV is optional and defaults to SBX.
         */
        final String clientId = requireEnv("ZUORA_CLIENT_ID");
        final String clientSecret = requireEnv("ZUORA_CLIENT_SECRET");
        final ZuoraClient.ZuoraEnv zuoraEnv = resolveZuoraEnv(System.getenv("ZUORA_ENV"));
        final ZuoraClient zuoraClient = new ZuoraClient(clientId, clientSecret, zuoraEnv);

        port(8888);
        staticFiles.externalLocation(Paths.get("public").toAbsolutePath().toString());
        zuoraClient.initialize();
        // SDK debug logging prints request bodies, including the OAuth client secret. Keep it off unless troubleshooting.
        zuoraClient.setDebugging("true".equalsIgnoreCase(System.getenv("ZUORA_DEBUG")));

        post("create-payment-session", (request, response) -> {
            response.type("application/json");
            Map map = gson.fromJson(request.body(), Map.class);
            String firstName = (String) map.get("firstName");
            String lastName = (String) map.get("lastName");
            String currency = (String) map.get("currency");
            String amount = (String) map.get("amount");
            String paymentMethodType = (String) map.get("paymentMethodType");
            String paymentGatewayId;
            if ("creditcard".equals(paymentMethodType)) {
                // Use Stripe gateway
                paymentGatewayId = "stripeGatewayId";
            } else {
                // Use Adyen Gateway
                paymentGatewayId = "adyenGatewayId";
            }

            final CreateAccountContact contact = new CreateAccountContact().firstName(firstName)
                    .lastName(lastName)
                    .country("US")
                    .state("CA");
            final CreateAccountRequest createAccountRequest = new CreateAccountRequest()
                    .name(String.join(" ", firstName, lastName))
                    .billToContact(contact)
                    .billCycleDay(1)
                    .soldToSameAsBillTo(true) // alternatively, use .soldToContact(contact)
                    .autoPay(false)
                    .currency(currency);
            final CreateAccountResponse createAccountResponse = zuoraClient.accountsApi().createAccountApi(createAccountRequest).execute();

            final CreatePaymentSessionRequest createPaymentSessionRequest = new CreatePaymentSessionRequest()
                    .currency(currency)
                    .amount(new BigDecimal(amount))
                    .processPayment(true)
                    .accountId(createAccountResponse.getAccountId());
            if (StringUtils.isNotBlank(paymentGatewayId)) {
                createPaymentSessionRequest.setPaymentGateway(paymentGatewayId);
            }
            final CreatePaymentSessionResponse createPaymentSessionResponse = zuoraClient.paymentMethodsApi().createPaymentSessionApi(createPaymentSessionRequest).execute();

            return gson.toJson(createPaymentSessionResponse.getToken());
        });
    }

    private static String requireEnv(String name) {
        String value = System.getenv(name);
        if (StringUtils.isBlank(value)) {
            System.err.println("Missing required environment variable " + name + ". See README.md for setup.");
            System.exit(1);
        }
        return value;
    }

    private static ZuoraClient.ZuoraEnv resolveZuoraEnv(String value) {
        if (StringUtils.isBlank(value)) {
            return ZuoraClient.ZuoraEnv.SBX;
        }
        try {
            return ZuoraClient.ZuoraEnv.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            System.err.println("Invalid ZUORA_ENV '" + value + "'. Allowed values: "
                    + Arrays.toString(ZuoraClient.ZuoraEnv.values()));
            System.exit(1);
            return null;
        }
    }
}