package com.Infinity.Nexus.MiningDimension.portal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class PortalSavedData extends SavedData {
    private static final String KEY = "infinity_mining_portals";
    private final List<PortalEntry> portals = new ArrayList<>();

    public static class PortalEntry {
        public final ResourceKey<Level> dim;
        public final BlockPos base;
        public final boolean alongX;

        public PortalEntry(ResourceKey<Level> dim, BlockPos base, boolean alongX) {
            this.dim = dim;
            this.base = base.immutable();
            this.alongX = alongX;
        }

        CompoundTag toTag() {
            CompoundTag t = new CompoundTag();
            t.putString("dim", dim.location().toString());
            t.putInt("x", base.getX());
            t.putInt("y", base.getY());
            t.putInt("z", base.getZ());
            t.putBoolean("alongX", alongX);
            return t;
        }

        static PortalEntry fromTag(CompoundTag t) {
            try {
                ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION,
                        ResourceLocation.parse(t.getString("dim")));
                BlockPos base = new BlockPos(t.getInt("x"), t.getInt("y"), t.getInt("z"));
                return new PortalEntry(dim, base, t.getBoolean("alongX"));
            } catch (Exception e) {
                return null;
            }
        }
    }

    public static Factory<PortalSavedData> factory() {
        return new Factory<>(PortalSavedData::new, PortalSavedData::load);
    }

    public static PortalSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        PortalSavedData data = new PortalSavedData();
        ListTag list = tag.getList("portals", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            PortalEntry e = PortalEntry.fromTag(list.getCompound(i));
            if (e != null) {
                data.portals.add(e);
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (PortalEntry e : portals) {
            list.add(e.toTag());
        }
        tag.put("portals", list);
        return tag;
    }

    public static PortalSavedData get(MinecraftServer server) {
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld == null) {
            throw new IllegalStateException("Overworld not loaded yet");
        }
        return overworld.getDataStorage().computeIfAbsent(factory(), KEY);
    }

    public List<PortalEntry> getPortals() {
        return new ArrayList<>(portals);
    }

    public int size() {
        return portals.size();
    }

    /** @return false se ja existia um portal igual/perto (nao salva de novo). */
    public boolean addPortal(ResourceKey<Level> dim, BlockPos base, boolean alongX) {
        for (PortalEntry e : portals) {
            if (e.dim.equals(dim) && e.base.distManhattan(base) < 4) {
                return false;
            }
        }
        portals.add(new PortalEntry(dim, base, alongX));
        setDirty();
        return true;
    }

    public boolean removePortal(ResourceKey<Level> dim, BlockPos base) {
        boolean removed = portals.removeIf(e -> e.dim.equals(dim) && e.base.equals(base));
        if (removed) {
            setDirty();
        }
        return removed;
    }

    public PortalEntry findContaining(ServerLevel level, BlockPos feet) {        ResourceKey<Level> dim = level.dimension();
        BlockPos[] centers = new BlockPos[]{feet, feet.above()};
        for (PortalEntry e : portals) {
            if (!e.dim.equals(dim)) {
                continue;
            }
            for (BlockPos c : centers) {
                if (MossyPortal.isInsideInterior(c, e.base, e.alongX)) {
                    return e;
                }
            }
        }
        return null;
    }

    /** Remove portais com moldura quebrada + limpa a luz. Pula dims descarregadas (mantem). */
    public int validateAll(MinecraftServer server) {
        int removed = 0;
        Iterator<PortalEntry> it = portals.iterator();
        while (it.hasNext()) {
            PortalEntry e = it.next();
            ServerLevel level = server.getLevel(e.dim);
            if (level == null) {
                continue;
            }
            if (!level.isLoaded(e.base)) {
                continue;
            }
            if (!MossyPortal.isValidPortalAt(level, e.base, e.alongX)) {
                it.remove();
                removed++;
                MossyPortal.clearLights(level, e.base, e.alongX);
            }
        }
        if (removed > 0) {
            setDirty();
        }
        return removed;
    }
}
