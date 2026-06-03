package net.stlx.sablereplay.mixin;

import net.minecraft.network.protocol.configuration.ClientConfigurationPacketListener;
import net.neoforged.neoforge.network.configuration.CheckExtensibleEnums;
import net.neoforged.neoforge.network.configuration.CheckFeatureFlags;
import net.neoforged.neoforge.network.negotiation.NegotiationResult;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import net.stlx.sablereplay.ReplayModCompat;
import net.stlx.sablereplay.SableReplayCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Fixes ReplayMod Quick Mode hanging on the "Reconfiguring" screen.
 *
 * <h3>Problem</h3>
 * Quick Mode ({@code RandomAccessReplay}) rebuilds the world by synthesizing the configuration phase
 * from vanilla registries, but <b>without NeoForge's modded network payloads</b>. The client therefore
 * treats the replay's "server" as vanilla, and
 * {@code NetworkRegistry.initializeOtherConnection(ClientConfigurationPacketListener)} drops the
 * connection with one of the three disconnects a modded client raises against a vanilla server:
 * <ol>
 *   <li>network-negotiation failure ({@code NegotiationResult.success()} == false) — "server not running NeoForge";</li>
 *   <li>{@code CheckExtensibleEnums.handleVanillaServerConnection} — extended enums are present;</li>
 *   <li>{@code CheckFeatureFlags.handleVanillaServerConnection} — modded FeatureFlags are present.</li>
 * </ol>
 * Any of them triggers → the client disconnects without ever leaving configuration. (Full replay mode
 * plays back the recorded NeoForge handshake and never reaches this code — no fix needed there.)
 *
 * <h3>Solution</h3>
 * While a replay is active, we bypass all three checks so {@code initializeOtherConnection} runs to
 * completion on the normal "vanilla server" path (empty payload setup, default configs, network
 * filters, channel registration) and finishes configuration → PLAY → world load. This is safe for a
 * replay: Quick Mode only sends vanilla packets anyway, and the client takes content/registries/feature
 * flags from its own local modpack installation (via the reconstructed JoinGame).
 *
 * <p>The {@code handleVanillaServerConnection} checks disconnect as a side effect before they even
 * return, so they must not be called during a replay — we just return "ok". Everything is strictly
 * gated by {@link ReplayModCompat#isReplaying()}: a normal connection to a real vanilla server is
 * still honestly rejected. {@code remap = false} — the targets come from NeoForge.
 */
@Mixin(value = NetworkRegistry.class, remap = false)
public class NetworkRegistryReplayFixMixin {

    private static final String TARGET =
        "initializeOtherConnection(Lnet/minecraft/network/protocol/configuration/ClientConfigurationPacketListener;)V";

    @Redirect(method = TARGET, at = @At(value = "INVOKE",
        target = "Lnet/neoforged/neoforge/network/negotiation/NegotiationResult;success()Z"))
    private static boolean sablereplay$negotiationSuccess(NegotiationResult result) {
        if (ReplayModCompat.isReplaying()) {
            return true;
        }
        return result.success();
    }

    @Redirect(method = TARGET, at = @At(value = "INVOKE",
        target = "Lnet/neoforged/neoforge/network/configuration/CheckExtensibleEnums;"
            + "handleVanillaServerConnection(Lnet/minecraft/network/protocol/configuration/ClientConfigurationPacketListener;)Z"))
    private static boolean sablereplay$skipExtensibleEnumCheck(ClientConfigurationPacketListener listener) {
        if (ReplayModCompat.isReplaying()) {
            return true;
        }
        return CheckExtensibleEnums.handleVanillaServerConnection(listener);
    }

    @Redirect(method = TARGET, at = @At(value = "INVOKE",
        target = "Lnet/neoforged/neoforge/network/configuration/CheckFeatureFlags;"
            + "handleVanillaServerConnection(Lnet/minecraft/network/protocol/configuration/ClientConfigurationPacketListener;)Z"))
    private static boolean sablereplay$skipFeatureFlagCheck(ClientConfigurationPacketListener listener) {
        if (ReplayModCompat.isReplaying()) {
            SableReplayCompat.LOGGER.info(
                "[SableReplay] Quick Mode: replay connection waved through the NeoForge negotiation/"
                + "feature-flag/enum checks — continuing as a vanilla connection, configuration will complete.");
            return true;
        }
        return CheckFeatureFlags.handleVanillaServerConnection(listener);
    }
}
