package com.Infinity.Nexus.MiningDimension.command;

import com.Infinity.Nexus.MiningDimension.InfinityNexusDim;
import com.Infinity.Nexus.MiningDimension.config.ModCommonConfigs;
import com.Infinity.Nexus.MiningDimension.portal.MossyPortal;
import com.Infinity.Nexus.MiningDimension.portal.PortalSavedData;
import com.Infinity.Nexus.MiningDimension.world.dimension.ModDimensions;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;

import java.io.*;
import java.util.Set;

public class MiningEnter {
    private static final SimpleCommandExceptionType INVALID_POSITION =
            new SimpleCommandExceptionType(Component.translatable("commands.teleport.invalidPosition"));

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("mining").executes(MiningEnter::execute));
        dispatcher.register(Commands.literal("minerar").executes(MiningEnter::execute));
        dispatcher.register(Commands.literal("mina").executes(MiningEnter::execute));
        dispatcher.register(Commands.literal("mine").executes(MiningEnter::execute));
    }

    private static int execute(CommandContext<CommandSourceStack> command) throws CommandSyntaxException {
        if (command.getSource().getEntity() instanceof ServerPlayer serverPlayer) {
            travel(serverPlayer);
        }
        return Command.SINGLE_SUCCESS;
    }

    public static void travel(ServerPlayer player) throws CommandSyntaxException {
        ResourceKey<Level> dimension = ModDimensions.MINING_KEY;
        ResourceKey<Level> dimension2 = Level.OVERWORLD;
        ServerLevel lev = player.level().dimension() == dimension ? player.getServer().getLevel(dimension2) : player.getServer().getLevel(dimension);
        teleport(player, lev, ModCommonConfigs.X.get(), ModCommonConfigs.Y.get(), ModCommonConfigs.Z.get());
    }

    public static void teleport(Entity entity, ServerLevel destinationLevel, double x, double y, double z) throws CommandSyntaxException {
        EntityTeleportEvent.TeleportCommand event = EventHooks.onEntityTeleportCommand(entity, x, y, z);
        if (event.isCanceled()) return;

        x = event.getTargetX();
        y = event.getTargetY();
        z = event.getTargetZ();

        BlockPos blockPos = BlockPos.containing(x, y, z);
        if (!Level.isInSpawnableBounds(blockPos)) return;

        if (!(entity instanceof ServerPlayer player)) throw INVALID_POSITION.create();

        ChunkPos chunkPos = new ChunkPos(BlockPos.containing(x, y, z));
        if (player.level().dimension() == Level.OVERWORLD) {
            // Se saiu de dentro do vao do portal, salva o ponto AO LADO (senao volta pra dentro e da loop).
            double sx = player.getX();
            double sy = player.getY();
            double sz = player.getZ();
            try {
                if (player.level() instanceof ServerLevel serverLevel) {
                    PortalSavedData data = PortalSavedData.get(player.getServer());
                    PortalSavedData.PortalEntry inside = data.findContaining(serverLevel, player.blockPosition());
                    if (inside != null) {
                        BlockPos safe = MossyPortal.findSafeExit(serverLevel, inside);
                        sx = safe.getX() + 0.5;
                        sy = safe.getY();
                        sz = safe.getZ() + 0.5;
                    }
                }
            } catch (Exception ignored) {
            }
            savePlayerCoordinates(player.getName().getString(), sx, sy, sz);
        }
        destinationLevel.getChunkSource().addRegionTicket(
                TicketType.POST_TELEPORT,
                chunkPos,
                1,
                player.getId()
        );

        if (destinationLevel != player.level() && !player.isSleeping() && destinationLevel != player.getServer().getLevel(Level.OVERWORLD)) {
            player.stopRiding();
            player.teleportTo(destinationLevel, x, y, z, Set.of(), 0f, 0f);
            player.sendSystemMessage(Component.translatable("Woooooosh"));

        } else if (destinationLevel == player.getServer().getLevel(Level.OVERWORLD) && !player.isSleeping()) {
            try (BufferedReader reader = new BufferedReader(new FileReader(InfinityNexusDim.folder + "/" + player.getName().getString() + ".json"))){
                File file = new File(InfinityNexusDim.folder + "/" + player.getName().getString() + ".json");
                if (file.exists()) {
                    JsonObject jsonObject = JsonParser.parseReader(reader).getAsJsonObject();

                    double oldX = jsonObject.get("x").getAsDouble();
                    double oldY = jsonObject.get("y").getAsDouble();
                    double oldZ = jsonObject.get("z").getAsDouble();

                    // Saves antigos (ou comando usado dentro do vao) podiam estar DENTRO do portal -> empurra pra fora.
                    double[] safe = MossyPortal.adjustOutOfPortal(destinationLevel, oldX, oldY, oldZ);
                    oldX = safe[0];
                    oldY = safe[1];
                    oldZ = safe[2];

                    player.stopRiding();
                    player.teleportTo(destinationLevel, oldX, oldY, oldZ, Set.of(), 0f, 0f);
                    player.sendSystemMessage(Component.translatable("Retornando para casa"));
                } else {
                    // Entrou pelo portal mas sem save (arquivo apagado): volta no spawn do overworld em vez de travar.
                    BlockPos spawn = destinationLevel.getSharedSpawnPos();
                    player.stopRiding();
                    player.teleportTo(destinationLevel, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, Set.of(), 0f, 0f);
                    player.sendSystemMessage(Component.translatable("Retornando para casa"));
                }
                // Do whatever is needed with the loaded coordinates
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        player.onUpdateAbilities();
    }
    public static void savePlayerCoordinates(String playerName, double x, double y, double z) {
        JsonObject playerData = new JsonObject();
        playerData.addProperty("playerName", playerName);
        playerData.addProperty("x", x);
        playerData.addProperty("y", y);
        playerData.addProperty("z", z);

        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        String json = gson.toJson(playerData);

        File folder = new File(InfinityNexusDim.folder);
        if (!folder.exists()) {
            folder.mkdirs(); // Cria os diretórios se não existirem
        }

        try (FileWriter file = new FileWriter(InfinityNexusDim.folder +"/"+ playerName + ".json")) {
            file.write(json);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
