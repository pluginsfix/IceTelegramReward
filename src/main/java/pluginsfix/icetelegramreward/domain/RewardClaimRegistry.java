package pluginsfix.icetelegramreward.domain;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class RewardClaimRegistry {

    private final Set<UUID> claimedPlayers = ConcurrentHashMap.newKeySet();
    private final Set<Long> claimedTelegramIds = ConcurrentHashMap.newKeySet();
    private final Set<UUID> pendingOnlineDelivery = ConcurrentHashMap.newKeySet();

    public void loadSnapshot(Collection<UUID> players, Collection<Long> telegramIds, Collection<UUID> pending) {
        claimedPlayers.clear();
        claimedTelegramIds.clear();
        pendingOnlineDelivery.clear();
        if (players != null) {
            claimedPlayers.addAll(players);
        }
        if (telegramIds != null) {
            claimedTelegramIds.addAll(telegramIds);
        }
        if (pending != null) {
            pendingOnlineDelivery.addAll(pending);
        }
    }

    public boolean isPlayerClaimed(UUID playerId) {
        return playerId != null && claimedPlayers.contains(playerId);
    }

    public boolean isTelegramClaimed(long telegramUserId) {
        return claimedTelegramIds.contains(telegramUserId);
    }

    public synchronized boolean tryClaim(UUID playerId, long telegramUserId) {
        if (playerId == null || claimedPlayers.contains(playerId) || claimedTelegramIds.contains(telegramUserId)) {
            return false;
        }
        claimedPlayers.add(playerId);
        claimedTelegramIds.add(telegramUserId);
        return true;
    }

    public void markPendingDelivery(UUID playerId) {
        if (playerId != null) {
            pendingOnlineDelivery.add(playerId);
        }
    }

    public boolean consumePendingDelivery(UUID playerId) {
        return playerId != null && pendingOnlineDelivery.remove(playerId);
    }

    public Set<UUID> claimedPlayersSnapshot() {
        return Set.copyOf(claimedPlayers);
    }

    public Set<Long> claimedTelegramIdsSnapshot() {
        return Set.copyOf(claimedTelegramIds);
    }

    public Set<UUID> pendingDeliverySnapshot() {
        return Set.copyOf(pendingOnlineDelivery);
    }
}
