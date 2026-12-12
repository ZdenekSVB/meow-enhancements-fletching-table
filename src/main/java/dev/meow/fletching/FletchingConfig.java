package dev.meow.fletching;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.mojang.logging.LogUtils;
import io.netty.buffer.ByteBuf;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Settings in config/meow-fletching.json. Gameplay values belong to the server: a client that joins
 * another server flies arrows with that server's values until it leaves.
 */
public final class FletchingConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("meow-fletching.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final class Gameplay {
        public int vaneSpeedBonus = 25;
        public int phantomDropReduction = 40;
        public int shulkerRange = 6;
        public int shulkerTurn = 12;
        public boolean blazeVane = true, magmaVane = true, chorusVane = true, phantomVane = true, shulkerVane = true;
        public int featherSalvage = 20;
        public int windFeatherSalvage = 50;

        void clamp() {
            vaneSpeedBonus = Math.clamp(vaneSpeedBonus, 0, 100);
            phantomDropReduction = Math.clamp(phantomDropReduction, 0, 90);
            shulkerRange = Math.clamp(shulkerRange, 2, 16);
            shulkerTurn = Math.clamp(shulkerTurn, 1, 50);
            featherSalvage = Math.clamp(featherSalvage, 0, 100);
            windFeatherSalvage = Math.clamp(windFeatherSalvage, 0, 100);
        }

        public float speedMultiplier() { return 1 + vaneSpeedBonus / 100f; }
        public float phantomGravity() { return 1 - phantomDropReduction / 100f; }
        public double shulkerTurnRate() { return shulkerTurn / 100.0; }

        public boolean enabled(FlightVane vane) {
            return switch (vane) {
                case BLAZE -> blazeVane;
                case MAGMA -> magmaVane;
                case CHORUS -> chorusVane;
                case PHANTOM -> phantomVane;
                case SHULKER -> shulkerVane;
                default -> true;
            };
        }

        private static int flags(Gameplay g) {
            return (g.blazeVane ? 1 : 0) | (g.magmaVane ? 2 : 0) | (g.chorusVane ? 4 : 0) | (g.phantomVane ? 8 : 0) | (g.shulkerVane ? 16 : 0);
        }

        private static Gameplay of(int speed, int phantom, int range, int turn, int flags, int feather, int windFeather) {
            var g = new Gameplay();
            g.vaneSpeedBonus = speed;
            g.phantomDropReduction = phantom;
            g.shulkerRange = range;
            g.shulkerTurn = turn;
            g.blazeVane = (flags & 1) != 0;
            g.magmaVane = (flags & 2) != 0;
            g.chorusVane = (flags & 4) != 0;
            g.phantomVane = (flags & 8) != 0;
            g.shulkerVane = (flags & 16) != 0;
            g.featherSalvage = feather;
            g.windFeatherSalvage = windFeather;
            g.clamp();
            return g;
        }

        public static final StreamCodec<ByteBuf, Gameplay> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, g -> g.vaneSpeedBonus,
            ByteBufCodecs.VAR_INT, g -> g.phantomDropReduction,
            ByteBufCodecs.VAR_INT, g -> g.shulkerRange,
            ByteBufCodecs.VAR_INT, g -> g.shulkerTurn,
            ByteBufCodecs.VAR_INT, Gameplay::flags,
            ByteBufCodecs.VAR_INT, g -> g.featherSalvage,
            ByteBufCodecs.VAR_INT, g -> g.windFeatherSalvage,
            Gameplay::of);
    }

    public static final class Client {
        public QuiverPriority quiverPriority = QuiverPriority.HOTBAR;
        public boolean vaneParticles = true;
        public boolean arrowDetailsWithShift = false;
    }

    public Gameplay gameplay = new Gameplay();
    public Client client = new Client();

    private static FletchingConfig local = new FletchingConfig();
    private static Gameplay remote;

    public static FletchingConfig local() { return local; }

    /** The gameplay values in force: the server's while connected to one, otherwise this game's own. */
    public static Gameplay gameplay() { return remote != null ? remote : local.gameplay; }

    public static void useServerValues(Gameplay values) { remote = values; }

    public static void useOwnValues() { remote = null; }

    public static void load() {
        if (Files.isRegularFile(FILE)) {
            try (var reader = Files.newBufferedReader(FILE)) {
                var read = GSON.fromJson(reader, FletchingConfig.class);
                if (read != null) local = read;
            } catch (IOException | JsonParseException e) {
                LogUtils.getLogger().warn("Could not read Fletching Table settings, using defaults", e);
            }
        } else migrateQuiverPriority();
        if (local.gameplay == null) local.gameplay = new Gameplay();
        if (local.client == null) local.client = new Client();
        if (local.client.quiverPriority == null) local.client.quiverPriority = QuiverPriority.HOTBAR;
        local.gameplay.clamp();
    }

    /** Before 1.13 the quiver priority lived alone in meow-fletching.properties. */
    private static void migrateQuiverPriority() {
        var old = FILE.resolveSibling("meow-fletching.properties");
        if (!Files.isRegularFile(old)) return;
        try (var reader = Files.newBufferedReader(old)) {
            var properties = new java.util.Properties();
            properties.load(reader);
            local.client.quiverPriority = QuiverPriority.CODEC.byName(properties.getProperty("quiverPriority", ""), QuiverPriority.HOTBAR);
            save();
        } catch (IOException | IllegalArgumentException e) {
            LogUtils.getLogger().warn("Could not migrate quiver settings", e);
        }
    }

    public static void save() {
        local.gameplay.clamp();
        try {
            Files.createDirectories(FILE.getParent());
            Path temp = Files.createTempFile(FILE.getParent(), "meow-fletching-", ".tmp");
            try {
                Files.writeString(temp, GSON.toJson(local));
                Files.move(temp, FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException e) {
            LogUtils.getLogger().warn("Could not save Fletching Table settings", e);
        }
    }

    /** The server's gameplay values, sent when a player joins and whenever they change. */
    public record Sync(Gameplay values) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(Identifier.fromNamespaceAndPath(MeowFletching.ID, "gameplay_settings"));
        public static final StreamCodec<ByteBuf, Sync> CODEC = Gameplay.CODEC.map(Sync::new, Sync::values);
        @Override public Type<Sync> type() { return TYPE; }
    }
}
