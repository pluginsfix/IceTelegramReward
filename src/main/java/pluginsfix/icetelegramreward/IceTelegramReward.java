package pluginsfix.icetelegramreward;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import pluginsfix.icetelegramreward.command.TgRewardCommand;
import pluginsfix.icetelegramreward.config.TelegramConfigLoader;
import pluginsfix.icetelegramreward.domain.LinkCodeService;
import pluginsfix.icetelegramreward.domain.RewardClaimRegistry;
import pluginsfix.icetelegramreward.domain.TelegramBotLogic;
import pluginsfix.icetelegramreward.domain.TelegramConfig;
import pluginsfix.icetelegramreward.listener.RewardJoinListener;
import pluginsfix.icetelegramreward.storage.YamlRewardStorage;
import pluginsfix.icetelegramreward.telegram.TelegramApiClient;
import pluginsfix.icetelegramreward.text.Messages;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class IceTelegramReward extends JavaPlugin {

    private volatile TelegramConfig config;
    private Messages messages;
    private LinkCodeService linkCodeService;
    private RewardClaimRegistry registry;
    private YamlRewardStorage storage;
    private TelegramApiClient apiClient;
    private volatile boolean running;
    private Thread pollingThread;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.messages = new Messages(this);
        this.config = TelegramConfigLoader.load(getConfig());
        this.linkCodeService = new LinkCodeService();
        this.registry = new RewardClaimRegistry();
        this.storage = new YamlRewardStorage(this);
        this.storage.loadInto(registry);
        this.apiClient = new TelegramApiClient();

        getServer().getPluginManager().registerEvents(new RewardJoinListener(this), this);

        PluginCommand command = getCommand("tgreward");
        if (command != null) {
            TgRewardCommand executor = new TgRewardCommand(this, linkCodeService, registry, messages);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }

        startPolling();
    }

    @Override
    public void onDisable() {
        this.running = false;
        if (pollingThread != null) {
            pollingThread.interrupt();
        }
        if (storage != null && registry != null) {
            storage.saveFrom(registry);
        }
    }

    public TelegramConfig telegramConfig() {
        return config;
    }

    public void reloadPluginState() {
        reloadConfig();
        if (messages != null) {
            messages.reload();
        }
        this.config = TelegramConfigLoader.load(getConfig());
    }

    public void deliverPendingIfPresent(Player player) {
        if (registry.consumePendingDelivery(player.getUniqueId())) {
            storage.saveFrom(registry);
            executeRewardForPlayer(player.getUniqueId(), player.getName());
        }
    }

    private void startPolling() {
        this.running = true;
        this.pollingThread = Thread.ofVirtual().name("IceTelegramReward-Poller").start(() -> {
            long offset = 0L;
            while (running && !Thread.currentThread().isInterrupted()) {
                TelegramConfig current = this.config;
                if (!current.isConfigured()) {
                    sleepQuietly(5000L);
                    continue;
                }
                List<TelegramApiClient.TelegramUpdate> updates = apiClient.getUpdates(
                        current.botToken(),
                        offset,
                        current.pollTimeoutSeconds()
                );
                if (updates.isEmpty()) {
                    sleepQuietly(1000L);
                    continue;
                }
                for (TelegramApiClient.TelegramUpdate update : updates) {
                    offset = Math.max(offset, update.updateId() + 1L);
                    if (update.chatId() != 0L && update.userId() != 0L) {
                        handleUpdate(current, update);
                    }
                }
            }
        });
    }

    private void handleUpdate(TelegramConfig current, TelegramApiClient.TelegramUpdate update) {
        Optional<String> codeOpt = TelegramBotLogic.extractCode(update.text());
        if (codeOpt.isEmpty()) {
            return;
        }
        String code = codeOpt.get();
        Optional<LinkCodeService.PendingLink> linkOpt = linkCodeService.findValid(code, System.currentTimeMillis());
        if (linkOpt.isEmpty()) {
            apiClient.sendMessage(current.botToken(), update.chatId(), messages.getFormattedRaw("telegram-invalid-code", Map.of()));
            return;
        }

        LinkCodeService.PendingLink link = linkOpt.get();
        if (registry.isPlayerClaimed(link.playerId()) || registry.isTelegramClaimed(update.userId())) {
            apiClient.sendMessage(current.botToken(), update.chatId(), messages.getFormattedRaw("telegram-already-claimed", Map.of()));
            return;
        }

        if (!apiClient.isChannelMember(current.botToken(), current.channelUsername(), update.userId())) {
            String notSubscribed = messages.getFormattedRaw(
                    "telegram-not-subscribed",
                    Map.of("channel", current.channelUsername(), "code", link.code())
            );
            apiClient.sendMessage(current.botToken(), update.chatId(), notSubscribed);
            return;
        }

        if (!registry.tryClaim(link.playerId(), update.userId())) {
            apiClient.sendMessage(current.botToken(), update.chatId(), messages.getFormattedRaw("telegram-already-claimed", Map.of()));
            return;
        }

        linkCodeService.invalidate(link.code(), link.playerId());
        Player online = Bukkit.getPlayer(link.playerId());
        if (online != null && online.isOnline()) {
            storage.saveFrom(registry);
            executeRewardForPlayer(link.playerId(), link.playerName());
        } else {
            registry.markPendingDelivery(link.playerId());
            storage.saveFrom(registry);
        }

        String success = messages.getFormattedRaw(
                "telegram-success",
                Map.of("player", link.playerName(), "channel", current.channelUsername())
        );
        apiClient.sendMessage(current.botToken(), update.chatId(), success);
    }

    private void executeRewardForPlayer(UUID playerId, String playerName) {
        TelegramConfig current = this.config;
        Bukkit.getGlobalRegionScheduler().execute(this, () -> {
            for (String cmd : current.rewardCommands()) {
                if (cmd != null && !cmd.isBlank()) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd.replace("{player}", playerName));
                }
            }
            Player player = Bukkit.getPlayer(playerId);
            if (player != null && player.isOnline()) {
                player.getScheduler().run(
                        this,
                        ignored -> messages.send(player, "reward-claimed", Map.of("channel", current.channelUsername())),
                        null
                );
            }
        });
    }

    private static void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
