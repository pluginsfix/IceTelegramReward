package pluginsfix.icetelegramreward.telegram;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import pluginsfix.icetelegramreward.domain.TelegramBotLogic;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public final class TelegramApiClient {

    public record TelegramUpdate(long updateId, long chatId, long userId, String text) {
    }

    private final HttpClient httpClient;

    public TelegramApiClient() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public List<TelegramUpdate> getUpdates(String token, long offset, int timeoutSeconds) {
        String url = "https://api.telegram.org/bot" + token
                + "/getUpdates?offset=" + offset
                + "&timeout=" + timeoutSeconds
                + "&allowed_updates=" + URLEncoder.encode("[\"message\"]", StandardCharsets.UTF_8);

        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(timeoutSeconds + 10L))
                .GET()
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return List.of();
            }
            JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
            if (!root.has("ok") || !root.get("ok").getAsBoolean()) {
                return List.of();
            }
            JsonArray arr = root.getAsJsonArray("result");
            List<TelegramUpdate> updates = new ArrayList<>();
            for (JsonElement element : arr) {
                JsonObject obj = element.getAsJsonObject();
                long updateId = obj.get("update_id").getAsLong();
                if (!obj.has("message")) {
                    updates.add(new TelegramUpdate(updateId, 0L, 0L, ""));
                    continue;
                }
                JsonObject msg = obj.getAsJsonObject("message");
                long chatId = msg.getAsJsonObject("chat").get("id").getAsLong();
                long userId = msg.has("from") ? msg.getAsJsonObject("from").get("id").getAsLong() : chatId;
                String text = msg.has("text") ? msg.get("text").getAsString() : "";
                updates.add(new TelegramUpdate(updateId, chatId, userId, text));
            }
            return updates;
        } catch (Exception e) {
            return List.of();
        }
    }

    public boolean isChannelMember(String token, String channelUsername, long userId) {
        String url = "https://api.telegram.org/bot" + token
                + "/getChatMember?chat_id=" + URLEncoder.encode(channelUsername, StandardCharsets.UTF_8)
                + "&user_id=" + userId;

        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return false;
            }
            JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
            if (!root.has("ok") || !root.get("ok").getAsBoolean()) {
                return false;
            }
            JsonObject result = root.getAsJsonObject("result");
            String status = result.has("status") ? result.get("status").getAsString() : "";
            return TelegramBotLogic.isSubscribedStatus(status);
        } catch (Exception e) {
            return false;
        }
    }

    public void sendMessage(String token, long chatId, String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        String url = "https://api.telegram.org/bot" + token
                + "/sendMessage?chat_id=" + chatId
                + "&text=" + URLEncoder.encode(text, StandardCharsets.UTF_8);

        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();

        try {
            httpClient.send(request, HttpResponse.BodyHandlers.discarding());
        } catch (Exception ignored) {
        }
    }
}
