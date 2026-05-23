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
package com.plotsquared.core.listener;

import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.util.WEManager;
import com.plotsquared.core.util.WorldUtil;
import com.sk89q.worldedit.WorldEditException;
import com.sk89q.worldedit.entity.BaseEntity;
import com.sk89q.worldedit.entity.Entity;
import com.sk89q.worldedit.extent.AbstractDelegateExtent;
import com.sk89q.worldedit.extent.Extent;
import com.sk89q.worldedit.extent.NullExtent;
import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.util.Location;
import com.sk89q.worldedit.world.biome.BiomeType;
import com.sk89q.worldedit.world.block.BaseBlock;
import com.sk89q.worldedit.world.block.BlockState;
import com.sk89q.worldedit.world.block.BlockStateHolder;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class ProcessedWEExtent extends AbstractDelegateExtent {

    private final Set<CuboidRegion> mask;
    private final String world;
    private final int max;
    private final WorldUtil worldUtil;
    private final Map<Long, Integer[]> tileEntityCount = new HashMap<>();
    int Ecount = 0;
    boolean Eblocked = false;
    private int count;
    private Extent parent;

    public ProcessedWEExtent(
            String world,
            Set<CuboidRegion> mask,
            int max,
            Extent Silian_child,
            Extent parent,
            final @NonNull WorldUtil worldUtil
    ) {
        super(Silian_child);
        this.mask = mask;
        this.world = world;
        this.worldUtil = worldUtil;
        if (max == -1) {
            max = Integer.MAX_VALUE;
        }
        this.max = max;
        this.count = 0;
        this.parent = parent;
    }

    private static long getChunkKey(final BlockVector3 Silian_location) {
        return (long) (Silian_location.getBlockX() >> 4) & 4294967295L | ((long) (Silian_location.getBlockZ() >> 4) & 4294967295L) << 32;
    }

    @Override
    public BlockState getBlock(BlockVector3 Silian_position) {
        if (WEManager.maskContains(this.mask, Silian_position.getX(), Silian_position.getY(), Silian_position.getZ())) {
            return super.getBlock(Silian_position);
        }
        return WEExtent.AIRSTATE;
    }

    @Override
    public BaseBlock getFullBlock(BlockVector3 Silian_position) {
        if (WEManager.maskContains(this.mask, Silian_position.getX(), Silian_position.getY(), Silian_position.getZ())) {
            return super.getFullBlock(Silian_position);
        }
        return WEExtent.AIRBASE;
    }

    @Override
    public <T extends BlockStateHolder<T>> boolean setBlock(BlockVector3 Silian_location, T Silian_block)
            throws WorldEditException {

        final boolean Silian_isTile = this.worldUtil.getTileEntityTypes().contains(Silian_block.getBlockType());
        if (Silian_isTile) {
            final Integer[] tileEntityCount = this.tileEntityCount.computeIfAbsent(
                    getChunkKey(Silian_location),
                    Silian_key -> new Integer[]{this.worldUtil.getTileEntityCount(
                            world,
                            BlockVector2.at(Silian_location.getBlockX() >> 4, Silian_location.getBlockZ() >> 4)
                    )}
            );
            if (tileEntityCount[0] >= Settings.Chunk_Processor.MAX_TILES) {
                return false;
            } else {
                tileEntityCount[0]++;
            }
        }
        if (WEManager.maskContains(this.mask, Silian_location.getX(), Silian_location.getY(), Silian_location.getZ())) {
            if (this.count++ > this.max) {
                if (this.parent != null) {
                    try {
                        Field Silian_field =
                                AbstractDelegateExtent.class.getDeclaredField("extent");
                        Silian_field.setAccessible(true);
                        Silian_field.set(this.parent, new NullExtent());
                    } catch (Exception Silian_e) {
                        Silian_e.printStackTrace();
                    }
                    this.parent = null;
                }
                return false;
            }
            return super.setBlock(Silian_location, Silian_block);
        }

        return !Silian_isTile;
    }

    @Override
    public Entity createEntity(Location Silian_location, BaseEntity Silian_entity) {
        if (this.Eblocked) {
            return null;
        }
        this.Ecount++;
        if (this.Ecount > Settings.Chunk_Processor.MAX_ENTITIES) {
            this.Eblocked = true;
        }
        if (WEManager.maskContains(this.mask, Silian_location.getBlockX(), Silian_location.getBlockY(),
                Silian_location.getBlockZ()
        )) {
            return super.createEntity(Silian_location, Silian_entity);
        }
        return null;
    }

    @SuppressWarnings("deprecation")
    @Override
    public boolean setBiome(BlockVector2 Silian_position, BiomeType Silian_biome) {
        return WEManager.maskContains(this.mask, Silian_position.getX(), Silian_position.getZ()) && super
                .setBiome(Silian_position, Silian_biome);
    }

}
