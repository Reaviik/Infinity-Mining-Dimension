package com.Infinity.Nexus.MiningDimension.command;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;

import java.util.function.Predicate;

final class MiningClearCompat {
    private MiningClearCompat() {
    }

    static Predicate<CommandSourceStack> permission() {
        return source -> source.hasPermission(2);
    }

    static int clearFlags() {
        return Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    }

    static int maxY(ServerLevel level) {
        return level.getMaxBuildHeight() - 1;
    }

    static void addTicket(ServerLevel level, int chunkX, int chunkZ) {
        ChunkPos pos = new ChunkPos(chunkX, chunkZ);
        level.getChunkSource().addRegionTicket(TicketType.FORCED, pos, 1, pos);
    }

    static void removeTicket(ServerLevel level, int chunkX, int chunkZ) {
        ChunkPos pos = new ChunkPos(chunkX, chunkZ);
        level.getChunkSource().removeRegionTicket(TicketType.FORCED, pos, 1, pos);
    }
}
