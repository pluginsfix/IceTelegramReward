package pluginsfix.icetelegramreward.domain;

import java.security.SecureRandom;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class LinkCodeService {

    public record PendingLink(UUID playerId, String playerName, String code, long expiresAtMs) {
        public boolean isExpired(long nowMs) {
            return nowMs >= expiresAtMs;
        }
    }

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private final SecureRandom random = new SecureRandom();
    private final ConcurrentHashMap<String, PendingLink> byCode = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, String> byPlayer = new ConcurrentHashMap<>();

    public PendingLink issueCode(UUID playerId, String playerName, long ttlSeconds, long nowMs) {
        String existingCode = byPlayer.get(playerId);
        if (existingCode != null) {
            PendingLink existing = byCode.get(existingCode);
            if (existing != null && !existing.isExpired(nowMs)) {
                return existing;
            }
            byCode.remove(existingCode);
        }

        String code = generateUniqueCode();
        PendingLink created = new PendingLink(playerId, playerName, code, nowMs + ttlSeconds * 1000L);
        byCode.put(code, created);
        byPlayer.put(playerId, code);
        cleanupExpired(nowMs);
        return created;
    }

    public Optional<PendingLink> findValid(String code, long nowMs) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        PendingLink link = byCode.get(code.trim().toUpperCase(Locale.ROOT));
        if (link == null) {
            return Optional.empty();
        }
        if (link.isExpired(nowMs)) {
            invalidate(link.code(), link.playerId());
            return Optional.empty();
        }
        return Optional.of(link);
    }

    public void invalidate(String code, UUID playerId) {
        if (code != null) {
            byCode.remove(code);
        }
        if (playerId != null) {
            byPlayer.remove(playerId);
        }
    }

    private void cleanupExpired(long nowMs) {
        for (Map.Entry<String, PendingLink> entry : byCode.entrySet()) {
            if (entry.getValue().isExpired(nowMs)) {
                invalidate(entry.getKey(), entry.getValue().playerId());
            }
        }
    }

    private String generateUniqueCode() {
        for (int attempt = 0; attempt < 20; attempt++) {
            StringBuilder sb = new StringBuilder("ICE-");
            for (int i = 0; i < 6; i++) {
                sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
            }
            String candidate = sb.toString();
            if (!byCode.containsKey(candidate)) {
                return candidate;
            }
        }
        return "ICE-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
    }
}
