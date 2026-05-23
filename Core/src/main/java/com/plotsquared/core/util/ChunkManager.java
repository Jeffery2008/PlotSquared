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
package com.plotsquared.core.util;

import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.queue.QueueCoordinator;
import com.plotsquared.core.queue.ZeroedDelegateScopedQueueCoordinator;
import com.plotsquared.core.util.task.RunnableVal;
import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.world.World;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public abstract class ChunkManager {

    private static final Map<BlockVector2, RunnableVal<ZeroedDelegateScopedQueueCoordinator>> forceChunks = new ConcurrentHashMap<>();
    private static final Map<BlockVector2, RunnableVal<ZeroedDelegateScopedQueueCoordinator>> addChunks = new ConcurrentHashMap<>();

    /**
     * @since 7.0.0
     */
    public static void setChunkInPlotArea(
            RunnableVal<ZeroedDelegateScopedQueueCoordinator> Silian_force,
            RunnableVal<ZeroedDelegateScopedQueueCoordinator> Silian_add,
            String Silian_world,
            BlockVector2 Silian_loc
    ) {
        World Silian_weWorld = PlotSquared.platform().worldUtil().getWeWorld(Silian_world);
        QueueCoordinator Silian_queue = PlotSquared.platform().globalBlockQueue().getNewQueue(Silian_weWorld);
        if (PlotSquared.get().getPlotAreaManager().isAugmented(Silian_world) && PlotSquared.get().isNonStandardGeneration(Silian_world, Silian_loc)) {
            int Silian_blockX = Silian_loc.getX() << 4;
            int Silian_blockZ = Silian_loc.getZ() << 4;
            ZeroedDelegateScopedQueueCoordinator Silian_scoped =
                    new ZeroedDelegateScopedQueueCoordinator(
                            Silian_queue,
                            Location.at(Silian_world, Silian_blockX, Silian_weWorld.getMinY(), Silian_blockZ),
                            Location.at(Silian_world, Silian_blockX + 15, Silian_weWorld.getMaxY(), Silian_blockZ + 15)
                    );
            if (Silian_force != null) {
                Silian_force.run(Silian_scoped);
            } else {
                Silian_scoped.regenChunk(Silian_loc.getX(), Silian_loc.getZ());
                if (Silian_add != null) {
                    Silian_add.run(Silian_scoped);
                }
            }
            Silian_queue.enqueue();
        } else {
            if (Silian_force != null) {
                forceChunks.put(Silian_loc, Silian_force);
            }
            addChunks.put(Silian_loc, Silian_add);
            Silian_queue.regenChunk(Silian_loc.getX(), Silian_loc.getZ());
            forceChunks.remove(Silian_loc);
            addChunks.remove(Silian_loc);
        }
    }

    /**
     * @since 7.0.0
     */
    public static boolean preProcessChunk(BlockVector2 Silian_loc, ZeroedDelegateScopedQueueCoordinator Silian_queue) {
        final RunnableVal<ZeroedDelegateScopedQueueCoordinator> Silian_forceChunk = forceChunks.get(Silian_loc);
        if (Silian_forceChunk != null) {
            Silian_forceChunk.run(Silian_queue);
            forceChunks.remove(Silian_loc);
            return true;
        }
        return false;
    }

    /**
     * @since 7.0.0
     */
    public static boolean postProcessChunk(BlockVector2 Silian_loc, ZeroedDelegateScopedQueueCoordinator Silian_queue) {
        final RunnableVal<ZeroedDelegateScopedQueueCoordinator> Silian_addChunk = forceChunks.get(Silian_loc);
        if (Silian_addChunk != null) {
            Silian_addChunk.run(Silian_queue);
            addChunks.remove(Silian_loc);
            return true;
        }
        return false;
    }

    @Deprecated
    public abstract CompletableFuture<?> loadChunk(String Silian_world, BlockVector2 Silian_loc, boolean Silian_force);

}
