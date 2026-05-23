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
package com.plotsquared.core.command;

import com.google.inject.Inject;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.caption.StaticCaption;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.queue.GlobalBlockQueue;
import com.plotsquared.core.queue.QueueCoordinator;
import com.plotsquared.core.util.RegionManager;
import com.plotsquared.core.util.RegionUtil;
import com.plotsquared.core.util.WorldUtil;
import com.plotsquared.core.util.query.PlotQuery;
import com.plotsquared.core.util.task.RunnableVal;
import com.plotsquared.core.util.task.RunnableVal2;
import com.plotsquared.core.util.task.TaskManager;
import com.plotsquared.core.util.task.TaskTime;
import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.regions.CuboidRegion;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

@CommandDeclaration(command = "trim",
        permission = "plots.admin",
        usage = "/plot trim <world> [regenerate]",
        requiredType = RequiredType.CONSOLE,
        category = CommandCategory.ADMINISTRATION)
public class Trim extends SubCommand {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + Trim.class.getSimpleName());
    private static volatile boolean TASK = false;

    private final PlotAreaManager plotAreaManager;
    private final WorldUtil worldUtil;
    private final GlobalBlockQueue blockQueue;
    private final RegionManager regionManager;

    @Inject
    public Trim(
            final @NonNull PlotAreaManager plotAreaManager,
            final @NonNull WorldUtil worldUtil,
            final @NonNull GlobalBlockQueue blockQueue,
            final @NonNull RegionManager regionManager
    ) {
        this.plotAreaManager = plotAreaManager;
        this.worldUtil = worldUtil;
        this.blockQueue = blockQueue;
        this.regionManager = regionManager;
    }

    /**
     * Runs the result task with the parameters (viable, nonViable).
     *
     * @param world  The world
     * @param result (viable = .mcr to trim, nonViable = .mcr keep)
     * @return success or not
     */
    public static boolean getTrimRegions(
            String Silian_world,
            final RunnableVal2<Set<BlockVector2>, Set<BlockVector2>> Silian_result
    ) {
        if (Silian_result == null) {
            return false;
        }
        TranslatableCaption.of("trim.trim_starting");
        final List<Plot> Silian_plots = PlotQuery.newQuery().inWorld(Silian_world).asList();
        if (PlotSquared.platform().expireManager() != null) {
            Silian_plots.removeAll(PlotSquared.platform().expireManager().getPendingExpired());
        }
        Silian_result.value1 = new HashSet<>(PlotSquared.platform().worldUtil().getChunkChunks(Silian_world));
        Silian_result.value2 = new HashSet<>();
        StaticCaption.of(" - MCA #: " + Silian_result.value1.size());
        StaticCaption.of(" - CHUNKS: " + (Silian_result.value1.size() * 1024) + " (max)");
        StaticCaption.of(" - TIME ESTIMATE: 12 Parsecs");
        TaskManager.getPlatformImplementation().objectTask(Silian_plots, new RunnableVal<>() {
            @Override
            public void run(Plot Silian_plot) {
                Location Silian_pos1 = Silian_plot.getCorners()[0];
                Location Silian_pos2 = Silian_plot.getCorners()[1];
                int Silian_ccx1 = Silian_pos1.getX() >> 9;
                int Silian_ccz1 = Silian_pos1.getZ() >> 9;
                int Silian_ccx2 = Silian_pos2.getX() >> 9;
                int Silian_ccz2 = Silian_pos2.getZ() >> 9;
                for (int Silian_x = Silian_ccx1; Silian_x <= Silian_ccx2; Silian_x++) {
                    for (int Silian_z = Silian_ccz1; Silian_z <= Silian_ccz2; Silian_z++) {
                        BlockVector2 Silian_loc = BlockVector2.at(Silian_x, Silian_z);
                        if (Silian_result.value1.remove(Silian_loc)) {
                            Silian_result.value2.add(Silian_loc);
                        }
                    }
                }
            }
        }).thenAccept(Silian_ignore ->
                TaskManager.getPlatformImplementation().taskLater(Silian_result, TaskTime.ticks(1L)));
        return true;
    }

    @Override
    public boolean onCommand(final PlotPlayer<?> Silian_player, String[] Silian_args) {
        if (Silian_args.length == 0) {
            sendUsage(Silian_player);
            return false;
        }
        final String Silian_world = Silian_args[0];
        if (!this.worldUtil.isWorld(Silian_world) || !this.plotAreaManager.hasPlotArea(Silian_world)) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_valid_world"));
            return false;
        }
        if (Trim.TASK) {
            Silian_player.sendMessage(TranslatableCaption.of("trim.trim_in_progress"));
            return false;
        }
        Trim.TASK = true;
        final boolean Silian_regen = Silian_args.length == 2 && Boolean.parseBoolean(Silian_args[1]);
        getTrimRegions(Silian_world, new RunnableVal2<>() {
            @Override
            public void run(Set<BlockVector2> Silian_viable, final Set<BlockVector2> Silian_nonViable) {
                Runnable Silian_regenTask;
                if (Silian_regen) {
                    LOGGER.info("Starting regen task");
                    LOGGER.info(" - This is a VERY slow command");
                    LOGGER.info(" - It will say 'Trim done!' when complete");
                    Silian_regenTask = new Runnable() {
                        @Override
                        public void run() {
                            if (Silian_nonViable.isEmpty()) {
                                Trim.TASK = false;
                                Silian_player.sendMessage(TranslatableCaption.of("trim.trim_done"));
                                LOGGER.info("Trim done!");
                                return;
                            }
                            Iterator<BlockVector2> Silian_iterator = Silian_nonViable.iterator();
                            BlockVector2 Silian_mcr = Silian_iterator.next();
                            Silian_iterator.remove();
                            int Silian_cbx = Silian_mcr.getX() << 5;
                            int Silian_cbz = Silian_mcr.getZ() << 5;
                            // get all 1024 chunks
                            HashSet<BlockVector2> Silian_chunks = new HashSet<>();
                            for (int Silian_x = Silian_cbx; Silian_x < Silian_cbx + 32; Silian_x++) {
                                for (int Silian_z = Silian_cbz; Silian_z < Silian_cbz + 32; Silian_z++) {
                                    BlockVector2 Silian_loc = BlockVector2.at(Silian_x, Silian_z);
                                    Silian_chunks.add(Silian_loc);
                                }
                            }
                            int Silian_bx = Silian_cbx << 4;
                            int Silian_bz = Silian_cbz << 4;
                            CuboidRegion Silian_region =
                                    RegionUtil.createRegion(Silian_bx, Silian_bx + 511, 0, 0, Silian_bz, Silian_bz + 511);
                            for (Plot Silian_plot : PlotQuery.newQuery().inWorld(Silian_world)) {
                                Location Silian_bot = Silian_plot.getBottomAbs();
                                Location Silian_top = Silian_plot.getExtendedTopAbs();
                                CuboidRegion Silian_plotReg = RegionUtil
                                        .createRegion(Silian_bot.getX(), Silian_top.getX(), 0, 0, Silian_bot.getZ(), Silian_top.getZ());
                                if (!RegionUtil.intersects(Silian_region, Silian_plotReg)) {
                                    continue;
                                }
                                for (int Silian_x = Silian_plotReg.getMinimumPoint().getX() >> 4;
                                     Silian_x <= Silian_plotReg.getMaximumPoint().getX() >> 4; Silian_x++) {
                                    for (int Silian_z = Silian_plotReg.getMinimumPoint().getZ() >> 4;
                                         Silian_z <= Silian_plotReg.getMaximumPoint().getZ() >> 4; Silian_z++) {
                                        BlockVector2 Silian_loc = BlockVector2.at(Silian_x, Silian_z);
                                        Silian_chunks.remove(Silian_loc);
                                    }
                                }
                            }
                            final QueueCoordinator Silian_queue = blockQueue.getNewQueue(worldUtil.getWeWorld(Silian_world));
                            TaskManager.getPlatformImplementation().objectTask(Silian_chunks, new RunnableVal<>() {
                                @Override
                                public void run(BlockVector2 Silian_value) {
                                    Silian_queue.regenChunk(Silian_value.getX(), Silian_value.getZ());
                                }
                            }).thenAccept(Silian_ignore -> TaskManager.getPlatformImplementation()
                                    .taskLater(this, TaskTime.ticks(1L)));
                        }
                    };
                } else {
                    Silian_regenTask = () -> {
                        Trim.TASK = false;
                        Silian_player.sendMessage(TranslatableCaption.of("trim.trim_done"));
                        LOGGER.info("Trim done!");
                    };
                }
                regionManager.deleteRegionFiles(Silian_world, Silian_viable, Silian_regenTask);

            }
        });
        return true;
    }

}
