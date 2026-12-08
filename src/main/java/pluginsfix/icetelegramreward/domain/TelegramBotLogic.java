package pluginsfix.icetelegramreward.domain;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;

public final class TelegramBotLogic {

    private static final Set<String> SUBSCRIBED_STATUSES = Set.of(
            "member",
            "administrator",
            "creator",
            "restricted"
    );

    private TelegramBotLogic() {
    }

    public static Optional<String> extractCode(String messageText) {
        if (messageText == null || messageText.isBlank()) {
            return Optional.empty();
        }
        String trimmed = messageText.trim();
        if (trimmed.startsWith("/start")) {
            String rest = trimmed.substring("/start".length()).trim();
            if (rest.isEmpty()) {
                return Optional.empty();
            }
            int space = rest.indexOf(' ');
            String token = space >= 0 ? rest.substring(0, space) : rest;
            return Optional.of(token.trim().toUpperCase(Locale.ROOT));
        }
        if (trimmed.startsWith("/")) {
            return Optional.empty();
        }
        int space = trimmed.indexOf(' ');
        String candidate = space >= 0 ? trimmed.substring(0, space) : trimmed;
        return Optional.of(candidate.trim().toUpperCase(Locale.ROOT));
    }

    public static boolean isSubscribedStatus(String status) {
        if (status == null || status.isBlank()) {
            return false;
        }
        return SUBSCRIBED_STATUSES.contains(status.trim().toLowerCase(Locale.ROOT));
    }
}
