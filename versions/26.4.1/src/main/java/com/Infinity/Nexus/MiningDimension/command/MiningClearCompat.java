package com.Infinity.Nexus.MiningDimension.command;

import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;

import java.util.function.Predicate;

final class MiningClearCompat {
    private MiningClearCompat() {
    }

    static Predicate<CommandSourceStack> permission() {
        return Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS);
    }

    static int clearFlags() {
        return Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;
    }

    static int maxY(ServerLevel level) {
        return level.getMaxY();
    }

    static void addTicket(ServerLevel level, int chunkX, int chunkZ) {
        level.getChunkSource().addTicketWithRadius(TicketType.ENDER_PEARL, new ChunkPos(chunkX, chunkZ), 1);
    }

    static void removeTicket(ServerLevel level, int chunkX, int chunkZ) {
        level.getChunkSource().removeTicketWithRadius(TicketType.ENDER_PEARL, new ChunkPos(chunkX, chunkZ), 1);
    }
}
