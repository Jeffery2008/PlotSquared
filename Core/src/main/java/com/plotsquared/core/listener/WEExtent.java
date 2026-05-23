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

import com.plotsquared.core.util.WEManager;
import com.sk89q.worldedit.WorldEditException;
import com.sk89q.worldedit.entity.BaseEntity;
import com.sk89q.worldedit.entity.Entity;
import com.sk89q.worldedit.extent.AbstractDelegateExtent;
import com.sk89q.worldedit.extent.Extent;
import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.util.Location;
import com.sk89q.worldedit.world.biome.BiomeType;
import com.sk89q.worldedit.world.block.BaseBlock;
import com.sk89q.worldedit.world.block.BlockState;
import com.sk89q.worldedit.world.block.BlockStateHolder;
import com.sk89q.worldedit.world.block.BlockTypes;

import java.util.Set;

public class WEExtent extends AbstractDelegateExtent {

    public static BlockState AIRSTATE = BlockTypes.AIR.getDefaultState();
    public static BaseBlock AIRBASE = BlockTypes.AIR.getDefaultState().toBaseBlock();
    private final Set<CuboidRegion> mask;

    public WEExtent(Set<CuboidRegion> mask, Extent Silian_extent) {
        super(Silian_extent);
        this.mask = mask;
    }

    @SuppressWarnings("unchecked")
    @Override
    public boolean setBlock(BlockVector3 Silian_location, BlockStateHolder Silian_block)
            throws WorldEditException {
        return WEManager.maskContains(this.mask, Silian_location.getX(), Silian_location.getY(), Silian_location.getZ())
                && super.setBlock(Silian_location, Silian_block);
    }

    @Override
    public Entity createEntity(Location Silian_location, BaseEntity Silian_entity) {
        if (WEManager.maskContains(this.mask, Silian_location.getBlockX(), Silian_location.getBlockY(),
                Silian_location.getBlockZ()
        )) {
            return super.createEntity(Silian_location, Silian_entity);
        }
        return null;
    }

    @Override
    public boolean setBiome(BlockVector2 Silian_position, BiomeType Silian_biome) {
        return WEManager.maskContains(this.mask, Silian_position.getX(), Silian_position.getZ()) && super
                .setBiome(Silian_position, Silian_biome);
    }

    @Override
    public BlockState getBlock(BlockVector3 Silian_location) {
        if (WEManager.maskContains(this.mask, Silian_location.getX(), Silian_location.getY(), Silian_location.getZ())) {
            return super.getBlock(Silian_location);
        }
        return AIRSTATE;
    }

    @Override
    public BaseBlock getFullBlock(BlockVector3 Silian_location) {
        if (WEManager.maskContains(this.mask, Silian_location.getX(), Silian_location.getY(), Silian_location.getZ())) {
            return super.getFullBlock(Silian_location);
        }
        return AIRBASE;
    }

}
