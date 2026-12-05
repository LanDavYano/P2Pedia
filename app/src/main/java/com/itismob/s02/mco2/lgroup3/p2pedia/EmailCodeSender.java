package com.itismob.s02.mco2.lgroup3.p2pedia;

import androidx.annotation.WorkerThread;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;

/**
 * Emails the 6-digit password reset code through EmailJS (https://www.emailjs.com), which sends it
 * from the Gmail account connected in the EmailJS dashboard. Same approach as GeocodingHelper:
 * a plain HTTPS request, called on a background thread (UserManager does this).
 *
 * The keys come from local.properties through BuildConfig (see app/build.gradle.kts):
 *       emailjs.serviceId, emailjs.templateId, emailjs.publicKey, emailjs.privateKey
 *
 * The EmailJS template uses these variables: {{to_email}}, {{to_name}}, {{passcode}}, {{minutes}}
 */
public final class EmailCodeSender {
    private static final String SEND_URL = "https://api.emailjs.com/api/v1.0/email/send";

    private final String serviceId, templateId, publicKey, privateKey;

    public EmailCodeSender() {
        this(BuildConfig.EMAILJS_SERVICE_ID, BuildConfig.EMAILJS_TEMPLATE_ID,
                BuildConfig.EMAILJS_PUBLIC_KEY, BuildConfig.EMAILJS_PRIVATE_KEY);
    }

    EmailCodeSender(String serviceId, String templateId, String publicKey, String privateKey) {
        this.serviceId = serviceId;
        this.templateId = templateId;
        this.publicKey = publicKey;
        this.privateKey = privateKey;
    }

    public boolean isConfigured() {
        return !serviceId.isEmpty() && !templateId.isEmpty() && !publicKey.isEmpty();
    }

    /** Sends the code; throws if EmailJS is not set up or refuses the request. */
    @WorkerThread public void sendResetCode(String toEmail, String toName, String code, int minutesValid) throws Exception {
        if (!isConfigured()) {
            throw new IllegalStateException("EmailJS keys are missing from local.properties");
        }

        JSONObject params = new JSONObject();
        params.put("to_email", toEmail);
        params.put("to_name", toName);
        params.put("passcode", code);
        params.put("minutes", minutesValid);

        JSONObject body = new JSONObject();
        body.put("service_id", serviceId);
        body.put("template_id", templateId);
        body.put("user_id", publicKey);
        if (!privateKey.isEmpty()) {
            body.put("accessToken", privateKey);
        }
        body.put("template_params", params);

        HttpURLConnection conn = (HttpURLConnection) URI.create(SEND_URL).toURL().openConnection();
        try {
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            conn.setDoOutput(true);
            try (OutputStream out = conn.getOutputStream()) {
                out.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }

            int status = conn.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK) {
                // EmailJS explains the problem in the response body, e.g. "The Public Key is invalid"
                throw new IllegalStateException("EmailJS error " + status + ": " + readBody(conn.getErrorStream()));
            }
        } finally {
            conn.disconnect();
        }
    }

    private static String readBody(InputStream stream) {
        if (stream == null) return "";
        StringBuilder text = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) text.append(line);
        } catch (Exception ignored) {
            // the status code is enough
        }
        return text.toString();
    }
}
