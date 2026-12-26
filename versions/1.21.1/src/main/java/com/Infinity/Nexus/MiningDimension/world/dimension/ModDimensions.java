package com.Infinity.Nexus.MiningDimension.world.dimension;

import com.Infinity.Nexus.MiningDimension.InfinityNexusDim;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;


public class ModDimensions {
    public static final ResourceKey<Level> MINING_KEY = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(InfinityNexusDim.MOD_ID, "infinity_mining_dimension"));

    public static final ResourceKey<Level> VOID_KEY = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(InfinityNexusDim.MOD_ID, "spawn"));

    public static final ResourceKey<DimensionType> MINING_TYPE =
            ResourceKey.create(Registries.DIMENSION_TYPE, MINING_KEY.location());

    public static final ResourceKey<DimensionType> VOID_TYPE =
            ResourceKey.create(Registries.DIMENSION_TYPE, VOID_KEY.location());

    public static void registry() {
        System.out.println("Registrando Dimensions for "+ InfinityNexusDim.MOD_ID);
    }
}
