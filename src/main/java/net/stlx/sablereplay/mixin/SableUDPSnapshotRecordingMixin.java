package net.stlx.sablereplay.mixin;

import dev.ryanhcode.sable.network.udp.SableUDPServer;
import net.minecraft.server.level.ServerPlayer;
import net.stlx.sablereplay.ReplayModCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes moving Sable SubLevel contraptions recordable by ReplayMod.
 *
 * <p>While ReplayMod is recording, this forces {@link SableUDPServer#isConnectedTo(ServerPlayer)}
 * to return {@code false}. As a result, {@code SubLevelTrackingSystem.sendMovementUpdates()} takes
 * the TCP branch and sends per-tick pose snapshots as regular custom-payload packets via
 * {@code player.connection.send(...)}. ReplayMod records that channel (and on playback Veil hands
 * the packets to Sable's normal client-side handler), so contraptions move in the replay instead of
 * freezing.
 *
 * <p>When no recording is in progress (or ReplayMod is not installed / this is a dedicated server),
 * {@link ReplayModCompat#isRecording()} returns {@code false}, the injection changes nothing, and
 * Sable's UDP optimization works as usual.
 *
 * <p>The method is the only one with that name, so it is matched by name without a descriptor.
 * {@code remap = false} because the target belongs to Sable.
 */
@Mixin(value = SableUDPServer.class, remap = false)
public class SableUDPSnapshotRecordingMixin {

    @Inject(method = "isConnectedTo", at = @At("HEAD"), cancellable = true)
    private void sablereplay$forceTcpWhileRecording(ServerPlayer player, CallbackInfoReturnable<Boolean> cir) {
        if (ReplayModCompat.isRecording()) {
            cir.setReturnValue(false);
        }
    }
}
