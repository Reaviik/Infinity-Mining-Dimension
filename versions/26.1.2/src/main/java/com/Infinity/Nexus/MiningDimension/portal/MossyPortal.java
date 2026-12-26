package com.Infinity.Nexus.MiningDimension.portal;

import com.Infinity.Nexus.MiningDimension.command.MiningEnter;
import com.Infinity.Nexus.MiningDimension.world.dimension.ModDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;

/**
 * Portal 100% server-side usando so blocos vanilla.
 *
 * Como montar (nos dois lados):
 * <pre>
 * M M M M
 * M     M
 * M     M
 * M     M
 * M M M M
 * </pre>
 * M = mossy cobblestone, dentro = ar (2x3).
 * Acende com isqueiro (flint and steel) clicando na moldura.
 * Fica salvo em SavedData: nao apaga sozinho, so quebra se a moldura quebrar.
 */
public class MossyPortal {
    public static final String COOLDOWN_TAG = "infinity_mining_dimension:portal_cooldown";
    public static final int COOLDOWN_TICKS = 60;
    public static final int CHECK_INTERVAL = 10;
    public static final int PARTICLE_INTERVAL = 10;
    public static final int VALIDATE_INTERVAL = 1200; // 1 min
    /** Nivel da luz invisivel dentro do vao (0-15). 3 = bem fraco, 10 = brilho suave. Troca aqui se quiser. */
    public static final int LIGHT_LEVEL = 10;

    public record LightResult(BlockPos base, boolean alongX, boolean added) {}

    public static void onPlayerTick(ServerPlayer player) {
        if (player.tickCount % CHECK_INTERVAL != 0) {
            return;
        }
        if (player.isSleeping() || player.isPassenger() || player.isSpectator() || player.isCreative()) {
            return;
        }
        var dim = player.level().dimension();
        if (!dim.equals(Level.OVERWORLD) && !dim.equals(ModDimensions.MINING_KEY)) {
            return;
        }

        long gameTime = player.level().getGameTime();
        if (gameTime < player.getPersistentData().getLong(COOLDOWN_TAG).orElse(0L)) {
            return;
        }

        ServerLevel level = player.level();
        BlockPos feet = player.blockPosition();
        if (!level.isLoaded(feet)) {
            return;
        }

        PortalSavedData data;
        try {
            data = PortalSavedData.get(level.getServer());
        } catch (Exception e) {
            return;
        }

        PortalSavedData.PortalEntry entry = data.findContaining(level, feet);
        if (entry == null) {
            return;
        }

        // Quebrou a moldura? Apaga na hora (lista + luz) e nao teleporta.
        if (!isValidPortalAt(level, entry.base, entry.alongX)) {
            removePortalAndLights(level.getServer(), level, entry);
            return;
        }

        player.getPersistentData().putLong(COOLDOWN_TAG, gameTime + COOLDOWN_TICKS);
        try {
            MiningEnter.travel(player);
            player.getPersistentData().putLong(COOLDOWN_TAG, player.level().getGameTime() + COOLDOWN_TICKS);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Tenta acender clicando com isqueiro perto da moldura. Retorna null se nao achar frame valido. */
    public static LightResult tryLightPortal(ServerLevel level, BlockPos clicked) {
        LightResult found = findBaseNear(level, clicked);
        if (found == null) {
            return null;
        }
        PortalSavedData data = PortalSavedData.get(level.getServer());
        boolean added = data.addPortal(level.dimension(), found.base(), found.alongX());
        placeLights(level, found.base(), found.alongX());
        level.playSound(null, found.base().above(2), SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
        burst(level, found.base(), found.alongX());
        return new LightResult(found.base(), found.alongX(), added);
    }

    private static LightResult findBaseNear(ServerLevel level, BlockPos clicked) {
        for (int ox = -3; ox <= 3; ox++) {
            for (int oy = -4; oy <= 1; oy++) {
                for (int oz = -3; oz <= 3; oz++) {
                    BlockPos base = clicked.offset(ox, oy, oz);
                    if (!level.isLoaded(base) || !level.isLoaded(base.offset(3, 4, 3))) {
                        continue;
                    }
                    if (isValidPortalAt(level, base, true) && isPartOfPortal(clicked, base, true)) {
                        return new LightResult(base.immutable(), true, false);
                    }
                    if (isValidPortalAt(level, base, false) && isPartOfPortal(clicked, base, false)) {
                        return new LightResult(base.immutable(), false, false);
                    }
                }
            }
        }
        return null;
    }

    /** So acende clicando NA moldura ou DENTRO do vao — clicar a 3 blocos de distancia nao vale. */
    private static boolean isPartOfPortal(BlockPos clicked, BlockPos base, boolean alongX) {
        int dx = clicked.getX() - base.getX();
        int dy = clicked.getY() - base.getY();
        int dz = clicked.getZ() - base.getZ();
        if (dy < 0 || dy > 4) {
            return false;
        }
        if (alongX) {
            return dz == 0 && dx >= 0 && dx <= 3;
        } else {
            return dx == 0 && dz >= 0 && dz <= 3;
        }
    }

    /** Particulas + revalidacao 1x por min. Chamado pelo ServerTick. */
    public static void tickServer(MinecraftServer server) {
        long t;
        try {
            t = server.getLevel(Level.OVERWORLD).getGameTime();
        } catch (Exception e) {
            return;
        }
        PortalSavedData data;
        try {
            data = PortalSavedData.get(server);
        } catch (Exception e) {
            return;
        }

        if (t % VALIDATE_INTERVAL == 0) {
            data.validateAll(server);
            // Reforca a luz de portais validos (se alguem quebrou a luz na mao, recoloca).
            for (PortalSavedData.PortalEntry e : data.getPortals()) {
                ServerLevel level = server.getLevel(e.dim);
                if (level != null && level.isLoaded(e.base) && isValidPortalAt(level, e.base, e.alongX)) {
                    placeLights(level, e.base, e.alongX);
                }
            }
        }

        if (t % PARTICLE_INTERVAL != 0) {
            return;
        }

        for (PortalSavedData.PortalEntry e : data.getPortals()) {
            ServerLevel level = server.getLevel(e.dim);
            if (level == null || !level.isLoaded(e.base)) {
                continue;
            }
            // So manda pacote se tem gente perto (economiza banda).
            BlockPos center = e.base.offset(e.alongX ? 1 : 0, 2, e.alongX ? 0 : 1);
            if (level.getNearestPlayer(center.getX(), center.getY(), center.getZ(), 48, false) == null) {
                continue;
            }
            spawnInterior(level, e.base, e.alongX);
        }
    }

    private static void burst(ServerLevel level, BlockPos base, boolean alongX) {
        for (int ix = 1; ix <= 2; ix++) {
            for (int iy = 1; iy <= 3; iy++) {
                BlockPos p = alongX ? base.offset(ix, iy, 0) : base.offset(0, iy, ix);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5,
                        6, 0.3, 0.3, 0.3, 0.02);
            }
        }
    }

    private static void spawnInterior(ServerLevel level, BlockPos base, boolean alongX) {
        for (int ix = 1; ix <= 2; ix++) {
            for (int iy = 1; iy <= 3; iy++) {
                // So 1 ponto por bloco ja basta; 6 blocos x 1 particula a cada 0.5s = leve.
                if ((ix + iy + level.getGameTime()) % 2 == 0) {
                    continue;
                }
                BlockPos p = alongX ? base.offset(ix, iy, 0) : base.offset(0, iy, ix);
                level.sendParticles(ParticleTypes.PORTAL,
                        p.getX() + 0.5, p.getY() + 0.8, p.getZ() + 0.5,
                        1, 0.2, 0.3, 0.2, 0.02);
            }
        }
    }

    /** Acha um ponto seguro AO LADO do portal (nunca dentro do vao). */
    public static BlockPos findSafeExit(ServerLevel level, PortalSavedData.PortalEntry e) {
        // Candidatos: 1-2 blocos na frente/tras do vao, na altura do chao do portal.
        int[][] offsets;
        if (e.alongX) {
            offsets = new int[][]{{1, 1, 1}, {2, 1, 1}, {1, 1, -1}, {2, 1, -1}, {1, 1, 2}, {2, 1, 2}, {1, 1, -2}, {2, 1, -2}, {1, 2, 1}, {2, 2, -1}, {-1, 1, 0}, {4, 1, 0}};
        } else {
            offsets = new int[][]{{1, 1, 1}, {1, 1, 2}, {-1, 1, 1}, {-1, 1, 2}, {1, 1, -1}, {1, 1, -2}, {-1, 1, -1}, {-1, 1, -2}, {1, 2, 1}, {-1, 2, 2}, {0, 1, -1}, {0, 1, 4}};
        }
        // 1a passada: com chao solido embaixo. 2a: qualquer ar.
        for (int pass = 0; pass < 2; pass++) {
            for (int[] o : offsets) {
                BlockPos p = e.base.offset(o[0], o[1], o[2]);
                if (isSafeSpot(level, p, pass == 0)) {
                    return p;
                }
            }
        }
        // Fallback: 2 blocos na frente mesmo que nao ideal (evita ficar preso no vao).
        return e.alongX ? e.base.offset(1, 1, 2) : e.base.offset(2, 1, 1);
    }

    private static boolean isSafeSpot(ServerLevel level, BlockPos pos) {
        return isSafeSpot(level, pos, false);
    }

    private static boolean isSafeSpot(ServerLevel level, BlockPos pos, boolean requireGround) {
        if (!level.isLoaded(pos) || !level.isLoaded(pos.above()) || !level.isLoaded(pos.below())) {
            return false;
        }
        if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir()) {
            return false;
        }
        if (requireGround) {
            return !level.getBlockState(pos.below()).isAir();
        }
        return true;
    }

    /** Se (x,y,z) cair dentro de um portal salvo, devolve o centro do safe exit. Senao devolve o original. */
    public static double[] adjustOutOfPortal(ServerLevel level, double x, double y, double z) {
        BlockPos feet = BlockPos.containing(x, y, z);
        PortalSavedData data;
        try {
            data = PortalSavedData.get(level.getServer());
        } catch (Exception e) {
            return new double[]{x, y, z};
        }
        PortalSavedData.PortalEntry inside = data.findContaining(level, feet);
        // Checa tambem o bloco dos pes +1 (player tem 2 de altura).
        if (inside == null) {
            inside = data.findContaining(level, feet.above());
        }
        if (inside == null) {
            return new double[]{x, y, z};
        }
        BlockPos safe = findSafeExit(level, inside);
        return new double[]{safe.getX() + 0.5, safe.getY(), safe.getZ() + 0.5};
    }

    public static boolean isInsideInterior(BlockPos center, BlockPos base, boolean alongX) {        int dx = center.getX() - base.getX();
        int dy = center.getY() - base.getY();
        int dz = center.getZ() - base.getZ();
        if (dy < 1 || dy > 3) {
            return false;
        }
        if (alongX) {
            return dz == 0 && dx >= 1 && dx <= 2;
        } else {
            return dx == 0 && dz >= 1 && dz <= 2;
        }
    }

    public static boolean isValidPortalAt(ServerLevel level, BlockPos base, boolean alongX) {
        for (int i = 0; i <= 3; i++) {
            if (!isMossy(level, alongX ? base.offset(i, 0, 0) : base.offset(0, 0, i))) {
                return false;
            }
            if (!isMossy(level, alongX ? base.offset(i, 4, 0) : base.offset(0, 4, i))) {
                return false;
            }
        }
        for (int j = 0; j <= 4; j++) {
            if (!isMossy(level, alongX ? base.offset(0, j, 0) : base.offset(0, j, 0))) {
                return false;
            }
            if (!isMossy(level, alongX ? base.offset(3, j, 0) : base.offset(0, j, 3))) {
                return false;
            }
        }
        for (int ix = 1; ix <= 2; ix++) {
            for (int iy = 1; iy <= 3; iy++) {
                BlockPos p = alongX ? base.offset(ix, iy, 0) : base.offset(0, iy, ix);
                if (!level.isLoaded(p) || !isInteriorOk(level, p)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Vao aceita ar OU a luz invisivel que o proprio portal colocou. */
    private static boolean isInteriorOk(ServerLevel level, BlockPos p) {
        var state = level.getBlockState(p);
        return state.isAir() || state.is(Blocks.LIGHT);
    }

    /** Preenche o vao com luz invisivel (so onde ta ar, nao quebra nada). */
    public static void placeLights(ServerLevel level, BlockPos base, boolean alongX) {
        var light = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, LIGHT_LEVEL);
        for (int ix = 1; ix <= 2; ix++) {
            for (int iy = 1; iy <= 3; iy++) {
                BlockPos p = alongX ? base.offset(ix, iy, 0) : base.offset(0, iy, ix);
                if (!level.isLoaded(p)) {
                    continue;
                }
                if (level.getBlockState(p).isAir()) {
                    level.setBlock(p, light, 3);
                }
            }
        }
    }

    /** Remove so as luzes que o portal colocou (nao mexe na moldura). */
    public static void clearLights(ServerLevel level, BlockPos base, boolean alongX) {
        for (int ix = 1; ix <= 2; ix++) {
            for (int iy = 1; iy <= 3; iy++) {
                BlockPos p = alongX ? base.offset(ix, iy, 0) : base.offset(0, iy, ix);
                if (!level.isLoaded(p)) {
                    continue;
                }
                if (level.getBlockState(p).is(Blocks.LIGHT)) {
                    level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    /** Remove da lista + limpa a luz. Usado na quebra. */
    public static void removePortalAndLights(MinecraftServer server, ServerLevel level, PortalSavedData.PortalEntry e) {
        try {
            PortalSavedData data = PortalSavedData.get(server);
            // removePortal precisa existir; se nao, cai no validateAll como fallback.
            data.removePortal(e.dim, e.base);
        } catch (Exception ignored) {
        }
        ServerLevel target = server.getLevel(e.dim);
        if (target == null) {
            target = level;
        }
        clearLights(target, e.base, e.alongX);
    }

    private static boolean isMossy(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return false;
        }
        return level.getBlockState(pos).is(Blocks.MOSSY_COBBLESTONE);
    }
}
