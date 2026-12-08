package pluginsfix.icetelegramreward.storage;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import pluginsfix.icetelegramreward.domain.RewardClaimRegistry;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class YamlRewardStorage {

    private final JavaPlugin plugin;
    private final File file;

    public YamlRewardStorage(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.yml");
    }

    public void loadInto(RewardClaimRegistry registry) {
        if (!file.exists()) {
            registry.loadSnapshot(List.of(), List.of(), List.of());
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        List<UUID> players = parseUuids(yaml.getStringList("claimed-players"));
        List<Long> telegramIds = yaml.getLongList("claimed-telegram-ids");
        List<UUID> pending = parseUuids(yaml.getStringList("pending-players"));
        registry.loadSnapshot(players, telegramIds, pending);
    }

    public synchronized void saveFrom(RewardClaimRegistry registry) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("claimed-players", registry.claimedPlayersSnapshot().stream().map(UUID::toString).toList());
        yaml.set("claimed-telegram-ids", new ArrayList<>(registry.claimedTelegramIdsSnapshot()));
        yaml.set("pending-players", registry.pendingDeliverySnapshot().stream().map(UUID::toString).toList());
        try {
            if (!plugin.getDataFolder().exists()) {
                plugin.getDataFolder().mkdirs();
            }
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save data.yml: " + e.getMessage());
        }
    }

    private static List<UUID> parseUuids(List<String> raw) {
        List<UUID> result = new ArrayList<>();
        for (String entry : raw) {
            try {
                result.add(UUID.fromString(entry));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return result;
    }
}
