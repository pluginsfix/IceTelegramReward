package pluginsfix.icetelegramreward.listener;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import pluginsfix.icetelegramreward.IceTelegramReward;

import java.util.Objects;

public final class RewardJoinListener implements Listener {

    private final IceTelegramReward plugin;

    public RewardJoinListener(IceTelegramReward plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.deliverPendingIfPresent(player);
    }
}
