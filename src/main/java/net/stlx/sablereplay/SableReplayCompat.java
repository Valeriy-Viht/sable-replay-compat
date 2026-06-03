package net.stlx.sablereplay;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/**
 * Entry point of the <b>Sable Replay Compat</b> mod.
 *
 * <p>Makes the Sable physics engine compatible with ReplayMod ({@code reforgedplaymod}): moving
 * Sable SubLevel contraptions become recordable and replayable in replays. All the logic lives in
 * the mixins ({@code SableUDPSnapshotRecordingMixin}, {@code NetworkRegistryReplayFixMixin}) and the
 * {@link net.stlx.sablereplay.ReplayModCompat} helper; this class is just the mod id and logger.
 */
@Mod(SableReplayCompat.MODID)
public class SableReplayCompat {

    public static final String MODID = "sablereplay";

    public static final Logger LOGGER = LogUtils.getLogger();

    public SableReplayCompat(IEventBus modEventBus, ModContainer modContainer) {
        LOGGER.info("[SableReplay] Initialized — Sable <-> ReplayMod bridge is active.");
    }
}
