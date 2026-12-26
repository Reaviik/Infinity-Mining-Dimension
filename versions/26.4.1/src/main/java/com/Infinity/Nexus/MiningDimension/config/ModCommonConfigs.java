package com.Infinity.Nexus.MiningDimension.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public class ModCommonConfigs {
    public static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec SPEC;
    //----------------------------------//----------------------------------//
    public static final ModConfigSpec.ConfigValue<Integer> X;
    public static final ModConfigSpec.ConfigValue<Integer> Y;
    public static final ModConfigSpec.ConfigValue<Integer> Z;



    static {
        BUILDER.push("Infinity Mining Dimension Common Configs");

        //----------------------------------------------//----------------------------------------------//
        X = BUILDER.comment("X Location, Default 0")
                .define("x",0);
        Y = BUILDER.comment("Y Location, Default 75")
                .define("y",75);
        Z = BUILDER.comment("Z Location, Default 0")
                .define("z",0);

        BUILDER.pop();
        SPEC = BUILDER.build();
    }

}
