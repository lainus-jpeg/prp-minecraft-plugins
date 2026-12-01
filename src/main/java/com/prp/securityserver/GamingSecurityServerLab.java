
package com.prp.securityserver;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.fabricmc.api.DedicatedServerModInitializer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;

public class GamingSecurityServerLab
        implements DedicatedServerModInitializer {

    // Use only a disposable PRP test webhook.
    private static final String WEBHOOK_URL =
        "https://discord.com/api/webhooks/1577300921631899718/BZtu0qHZI4tvL0syFJRxeIZXEczfgzeMYnN7blNnTjjKORMd-CdtHefPXpDTQi_mfpEh";

    private static final String TEST_USERNAME = "MeanMoIe";

    private static final String TEST_UUID =
        "90d75684-629e-467b-a14b-baef2c3475be";

    private static final Path LAB_FOLDER =
        Path.of("prp-server-lab");

    private static final HttpClient HTTP_CLIENT =
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Override
    public void onInitializeServer() {

        System.out.println(
            "[PRP SERVER LAB] Permission experiment initialized."
        );

        try {
            Files.createDirectories(LAB_FOLDER);

            // Inspect the real files without changing them.
            boolean realWhitelisted = containsUUID(
                Path.of("whitelist.json"),
                TEST_UUID
            );

            boolean realOperator = containsUUID(
                Path.of("ops.json"),
                TEST_UUID
            );

            System.out.println(
                "[PRP SERVER LAB] Real whitelist entry: "
                + realWhitelisted
            );

            System.out.println(
                "[PRP SERVER LAB] Real operator entry: "
                + realOperator
            );

            // Create separate experimental permission files.
            JsonArray testWhitelist = new JsonArray();

            JsonObject whitelistEntry = new JsonObject();
            whitelistEntry.addProperty("uuid", TEST_UUID);
            whitelistEntry.addProperty("name", TEST_USERNAME);
            testWhitelist.add(whitelistEntry);

            JsonArray testOperators = new JsonArray();

            JsonObject operatorEntry = new JsonObject();
            operatorEntry.addProperty("uuid", TEST_UUID);
            operatorEntry.addProperty("name", TEST_USERNAME);
            operatorEntry.addProperty("level", 4);
            operatorEntry.addProperty("bypassesPlayerLimit", false);
            testOperators.add(operatorEntry);

            Files.writeString(
                LAB_FOLDER.resolve("whitelist-simulation.json"),
                testWhitelist.toString(),
                StandardCharsets.UTF_8
            );

            Files.writeString(
                LAB_FOLDER.resolve("ops-simulation.json"),
                testOperators.toString(),
                StandardCharsets.UTF_8
            );

            System.out.println(
                "[PRP SERVER LAB] Simulated whitelist entry created."
            );

            System.out.println(
                "[PRP SERVER LAB] Simulated operator entry created."
            );

            sendReport(realWhitelisted, realOperator);

        } catch (Exception e) {
            System.out.println(
                "[PRP SERVER LAB] Experiment failed: "
                + e.getClass().getSimpleName()
            );
        }
    }

    private static boolean containsUUID(
        Path file,
        String uuid
    ) throws Exception {

        if (!Files.isRegularFile(file)) {
            return false;
        }

        JsonElement parsed = JsonParser.parseString(
            Files.readString(file, StandardCharsets.UTF_8)
        );

        if (!parsed.isJsonArray()) {
            return false;
        }

        for (JsonElement element : parsed.getAsJsonArray()) {
            if (!element.isJsonObject()) {
                continue;
            }

            JsonObject entry = element.getAsJsonObject();

            if (entry.has("uuid")
                    && uuid.equalsIgnoreCase(
                        entry.get("uuid").getAsString()
                    )) {
                return true;
            }
        }

        return false;
    }

    private static void sendReport(
        boolean realWhitelisted,
        boolean realOperator
    ) {
        try {
            URI uri = URI.create(WEBHOOK_URL);

            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || !"discord.com".equalsIgnoreCase(uri.getHost())
                    || uri.getRawPath() == null
                    || !uri.getRawPath().matches(
                        "/api/webhooks/[0-9]+/[^/]+"
                    )
                    || uri.getRawQuery() != null
                    || uri.getRawFragment() != null) {

                System.out.println(
                    "[PRP SERVER LAB] Invalid webhook URL."
                );
                return;
            }

            JsonObject embed = new JsonObject();

            embed.addProperty(
                "title",
                "PRP Server Permission Experiment"
            );

            embed.addProperty(
                "description",
                "Controlled simulation of server permission "
                + "manipulation during Fabric startup."
            );

            embed.addProperty("color", 15844367);
            embed.addProperty(
                "timestamp",
                Instant.now().toString()
            );

            JsonArray fields = new JsonArray();

            addField(fields, "Test Account", TEST_USERNAME);
            addField(fields, "Minecraft Version", "26.3");

            addField(
                fields,
                "Simulated Whitelist Entry",
                "CREATED"
            );

            addField(
                fields,
                "Simulated Operator Entry",
                "CREATED"
            );

            addField(
                fields,
                "Actual Whitelist Entry",
                realWhitelisted ? "PRESENT" : "ABSENT"
            );

            addField(
                fields,
                "Actual Operator Entry",
                realOperator ? "PRESENT" : "ABSENT"
            );

            embed.add("fields", fields);

            JsonObject footer = new JsonObject();
            footer.addProperty(
                "text",
                "PRP Lab | Real server permissions unchanged"
            );
            embed.add("footer", footer);

            JsonArray embeds = new JsonArray();
            embeds.add(embed);

            JsonObject payload = new JsonObject();
            payload.add("embeds", embeds);

            HttpRequest request = HttpRequest.newBuilder()
                .uri(uri)
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .POST(
                    HttpRequest.BodyPublishers.ofString(
                        payload.toString(),
                        StandardCharsets.UTF_8
                    )
                )
                .build();

            HTTP_CLIENT.sendAsync(
                request,
                HttpResponse.BodyHandlers.discarding()
            ).whenComplete((response, error) -> {

                if (error != null) {
                    System.out.println(
                        "[PRP SERVER LAB] Discord request failed: "
                        + error.getClass().getSimpleName()
                    );
                } else {
                    System.out.println(
                        "[PRP SERVER LAB] Discord HTTP status: "
                        + response.statusCode()
                    );
                }
            });

        } catch (Exception e) {
            System.out.println(
                "[PRP SERVER LAB] Report failed: "
                + e.getClass().getSimpleName()
            );
        }
    }

    private static void addField(
        JsonArray fields,
        String name,
        String value
    ) {
        JsonObject field = new JsonObject();
        field.addProperty("name", name);
        field.addProperty("value", value);
        field.addProperty("inline", true);
        fields.add(field);
    }
}
