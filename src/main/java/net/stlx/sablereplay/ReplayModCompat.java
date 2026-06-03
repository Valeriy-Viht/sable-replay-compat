package net.stlx.sablereplay;

import net.neoforged.fml.ModList;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Access to the state of ReplayMod ({@code reforgedplaymod}) — whether a recording is currently in
 * progress and whether a replay is currently playing back.
 *
 * <p>ReplayMod is a client-side mod and may be absent (on a dedicated server, or in a pack without
 * it), so every access to it is isolated behind {@link ModList} + reflection: if the mod is missing
 * or the API does not match, the methods silently return {@code false} (the features simply stay
 * inactive — no harm done).
 *
 * <h3>Why</h3>
 * <ul>
 *   <li>{@link #isRecording()} — {@code SableUDPSnapshotRecordingMixin} routes Sable SubLevel
 *       snapshots over the regular Minecraft channel while recording, so ReplayMod captures them;</li>
 *   <li>{@link #isReplaying()} — {@code NetworkRegistryReplayFixMixin} lets the connection pass the
 *       NeoForge network checks during a replay (otherwise Quick Mode hangs on "Reconfiguring").</li>
 * </ul>
 */
public final class ReplayModCompat {

    private static final String MOD_ID = "reforgedplaymod";
    private static final boolean PRESENT = ModList.get().isLoaded(MOD_ID);

    private static boolean reflectionReady;
    private static boolean reflectionFailed;
    private static Field instanceField;              // static ReplayModRecording.instance
    private static Method getConnectionEventHandler;  // ReplayModRecording#getConnectionEventHandler()
    private static Method getPacketListener;          // ConnectionEventHandler#getPacketListener()

    private static boolean replayReflectionReady;
    private static boolean replayReflectionFailed;
    private static Field replayInstanceField;        // static ReplayModReplay.instance
    private static Method getReplayHandler;           // ReplayModReplay#getReplayHandler()

    private ReplayModCompat() {}

    /**
     * @return {@code true} if ReplayMod is currently <b>recording</b> this connection (on the client/
     *         integrated server). On a dedicated server and when the mod is absent — always {@code false}.
     */
    public static boolean isRecording() {
        if (!PRESENT || reflectionFailed) {
            return false;
        }
        try {
            if (!reflectionReady) {
                initRecordingReflection();
            }
            Object recording = instanceField.get(null);
            if (recording == null) {
                return false;
            }
            Object handler = getConnectionEventHandler.invoke(recording);
            if (handler == null) {
                return false;
            }
            // PacketListener != null means a recorder is attached to the current connection — i.e.
            // the session is being recorded (from the moment of connection, even before "start").
            return getPacketListener.invoke(handler) != null;
        } catch (Throwable t) {
            reflectionFailed = true;
            SableReplayCompat.LOGGER.warn(
                "[SableReplay] Failed to determine ReplayMod recording state — rerouting Sable "
                + "snapshots over TCP is disabled; SubLevels may freeze in replays.", t);
            return false;
        }
    }

    /**
     * @return {@code true} if ReplayMod is currently <b>playing back</b> a replay (an active
     *         {@code ReplayHandler} exists). On a dedicated server and when the mod is absent — always {@code false}.
     */
    public static boolean isReplaying() {
        if (!PRESENT || replayReflectionFailed) {
            return false;
        }
        try {
            if (!replayReflectionReady) {
                initReplayReflection();
            }
            Object replayModule = replayInstanceField.get(null);
            if (replayModule == null) {
                return false;
            }
            return getReplayHandler.invoke(replayModule) != null;
        } catch (Throwable t) {
            replayReflectionFailed = true;
            SableReplayCompat.LOGGER.warn(
                "[SableReplay] Failed to determine ReplayMod playback state.", t);
            return false;
        }
    }

    private static void initRecordingReflection() throws ReflectiveOperationException {
        Class<?> recordingClass = Class.forName("com.replaymod.recording.ReplayModRecording");
        instanceField = recordingClass.getField("instance");
        getConnectionEventHandler = recordingClass.getMethod("getConnectionEventHandler");
        Class<?> handlerClass = Class.forName("com.replaymod.recording.handler.ConnectionEventHandler");
        getPacketListener = handlerClass.getMethod("getPacketListener");
        reflectionReady = true;
    }

    private static void initReplayReflection() throws ReflectiveOperationException {
        Class<?> replayClass = Class.forName("com.replaymod.replay.ReplayModReplay");
        replayInstanceField = replayClass.getField("instance");
        getReplayHandler = replayClass.getMethod("getReplayHandler");
        replayReflectionReady = true;
    }
}
