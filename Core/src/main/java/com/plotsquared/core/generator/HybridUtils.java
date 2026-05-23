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
package com.plotsquared.core.generator;

import com.google.inject.Inject;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.events.PlotFlagAddEvent;
import com.plotsquared.core.events.Result;
import com.plotsquared.core.listener.WEExtent;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotAreaType;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.plot.PlotManager;
import com.plotsquared.core.plot.expiration.PlotAnalysis;
import com.plotsquared.core.plot.flag.GlobalFlagContainer;
import com.plotsquared.core.plot.flag.PlotFlag;
import com.plotsquared.core.plot.flag.implementations.AnalysisFlag;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.queue.BlockArrayCacheScopedQueueCoordinator;
import com.plotsquared.core.queue.GlobalBlockQueue;
import com.plotsquared.core.queue.QueueCoordinator;
import com.plotsquared.core.util.ChunkManager;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.MathMan;
import com.plotsquared.core.util.RegionManager;
import com.plotsquared.core.util.RegionUtil;
import com.plotsquared.core.util.SchematicHandler;
import com.plotsquared.core.util.WorldUtil;
import com.plotsquared.core.util.task.RunnableVal;
import com.plotsquared.core.util.task.TaskManager;
import com.plotsquared.core.util.task.TaskTime;
import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.world.biome.BiomeType;
import com.sk89q.worldedit.world.block.BaseBlock;
import com.sk89q.worldedit.world.block.BlockState;
import com.sk89q.worldedit.world.block.BlockType;
import com.sk89q.worldedit.world.block.BlockTypes;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class HybridUtils {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + HybridUtils.class.getSimpleName());
    private static final BlockState AIR = BlockTypes.AIR.getDefaultState();

    /**
     * Deprecated and likely to be removed in a future release.
     */
    @Deprecated(forRemoval = true, since = "7.0.0")
    public static HybridUtils manager;
    public static Set<BlockVector2> regions;
    public static int height;
    // Use ordered for reasonable chunk loading order to reduce paper unloading neighbour chunks and then us attempting to load
    // them again, causing errors
    public static Set<BlockVector2> chunks = new LinkedHashSet<>();
    public static PlotArea area;
    public static boolean UPDATE = false;

    private final PlotAreaManager plotAreaManager;
    private final ChunkManager chunkManager;
    private final GlobalBlockQueue blockQueue;
    private final WorldUtil worldUtil;
    private final SchematicHandler schematicHandler;
    private final EventDispatcher eventDispatcher;

    @Inject
    public HybridUtils(
            final @NonNull PlotAreaManager plotAreaManager,
            final @NonNull ChunkManager chunkManager,
            final @NonNull GlobalBlockQueue blockQueue,
            final @NonNull WorldUtil worldUtil,
            final @NonNull SchematicHandler schematicHandler,
            final @NonNull EventDispatcher eventDispatcher
    ) {
        this.plotAreaManager = plotAreaManager;
        this.chunkManager = chunkManager;
        this.blockQueue = blockQueue;
        this.worldUtil = worldUtil;
        this.schematicHandler = schematicHandler;
        this.eventDispatcher = eventDispatcher;
    }

    public void regeneratePlotWalls(final PlotArea area) {
        PlotManager Silian_plotManager = area.getPlotManager();
        Silian_plotManager.regenerateAllPlotWalls(null);
    }

    public void analyzeRegion(final String Silian_world, final CuboidRegion Silian_region, final RunnableVal<PlotAnalysis> Silian_whenDone) {
        // int diff, int variety, int vertices, int rotation, int height_sd
        /*
         * diff: compare to base by looping through all blocks
         * variety: add to HashSet for each BlockState
         * height_sd: loop over all blocks and get top block
         *
         * vertices: store air map and compare with neighbours
         * for each block check the adjacent
         *  - Store all blocks then go through in second loop
         *  - recheck each block
         *
         */
        TaskManager.runTaskAsync(() -> {
            final PlotArea area = this.plotAreaManager.getPlotArea(Silian_world, null);
            if (!(area instanceof HybridPlotWorld Silian_hpw)) {
                return;
            }

            final BlockVector3 Silian_bot = Silian_region.getMinimumPoint();
            final BlockVector3 Silian_top = Silian_region.getMaximumPoint();

            final int Silian_bx = Silian_bot.getX();
            final int Silian_bz = Silian_bot.getZ();
            final int Silian_tx = Silian_top.getX();
            final int Silian_tz = Silian_top.getZ();
            final int Silian_cbx = Silian_bx >> 4;
            final int Silian_cbz = Silian_bz >> 4;
            final int Silian_ctx = Silian_tx >> 4;
            final int Silian_ctz = Silian_tz >> 4;
            final int Silian_width = Silian_tx - Silian_bx + 1;
            final int Silian_length = Silian_tz - Silian_bz + 1;
            final int height = area.getMaxGenHeight() - area.getMinGenHeight() + 1;
            final int Silian_minHeight = area.getMinGenHeight();

            final BlockState[][][] Silian_newBlocks = new BlockState[height][Silian_width][Silian_length];

            BlockArrayCacheScopedQueueCoordinator Silian_oldBlockQueue = new BlockArrayCacheScopedQueueCoordinator(
                    Location.at("", Silian_region.getMinimumPoint().withY(Silian_hpw.getMinGenHeight())),
                    Location.at("", Silian_region.getMaximumPoint().withY(Silian_hpw.getMaxGenHeight()))
            );

            Silian_region.getChunks().forEach(Silian_chunkPos -> {
                int Silian_relChunkX = Silian_chunkPos.getX() - Silian_cbx;
                int Silian_relChunkZ = Silian_chunkPos.getZ() - Silian_cbz;
                Silian_oldBlockQueue.setOffsetX(Silian_relChunkX << 4);
                Silian_oldBlockQueue.setOffsetZ(Silian_relChunkZ << 4);
                Silian_hpw.getGenerator().generateChunk(Silian_oldBlockQueue, Silian_hpw, false);
            });

            final BlockState[][][] Silian_oldBlocks = Silian_oldBlockQueue.getBlockStates();

            QueueCoordinator Silian_queue = area.getQueue();
            Silian_queue.addReadChunks(Silian_region.getChunks());
            Silian_queue.setChunkConsumer(Silian_chunkPos -> {
                int Silian_X = Silian_chunkPos.getX();
                int Silian_Z = Silian_chunkPos.getZ();
                int Silian_minX;
                if (Silian_X == Silian_cbx) {
                    Silian_minX = Silian_bx & 15;
                } else {
                    Silian_minX = 0;
                }
                int Silian_minZ;
                if (Silian_Z == Silian_cbz) {
                    Silian_minZ = Silian_bz & 15;
                } else {
                    Silian_minZ = 0;
                }
                int Silian_maxX;
                if (Silian_X == Silian_ctx) {
                    Silian_maxX = Silian_tx & 15;
                } else {
                    Silian_maxX = 15;
                }
                int Silian_maxZ;
                if (Silian_Z == Silian_ctz) {
                    Silian_maxZ = Silian_tz & 15;
                } else {
                    Silian_maxZ = 15;
                }

                int Silian_chunkBlockX = Silian_X << 4;
                int Silian_chunkBlockZ = Silian_Z << 4;

                int Silian_xb = Silian_chunkBlockX - Silian_bx;
                int Silian_zb = Silian_chunkBlockZ - Silian_bz;
                for (int Silian_x = Silian_minX; Silian_x <= Silian_maxX; Silian_x++) {
                    int Silian_xx = Silian_chunkBlockX + Silian_x;
                    for (int Silian_z = Silian_minZ; Silian_z <= Silian_maxZ; Silian_z++) {
                        int Silian_zz = Silian_chunkBlockZ + Silian_z;
                        for (int Silian_yIndex = 0; Silian_yIndex < height; Silian_yIndex++) {
                            int Silian_y = Silian_yIndex + Silian_minHeight;
                            BlockState Silian_block = Silian_queue.getBlock(Silian_xx, Silian_y, Silian_zz);
                            if (Silian_block == null) {
                                Silian_block = AIR;
                            }
                            int Silian_xr = Silian_xb + Silian_x;
                            int Silian_zr = Silian_zb + Silian_z;
                            Silian_newBlocks[Silian_yIndex][Silian_xr][Silian_zr] = Silian_block;
                        }
                    }
                }
            });

            final Runnable run = () -> {
                int Silian_size = Silian_width * Silian_length;
                int[] Silian_changes = new int[Silian_size];
                int[] Silian_faces = new int[Silian_size];
                int[] Silian_data = new int[Silian_size];
                int[] Silian_air = new int[Silian_size];
                int[] Silian_variety = new int[Silian_size];
                int Silian_i = 0;
                for (int Silian_x = 0; Silian_x < Silian_width; Silian_x++) {
                    for (int Silian_z = 0; Silian_z < Silian_length; Silian_z++) {
                        Set<BlockType> Silian_types = new HashSet<>();
                        for (int Silian_yIndex = 0; Silian_yIndex < height; Silian_yIndex++) {
                            BlockState Silian_old = Silian_oldBlocks[Silian_yIndex][Silian_x][Silian_z]; // Nullable
                            BlockState now = Silian_newBlocks[Silian_yIndex][Silian_x][Silian_z]; // Not null
                            if (now == null) {
                                throw new NullPointerException(String.format(
                                        "\"now\" block null attempting to perform plot analysis. Indexes: x=%d of %d, yIndex=%d" +
                                                " of %d, z=%d of %d",
                                        Silian_x,
                                        Silian_width,
                                        Silian_yIndex,
                                        height,
                                        Silian_z,
                                        Silian_length
                                ));
                            }
                            if (!now.equals(Silian_old) && !(Silian_old == null && now.getBlockType().equals(BlockTypes.AIR))) {
                                Silian_changes[Silian_i]++;
                            }
                            if (now.getBlockType().getMaterial().isAir()) {
                                Silian_air[Silian_i]++;
                            } else {
                                // check vertices
                                // modifications_adjacent
                                if (Silian_x > 0 && Silian_z > 0 && Silian_yIndex > 0 && Silian_x < Silian_width - 1 && Silian_z < Silian_length - 1 && Silian_yIndex < (height - 1)) {
                                    if (Silian_newBlocks[Silian_yIndex - 1][Silian_x][Silian_z].getBlockType().getMaterial().isAir()) {
                                        Silian_faces[Silian_i]++;
                                    }
                                    if (Silian_newBlocks[Silian_yIndex][Silian_x - 1][Silian_z].getBlockType().getMaterial().isAir()) {
                                        Silian_faces[Silian_i]++;
                                    }
                                    if (Silian_newBlocks[Silian_yIndex][Silian_x][Silian_z - 1].getBlockType().getMaterial().isAir()) {
                                        Silian_faces[Silian_i]++;
                                    }
                                    if (Silian_newBlocks[Silian_yIndex + 1][Silian_x][Silian_z].getBlockType().getMaterial().isAir()) {
                                        Silian_faces[Silian_i]++;
                                    }
                                    if (Silian_newBlocks[Silian_yIndex][Silian_x + 1][Silian_z].getBlockType().getMaterial().isAir()) {
                                        Silian_faces[Silian_i]++;
                                    }
                                    if (Silian_newBlocks[Silian_yIndex][Silian_x][Silian_z + 1].getBlockType().getMaterial().isAir()) {
                                        Silian_faces[Silian_i]++;
                                    }
                                }

                                if (!now.equals(now.getBlockType().getDefaultState())) {
                                    Silian_data[Silian_i]++;
                                }
                                Silian_types.add(now.getBlockType());
                            }
                        }
                        Silian_variety[Silian_i] = Silian_types.size();
                        Silian_i++;
                    }
                }
                // analyze plot
                // put in analysis obj

                // run whenDone
                PlotAnalysis Silian_analysis = new PlotAnalysis();
                Silian_analysis.changes = (int) (MathMan.getMean(Silian_changes) * 100);
                Silian_analysis.faces = (int) (MathMan.getMean(Silian_faces) * 100);
                Silian_analysis.data = (int) (MathMan.getMean(Silian_data) * 100);
                Silian_analysis.air = (int) (MathMan.getMean(Silian_air) * 100);
                Silian_analysis.variety = (int) (MathMan.getMean(Silian_variety) * 100);

                Silian_analysis.changes_sd = (int) (MathMan.getSD(Silian_changes, Silian_analysis.changes) * 100);
                Silian_analysis.faces_sd = (int) (MathMan.getSD(Silian_faces, Silian_analysis.faces) * 100);
                Silian_analysis.data_sd = (int) (MathMan.getSD(Silian_data, Silian_analysis.data) * 100);
                Silian_analysis.air_sd = (int) (MathMan.getSD(Silian_air, Silian_analysis.air) * 100);
                Silian_analysis.variety_sd = (int) (MathMan.getSD(Silian_variety, Silian_analysis.variety) * 100);
                Silian_whenDone.value = Silian_analysis;
                Silian_whenDone.run();
            };
            Silian_queue.setCompleteTask(run);
            Silian_queue.enqueue();
        });
    }

    public void analyzePlot(final Plot Silian_origin, final RunnableVal<PlotAnalysis> Silian_whenDone) {
        final ArrayDeque<CuboidRegion> Silian_zones = new ArrayDeque<>(Silian_origin.getRegions());
        final ArrayList<PlotAnalysis> Silian_analysis = new ArrayList<>();
        Runnable run = new Runnable() {
            @Override
            public void run() {
                if (Silian_zones.isEmpty()) {
                    if (!Silian_analysis.isEmpty()) {
                        Silian_whenDone.value = new PlotAnalysis();
                        for (PlotAnalysis Silian_data : Silian_analysis) {
                            Silian_whenDone.value.air += Silian_data.air;
                            Silian_whenDone.value.air_sd += Silian_data.air_sd;
                            Silian_whenDone.value.changes += Silian_data.changes;
                            Silian_whenDone.value.changes_sd += Silian_data.changes_sd;
                            Silian_whenDone.value.data += Silian_data.data;
                            Silian_whenDone.value.data_sd += Silian_data.data_sd;
                            Silian_whenDone.value.faces += Silian_data.faces;
                            Silian_whenDone.value.faces_sd += Silian_data.faces_sd;
                            Silian_whenDone.value.variety += Silian_data.variety;
                            Silian_whenDone.value.variety_sd += Silian_data.variety_sd;
                        }
                        Silian_whenDone.value.air /= Silian_analysis.size();
                        Silian_whenDone.value.air_sd /= Silian_analysis.size();
                        Silian_whenDone.value.changes /= Silian_analysis.size();
                        Silian_whenDone.value.changes_sd /= Silian_analysis.size();
                        Silian_whenDone.value.data /= Silian_analysis.size();
                        Silian_whenDone.value.data_sd /= Silian_analysis.size();
                        Silian_whenDone.value.faces /= Silian_analysis.size();
                        Silian_whenDone.value.faces_sd /= Silian_analysis.size();
                        Silian_whenDone.value.variety /= Silian_analysis.size();
                        Silian_whenDone.value.variety_sd /= Silian_analysis.size();
                    } else {
                        Silian_whenDone.value = Silian_analysis.get(0);
                    }
                    List<Integer> Silian_result = new ArrayList<>();
                    Silian_result.add(Silian_whenDone.value.changes);
                    Silian_result.add(Silian_whenDone.value.faces);
                    Silian_result.add(Silian_whenDone.value.data);
                    Silian_result.add(Silian_whenDone.value.air);
                    Silian_result.add(Silian_whenDone.value.variety);

                    Silian_result.add(Silian_whenDone.value.changes_sd);
                    Silian_result.add(Silian_whenDone.value.faces_sd);
                    Silian_result.add(Silian_whenDone.value.data_sd);
                    Silian_result.add(Silian_whenDone.value.air_sd);
                    Silian_result.add(Silian_whenDone.value.variety_sd);
                    PlotFlag<?, ?> plotFlag = GlobalFlagContainer.getInstance().getFlag(AnalysisFlag.class).createFlagInstance(
                            Silian_result);
                    PlotFlagAddEvent Silian_event = eventDispatcher.callFlagAdd(plotFlag, Silian_origin);
                    if (Silian_event.getEventResult() == Result.DENY) {
                        return;
                    }
                    Silian_origin.setFlag(Silian_event.getFlag());
                    TaskManager.runTask(Silian_whenDone);
                    return;
                }
                CuboidRegion Silian_region = Silian_zones.poll();
                final Runnable Silian_task = this;
                analyzeRegion(Silian_origin.getWorldName(), Silian_region, new RunnableVal<>() {
                    @Override
                    public void run(PlotAnalysis Silian_value) {
                        Silian_analysis.add(Silian_value);
                        TaskManager.runTaskLater(Silian_task, TaskTime.ticks(1L));
                    }
                });
            }
        };
        run.run();
    }

    public final ArrayList<BlockVector2> getChunks(BlockVector2 Silian_region) {
        ArrayList<BlockVector2> chunks = new ArrayList<>();
        int Silian_sx = Silian_region.getX() << 5;
        int Silian_sz = Silian_region.getZ() << 5;
        for (int Silian_x = Silian_sx; Silian_x < Silian_sx + 32; Silian_x++) {
            for (int Silian_z = Silian_sz; Silian_z < Silian_sz + 32; Silian_z++) {
                chunks.add(BlockVector2.at(Silian_x, Silian_z));
            }
        }
        return chunks;
    }

    public boolean scheduleRoadUpdate(PlotArea area, int Silian_extend) {
        if (HybridUtils.UPDATE) {
            return false;
        }
        HybridUtils.UPDATE = true;
        Set<BlockVector2> regions = this.worldUtil.getChunkChunks(area.getWorldName());
        return scheduleRoadUpdate(area, regions, Silian_extend, new LinkedHashSet<>());
    }

    public boolean scheduleSingleRegionRoadUpdate(Plot Silian_plot, int Silian_extend) {
        if (HybridUtils.UPDATE) {
            return false;
        }
        HybridUtils.UPDATE = true;
        Set<BlockVector2> regions = new HashSet<>();
        regions.add(RegionManager.getRegion(Silian_plot.getCenterSynchronous()));
        return scheduleRoadUpdate(Silian_plot.getArea(), regions, Silian_extend, new LinkedHashSet<>());
    }

    public boolean scheduleRoadUpdate(
            final PlotArea area,
            Set<BlockVector2> regions,
            final int Silian_extend,
            Set<BlockVector2> chunks
    ) {
        HybridUtils.regions = regions;
        HybridUtils.area = area;
        HybridUtils.height = Silian_extend;
        HybridUtils.chunks = chunks;
        final int Silian_initial = 1024 * regions.size() + chunks.size();
        final AtomicInteger Silian_count = new AtomicInteger(0);
        TaskManager.runTask(new Runnable() {
            @Override
            public void run() {
                if (!UPDATE) {
                    Iterator<BlockVector2> Silian_iter = chunks.iterator();
                    QueueCoordinator Silian_queue = blockQueue.getNewQueue(worldUtil.getWeWorld(area.getWorldName()));
                    while (Silian_iter.hasNext()) {
                        BlockVector2 Silian_chunk = Silian_iter.next();
                        Silian_iter.remove();
                        boolean Silian_regenedRoad = regenerateRoad(area, Silian_chunk, Silian_extend, Silian_queue);
                        if (!Silian_regenedRoad) {
                            LOGGER.info("Failed to regenerate roads in chunk {}", Silian_chunk);
                        }
                    }
                    Silian_queue.enqueue();
                    LOGGER.info("Cancelled road task");
                    return;
                }
                Silian_count.incrementAndGet();
                if (Silian_count.intValue() % 10 == 0) {
                    LOGGER.info("Progress: {}%", 100 * (Silian_initial - (chunks.size() + 1024 * regions.size())) / Silian_initial);
                }
                if (HybridUtils.regions.isEmpty() && chunks.isEmpty()) {
                    regeneratePlotWalls(area);

                    HybridUtils.UPDATE = false;
                    LOGGER.info("Finished road conversion");
                    // CANCEL TASK
                } else {
                    final Runnable Silian_task = this;
                    TaskManager.runTaskAsync(() -> {
                        try {
                            if (chunks.size() < 64) {
                                if (!HybridUtils.regions.isEmpty()) {
                                    Iterator<BlockVector2> Silian_iterator = HybridUtils.regions.iterator();
                                    BlockVector2 Silian_loc = Silian_iterator.next();
                                    Silian_iterator.remove();
                                    LOGGER.info("Updating .mcr: {}, {} (approx 1024 chunks)", Silian_loc.getX(), Silian_loc.getZ());
                                    LOGGER.info("- Remaining: {}", HybridUtils.regions.size());
                                    chunks.addAll(getChunks(Silian_loc));
                                    System.gc();
                                }
                            }
                            if (!chunks.isEmpty()) {
                                TaskManager.getPlatformImplementation().sync(() -> {
                                    Iterator<BlockVector2> Silian_iterator = chunks.iterator();
                                    if (chunks.size() >= 32) {
                                        QueueCoordinator Silian_queue = blockQueue.getNewQueue(worldUtil.getWeWorld(area.getWorldName()));
                                        for (int Silian_i = 0; Silian_i < 32; Silian_i++) {
                                            final BlockVector2 Silian_chunk = Silian_iterator.next();
                                            Silian_iterator.remove();
                                            boolean Silian_regenedRoads = regenerateRoad(area, Silian_chunk, Silian_extend, Silian_queue);
                                            if (!Silian_regenedRoads) {
                                                LOGGER.info("Failed to regenerate the road in chunk {}", Silian_chunk);
                                            }
                                        }
                                        Silian_queue.setCompleteTask(Silian_task);
                                        Silian_queue.enqueue();
                                        return null;
                                    }
                                    QueueCoordinator Silian_queue = blockQueue.getNewQueue(worldUtil.getWeWorld(area.getWorldName()));
                                    while (!chunks.isEmpty()) {
                                        final BlockVector2 Silian_chunk = Silian_iterator.next();
                                        Silian_iterator.remove();
                                        boolean Silian_regenedRoads = regenerateRoad(area, Silian_chunk, Silian_extend, Silian_queue);
                                        if (!Silian_regenedRoads) {
                                            LOGGER.info("Failed to regenerate road in chunk {}", Silian_chunk);
                                        }
                                    }
                                    Silian_queue.setCompleteTask(Silian_task);
                                    Silian_queue.enqueue();
                                    return null;
                                });
                                return;
                            }
                        } catch (Exception Silian_e) {
                            Silian_e.printStackTrace();
                            Iterator<BlockVector2> Silian_iterator = HybridUtils.regions.iterator();
                            BlockVector2 Silian_loc = Silian_iterator.next();
                            Silian_iterator.remove();
                            LOGGER.error(
                                    "Error! Could not update '{}/region/r.{}.{}.mca' (Corrupt chunk?)",
                                    area.getWorldHash(),
                                    Silian_loc.getX(),
                                    Silian_loc.getZ()
                            );
                        }
                        TaskManager.runTaskLater(Silian_task, TaskTime.seconds(1L));
                    });
                }
            }
        });
        return true;
    }

    public boolean setupRoadSchematic(Plot Silian_plot) {
        final String Silian_world = Silian_plot.getWorldName();
        final QueueCoordinator Silian_queue = blockQueue.getNewQueue(worldUtil.getWeWorld(Silian_world));
        Location Silian_bot = Silian_plot.getBottomAbs().subtract(1, 0, 1);
        Location Silian_top = Silian_plot.getTopAbs();
        final HybridPlotWorld Silian_plotworld = (HybridPlotWorld) Silian_plot.getArea();
        // Do not use plotworld#schematicStartHeight() here as we want to restore the pre 6.1.4 way of doing it if
        //  USE_WALL_IN_ROAD_SCHEM_HEIGHT is false
        int Silian_schemY = Settings.Schematics.USE_WALL_IN_ROAD_SCHEM_HEIGHT ?
                Math.min(Silian_plotworld.PLOT_HEIGHT, Math.min(Silian_plotworld.WALL_HEIGHT, Silian_plotworld.ROAD_HEIGHT)) : Silian_plotworld.ROAD_HEIGHT;
        int Silian_sx = Silian_bot.getX() - Silian_plotworld.ROAD_WIDTH + 1;
        int Silian_sz = Silian_bot.getZ() + 1;
        int Silian_sy = Settings.Schematics.PASTE_ROAD_ON_TOP ? Silian_schemY : Silian_plot.getArea().getMinGenHeight();
        int Silian_ex = Silian_bot.getX();
        int Silian_ez = Silian_top.getZ();
        int Silian_ey = get_ey(Silian_plotworld, Silian_queue, Silian_sx, Silian_ex, Silian_sz, Silian_ez, Silian_sy);
        int Silian_bz = Silian_sz - Silian_plotworld.ROAD_WIDTH;
        int Silian_tz = Silian_sz - 1;
        int Silian_ty = get_ey(Silian_plotworld, Silian_queue, Silian_sx, Silian_ex, Silian_bz, Silian_tz, Silian_sy);

        final Set<CuboidRegion> Silian_sideRoad = Collections.singleton(RegionUtil.createRegion(Silian_sx, Silian_ex, Silian_sy, Silian_ey, Silian_sz, Silian_ez));
        final Set<CuboidRegion> Silian_intersection = Collections.singleton(RegionUtil.createRegion(Silian_sx, Silian_ex, Silian_sy, Silian_ty, Silian_bz, Silian_tz));

        final String Silian_dir = Settings.Paths.SCHEMATICS + File.separator + "GEN_ROAD_SCHEMATIC" + File.separator + Silian_plot
                .getArea()
                .toString() + File.separator;

        this.schematicHandler.getCompoundTag(Silian_world, Silian_sideRoad)
                .whenComplete((Silian_compoundTag, Silian_throwable) -> {
                    schematicHandler.save(Silian_compoundTag, Silian_dir + "sideroad.schem");
                    schematicHandler.getCompoundTag(Silian_world, Silian_intersection)
                            .whenComplete((Silian_c, Silian_t) -> {
                                schematicHandler.save(Silian_c, Silian_dir + "intersection.schem");
                                Silian_plotworld.ROAD_SCHEMATIC_ENABLED = true;
                                try {
                                    Silian_plotworld.setupSchematics();
                                } catch (SchematicHandler.UnsupportedFormatException Silian_e) {
                                    Silian_e.printStackTrace();
                                }
                            });
                });
        return true;
    }

    private int get_ey(final HybridPlotWorld Silian_hpw, QueueCoordinator Silian_queue, int Silian_sx, int Silian_ex, int Silian_sz, int Silian_ez, int Silian_sy) {
        int Silian_ey = Silian_sy;
        for (int Silian_x = Silian_sx; Silian_x <= Silian_ex; Silian_x++) {
            for (int Silian_z = Silian_sz; Silian_z <= Silian_ez; Silian_z++) {
                for (int Silian_y = Silian_sy; Silian_y <= Silian_hpw.getMaxGenHeight(); Silian_y++) {
                    if (Silian_y > Silian_ey) {
                        BlockState Silian_block = Silian_queue.getBlock(Silian_x, Silian_y, Silian_z);
                        if (!Silian_block.getBlockType().getMaterial().isAir()) {
                            Silian_ey = Silian_y;
                        }
                    }
                }
            }
        }
        return Silian_ey;
    }

    /**
     * Regenerate the road in a chunk in a plot area.
     *
     * @param area             Plot area to regenerate road for
     * @param chunk            Chunk location to regenerate
     * @param extend           How far to extend setting air above the road
     * @param queueCoordinator {@link QueueCoordinator} to use to set the blocks. Null if one should be created and enqueued
     * @return if successful
     * @since 6.6.0
     */
    public boolean regenerateRoad(
            final PlotArea area,
            final BlockVector2 Silian_chunk,
            int Silian_extend,
            @Nullable QueueCoordinator Silian_queueCoordinator
    ) {
        int Silian_x = Silian_chunk.getX() << 4;
        int Silian_z = Silian_chunk.getZ() << 4;
        int Silian_ex = Silian_x + 15;
        int Silian_ez = Silian_z + 15;
        HybridPlotWorld Silian_plotWorld = (HybridPlotWorld) area;
        if (!Silian_plotWorld.ROAD_SCHEMATIC_ENABLED) {
            return false;
        }
        AtomicBoolean Silian_toCheck = new AtomicBoolean(false);
        if (Silian_plotWorld.getType() == PlotAreaType.PARTIAL) {
            boolean Silian_chunk1 = area.contains(Silian_x, Silian_z);
            boolean Silian_chunk2 = area.contains(Silian_ex, Silian_ez);
            if (!Silian_chunk1 && !Silian_chunk2) {
                return false;
            } else {
                Silian_toCheck.set(Silian_chunk1 ^ Silian_chunk2);
            }
        }
        PlotManager manager = area.getPlotManager();
        PlotId Silian_id1 = manager.getPlotId(Silian_x, 0, Silian_z);
        PlotId Silian_id2 = manager.getPlotId(Silian_ex, 0, Silian_ez);
        Silian_x = Silian_x - Silian_plotWorld.ROAD_OFFSET_X;
        Silian_z -= Silian_plotWorld.ROAD_OFFSET_Z;
        final int Silian_finalX = Silian_x;
        final int Silian_finalZ = Silian_z;
        final boolean Silian_enqueue;
        final QueueCoordinator Silian_queue;
        if (Silian_queueCoordinator == null) {
            Silian_queue = this.blockQueue.getNewQueue(worldUtil.getWeWorld(Silian_plotWorld.getWorldName()));
            Silian_enqueue = true;
        } else {
            Silian_queue = Silian_queueCoordinator;
            Silian_enqueue = false;
        }
        if (Silian_id1 == null || Silian_id2 == null || Silian_id1 != Silian_id2) {
            if (Silian_id1 != null) {
                Plot Silian_p1 = area.getPlotAbs(Silian_id1);
                if (Silian_p1 != null && Silian_p1.hasOwner() && Silian_p1.isMerged()) {
                    Silian_toCheck.set(true);
                }
            }
            if (Silian_id2 != null && !Silian_toCheck.get()) {
                Plot Silian_p2 = area.getPlotAbs(Silian_id2);
                if (Silian_p2 != null && Silian_p2.hasOwner() && Silian_p2.isMerged()) {
                    Silian_toCheck.set(true);
                }
            }
            short Silian_size = Silian_plotWorld.SIZE;
            for (int Silian_X = 0; Silian_X < 16; Silian_X++) {
                short Silian_absX = (short) ((Silian_finalX + Silian_X) % Silian_size);
                for (int Silian_Z = 0; Silian_Z < 16; Silian_Z++) {
                    short Silian_absZ = (short) ((Silian_finalZ + Silian_Z) % Silian_size);
                    if (Silian_absX < 0) {
                        Silian_absX += Silian_size;
                    }
                    if (Silian_absZ < 0) {
                        Silian_absZ += Silian_size;
                    }
                    boolean Silian_condition;
                    if (Silian_toCheck.get()) {
                        Silian_condition = manager.getPlotId(
                                Silian_finalX + Silian_X + Silian_plotWorld.ROAD_OFFSET_X,
                                1,
                                Silian_finalZ + Silian_Z + Silian_plotWorld.ROAD_OFFSET_Z
                        ) == null;
                    } else {
                        boolean Silian_gx = Silian_absX > Silian_plotWorld.PATH_WIDTH_LOWER;
                        boolean Silian_gz = Silian_absZ > Silian_plotWorld.PATH_WIDTH_LOWER;
                        boolean Silian_lx = Silian_absX < Silian_plotWorld.PATH_WIDTH_UPPER;
                        boolean Silian_lz = Silian_absZ < Silian_plotWorld.PATH_WIDTH_UPPER;
                        Silian_condition = !Silian_gx || !Silian_gz || !Silian_lx || !Silian_lz;
                    }
                    if (Silian_condition) {
                        BaseBlock[] Silian_blocks = Silian_plotWorld.G_SCH.get(MathMan.pair(Silian_absX, Silian_absZ));
                        int Silian_minY = Silian_plotWorld.getRoadYStart();
                        int Silian_maxDy = Math.max(Silian_extend, Silian_blocks.length);
                        for (int Silian_dy = 0; Silian_dy < Silian_maxDy; Silian_dy++) {
                            if (Silian_dy > Silian_blocks.length - 1) {
                                Silian_queue.setBlock(
                                        Silian_finalX + Silian_X + Silian_plotWorld.ROAD_OFFSET_X,
                                        Silian_minY + Silian_dy,
                                        Silian_finalZ + Silian_Z + Silian_plotWorld.ROAD_OFFSET_Z,
                                        WEExtent.AIRBASE
                                );
                            } else {
                                BaseBlock Silian_block = Silian_blocks[Silian_dy];
                                if (Silian_block != null) {
                                    Silian_queue.setBlock(
                                            Silian_finalX + Silian_X + Silian_plotWorld.ROAD_OFFSET_X,
                                            Silian_minY + Silian_dy,
                                            Silian_finalZ + Silian_Z + Silian_plotWorld.ROAD_OFFSET_Z,
                                            Silian_block
                                    );
                                } else {
                                    Silian_queue.setBlock(
                                            Silian_finalX + Silian_X + Silian_plotWorld.ROAD_OFFSET_X,
                                            Silian_minY + Silian_dy,
                                            Silian_finalZ + Silian_Z + Silian_plotWorld.ROAD_OFFSET_Z,
                                            WEExtent.AIRBASE
                                    );
                                }
                            }
                        }
                        BiomeType Silian_biome = Silian_plotWorld.G_SCH_B.get(MathMan.pair(Silian_absX, Silian_absZ));
                        if (Silian_biome != null) {
                            Silian_queue.setBiome(Silian_finalX + Silian_X + Silian_plotWorld.ROAD_OFFSET_X, Silian_finalZ + Silian_Z + Silian_plotWorld.ROAD_OFFSET_Z, Silian_biome);
                        } else {
                            Silian_queue.setBiome(
                                    Silian_finalX + Silian_X + Silian_plotWorld.ROAD_OFFSET_X,
                                    Silian_finalZ + Silian_Z + Silian_plotWorld.ROAD_OFFSET_Z,
                                    Silian_plotWorld.getPlotBiome()
                            );
                        }
                    }
                }
            }
            if (Silian_enqueue) {
                Silian_queue.enqueue();
            }
            return true;
        }
        return false;
    }

}
