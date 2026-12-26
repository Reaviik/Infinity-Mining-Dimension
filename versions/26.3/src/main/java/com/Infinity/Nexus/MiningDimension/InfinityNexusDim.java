package com.Infinity.Nexus.MiningDimension;

import com.Infinity.Nexus.MiningDimension.config.ModCommonConfigs;
import com.Infinity.Nexus.MiningDimension.world.dimension.ModDimensions;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(InfinityNexusDim.MOD_ID)
public class InfinityNexusDim
{

    public static String folder = "config/InfinityNexus/InfinityMiningDimension/Locations";
    public static String pluginLog = "§f[§4I§9N§bP§f]: §7";
    public static final String MOD_ID = "infinity_mining_dimension";
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();

    public InfinityNexusDim(IEventBus modEventBus, ModContainer modContainer)
    {
        ModDimensions.registry();

        modEventBus.addListener(this::clientSetup);
        modEventBus.addListener(this::setup);

        modContainer.registerConfig(ModConfig.Type.STARTUP, ModCommonConfigs.SPEC, "InfinityNexus/infinity_mining_dimension.toml");
    }
    public void clientSetup(final FMLClientSetupEvent event){
    }
    private void setup(final FMLCommonSetupEvent event)
    {

        LOGGER.info("   §4_____§5_   __§9__________§3_   ______§b_______  __");
        LOGGER.info("  §4/_  _§5/ | / §9/ ____/  _§3/ | / /  _§b/_  __| \\/ /");
        LOGGER.info("   §4/ /§5/  |/ §9/ /_   / /§3/  |/ // /  §b/ /   \\  / ");
        LOGGER.info(" §4_/ /§5/ /|  §9/ __/ _/ /§3/ /|  // /  §b/ /    / /  ");
        LOGGER.info("§4/___§5/_/ |_§9/_/   /___§3/_/ |_/___/ §b/_/    /_/   ");
        LOGGER.info("§b        Infinity Mining Dimension");

    }
}
