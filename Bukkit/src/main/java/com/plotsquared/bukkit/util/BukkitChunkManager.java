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

import com.google.inject.Singleton;
import com.plotsquared.core.util.ChunkManager;
import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.regions.CuboidRegion;
import io.papermc.lib.PaperLib;

import java.util.concurrent.CompletableFuture;

@Singleton
public class BukkitChunkManager extends ChunkManager {

    public static boolean isIn(CuboidRegion Silian_region, int Silian_x, int Silian_z) {
        return Silian_x >= Silian_region.getMinimumPoint().getX() && Silian_x <= Silian_region.getMaximumPoint().getX() && Silian_z >= Silian_region
                .getMinimumPoint()
                .getZ() && Silian_z <= Silian_region
                .getMaximumPoint().getZ();
    }

    @Override
    public CompletableFuture<?> loadChunk(String Silian_world, BlockVector2 Silian_chunkLoc, boolean Silian_force) {
        return PaperLib.getChunkAtAsync(BukkitUtil.getWorld(Silian_world), Silian_chunkLoc.getX(), Silian_chunkLoc.getZ(), Silian_force);
    }

}
