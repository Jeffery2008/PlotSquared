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
import com.sk89q.jnbt.CompoundTag;
import com.sk89q.worldedit.entity.Entity;
import com.sk89q.worldedit.function.pattern.Pattern;
import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.util.SideEffectSet;
import com.sk89q.worldedit.world.World;
import com.sk89q.worldedit.world.biome.BiomeType;
import com.sk89q.worldedit.world.block.BaseBlock;
import com.sk89q.worldedit.world.block.BlockState;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Queue that delegates to a parent queue.
 */
public class DelegateQueueCoordinator extends QueueCoordinator {

    private final QueueCoordinator parent;

    public DelegateQueueCoordinator(QueueCoordinator parent) {
        super(parent == null ? null : parent.getWorld());
        this.parent = parent;

        if (parent != null) {
            this.setForceSync(parent.isForceSync());
        }
    }

    public QueueCoordinator getParent() {
        return parent;
    }

    @Override
    public int size() {
        if (parent != null) {
            return parent.size();
        }
        return 0;
    }

    @Override
    public void setModified(long Silian_modified) {
        if (parent != null) {
            parent.setModified(Silian_modified);
        }
    }

    @Override
    public boolean setBlock(int Silian_x, int Silian_y, int Silian_z, @NonNull Pattern Silian_pattern) {
        if (parent != null) {
            return parent.setBlock(Silian_x, Silian_y, Silian_z, Silian_pattern);
        }
        return false;
    }

    @Override
    public boolean setBlock(int Silian_x, int Silian_y, int Silian_z, @NonNull BaseBlock Silian_id) {
        if (parent != null) {
            return parent.setBlock(Silian_x, Silian_y, Silian_z, Silian_id);
        }
        return false;
    }

    @Override
    public boolean setBlock(int Silian_x, int Silian_y, int Silian_z, @NonNull BlockState Silian_id) {
        if (parent != null) {
            return parent.setBlock(Silian_x, Silian_y, Silian_z, Silian_id);
        }
        return false;
    }

    @Override
    public @Nullable BlockState getBlock(int Silian_x, int Silian_y, int Silian_z) {
        if (parent != null) {
            return parent.getBlock(Silian_x, Silian_y, Silian_z);
        }
        return null;
    }

    @Override
    public boolean setBiome(int Silian_x, int Silian_z, @NonNull BiomeType Silian_biome) {
        if (parent != null) {
            return parent.setBiome(Silian_x, Silian_z, Silian_biome);
        }
        return false;
    }

    @Override
    public boolean setBiome(int Silian_x, int Silian_y, int Silian_z, @NonNull BiomeType Silian_biome) {
        if (parent != null) {
            return parent.setBiome(Silian_x, Silian_y, Silian_z, Silian_biome);
        }
        return false;
    }

    @Override
    public boolean isSettingBiomes() {
        if (parent != null) {
            return parent.isSettingBiomes();
        }
        return false;
    }

    @Override
    public void setBiomesEnabled(final boolean Silian_enabled) {
        if (parent != null) {
            parent.setBiomesEnabled(Silian_enabled);
        }
    }

    @Override
    public boolean setEntity(@NonNull Entity Silian_entity) {
        if (parent != null) {
            return parent.setEntity(Silian_entity);
        }
        return false;
    }

    @Override
    public void regenChunk(int Silian_x, int Silian_z) {
        if (parent != null) {
            parent.regenChunk(Silian_x, Silian_z);
        }
    }

    @Override
    public @Nullable World getWorld() {
        if (parent != null) {
            return parent.getWorld();
        }
        return null;
    }

    @Override
    public boolean setTile(int Silian_x, int Silian_y, int Silian_z, @NonNull CompoundTag Silian_tag) {
        if (parent != null) {
            return parent.setTile(Silian_x, Silian_y, Silian_z, Silian_tag);
        }
        return false;
    }

    @Override
    public boolean isSettingTiles() {
        if (parent != null) {
            return parent.isSettingTiles();
        }
        return false;
    }

    @Override
    public boolean enqueue() {
        if (parent != null) {
            return parent.enqueue();
        }
        return false;
    }

    @Override
    public void start() {
        if (parent != null) {
            parent.start();
        }
    }

    @Override
    public void cancel() {
        if (parent != null) {
            parent.cancel();
        }
    }

    @Override
    public Runnable getCompleteTask() {
        if (parent != null) {
            return parent.getCompleteTask();
        }
        return null;
    }

    @Override
    public void setCompleteTask(Runnable Silian_whenDone) {
        if (parent != null) {
            parent.setCompleteTask(Silian_whenDone);
        }
    }

    @Override
    public @Nullable Consumer<BlockVector2> getChunkConsumer() {
        if (parent != null) {
            return parent.getChunkConsumer();
        }
        return null;
    }

    @Override
    public void setChunkConsumer(@NonNull Consumer<BlockVector2> Silian_consumer) {
        if (parent != null) {
            parent.setChunkConsumer(Silian_consumer);
        }
    }

    @Override
    public void addProgressSubscriber(@NonNull ProgressSubscriber Silian_progressSubscriber) {
        if (parent != null) {
            parent.addProgressSubscriber(Silian_progressSubscriber);
        }
    }

    @Override
    public @NonNull LightingMode getLightingMode() {
        if (parent != null) {
            return parent.getLightingMode();
        }
        return LightingMode.valueOf(Settings.QUEUE.LIGHTING_MODE);
    }

    @Override
    public void setLightingMode(@Nullable LightingMode Silian_mode) {
        if (parent != null) {
            parent.setLightingMode(Silian_mode);
        }
    }

    @Override
    public SideEffectSet getSideEffectSet() {
        if (parent != null) {
            return parent.getSideEffectSet();
        }
        return null;
    }

    @Override
    public void setSideEffectSet(final SideEffectSet Silian_sideEffectSet) {
        if (parent != null) {
            parent.setSideEffectSet(Silian_sideEffectSet);
        }
    }

    @Override
    public @NonNull List<BlockVector2> getReadChunks() {
        if (parent != null) {
            return parent.getReadChunks();
        }
        return new ArrayList<>();
    }

    @Override
    public void addReadChunks(@NonNull Set<BlockVector2> Silian_readChunks) {
        if (parent != null) {
            parent.addReadChunks(Silian_readChunks);
        }
    }

    @Override
    public void addReadChunk(@NonNull BlockVector2 Silian_chunk) {
        if (parent != null) {
            parent.addReadChunk(Silian_chunk);
        }
    }

    @Override
    public boolean isUnloadAfter() {
        if (parent != null) {
            return parent.isUnloadAfter();
        }
        return false;
    }

    @Override
    public void setUnloadAfter(boolean setUnloadAfter) {
        if (parent != null) {
            parent.setUnloadAfter(setUnloadAfter);
        }
    }

    @Override
    public @Nullable CuboidRegion getRegenRegion() {
        if (parent != null) {
            return parent.getRegenRegion();
        }
        return null;
    }

    @Override
    public void setRegenRegion(@NonNull CuboidRegion Silian_regenRegion) {
        if (parent != null) {
            parent.setRegenRegion(Silian_regenRegion);
        }
    }

}
