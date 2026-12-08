package pluginsfix.icetelegramreward.command;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import pluginsfix.icetelegramreward.IceTelegramReward;
import pluginsfix.icetelegramreward.domain.LinkCodeService;
import pluginsfix.icetelegramreward.domain.RewardClaimRegistry;
import pluginsfix.icetelegramreward.domain.TelegramConfig;
import pluginsfix.icetelegramreward.text.LegacyTextParser;
import pluginsfix.icetelegramreward.text.Messages;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class TgRewardCommand implements CommandExecutor, TabCompleter {

    private static final String USE_PERMISSION = "icetelegramreward.use";
    private static final String ADMIN_PERMISSION = "icetelegramreward.admin";

    private final IceTelegramReward plugin;
    private final LinkCodeService linkCodeService;
    private final RewardClaimRegistry registry;
    private final Messages messages;

    public TgRewardCommand(
            IceTelegramReward plugin,
            LinkCodeService linkCodeService,
            RewardClaimRegistry registry,
            Messages messages
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.linkCodeService = Objects.requireNonNull(linkCodeService, "linkCodeService");
        this.registry = Objects.requireNonNull(registry, "registry");
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && "reload".equalsIgnoreCase(args[0])) {
            if (!sender.hasPermission(ADMIN_PERMISSION)) {
                messages.send(sender, "no-permission");
                return true;
            }
            plugin.reloadPluginState();
            messages.send(sender, "reloaded");
            return true;
        }

        if (!sender.hasPermission(USE_PERMISSION)) {
            messages.send(sender, "no-permission");
            return true;
        }
        if (!(sender instanceof Player player)) {
            messages.send(sender, "player-only");
            return true;
        }

        TelegramConfig config = plugin.telegramConfig();
        if (!config.isConfigured()) {
            messages.send(player, "not-configured");
            return true;
        }

        if (registry.isPlayerClaimed(player.getUniqueId())) {
            messages.send(player, "already-claimed", Map.of("channel", config.channelUsername()));
            return true;
        }

        LinkCodeService.PendingLink link = linkCodeService.issueCode(
                player.getUniqueId(),
                player.getName(),
                config.codeTtlSeconds(),
                System.currentTimeMillis()
        );

        messages.send(
                player,
                "link-prompt",
                Map.of("channel", config.channelUsername(), "code", link.code(), "bot", config.botUsername())
        );

        String url = "https://t.me/" + config.botUsername() + "?start=" + link.code();
        String buttonRaw = messages.getFormattedRaw("link-button-text", Map.of("bot", config.botUsername()));
        String hoverRaw = messages.getFormattedRaw("link-button-hover", Map.of("bot", config.botUsername()));
        Component button = LegacyTextParser.parse(buttonRaw)
                .clickEvent(ClickEvent.openUrl(url))
                .hoverEvent(HoverEvent.showText(LegacyTextParser.parse(hoverRaw)));
        player.sendMessage(button);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1 && sender.hasPermission(ADMIN_PERMISSION)) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            if ("reload".startsWith(prefix)) {
                return List.of("reload");
            }
        }
        return List.of();
    }
}
