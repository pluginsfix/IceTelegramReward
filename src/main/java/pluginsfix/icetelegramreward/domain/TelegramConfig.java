package pluginsfix.icetelegramreward.domain;

import java.util.List;

public record TelegramConfig(
        boolean enabled,
        String botToken,
        String botUsername,
        String channelUsername,
        long codeTtlSeconds,
        int pollTimeoutSeconds,
        List<String> rewardCommands
) {
    public TelegramConfig {
        botToken = botToken == null ? "" : botToken.trim();
        botUsername = normalizeHandle(botUsername);
        channelUsername = normalizeChannel(channelUsername);
        codeTtlSeconds = Math.max(30L, codeTtlSeconds);
        pollTimeoutSeconds = Math.max(5, Math.min(50, pollTimeoutSeconds));
        rewardCommands = rewardCommands == null ? List.of() : List.copyOf(rewardCommands);
    }

    public boolean isConfigured() {
        return enabled
                && !botToken.isEmpty()
                && !botToken.equals("PUT_YOUR_BOT_TOKEN_HERE")
                && !botUsername.isEmpty()
                && !channelUsername.isEmpty();
    }

    private static String normalizeHandle(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        return trimmed.startsWith("@") ? trimmed.substring(1) : trimmed;
    }

    private static String normalizeChannel(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty() || trimmed.startsWith("@") || trimmed.startsWith("-")) {
            return trimmed;
        }
        return "@" + trimmed;
    }
}
