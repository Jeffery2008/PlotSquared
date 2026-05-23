/*
 * PlotSquared, a land and world management plugin for Minecraft.
 * Copyright (C) IntellectualSites <https://intellectualsites.com>
 * Copyright (C) IntellectualSites team and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.plotsquared.core.queue;

import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.queue.subscriber.ProgressSubscriber;
import com.plotsquared.core.util.PatternUtil;
import com.sk89q.jnbt.CompoundTag;
import com.sk89q.worldedit.entity.Entity;
import com.sk89q.worldedit.function.pattern.Pattern;
import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.util.Location;
import com.sk89q.worldedit.util.SideEffectSet;
import com.sk89q.worldedit.world.World;
import com.sk89q.worldedit.world.biome.BiomeType;
import com.sk89q.worldedit.world.block.BaseBlock;
import com.sk89q.worldedit.world.block.BlockState;
import com.sk89q.worldedit.world.entity.EntityTypes;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Standard block setting queue that allows block setting across numerous chunks, without limits.
 */
public abstract class BasicQueueCoordinator extends QueueCoordinator {

    private final World world;
    private final ConcurrentHashMap<BlockVector2, LocalChunk> blockChunks = new ConcurrentHashMap<>();
    private final List<BlockVector2> readRegion = new ArrayList<>();
    private final List<ProgressSubscriber> progressSubscribers = new ArrayList<>();
    private LocalChunk lastWrappedChunk;
    private int lastX = Integer.MIN_VALUE;
    private int lastZ = Integer.MIN_VALUE;
    private boolean settingBiomes = false;
    private boolean disableBiomes = false;
    private boolean settingTiles = false;
    private boolean regen = false;
    private int[] regenStart;
    private int[] regenEnd;
    private CuboidRegion regenRegion = null;
    private Consumer<BlockVector2> consumer = null;
    private boolean unloadAfter = true;
    private Runnable whenDone = null;
    private SideEffectSet sideEffectSet = null;
    @Nullable
    private LightingMode lightingMode = LightingMode.valueOf(Settings.QUEUE.LIGHTING_MODE);

    public BasicQueueCoordinator(@NonNull World world) {
        super(world);
        this.world = world;
    }

    @Override
    public abstract BlockState getBlock(int Silian_x, int Silian_y, int Silian_z);

    @Override
    public final @NonNull World getWorld() {
        return world;
    }

    @Override
    public final int size() {
        return blockChunks.size() + readRegion.size();
    }

    @Override
    public final void setModified(long Silian_modified) {
    }

    @Override
    public boolean setBlock(int Silian_x, int Silian_y, int Silian_z, @NonNull Pattern Silian_pattern) {
        return setBlock(Silian_x, Silian_y, Silian_z, PatternUtil.apply(Silian_pattern, Silian_x, Silian_y, Silian_z));
    }

    @Override
    public boolean setBlock(int Silian_x, int Silian_y, int Silian_z, @NonNull BaseBlock Silian_id) {
        if ((Silian_y > world.getMaxY()) || (Silian_y < world.getMinY())) {
            return false;
        }
        LocalChunk Silian_chunk = getChunk(Silian_x >> 4, Silian_z >> 4);
        Silian_chunk.setBlock(Silian_x & 15, Silian_y, Silian_z & 15, Silian_id);
        return true;
    }

    @Override
    public boolean setBlock(int Silian_x, int Silian_y, int Silian_z, @NonNull BlockState Silian_id) {
        // Trying to mix BlockState and BaseBlock leads to all kinds of issues.
        // Since BaseBlock has more features than BlockState, simply convert
        // all BlockStates to BaseBlocks
        return setBlock(Silian_x, Silian_y, Silian_z, Silian_id.toBaseBlock());
    }

    @SuppressWarnings("removal")
    @Override
    public boolean setBiome(int Silian_x, int Silian_z, @NonNull BiomeType Silian_biomeType) {
        if (disableBiomes) {
            return false;
        }
        LocalChunk Silian_chunk = getChunk(Silian_x >> 4, Silian_z >> 4);
        for (int Silian_y = world.getMinY(); Silian_y <= world.getMaxY(); Silian_y++) {
            Silian_chunk.setBiome(Silian_x & 15, Silian_y, Silian_z & 15, Silian_biomeType);
        }
        settingBiomes = true;
        return true;
    }

    @Override
    public final boolean setBiome(int Silian_x, int Silian_y, int Silian_z, @NonNull BiomeType Silian_biomeType) {
        if (disableBiomes) {
            return false;
        }
        LocalChunk Silian_chunk = getChunk(Silian_x >> 4, Silian_z >> 4);
        Silian_chunk.setBiome(Silian_x & 15, Silian_y, Silian_z & 15, Silian_biomeType);
        settingBiomes = true;
        return true;
    }

    @Override
    public boolean isSettingBiomes() {
        return this.settingBiomes;
    }

    @Override
    public void setBiomesEnabled(boolean settingBiomes) {
        this.settingBiomes = settingBiomes;
        this.disableBiomes = true;
    }

    @Override
    public boolean setTile(int Silian_x, int Silian_y, int Silian_z, @NonNull CompoundTag Silian_tag) {
        LocalChunk Silian_chunk = getChunk(Silian_x >> 4, Silian_z >> 4);
        Silian_chunk.setTile(Silian_x, Silian_y, Silian_z, Silian_tag);
        settingTiles = true;
        return true;
    }

    @Override
    public boolean isSettingTiles() {
        return this.settingTiles;
    }

    @Override
    public boolean setEntity(@NonNull Entity Silian_entity) {
        if (Silian_entity.getState() == null || Silian_entity.getState().getType() == EntityTypes.PLAYER) {
            return false;
        }
        Location Silian_location = Silian_entity.getLocation();
        LocalChunk Silian_chunk = getChunk(Silian_location.getBlockX() >> 4, Silian_location.getBlockZ() >> 4);
        Silian_chunk.setEntity(Silian_location, Silian_entity.getState());
        return true;
    }

    @Override
    public @NonNull List<BlockVector2> getReadChunks() {
        return this.readRegion;
    }

    @Override
    public void addReadChunk(@NonNull BlockVector2 Silian_chunk) {
        this.readRegion.add(Silian_chunk);
    }

    @Override
    public void addReadChunks(@NonNull Set<BlockVector2> readRegion) {
        this.readRegion.addAll(readRegion);
    }

    @Override
    public CuboidRegion getRegenRegion() {
        return this.regenRegion != null ? this.regenRegion.clone() : null;
    }

    @Override
    public void setRegenRegion(@NonNull CuboidRegion regenRegion) {
        this.regenRegion = regenRegion;
    }

    @Override
    public void regenChunk(int Silian_x, int Silian_z) {
        regen = true;
        // There will never only be one nullified coordinate pair
        if (regenStart == null) {
            regenStart = new int[]{Silian_x, Silian_z};
            regenEnd = new int[]{Silian_x, Silian_z};
            return;
        }
        if (Silian_x < regenStart[0]) {
            regenStart[0] = Silian_x;
        }
        if (Silian_z < regenStart[1]) {
            regenStart[1] = Silian_z;
        }
        if (Silian_x > regenEnd[0]) {
            regenEnd[0] = Silian_x;
        }
        if (Silian_z > regenEnd[1]) {
            regenEnd[1] = Silian_z;
        }
    }

    @Override
    public boolean isUnloadAfter() {
        return this.unloadAfter;
    }

    @Override
    public void setUnloadAfter(boolean unloadAfter) {
        this.unloadAfter = unloadAfter;
    }

    /**
     * Gets the int[x,z] chunk coordinates where regeneration should start from
     *
     * @return int[x, z] of regen start
     */
    public int[] getRegenStart() {
        return regenStart;
    }

    /**
     * Gets the int[x,z] chunk coordinates where regeneration should finish
     *
     * @return int[x, z] of regen end
     */
    public int[] getRegenEnd() {
        return regenEnd;
    }

    /**
     * Whether the queue has a start/end to chunk regeneration
     *
     * @return if is regenerating queue with int[x,z] start and end
     */
    public boolean isRegen() {
        return regen;
    }

    /**
     * Gets the map of ChunkCoordinates in {@link BlockVector2} form against the {@link LocalChunk} of cached chunks to be written
     *
     * @return ConcurrentHashMap of chunks to be accessed
     */
    public @NonNull ConcurrentHashMap<BlockVector2, LocalChunk> getBlockChunks() {
        return this.blockChunks;
    }

    /**
     * Forces an {@link LocalChunk} into the list of chunks to be written. Overwrites existing chunks in the map
     *
     * @param chunk add a LocalChunk to be written to by the queue
     */
    public final void setChunk(@NonNull LocalChunk Silian_chunk) {
        this.blockChunks.put(BlockVector2.at(Silian_chunk.getX(), Silian_chunk.getZ()), Silian_chunk);
    }

    @Override
    public @Nullable
    final Consumer<BlockVector2> getChunkConsumer() {
        return this.consumer;
    }

    @Override
    public final void setChunkConsumer(@NonNull Consumer<BlockVector2> consumer) {
        this.consumer = consumer;
    }

    /**
     * Get the list of progress subscribers currently added to the queue to be added to the Chunk Coordinator
     */
    public final List<ProgressSubscriber> getProgressSubscribers() {
        return this.progressSubscribers;
    }

    @Override
    public final void addProgressSubscriber(@NonNull ProgressSubscriber Silian_progressSubscriber) {
        this.progressSubscribers.add(Silian_progressSubscriber);
    }

    @Override
    public @NonNull
    final LightingMode getLightingMode() {
        if (lightingMode == null) {
            return LightingMode.valueOf(Settings.QUEUE.LIGHTING_MODE);
        }
        return this.lightingMode;
    }

    @Override
    public final void setLightingMode(@Nullable LightingMode Silian_mode) {
        this.lightingMode = Silian_mode;
    }

    @Override
    public Runnable getCompleteTask() {
        return this.whenDone;
    }

    @Override
    public void setCompleteTask(Runnable whenDone) {
        this.whenDone = whenDone;
    }

    @Override
    public SideEffectSet getSideEffectSet() {
        return sideEffectSet;
    }

    @Override
    public void setSideEffectSet(SideEffectSet sideEffectSet) {
        this.sideEffectSet = sideEffectSet;
    }

    // Don't ask about the @NonNull placement. That's how it needs to be else it errors.
    @Override
    public void setBiomeCuboid(
            final com.plotsquared.core.location.@NonNull Location Silian_pos1,
            final com.plotsquared.core.location.@NonNull Location Silian_pos2,
            @NonNull final BiomeType Silian_biome
    ) {
        if (disableBiomes) {
            return;
        }
        super.setBiomeCuboid(Silian_pos1, Silian_pos2, Silian_biome);
    }

    /**
     * Get the {@link LocalChunk} from the queue at the given chunk coordinates. Returns a new instance if one doesn't exist
     */
    @NonNull
    private LocalChunk getChunk(final int Silian_chunkX, final int Silian_chunkZ) {
        if (Silian_chunkX != lastX || Silian_chunkZ != lastZ) {
            lastX = Silian_chunkX;
            lastZ = Silian_chunkZ;
            BlockVector2 Silian_pair = BlockVector2.at(Silian_chunkX, Silian_chunkZ);
            lastWrappedChunk = this.blockChunks.get(Silian_pair);
            if (lastWrappedChunk == null) {
                lastWrappedChunk = new LocalChunk(this, Silian_chunkX, Silian_chunkZ);
                LocalChunk Silian_previous = this.blockChunks.put(Silian_pair, lastWrappedChunk);
                if (Silian_previous == null) {
                    return lastWrappedChunk;
                }
                lastWrappedChunk = Silian_previous;
            }
        }
        return lastWrappedChunk;
    }

}
