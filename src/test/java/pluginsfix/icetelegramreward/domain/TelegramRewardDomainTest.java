package pluginsfix.icetelegramreward.domain;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

final class TelegramRewardDomainTest {

    @Test
    void extractsStartCodeAndIgnoresOtherCommands() {
        assertThat(TelegramBotLogic.extractCode("/start ICE-AB12CD")).contains("ICE-AB12CD");
        assertThat(TelegramBotLogic.extractCode("ice-ab12cd")).contains("ICE-AB12CD");
        assertThat(TelegramBotLogic.extractCode("/start")).isEmpty();
        assertThat(TelegramBotLogic.extractCode("/help")).isEmpty();
        assertThat(TelegramBotLogic.extractCode("  ")).isEmpty();
    }

    @Test
    void recognizesSubscribedTelegramStatuses() {
        assertThat(TelegramBotLogic.isSubscribedStatus("member")).isTrue();
        assertThat(TelegramBotLogic.isSubscribedStatus("administrator")).isTrue();
        assertThat(TelegramBotLogic.isSubscribedStatus("creator")).isTrue();
        assertThat(TelegramBotLogic.isSubscribedStatus("left")).isFalse();
        assertThat(TelegramBotLogic.isSubscribedStatus("kicked")).isFalse();
        assertThat(TelegramBotLogic.isSubscribedStatus(null)).isFalse();
    }

    @Test
    void preventsDuplicateClaimsAcrossPlayersAndTelegramAccounts() {
        RewardClaimRegistry registry = new RewardClaimRegistry();
        UUID player1 = UUID.randomUUID();
        UUID player2 = UUID.randomUUID();

        assertThat(registry.tryClaim(player1, 1001L)).isTrue();
        assertThat(registry.tryClaim(player1, 1002L)).isFalse();
        assertThat(registry.tryClaim(player2, 1001L)).isFalse();
        assertThat(registry.tryClaim(player2, 1002L)).isTrue();

        registry.markPendingDelivery(player2);
        assertThat(registry.consumePendingDelivery(player2)).isTrue();
        assertThat(registry.consumePendingDelivery(player2)).isFalse();
    }

    @Test
    void issuesAndExpiresLinkCodes() {
        LinkCodeService service = new LinkCodeService();
        UUID player = UUID.randomUUID();

        LinkCodeService.PendingLink link = service.issueCode(player, "pluginsfix", 60L, 1000L);
        assertThat(link.code()).startsWith("ICE-");
        assertThat(service.findValid(link.code(), 30_000L)).contains(link);
        assertThat(service.findValid(link.code(), 61_000L)).isEmpty();
    }

    @Test
    void validatesTelegramConfigState() {
        TelegramConfig unconfigured = new TelegramConfig(true, "PUT_YOUR_BOT_TOKEN_HERE", "iceworldfreebot", "@iceworldpw", 600L, 20, List.of());
        assertThat(unconfigured.isConfigured()).isFalse();

        TelegramConfig valid = new TelegramConfig(true, "123:ABC", "@iceworldfreebot", "iceworldpw", 600L, 20, List.of("eco give {player} 100"));
        assertThat(valid.isConfigured()).isTrue();
        assertThat(valid.botUsername()).isEqualTo("iceworldfreebot");
        assertThat(valid.channelUsername()).isEqualTo("@iceworldpw");
    }
}
