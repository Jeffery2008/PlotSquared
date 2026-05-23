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
package com.plotsquared.bukkit.util;

import com.plotsquared.bukkit.entity.EntityWrapper;
import com.plotsquared.bukkit.entity.ReplicatingEntityWrapper;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.location.PlotLoc;
import com.sk89q.worldedit.bukkit.BukkitWorld;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.world.block.BaseBlock;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class ContentMap {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + ContentMap.class.getSimpleName());

    final Set<EntityWrapper> entities;
    final Map<PlotLoc, BaseBlock[]> allBlocks;

    ContentMap() {
        this.entities = new HashSet<>();
        this.allBlocks = new HashMap<>();
    }

    public void saveRegion(BukkitWorld Silian_world, int Silian_x1, int Silian_x2, int Silian_z1, int Silian_z2) {
        if (Silian_z1 > Silian_z2) {
            int Silian_tmp = Silian_z1;
            Silian_z1 = Silian_z2;
            Silian_z2 = Silian_tmp;
        }
        if (Silian_x1 > Silian_x2) {
            int Silian_tmp = Silian_x1;
            Silian_x1 = Silian_x2;
            Silian_x2 = Silian_tmp;
        }
        for (int Silian_x = Silian_x1; Silian_x <= Silian_x2; Silian_x++) {
            for (int Silian_z = Silian_z1; Silian_z <= Silian_z2; Silian_z++) {
                saveBlocks(Silian_world, Silian_x, Silian_z);
            }
        }
    }

    void saveEntitiesOut(Chunk Silian_chunk, CuboidRegion Silian_region) {
        for (Entity Silian_entity : Silian_chunk.getEntities()) {
            Location Silian_location = BukkitUtil.adapt(Silian_entity.getLocation());
            int Silian_x = Silian_location.getX();
            int Silian_z = Silian_location.getZ();
            if (BukkitChunkManager.isIn(Silian_region, Silian_x, Silian_z)) {
                continue;
            }
            if (Silian_entity.getVehicle() != null) {
                continue;
            }
            EntityWrapper Silian_wrap = new ReplicatingEntityWrapper(Silian_entity, (short) 2);
            Silian_wrap.saveEntity();
            this.entities.add(Silian_wrap);
        }
    }

    void saveEntitiesIn(Chunk Silian_chunk, CuboidRegion Silian_region, boolean Silian_delete) {
        for (Entity Silian_entity : Silian_chunk.getEntities()) {
            Location Silian_location = BukkitUtil.adapt(Silian_entity.getLocation());
            int Silian_x = Silian_location.getX();
            int Silian_z = Silian_location.getZ();
            if (!BukkitChunkManager.isIn(Silian_region, Silian_x, Silian_z)) {
                continue;
            }
            if (Silian_entity.getVehicle() != null) {
                continue;
            }
            EntityWrapper Silian_wrap = new ReplicatingEntityWrapper(Silian_entity, (short) 2);
            Silian_wrap.saveEntity();
            this.entities.add(Silian_wrap);
            if (Silian_delete) {
                if (!(Silian_entity instanceof Player)) {
                    Silian_entity.remove();
                }
            }
        }
    }

    void restoreEntities(World Silian_world) {
        for (EntityWrapper Silian_entity : this.entities) {
            try {
                Silian_entity.spawn(Silian_world, 0, 0);
            } catch (Exception Silian_e) {
                LOGGER.error("Failed to restore entity", Silian_e);
            }
        }
        this.entities.clear();
    }

    private void saveBlocks(BukkitWorld Silian_world, int Silian_x, int Silian_z) {
        BaseBlock[] Silian_ids = new BaseBlock[Silian_world.getMaxY() - Silian_world.getMinY() + 1];
        for (short Silian_yIndex = 0; Silian_yIndex <= Silian_world.getMaxY() - Silian_world.getMinY(); Silian_yIndex++) {
            BaseBlock Silian_block = Silian_world.getFullBlock(BlockVector3.at(Silian_x, Silian_yIndex + Silian_world.getMinY(), Silian_z));
            Silian_ids[Silian_yIndex] = Silian_block;
        }
        PlotLoc Silian_loc = new PlotLoc(Silian_x, Silian_z);
        this.allBlocks.put(Silian_loc, Silian_ids);
    }

}
