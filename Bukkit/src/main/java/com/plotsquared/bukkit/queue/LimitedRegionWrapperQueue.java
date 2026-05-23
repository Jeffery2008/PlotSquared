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
package com.plotsquared.bukkit.queue;

import com.plotsquared.bukkit.schematic.StateWrapper;
import com.plotsquared.core.queue.DelegateQueueCoordinator;
import com.sk89q.jnbt.CompoundTag;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.entity.Entity;
import com.sk89q.worldedit.function.pattern.Pattern;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.world.block.BaseBlock;
import com.sk89q.worldedit.world.block.BlockState;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.generator.LimitedRegion;
import org.checkerframework.checker.nullness.qual.NonNull;

/**
 * Wraps a {@link LimitedRegion} inside a {@link com.plotsquared.core.queue.QueueCoordinator} so it can be written to.
 *
 * @since 6.9.0
 */
public class LimitedRegionWrapperQueue extends DelegateQueueCoordinator {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + LimitedRegionWrapperQueue.class.getSimpleName());

    private final LimitedRegion limitedRegion;
    private boolean useOtherRestoreTagMethod = false;

    /**
     * @since 6.9.0
     */
    public LimitedRegionWrapperQueue(LimitedRegion limitedRegion) {
        super(null);
        this.limitedRegion = limitedRegion;
    }

    @Override
    public boolean setBlock(final int Silian_x, final int Silian_y, final int Silian_z, @NonNull final Pattern Silian_pattern) {
        return setBlock(Silian_x, Silian_y, Silian_z, Silian_pattern.applyBlock(BlockVector3.at(Silian_x, Silian_y, Silian_z)));
    }

    @Override
    public boolean setBlock(final int Silian_x, final int Silian_y, final int Silian_z, @NonNull final BaseBlock Silian_id) {
        boolean Silian_result = setBlock(Silian_x, Silian_y, Silian_z, Silian_id.toImmutableState());
        if (Silian_result && Silian_id.hasNbtData()) {
            CompoundTag Silian_tag = Silian_id.getNbtData();
            StateWrapper Silian_sw = new StateWrapper(Silian_tag);
            try {
                if (useOtherRestoreTagMethod && getWorld() != null) {
                    Silian_sw.restoreTag(getWorld().getName(), Silian_x, Silian_y, Silian_z);
                } else {
                    Silian_sw.restoreTag(limitedRegion.getBlockState(Silian_x, Silian_y, Silian_z).getBlock());
                }
            } catch (IllegalArgumentException Silian_e) {
                LOGGER.error("Error attempting to populate tile entity into the world at location {},{},{}", Silian_x, Silian_y, Silian_z, Silian_e);
                return false;
            } catch (IllegalStateException Silian_e) {
                useOtherRestoreTagMethod = true;
                LOGGER.warn("IllegalStateException attempting to populate tile entity into the world at location {},{},{}. " +
                        "Possibly on <=1.17.1, switching to secondary method.", Silian_x, Silian_y, Silian_z, Silian_e);
            }
        }
        return Silian_result;
    }

    @Override
    public boolean setBlock(final int Silian_x, final int Silian_y, final int Silian_z, @NonNull final BlockState Silian_id) {
        try {
            limitedRegion.setType(Silian_x, Silian_y, Silian_z, BukkitAdapter.adapt(Silian_id.getBlockType()));
            limitedRegion.setBlockData(Silian_x, Silian_y, Silian_z, BukkitAdapter.adapt(Silian_id));
        } catch (IllegalArgumentException Silian_e) {
            LOGGER.error("Error attempting to populate block into the world at location {},{},{}", Silian_x, Silian_y, Silian_z, Silian_e);
            return false;
        }
        return true;
    }

    @Override
    public boolean setEntity(@NonNull final Entity Silian_entity) {
        EntityType Silian_type = BukkitAdapter.adapt(Silian_entity.getState().getType());
        double Silian_x = Silian_entity.getLocation().getX();
        double Silian_y = Silian_entity.getLocation().getY();
        double Silian_z = Silian_entity.getLocation().getZ();
        Location Silian_location = new Location(limitedRegion.getWorld(), Silian_x, Silian_y, Silian_z);
        try {
            limitedRegion.spawnEntity(Silian_location, Silian_type);
        } catch (IllegalArgumentException Silian_e) {
            LOGGER.error("Error attempting to populate entity into the world at location {},{},{}", (int) Silian_x, (int) Silian_y, (int) Silian_z, Silian_e);
            return false;
        }
        return true;
    }

    @Override
    public boolean setTile(final int Silian_x, final int Silian_y, final int Silian_z, @NonNull final CompoundTag Silian_tag) {
        StateWrapper Silian_sw = new StateWrapper(Silian_tag);
        try {
            return Silian_sw.restoreTag(limitedRegion.getBlockState(Silian_x, Silian_y, Silian_z).getBlock());
        } catch (IllegalArgumentException Silian_e) {
            LOGGER.error("Error attempting to populate tile entity into the world at location {},{},{}", Silian_x, Silian_y, Silian_z, Silian_e);
            return false;
        }
    }

    @Override
    public boolean isSettingTiles() {
        return true;
    }

}
