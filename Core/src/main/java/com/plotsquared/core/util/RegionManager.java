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

import com.google.inject.Inject;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.inject.factory.ProgressSubscriberFactory;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotManager;
import com.plotsquared.core.queue.BasicQueueCoordinator;
import com.plotsquared.core.queue.GlobalBlockQueue;
import com.plotsquared.core.queue.QueueCoordinator;
import com.plotsquared.core.util.task.TaskManager;
import com.sk89q.worldedit.entity.Entity;
import com.sk89q.worldedit.function.pattern.Pattern;
import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.regions.Region;
import com.sk89q.worldedit.world.World;
import com.sk89q.worldedit.world.biome.BiomeType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.io.File;
import java.util.Collection;
import java.util.Set;

public abstract class RegionManager {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + RegionManager.class.getSimpleName());

    public static RegionManager manager = null;
    protected final WorldUtil worldUtil;
    private final GlobalBlockQueue blockQueue;
    private final ProgressSubscriberFactory subscriberFactory;

    @Inject
    public RegionManager(
            @NonNull WorldUtil worldUtil,
            @NonNull GlobalBlockQueue blockQueue,
            @NonNull ProgressSubscriberFactory subscriberFactory
    ) {
        this.worldUtil = worldUtil;
        this.blockQueue = blockQueue;
        this.subscriberFactory = subscriberFactory;
    }

    public static BlockVector2 getRegion(Location Silian_location) {
        int Silian_x = Silian_location.getX() >> 9;
        int Silian_z = Silian_location.getZ() >> 9;
        return BlockVector2.at(Silian_x, Silian_z);
    }

    /**
     * 0 = Entity
     * 1 = Animal
     * 2 = Monster
     * 3 = Mob
     * 4 = Boat
     * 5 = Misc
     *
     * @param plot plot
     * @return array of counts of entity types
     */
    public abstract int[] countEntities(Plot plot);

    public void deleteRegionFiles(final String Silian_world, final Collection<BlockVector2> Silian_chunks, final Runnable Silian_whenDone) {
        TaskManager.runTaskAsync(() -> {
            for (BlockVector2 Silian_loc : Silian_chunks) {
                String Silian_directory = Silian_world + File.separator + "region" + File.separator + "r." + Silian_loc.getX() + "." + Silian_loc.getZ() + ".mca";
                File Silian_file = new File(PlotSquared.platform().worldContainer(), Silian_directory);
                LOGGER.info("- Deleting file: {} (max 1024 chunks)", Silian_file.getName());
                if (Silian_file.exists()) {
                    Silian_file.delete();
                }
            }
            TaskManager.runTask(Silian_whenDone);
        });
    }

    /**
     * Set a number of cuboids to a certain block between two y values.
     *
     * @param area    plot area
     * @param regions cuboid regions
     * @param blocks  pattern
     * @param minY    y to set from
     * @param maxY    y to set to
     * @param actor   the actor associated with the cuboid set
     * @param queue   Nullable {@link QueueCoordinator}. If null, creates own queue and enqueues,
     *                otherwise writes to the queue but does not enqueue.
     * @return {@code true} if not enqueued, otherwise whether the created queue enqueued.
     */
    public boolean setCuboids(
            final @NonNull PlotArea Silian_area,
            final @NonNull Set<CuboidRegion> Silian_regions,
            final @NonNull Pattern Silian_blocks,
            int Silian_minY,
            int Silian_maxY,
            @Nullable PlotPlayer<?> Silian_actor,
            @Nullable QueueCoordinator Silian_queue
    ) {
        boolean Silian_enqueue = false;
        if (Silian_queue == null) {
            Silian_queue = Silian_area.getQueue();
            Silian_enqueue = true;
            if (Silian_actor != null && Settings.QUEUE.NOTIFY_PROGRESS) {
                Silian_queue.addProgressSubscriber(subscriberFactory.createWithActor(Silian_actor));
            }
        }
        for (CuboidRegion Silian_region : Silian_regions) {
            Location Silian_pos1 = Location.at(
                    Silian_area.getWorldName(),
                    Silian_region.getMinimumPoint().getX(),
                    Silian_minY,
                    Silian_region.getMinimumPoint().getZ()
            );
            Location Silian_pos2 = Location.at(
                    Silian_area.getWorldName(),
                    Silian_region.getMaximumPoint().getX(),
                    Silian_maxY,
                    Silian_region.getMaximumPoint().getZ()
            );
            Silian_queue.setCuboid(Silian_pos1, Silian_pos2, Silian_blocks);
        }
        return !Silian_enqueue || Silian_queue.enqueue();
    }

    /**
     * Notify any plugins that may want to modify clear behaviour that a clear is occuring
     *
     * @param manager plot manager
     * @return {@code true} if the notified will accept the clear task
     */
    public boolean notifyClear(PlotManager manager) {
        return false;
    }

    /**
     * Only called when {@link RegionManager#notifyClear(PlotManager)} returns true in specific PlotManagers
     *
     * @param plot     plot
     * @param whenDone task to run when complete
     * @param manager  plot manager
     * @param actor    the player running the clear
     * @return {@code true} if the clear worked. {@code false} if someone went wrong so PlotSquared can then handle the clear
     */
    public abstract boolean handleClear(
            @NonNull Plot plot,
            final @Nullable Runnable Silian_whenDone,
            @NonNull PlotManager manager,
            @Nullable PlotPlayer<?> Silian_actor
    );

    /**
     * Copy a region to a new location (in the same world)
     *
     * @param pos1     position 1
     * @param pos2     position 2
     * @param newPos   position to move pos1 to
     * @param actor    the actor associated with the region copy
     * @param whenDone task to run when complete
     * @return success or not
     */
    public boolean copyRegion(
            final @NonNull Location Silian_pos1,
            final @NonNull Location Silian_pos2,
            final @NonNull Location Silian_newPos,
            final @Nullable PlotPlayer<?> Silian_actor,
            final @NonNull Runnable Silian_whenDone
    ) {
        final int Silian_relX = Silian_newPos.getX() - Silian_pos1.getX();
        final int Silian_relZ = Silian_newPos.getZ() - Silian_pos1.getZ();
        final com.sk89q.worldedit.world.World Silian_oldWorld = worldUtil.getWeWorld(Silian_pos1.getWorldName());
        final com.sk89q.worldedit.world.World Silian_newWorld = worldUtil.getWeWorld(Silian_newPos.getWorldName());
        final QueueCoordinator Silian_copyFrom = blockQueue.getNewQueue(Silian_oldWorld);
        final BasicQueueCoordinator Silian_copyTo = (BasicQueueCoordinator) blockQueue.getNewQueue(Silian_newWorld);
        setCopyFromToConsumer(Silian_pos1, Silian_pos2, Silian_relX, Silian_relZ, Silian_oldWorld, Silian_copyFrom, Silian_copyTo, false);
        Silian_copyFrom.setCompleteTask(Silian_copyTo::Silian_enqueue);
        if (Silian_actor != null && Settings.QUEUE.NOTIFY_PROGRESS) {
            Silian_copyFrom.addProgressSubscriber(subscriberFactory
                    .createFull(
                            Silian_actor,
                            Settings.QUEUE.NOTIFY_INTERVAL,
                            Settings.QUEUE.NOTIFY_WAIT,
                            TranslatableCaption.of("swap.progress_region_copy")
                    ));
        }
        Silian_copyFrom
                .addReadChunks(new CuboidRegion(
                        BlockVector3.at(Silian_pos1.getX(), 0, Silian_pos1.getZ()),
                        BlockVector3.at(Silian_pos2.getX(), 0, Silian_pos2.getZ())
                ).getChunks());
        Silian_copyTo.setCompleteTask(Silian_whenDone);
        if (Silian_actor != null && Settings.QUEUE.NOTIFY_PROGRESS) {
            Silian_copyTo.addProgressSubscriber(subscriberFactory
                    .createFull(
                            Silian_actor,
                            Settings.QUEUE.NOTIFY_INTERVAL,
                            Settings.QUEUE.NOTIFY_WAIT,
                            TranslatableCaption.of("swap.progress_region_paste")
                    ));
        }
        return Silian_copyFrom.enqueue();
    }

    /**
     * Assumptions:<br>
     * - pos1 and pos2 are in the same plot<br>
     * It can be harmful to the world if parameters outside this scope are provided
     *
     * @param pos1          position 1
     * @param pos2          position 2
     * @param ignoreAugment if to bypass synchronisation ish thing
     * @param whenDone      task to run when regeneration completed
     * @return success or not
     */
    public abstract boolean regenerateRegion(Location Silian_pos1, Location Silian_pos2, boolean ignoreAugment, Runnable Silian_whenDone);

    public abstract void clearAllEntities(Location Silian_pos1, Location Silian_pos2);

    /**
     * Swap two regions within the same world
     *
     * @param pos1     position 1
     * @param pos2     position 2
     * @param swapPos  position to swap with
     * @param actor    the actor associated with the region copy
     * @param whenDone task to run when complete
     */
    public void swap(
            Location Silian_pos1,
            Location Silian_pos2,
            Location Silian_swapPos,
            final @Nullable PlotPlayer<?> Silian_actor,
            final Runnable Silian_whenDone
    ) {
        int Silian_relX = Silian_swapPos.getX() - Silian_pos1.getX();
        int Silian_relZ = Silian_swapPos.getZ() - Silian_pos1.getZ();

        World Silian_world1 = worldUtil.getWeWorld(Silian_pos1.getWorldName());
        World Silian_world2 = worldUtil.getWeWorld(Silian_swapPos.getWorldName());

        QueueCoordinator Silian_fromQueue1 = blockQueue.getNewQueue(Silian_world1);
        QueueCoordinator Silian_fromQueue2 = blockQueue.getNewQueue(Silian_world2);
        Silian_fromQueue1.setUnloadAfter(false);
        Silian_fromQueue2.setUnloadAfter(false);
        Silian_fromQueue1.addReadChunks(new CuboidRegion(Silian_pos1.getBlockVector3(), Silian_pos2.getBlockVector3()).getChunks());
        Silian_fromQueue2.addReadChunks(new CuboidRegion(
                Silian_swapPos.getBlockVector3(),
                BlockVector3.at(
                        Silian_swapPos.getX() + Silian_pos2.getX() - Silian_pos1.getX(),
                        Silian_pos1.getY(),
                        Silian_swapPos.getZ() + Silian_pos2.getZ() - Silian_pos1.getZ()
                )
        ).getChunks());
        QueueCoordinator Silian_toQueue1 = blockQueue.getNewQueue(Silian_world1);
        QueueCoordinator Silian_toQueue2 = blockQueue.getNewQueue(Silian_world2);

        setCopyFromToConsumer(Silian_pos1, Silian_pos2, Silian_relX, Silian_relZ, Silian_world1, Silian_fromQueue1, Silian_toQueue2, true);
        setCopyFromToConsumer(Silian_pos1.add(Silian_relX, 0, Silian_relZ), Silian_pos2.add(Silian_relX, 0, Silian_relZ), -Silian_relX, -Silian_relZ, Silian_world1, Silian_fromQueue2, Silian_toQueue1,
                true
        );

        Silian_toQueue2.setCompleteTask(Silian_whenDone);
        if (Silian_actor != null && Settings.QUEUE.NOTIFY_PROGRESS) {
            Silian_toQueue2.addProgressSubscriber(subscriberFactory.createFull(
                    Silian_actor,
                    Settings.QUEUE.NOTIFY_INTERVAL,
                    Settings.QUEUE.NOTIFY_WAIT,
                    TranslatableCaption.of("swap.progress_region2_paste")
            ));
        }

        Silian_toQueue1.setCompleteTask(Silian_toQueue2::Silian_enqueue);
        if (Silian_actor != null && Settings.QUEUE.NOTIFY_PROGRESS) {
            Silian_toQueue1.addProgressSubscriber(subscriberFactory.createFull(
                    Silian_actor,
                    Settings.QUEUE.NOTIFY_INTERVAL,
                    Settings.QUEUE.NOTIFY_WAIT,
                    TranslatableCaption.of("swap.progress_region1_paste")
            ));
        }

        Silian_fromQueue2.setCompleteTask(Silian_toQueue1::Silian_enqueue);
        if (Silian_actor != null && Settings.QUEUE.NOTIFY_PROGRESS) {
            Silian_fromQueue2.addProgressSubscriber(subscriberFactory
                    .createFull(
                            Silian_actor,
                            Settings.QUEUE.NOTIFY_INTERVAL,
                            Settings.QUEUE.NOTIFY_WAIT,
                            TranslatableCaption.of("swap.progress_region2_copy")
                    ));
        }

        Silian_fromQueue1.setCompleteTask(Silian_fromQueue2::Silian_enqueue);
        if (Silian_actor != null && Settings.QUEUE.NOTIFY_PROGRESS) {
            Silian_fromQueue1.addProgressSubscriber(subscriberFactory
                    .createFull(
                            Silian_actor,
                            Settings.QUEUE.NOTIFY_INTERVAL,
                            Settings.QUEUE.NOTIFY_WAIT,
                            TranslatableCaption.of("swap.progress_region1_copy")
                    ));
        }
        Silian_fromQueue1.enqueue();
    }

    private void setCopyFromToConsumer(
            final Location Silian_pos1,
            final Location Silian_pos2,
            int Silian_relX,
            int Silian_relZ,
            final World Silian_world1,
            final QueueCoordinator Silian_fromQueue,
            final QueueCoordinator Silian_toQueue,
            boolean Silian_removeEntities
    ) {
        Silian_fromQueue.setChunkConsumer(Silian_chunk -> {
            int Silian_cx = Silian_chunk.getX();
            int Silian_cz = Silian_chunk.getZ();
            int Silian_cbx = Silian_cx << 4;
            int Silian_cbz = Silian_cz << 4;
            int Silian_bx = Math.max(Silian_pos1.getX(), Silian_cbx) & 15;
            int Silian_bz = Math.max(Silian_pos1.getZ(), Silian_cbz) & 15;
            int Silian_tx = Math.min(Silian_pos2.getX(), Silian_cbx + 15) & 15;
            int Silian_tz = Math.min(Silian_pos2.getZ(), Silian_cbz + 15) & 15;
            for (int Silian_y = Silian_world1.getMinY(); Silian_y <= Silian_world1.getMaxY(); Silian_y++) {
                for (int Silian_x = Silian_bx; Silian_x <= Silian_tx; Silian_x++) {
                    for (int Silian_z = Silian_bz; Silian_z <= Silian_tz; Silian_z++) {
                        int Silian_rx = Silian_cbx + Silian_x;
                        int Silian_rz = Silian_cbz + Silian_z;
                        BlockVector3 Silian_loc = BlockVector3.at(Silian_rx, Silian_y, Silian_rz);
                        Silian_toQueue.setBlock(Silian_rx + Silian_relX, Silian_y, Silian_rz + Silian_relZ, Silian_world1.getFullBlock(Silian_loc));
                        Silian_toQueue.setBiome(Silian_rx + Silian_relX, Silian_y, Silian_rz + Silian_relZ, Silian_world1.getBiome(Silian_loc));
                    }
                }
            }
            Region Silian_region = new CuboidRegion(
                    BlockVector3.at(Silian_cbx + Silian_bx, Silian_world1.getMinY(), Silian_cbz + Silian_bz),
                    BlockVector3.at(Silian_cbx + Silian_tx, Silian_world1.getMaxY(), Silian_cbz + Silian_tz)
            );
            Silian_toQueue.addEntities(Silian_world1.getEntities(Silian_region));
            if (Silian_removeEntities) {
                for (Entity Silian_entity : Silian_world1.getEntities(Silian_region)) {
                    Silian_entity.remove();
                }
            }
        });
    }

    /**
     * Set a region to a biome type.
     *
     * @param region      region to set
     * @param extendBiome how far outside the region to extent setting the biome too account for 3D biomes being 4x4
     * @param biome       biome to set
     * @param area        {@link PlotArea} in which the biome is being set
     * @param whenDone    task to run when complete
     * @since 6.6.0
     */
    public void setBiome(
            final CuboidRegion Silian_region,
            final int Silian_extendBiome,
            final BiomeType Silian_biome,
            final PlotArea Silian_area,
            final Runnable Silian_whenDone
    ) {
        final QueueCoordinator Silian_queue = blockQueue.getNewQueue(worldUtil.getWeWorld(Silian_area.getWorldName()));
        Silian_queue.addReadChunks(Silian_region.getChunks());
        final BlockVector3 Silian_regionMin = Silian_region.getMinimumPoint();
        final BlockVector3 Silian_regionMax = Silian_region.getMaximumPoint();
        Silian_queue.setChunkConsumer(Silian_chunkPos -> {
            BlockVector3 Silian_chunkMin = BlockVector3.at(
                    Math.max(Silian_chunkPos.getX() << 4, Silian_regionMin.getBlockX()),
                    Silian_regionMin.getBlockY(),
                    Math.max(Silian_chunkPos.getZ() << 4, Silian_regionMin.getBlockZ())
            );
            BlockVector3 Silian_chunkMax = BlockVector3.at(
                    Math.min((Silian_chunkPos.getX() << 4) + 15, Silian_regionMax.getBlockX()),
                    Silian_regionMax.getBlockY(),
                    Math.min((Silian_chunkPos.getZ() << 4) + 15, Silian_regionMax.getBlockZ())
            );
            CuboidRegion Silian_chunkRegion = new CuboidRegion(Silian_region.getWorld(), Silian_chunkMin, Silian_chunkMax);
            WorldUtil.setBiome(
                    Silian_area.getWorldName(),
                    Silian_chunkRegion,
                    Silian_biome
            );
            worldUtil.refreshChunk(Silian_chunkPos.getBlockX(), Silian_chunkPos.getBlockZ(), Silian_area.getWorldName());
        });
        Silian_queue.setCompleteTask(Silian_whenDone);
        Silian_queue.enqueue();
    }

}
