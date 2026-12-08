package pluginsfix.icetelegramreward.config;

import org.bukkit.configuration.file.FileConfiguration;
import pluginsfix.icetelegramreward.domain.TelegramConfig;

public final class TelegramConfigLoader {

    private TelegramConfigLoader() {
    }

    public static TelegramConfig load(FileConfiguration config) {
        return new TelegramConfig(
                config.getBoolean("enabled", true),
                config.getString("bot-token", ""),
                config.getString("bot-username", ""),
                config.getString("channel-username", ""),
                config.getLong("code-ttl-seconds", 600L),
                config.getInt("poll-timeout-seconds", 20),
                config.getStringList("reward-commands")
        );
    }
}
