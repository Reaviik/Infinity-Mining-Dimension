package com.Infinity.Nexus.MiningDimension.command;

import com.Infinity.Nexus.MiningDimension.world.dimension.ModDimensions;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Comando administrativo que limpa uma area 128x128 na frente do jogador,
 * da altura atual ate Y=-63, uma camada horizontal por tick.
 * Blocos que nao fazem parte do terreno base da Mining Dimension sao contados
 * e exibidos em um relatorio ordenado ao final.
 */
public final class MiningClear {
    private static final String[] COMMAND_NAMES = {"miningclear", "limparmina"};
    private static final int AREA_SIZE = 128;
    private static final int HALF_WIDTH = AREA_SIZE / 2;
    private static final int MIN_CLEAR_Y = -63;

    private static final Set<Block> BASE_BLOCKS = Set.of(
            Blocks.BEDROCK,
            Blocks.END_STONE,
            Blocks.NETHERRACK,
            Blocks.DEEPSLATE,
            Blocks.STONE,
            Blocks.GRAVEL,
            Blocks.SAND,
            Blocks.RED_SAND,
            Blocks.GRASS_BLOCK
    );

    private static Run activeRun;

    private MiningClear() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        for (String name : COMMAND_NAMES) {
            dispatcher.register(Commands.literal(name)
                    .requires(MiningClearCompat.permission())
                    .executes(MiningClear::execute));
        }
    }

    private static int execute(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("§cEste comando só pode ser usado por um jogador."));
            return 0;
        }
        if (!player.isCreative()) {
            source.sendFailure(Component.literal("§cApenas jogadores no modo criativo podem usar este comando."));
            return 0;
        }

        ServerLevel level = (ServerLevel) player.level();
        if (!level.dimension().equals(ModDimensions.MINING_KEY)) {
            source.sendFailure(Component.literal("§cEste comando só pode ser usado na Mining Dimension."));
            return 0;
        }

        if (activeRun != null) {
            source.sendFailure(Component.literal("§cJá existe uma limpeza em andamento"
                    + (activeRun.playerName != null ? " (" + activeRun.playerName + ")" : "") + "."));
            return 0;
        }

        BlockPos origin = player.blockPosition();
        int startY = Math.min(origin.getY(), MiningClearCompat.maxY(level));
        if (startY < MIN_CLEAR_Y) {
            source.sendFailure(Component.literal("§cVocê já está abaixo de Y=-63; nada para limpar."));
            return 0;
        }

        Direction facing = Direction.fromYRot(player.getYRot());
        Direction lateral = facing.getClockWise();
        int forwardX = facing.getStepX();
        int forwardZ = facing.getStepZ();
        int lateralX = lateral.getStepX();
        int lateralZ = lateral.getStepZ();

        List<ChunkRef> chunks = collectChunks(origin.getX(), origin.getZ(),
                forwardX, forwardZ, lateralX, lateralZ);

        Run run = new Run(
                source.getServer(),
                player.getUUID(),
                player.getName().getString(),
                level.dimension(),
                origin.getX(),
                origin.getZ(),
                forwardX,
                forwardZ,
                lateralX,
                lateralZ,
                startY,
                chunks
        );

        activeRun = run;
        requestTickets(level, run);
        player.sendSystemMessage(Component.literal(
                "§a[MiningClear] Limpando área 128x128 de Y=" + startY + " até Y=-63, uma camada por tick..."));
        return Command.SINGLE_SUCCESS;
    }

    public static void tick(MinecraftServer server) {
        Run run = activeRun;
        if (run == null) {
            return;
        }

        if (run.server != server) {
            activeRun = null;
            return;
        }

        ServerLevel level = server.getLevel(run.dimension);
        if (level == null) {
            activeRun = null;
            return;
        }

        requestTickets(level, run);

        if (!chunksReady(level, run)) {
            return;
        }

        clearLayer(level, run);

        if (run.currentY <= MIN_CLEAR_Y) {
            finishRun(server, level, run);
        } else {
            run.currentY--;
        }
    }

    private static void clearLayer(ServerLevel level, Run run) {
        BlockState air = Blocks.AIR.defaultBlockState();
        int flags = MiningClearCompat.clearFlags();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int y = run.currentY;

        for (int forward = 0; forward < AREA_SIZE; forward++) {
            int baseX = run.originX + run.forwardX * forward;
            int baseZ = run.originZ + run.forwardZ * forward;

            for (int side = -HALF_WIDTH; side < HALF_WIDTH; side++) {
                int x = baseX + run.lateralX * side;
                int z = baseZ + run.lateralZ * side;
                pos.set(x, y, z);

                BlockState state = level.getBlockState(pos);
                if (state.isAir()) {
                    continue;
                }

                Block block = state.getBlock();
                if (!BASE_BLOCKS.contains(block)) {
                    run.counts.merge(block, 1, Integer::sum);
                }

                if (state.hasBlockEntity()) {
                    level.removeBlockEntity(pos);
                }

                level.setBlock(pos, air, flags);
            }
        }
    }

    private static boolean chunksReady(ServerLevel level, Run run) {
        for (ChunkRef chunk : run.chunks) {
            LevelChunk levelChunk = level.getChunkSource().getChunkNow(chunk.x(), chunk.z());
            if (levelChunk == null || !levelChunk.getFullStatus().isOrAfter(FullChunkStatus.BLOCK_TICKING)) {
                return false;
            }
        }
        return true;
    }

    private static void finishRun(MinecraftServer server, ServerLevel level, Run run) {
        activeRun = null;
        releaseTickets(level, run);

        ServerPlayer player = server.getPlayerList().getPlayer(run.playerUuid);
        if (player == null) {
            return;
        }

        player.sendSystemMessage(Component.literal("§a[MiningClear] Limpeza concluída!"));

        if (run.counts.isEmpty()) {
            player.sendSystemMessage(Component.literal("§7Nenhum bloco não-base encontrado."));
            return;
        }

        List<Map.Entry<Block, Integer>> entries = new ArrayList<>(run.counts.entrySet());
        entries.sort(Comparator.<Map.Entry<Block, Integer>>comparingInt(entry -> -entry.getValue())
                .thenComparing(entry -> entry.getKey().getDescriptionId()));

        int total = 0;
        for (Map.Entry<Block, Integer> entry : entries) {
            total += entry.getValue();
        }

        player.sendSystemMessage(Component.literal(
                "§eBlocos não-base encontrados: §f" + total + " §7(" + entries.size() + " tipos)"));

        for (Map.Entry<Block, Integer> entry : entries) {
            player.sendSystemMessage(Component.literal("§e- ")
                    .append(entry.getKey().getName())
                    .append(Component.literal(" §7x §f" + entry.getValue())));
        }
    }

    private static List<ChunkRef> collectChunks(int originX, int originZ,
                                                int forwardX, int forwardZ,
                                                int lateralX, int lateralZ) {
        int minX = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxZ = Integer.MIN_VALUE;

        int[] forwardSamples = {0, AREA_SIZE - 1};
        int[] lateralSamples = {-HALF_WIDTH, HALF_WIDTH - 1};

        for (int forward : forwardSamples) {
            for (int side : lateralSamples) {
                int x = originX + forwardX * forward + lateralX * side;
                int z = originZ + forwardZ * forward + lateralZ * side;
                minX = Math.min(minX, x);
                maxX = Math.max(maxX, x);
                minZ = Math.min(minZ, z);
                maxZ = Math.max(maxZ, z);
            }
        }

        int minChunkX = minX >> 4;
        int maxChunkX = maxX >> 4;
        int minChunkZ = minZ >> 4;
        int maxChunkZ = maxZ >> 4;

        List<ChunkRef> chunks = new ArrayList<>();
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                chunks.add(new ChunkRef(chunkX, chunkZ));
            }
        }
        return chunks;
    }

    private static void requestTickets(ServerLevel level, Run run) {
        for (ChunkRef chunk : run.chunks) {
            MiningClearCompat.addTicket(level, chunk.x(), chunk.z());
        }
    }

    private static void releaseTickets(ServerLevel level, Run run) {
        for (ChunkRef chunk : run.chunks) {
            MiningClearCompat.removeTicket(level, chunk.x(), chunk.z());
        }
    }

    private record ChunkRef(int x, int z) {
    }

    private static final class Run {
        final MinecraftServer server;
        final UUID playerUuid;
        final String playerName;
        final ResourceKey<Level> dimension;
        final int originX;
        final int originZ;
        final int forwardX;
        final int forwardZ;
        final int lateralX;
        final int lateralZ;
        int currentY;
        final Map<Block, Integer> counts = new HashMap<>();
        final List<ChunkRef> chunks;

        Run(MinecraftServer server, UUID playerUuid, String playerName, ResourceKey<Level> dimension,
            int originX, int originZ, int forwardX, int forwardZ, int lateralX, int lateralZ,
            int currentY, List<ChunkRef> chunks) {
            this.server = server;
            this.playerUuid = playerUuid;
            this.playerName = playerName;
            this.dimension = dimension;
            this.originX = originX;
            this.originZ = originZ;
            this.forwardX = forwardX;
            this.forwardZ = forwardZ;
            this.lateralX = lateralX;
            this.lateralZ = lateralZ;
            this.currentY = currentY;
            this.chunks = chunks;
        }
    }
}
