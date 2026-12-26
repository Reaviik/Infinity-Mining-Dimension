package com.Infinity.Nexus.MiningDimension.event;

import com.Infinity.Nexus.MiningDimension.InfinityNexusDim;
import com.Infinity.Nexus.MiningDimension.command.MiningClear;
import com.Infinity.Nexus.MiningDimension.command.MiningEnter;
import com.Infinity.Nexus.MiningDimension.portal.MossyPortal;
import com.Infinity.Nexus.MiningDimension.portal.PortalSavedData;
import com.Infinity.Nexus.MiningDimension.world.dimension.ModDimensions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = InfinityNexusDim.MOD_ID)
public class ModEvents {
    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event){
        MiningEnter.register(event.getDispatcher());
        MiningClear.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            MossyPortal.onPlayerTick(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MossyPortal.tickServer(event.getServer());
        MiningClear.tick(event.getServer());
    }

    @SubscribeEvent
    public static void onFlintLight(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!event.getItemStack().is(Items.FLINT_AND_STEEL)) {
            return;
        }
        var dim = level.dimension();
        if (!dim.equals(Level.OVERWORLD) && !dim.equals(ModDimensions.MINING_KEY)) {
            return;
        }

        MossyPortal.LightResult result = MossyPortal.tryLightPortal(level, event.getPos());
        if (result == null) {
            return;
        }

        // Gasta 1 durabilidade igual nether, nao deixa o fogo vanilla spawnar.
        try {
            event.getItemStack().hurtAndBreak(1, level, serverPlayer, p -> {});
        } catch (Exception ignored) {
        }
        event.setCanceled(true);

        if (result.added()) {
            serverPlayer.sendSystemMessage(Component.literal("§aPortal da mineracao aceso! Entre no vao para viajar."));
        } else {
            serverPlayer.sendSystemMessage(Component.literal("§7Portal ja estava aceso."));
        }
    }

    @SubscribeEvent
    public static void onFrameBreak(BreakBlockEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        var state = event.getState();
        if (!state.is(Blocks.MOSSY_COBBLESTONE) && !state.is(Blocks.LIGHT)) {
            return;
        }
        try {
            PortalSavedData.get(level.getServer()).validateAll(level.getServer());
        } catch (Exception ignored) {
        }
    }

    @SubscribeEvent
    public static void onPlayerCloneEvent(PlayerEvent.Clone event) {
        if(!event.getEntity().isRemoved()) {
            event.getOriginal().getPersistentData().getIntArray(InfinityNexusDim.MOD_ID + "homepos")
                    .ifPresent(homePos -> event.getEntity().getPersistentData()
                            .putIntArray(InfinityNexusDim.MOD_ID + "homepos", homePos));
        }
    }
}
