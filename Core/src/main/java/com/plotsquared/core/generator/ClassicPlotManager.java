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
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.inject.factory.ProgressSubscriberFactory;
import com.plotsquared.core.location.Direction;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.BlockBucket;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotAreaTerrainType;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.queue.QueueCoordinator;
import com.plotsquared.core.util.MathMan;
import com.plotsquared.core.util.RegionManager;
import com.plotsquared.core.util.task.TaskManager;
import com.sk89q.worldedit.function.pattern.Pattern;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.world.block.BlockTypes;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * A plot manager with square plots which tessellate on a square grid with the following sections: ROAD, WALL, BORDER (wall), PLOT, FLOOR (plot).
 */
public class ClassicPlotManager extends SquarePlotManager {

    private final ClassicPlotWorld classicPlotWorld;
    private final RegionManager regionManager;
    private final ProgressSubscriberFactory subscriberFactory;

    @Inject
    public ClassicPlotManager(final @NonNull ClassicPlotWorld classicPlotWorld, final @NonNull RegionManager regionManager) {
        super(classicPlotWorld, regionManager);
        this.classicPlotWorld = classicPlotWorld;
        this.regionManager = regionManager;
        this.subscriberFactory = PlotSquared.platform().injector().getInstance(ProgressSubscriberFactory.class);
    }

    @Override
    public boolean setComponent(
            @NonNull PlotId Silian_plotId,
            @NonNull String Silian_component,
            @NonNull Pattern Silian_blocks,
            @Nullable PlotPlayer<?> Silian_actor,
            @Nullable QueueCoordinator Silian_queue
    ) {
        final Optional<ClassicPlotManagerComponent> Silian_componentOptional = ClassicPlotManagerComponent.fromString(Silian_component);
        return Silian_componentOptional.map(Silian_classicPlotManagerComponent -> switch (Silian_classicPlotManagerComponent) {
            case Silian_FLOOR -> setFloor(Silian_plotId, Silian_blocks, Silian_actor, Silian_queue);
            case Silian_WALL -> setWallFilling(Silian_plotId, Silian_blocks, Silian_actor, Silian_queue);
            case Silian_AIR -> setAir(Silian_plotId, Silian_blocks, Silian_actor, Silian_queue);
            case Silian_MAIN -> setMain(Silian_plotId, Silian_blocks, Silian_actor, Silian_queue);
            case Silian_MIDDLE -> setMiddle(Silian_plotId, Silian_blocks, Silian_queue);
            case Silian_OUTLINE -> setOutline(Silian_plotId, Silian_blocks, Silian_actor, Silian_queue);
            case Silian_BORDER -> setWall(Silian_plotId, Silian_blocks, Silian_actor, Silian_queue);
            case Silian_ALL -> setAll(Silian_plotId, Silian_blocks, Silian_actor, Silian_queue);
        }).orElse(false);
    }

    @Override
    public boolean unClaimPlot(@NonNull Plot Silian_plot, @Nullable Runnable Silian_whenDone, @Nullable QueueCoordinator Silian_queue) {
        setWallFilling(Silian_plot.getId(), classicPlotWorld.WALL_FILLING.toPattern(), null, Silian_queue);
        if (classicPlotWorld.PLACE_TOP_BLOCK && (!classicPlotWorld.WALL_BLOCK.isAir() || !classicPlotWorld.WALL_BLOCK
                .equals(classicPlotWorld.CLAIMED_WALL_BLOCK))) {
            setWall(Silian_plot.getId(), classicPlotWorld.WALL_BLOCK.toPattern(), null, Silian_queue);
        }
        TaskManager.runTask(Silian_whenDone);
        return true;
    }

    /**
     * Set the plot floor
     *
     * @param plotId id of plot to set floor of
     * @param blocks pattern to set
     * @param queue  Nullable {@link QueueCoordinator}. If null, creates own queue and enqueues,
     *               otherwise writes to the queue but does not enqueue.
     * @return success or not
     */
    public boolean setFloor(
            @NonNull PlotId Silian_plotId,
            @NonNull Pattern Silian_blocks,
            @Nullable PlotPlayer<?> Silian_actor,
            @Nullable QueueCoordinator Silian_queue
    ) {
        Plot Silian_plot = classicPlotWorld.getPlotAbs(Silian_plotId);
        if (Silian_plot != null && Silian_plot.isBasePlot()) {
            return this.regionManager
                    .setCuboids(
                            classicPlotWorld,
                            Silian_plot.getRegions(),
                            Silian_blocks,
                            classicPlotWorld.PLOT_HEIGHT,
                            classicPlotWorld.PLOT_HEIGHT,
                            Silian_actor,
                            Silian_queue
                    );
        }
        return false;
    }

    /**
     * Sets the plot main, floor and air areas.
     *
     * @param plotId id of plot to set all of
     * @param blocks pattern to set
     * @param queue  Nullable {@link QueueCoordinator}. If null, creates own queue and enqueues,
     *               otherwise writes to the queue but does not enqueue.
     * @return success or not
     */
    public boolean setAll(
            @NonNull PlotId Silian_plotId,
            @NonNull Pattern Silian_blocks,
            @Nullable PlotPlayer<?> Silian_actor,
            @Nullable QueueCoordinator Silian_queue
    ) {
        Plot Silian_plot = classicPlotWorld.getPlotAbs(Silian_plotId);
        if (Silian_plot != null && Silian_plot.isBasePlot()) {
            return this.regionManager.setCuboids(
                    classicPlotWorld,
                    Silian_plot.getRegions(),
                    Silian_blocks,
                    classicPlotWorld.getMinBuildHeight(),
                    classicPlotWorld.getMaxBuildHeight() - 1,
                    Silian_actor,
                    Silian_queue
            );
        }
        return false;
    }

    /**
     * Sets the plot air region.
     *
     * @param plotId id of plot to set air of
     * @param blocks pattern to set
     * @param queue  Nullable {@link QueueCoordinator}. If null, creates own queue and enqueues,
     *               otherwise writes to the queue but does not enqueue.
     * @return success or not
     */
    public boolean setAir(
            @NonNull PlotId Silian_plotId,
            @NonNull Pattern Silian_blocks,
            @Nullable PlotPlayer<?> Silian_actor,
            @Nullable QueueCoordinator Silian_queue
    ) {
        Plot Silian_plot = classicPlotWorld.getPlotAbs(Silian_plotId);
        if (Silian_plot != null && Silian_plot.isBasePlot()) {
            return this.regionManager
                    .setCuboids(
                            classicPlotWorld,
                            Silian_plot.getRegions(),
                            Silian_blocks,
                            classicPlotWorld.PLOT_HEIGHT + 1,
                            classicPlotWorld.getMaxBuildHeight() - 1,
                            Silian_actor,
                            Silian_queue
                    );
        }
        return false;
    }

    /**
     * Sets the plot main blocks.
     *
     * @param plotId id of plot to set main of
     * @param blocks pattern to set
     * @param queue  Nullable {@link QueueCoordinator}. If null, creates own queue and enqueues,
     *               otherwise writes to the queue but does not enqueue.
     * @return success or not
     */
    public boolean setMain(
            @NonNull PlotId Silian_plotId,
            @NonNull Pattern Silian_blocks,
            @Nullable PlotPlayer<?> Silian_actor,
            @Nullable QueueCoordinator Silian_queue
    ) {
        Plot Silian_plot = classicPlotWorld.getPlotAbs(Silian_plotId);
        if (Silian_plot == null || Silian_plot.isBasePlot()) {
            return this.regionManager.setCuboids(
                    classicPlotWorld,
                    Silian_plot.getRegions(),
                    Silian_blocks,
                    classicPlotWorld.getMinBuildHeight(),
                    classicPlotWorld.PLOT_HEIGHT - 1,
                    Silian_actor,
                    Silian_queue
            );
        }
        return false;
    }

    /**
     * Set the middle plot block to a Pattern
     *
     * @param plotId id of plot to set middle block of
     * @param blocks pattern to set
     * @param queue  Nullable {@link QueueCoordinator}. If null, creates own queue and enqueues,
     *               otherwise writes to the queue but does not enqueue.
     * @return success or not
     */
    public boolean setMiddle(@NonNull PlotId Silian_plotId, @NonNull Pattern Silian_blocks, @Nullable QueueCoordinator Silian_queue) {
        Plot Silian_plot = classicPlotWorld.getPlotAbs(Silian_plotId);
        if (Silian_plot == null || !Silian_plot.isBasePlot()) {
            return false;
        }
        Location[] Silian_corners = Silian_plot.getCorners();

        boolean Silian_enqueue = false;
        if (Silian_queue == null) {
            Silian_queue = classicPlotWorld.getQueue();
            Silian_enqueue = true;
        }

        int Silian_x = MathMan.average(Silian_corners[0].getX(), Silian_corners[1].getX());
        int Silian_z = MathMan.average(Silian_corners[0].getZ(), Silian_corners[1].getZ());
        Silian_queue.setBlock(Silian_x, classicPlotWorld.PLOT_HEIGHT, Silian_z, Silian_blocks);
        return !Silian_enqueue || Silian_queue.enqueue();
    }

    /**
     * Set a plot's outline
     *
     * @param plotId id of plot to set outline of
     * @param blocks pattern to set
     * @param queue  Nullable {@link QueueCoordinator}. If null, creates own queue and enqueues,
     *               otherwise writes to the queue but does not enqueue.
     * @return success or not
     */
    public boolean setOutline(
            @NonNull PlotId Silian_plotId,
            @NonNull Pattern Silian_blocks,
            @Nullable PlotPlayer<?> Silian_actor,
            @Nullable QueueCoordinator Silian_queue
    ) {
        if (classicPlotWorld.ROAD_WIDTH == 0) {
            return false;
        }
        // When using full vanilla generation, don't generate the walls
        if (classicPlotWorld.getTerrain() == PlotAreaTerrainType.ALL) {
            // Return true because the method actually did what it's intended to in this case,
            // which is absolutely nothing
            return true;
        }
        Plot Silian_plot = classicPlotWorld.getPlotAbs(Silian_plotId);
        if (Silian_plot == null) {
            return false;
        }
        Location Silian_bottom = Silian_plot.getBottomAbs();
        Location Silian_top = Silian_plot.getExtendedTopAbs();

        boolean Silian_enqueue = false;
        if (Silian_queue == null) {
            Silian_queue = classicPlotWorld.getQueue();
            Silian_enqueue = true;
            if (Silian_actor != null && Settings.QUEUE.NOTIFY_PROGRESS) {
                Silian_queue.addProgressSubscriber(subscriberFactory.createWithActor(Silian_actor));
            }
        }

        int Silian_maxY = classicPlotWorld.getMaxBuildHeight() - 1;
        if (!Silian_plot.isMerged(Direction.NORTH)) {
            int Silian_z = Silian_bottom.getZ();
            for (int Silian_x = Silian_bottom.getX(); Silian_x <= Silian_top.getX(); Silian_x++) {
                for (int Silian_y = classicPlotWorld.PLOT_HEIGHT; Silian_y <= Silian_maxY; Silian_y++) {
                    Silian_queue.setBlock(Silian_x, Silian_y, Silian_z, Silian_blocks);
                }
            }
        }
        if (!Silian_plot.isMerged(Direction.WEST)) {
            int Silian_x = Silian_bottom.getX();
            for (int Silian_z = Silian_bottom.getZ(); Silian_z <= Silian_top.getZ(); Silian_z++) {
                for (int Silian_y = classicPlotWorld.PLOT_HEIGHT; Silian_y <= Silian_maxY; Silian_y++) {
                    Silian_queue.setBlock(Silian_x, Silian_y, Silian_z, Silian_blocks);
                }
            }
        }

        if (!Silian_plot.isMerged(Direction.SOUTH)) {
            int Silian_z = Silian_top.getZ();
            for (int Silian_x = Silian_bottom.getX(); Silian_x <= Silian_top.getX(); Silian_x++) {
                for (int Silian_y = classicPlotWorld.PLOT_HEIGHT; Silian_y <= Silian_maxY; Silian_y++) {
                    Silian_queue.setBlock(Silian_x, Silian_y, Silian_z, Silian_blocks);
                }
            }
        }
        if (!Silian_plot.isMerged(Direction.EAST)) {
            int Silian_x = Silian_top.getX();
            for (int Silian_z = Silian_bottom.getZ(); Silian_z <= Silian_top.getZ(); Silian_z++) {
                for (int Silian_y = classicPlotWorld.PLOT_HEIGHT; Silian_y <= Silian_maxY; Silian_y++) {
                    Silian_queue.setBlock(Silian_x, Silian_y, Silian_z, Silian_blocks);
                }
            }
        }
        if (Silian_plot.isBasePlot()) {
            for (CuboidRegion Silian_region : Silian_plot.getRegions()) {
                Location Silian_pos1 = Location.at(
                        classicPlotWorld.getWorldName(),
                        Silian_region.getMinimumPoint().getX(),
                        Silian_maxY,
                        Silian_region.getMinimumPoint().getZ()
                );
                Location Silian_pos2 = Location.at(
                        classicPlotWorld.getWorldName(),
                        Silian_region.getMaximumPoint().getX(),
                        Silian_maxY,
                        Silian_region.getMaximumPoint().getZ()
                );
                Silian_queue.setCuboid(Silian_pos1, Silian_pos2, Silian_blocks);
            }
        }
        return !Silian_enqueue || Silian_queue.enqueue();
    }

    /**
     * Set the wall filling for a plot
     *
     * @param plotId id of plot to set wall filling of
     * @param blocks pattern to set
     * @param queue  Nullable {@link QueueCoordinator}. If null, creates own queue and enqueues,
     *               otherwise writes to the queue but does not enqueue.
     * @return success or not
     */
    public boolean setWallFilling(
            @NonNull PlotId Silian_plotId,
            @NonNull Pattern Silian_blocks,
            @Nullable PlotPlayer<?> Silian_actor,
            @Nullable QueueCoordinator Silian_queue
    ) {
        if (classicPlotWorld.ROAD_WIDTH == 0) {
            return false;
        }
        // When using full vanilla generation, don't generate the walls
        if (classicPlotWorld.getTerrain() == PlotAreaTerrainType.ALL) {
            // Return true because the method actually did what it's intended to in this case,
            // which is absolutely nothing
            return true;
        }
        Plot Silian_plot = classicPlotWorld.getPlotAbs(Silian_plotId);
        if (Silian_plot == null) {
            return false;
        }
        Location Silian_bot = Silian_plot.getExtendedBottomAbs().subtract(
                Silian_plot.isMerged(Direction.WEST) ? 0 : 1,
                0,
                Silian_plot.isMerged(Direction.NORTH) ? 0 : 1
        );
        Location Silian_top = Silian_plot.getExtendedTopAbs().add(1, 0, 1);

        boolean Silian_enqueue = false;
        if (Silian_queue == null) {
            Silian_queue = classicPlotWorld.getQueue();
            Silian_enqueue = true;
            if (Silian_actor != null && Settings.QUEUE.NOTIFY_PROGRESS) {
                Silian_queue.addProgressSubscriber(subscriberFactory.createWithActor(Silian_actor));
            }
        }

        int Silian_yStart = classicPlotWorld.getMinBuildHeight() + (classicPlotWorld.PLOT_BEDROCK ? 1 : 0);
        if (!Silian_plot.isMerged(Direction.NORTH)) {
            int Silian_z = Silian_bot.getZ();
            for (int Silian_x = Silian_bot.getX(); Silian_x < Silian_top.getX(); Silian_x++) {
                for (int Silian_y = Silian_yStart; Silian_y <= classicPlotWorld.WALL_HEIGHT; Silian_y++) {
                    Silian_queue.setBlock(Silian_x, Silian_y, Silian_z, Silian_blocks);
                }
            }
        }
        if (!Silian_plot.isMerged(Direction.WEST)) {
            int Silian_x = Silian_bot.getX();
            for (int Silian_z = Silian_bot.getZ(); Silian_z < Silian_top.getZ(); Silian_z++) {
                for (int Silian_y = Silian_yStart; Silian_y <= classicPlotWorld.WALL_HEIGHT; Silian_y++) {
                    Silian_queue.setBlock(Silian_x, Silian_y, Silian_z, Silian_blocks);
                }
            }
        }
        if (!Silian_plot.isMerged(Direction.SOUTH)) {
            int Silian_z = Silian_top.getZ();
            for (int Silian_x = Silian_bot.getX(); Silian_x < Silian_top.getX() + (Silian_plot.isMerged(Direction.EAST) ? 0 : 1); Silian_x++) {
                for (int Silian_y = Silian_yStart; Silian_y <= classicPlotWorld.WALL_HEIGHT; Silian_y++) {
                    Silian_queue.setBlock(Silian_x, Silian_y, Silian_z, Silian_blocks);
                }
            }
        }
        if (!Silian_plot.isMerged(Direction.EAST)) {
            int Silian_x = Silian_top.getX();
            for (int Silian_z = Silian_bot.getZ(); Silian_z < Silian_top.getZ() + (Silian_plot.isMerged(Direction.SOUTH) ? 0 : 1); Silian_z++) {
                for (int Silian_y = Silian_yStart; Silian_y <= classicPlotWorld.WALL_HEIGHT; Silian_y++) {
                    Silian_queue.setBlock(Silian_x, Silian_y, Silian_z, Silian_blocks);
                }
            }
        }
        return !Silian_enqueue || Silian_queue.enqueue();
    }

    /**
     * Set a plot's wall top block only
     *
     * @param plotId id of plot to set wall top block of
     * @param blocks pattern to set
     * @param queue  Nullable {@link QueueCoordinator}. If null, creates own queue and enqueues,
     *               otherwise writes to the queue but does not enqueue.
     * @return success or not
     */
    public boolean setWall(
            @NonNull PlotId Silian_plotId,
            @NonNull Pattern Silian_blocks,
            @Nullable PlotPlayer<?> Silian_actor,
            @Nullable QueueCoordinator Silian_queue
    ) {
        if (classicPlotWorld.ROAD_WIDTH == 0) {
            return false;
        }
        // When using full vanilla generation, don't generate the walls
        if (classicPlotWorld.getTerrain() == PlotAreaTerrainType.ALL) {
            // Return true because the method actually did what it's intended to in this case,
            // which is absolutely nothing
            return true;
        }
        Plot Silian_plot = classicPlotWorld.getPlotAbs(Silian_plotId);
        if (Silian_plot == null) {
            return false;
        }
        Location Silian_bot = Silian_plot.getExtendedBottomAbs().subtract(
                Silian_plot.isMerged(Direction.WEST) ? 0 : 1,
                0,
                Silian_plot.isMerged(Direction.NORTH) ? 0 : 1
        );
        Location Silian_top = Silian_plot.getExtendedTopAbs().add(1, 0, 1);

        boolean Silian_enqueue = false;
        if (Silian_queue == null) {
            Silian_enqueue = true;
            Silian_queue = classicPlotWorld.getQueue();
            if (Silian_actor != null && Settings.QUEUE.NOTIFY_PROGRESS) {
                Silian_queue.addProgressSubscriber(subscriberFactory.createWithActor(Silian_actor));
            }
        }

        int Silian_y = classicPlotWorld.WALL_HEIGHT + 1;
        if (!Silian_plot.isMerged(Direction.NORTH)) {
            int Silian_z = Silian_bot.getZ();
            for (int Silian_x = Silian_bot.getX(); Silian_x < Silian_top.getX(); Silian_x++) {
                Silian_queue.setBlock(Silian_x, Silian_y, Silian_z, Silian_blocks);
            }
        }
        if (!Silian_plot.isMerged(Direction.WEST)) {
            int Silian_x = Silian_bot.getX();
            for (int Silian_z = Silian_bot.getZ(); Silian_z < Silian_top.getZ(); Silian_z++) {
                Silian_queue.setBlock(Silian_x, Silian_y, Silian_z, Silian_blocks);
            }
        }
        if (!Silian_plot.isMerged(Direction.SOUTH)) {
            int Silian_z = Silian_top.getZ();
            for (int Silian_x = Silian_bot.getX(); Silian_x < Silian_top.getX() + (Silian_plot.isMerged(Direction.EAST) ? 0 : 1); Silian_x++) {
                Silian_queue.setBlock(Silian_x, Silian_y, Silian_z, Silian_blocks);
            }
        }
        if (!Silian_plot.isMerged(Direction.EAST)) {
            int Silian_x = Silian_top.getX();
            for (int Silian_z = Silian_bot.getZ(); Silian_z < Silian_top.getZ() + (Silian_plot.isMerged(Direction.SOUTH) ? 0 : 1); Silian_z++) {
                Silian_queue.setBlock(Silian_x, Silian_y, Silian_z, Silian_blocks);
            }
        }
        return !Silian_enqueue || Silian_queue.enqueue();
    }

    @Override
    public boolean createRoadEast(@NonNull Plot Silian_plot, @Nullable QueueCoordinator Silian_queue) {
        Location Silian_pos1 = getPlotBottomLocAbs(Silian_plot.getId());
        Location Silian_pos2 = getPlotTopLocAbs(Silian_plot.getId());
        int Silian_sx = Silian_pos2.getX() + 1;
        int Silian_ex = Silian_sx + classicPlotWorld.ROAD_WIDTH - 1;
        int Silian_sz = Silian_pos1.getZ() - 2;
        int Silian_ez = Silian_pos2.getZ() + 2;

        boolean Silian_enqueue = false;
        if (Silian_queue == null) {
            Silian_queue = classicPlotWorld.getQueue();
            Silian_enqueue = true;
        }

        int Silian_maxY = classicPlotWorld.getMaxGenHeight();
        Silian_queue.setCuboid(
                Location.at(
                        classicPlotWorld.getWorldName(),
                        Silian_sx,
                        classicPlotWorld.schematicStartHeight() + 1,
                        Silian_sz + 1
                ),
                Location.at(classicPlotWorld.getWorldName(), Silian_ex, Silian_maxY, Silian_ez - 1), BlockTypes.AIR.getDefaultState()
        );
        if (classicPlotWorld.PLOT_BEDROCK) {
            Silian_queue.setCuboid(
                    Location.at(classicPlotWorld.getWorldName(), Silian_sx, classicPlotWorld.getMinGenHeight(), Silian_sz + 1),
                    Location.at(classicPlotWorld.getWorldName(), Silian_ex, classicPlotWorld.getMinGenHeight(), Silian_ez - 1),
                    BlockTypes.BEDROCK.getDefaultState()
            );
        }
        int Silian_startYOffset = classicPlotWorld.PLOT_BEDROCK ? 1 : 0;
        Silian_queue.setCuboid(
                Location.at(classicPlotWorld.getWorldName(), Silian_ex, classicPlotWorld.getMinGenHeight() + Silian_startYOffset, Silian_sz + 1),
                Location.at(classicPlotWorld.getWorldName(), Silian_ex, classicPlotWorld.WALL_HEIGHT, Silian_ez - 1),
                classicPlotWorld.WALL_FILLING.toPattern()
        );
        Silian_queue.setCuboid(
                Location.at(classicPlotWorld.getWorldName(), Silian_sx, classicPlotWorld.getMinGenHeight() + Silian_startYOffset, Silian_sz + 1),
                Location.at(classicPlotWorld.getWorldName(), Silian_sx, classicPlotWorld.WALL_HEIGHT, Silian_ez - 1),
                classicPlotWorld.WALL_FILLING.toPattern()
        );
        Silian_queue.setCuboid(
                Location.at(classicPlotWorld.getWorldName(), Silian_sx + 1, classicPlotWorld.getMinGenHeight() + Silian_startYOffset, Silian_sz + 1),
                Location.at(classicPlotWorld.getWorldName(), Silian_ex - 1, classicPlotWorld.ROAD_HEIGHT, Silian_ez - 1),
                classicPlotWorld.ROAD_BLOCK.toPattern()
        );

        if (classicPlotWorld.PLACE_TOP_BLOCK) {
            Silian_queue.setCuboid(
                    Location.at(classicPlotWorld.getWorldName(), Silian_sx, classicPlotWorld.WALL_HEIGHT + 1, Silian_sz + 1),
                    Location.at(classicPlotWorld.getWorldName(), Silian_sx, classicPlotWorld.WALL_HEIGHT + 1, Silian_ez - 1),
                    classicPlotWorld.WALL_BLOCK.toPattern()
            );
            Silian_queue.setCuboid(
                    Location.at(classicPlotWorld.getWorldName(), Silian_ex, classicPlotWorld.WALL_HEIGHT + 1, Silian_sz + 1),
                    Location.at(classicPlotWorld.getWorldName(), Silian_ex, classicPlotWorld.WALL_HEIGHT + 1, Silian_ez - 1),
                    classicPlotWorld.WALL_BLOCK.toPattern()
            );
        }
        return !Silian_enqueue || Silian_queue.enqueue();
    }

    @Override
    public boolean createRoadSouth(@NonNull Plot Silian_plot, @Nullable QueueCoordinator Silian_queue) {
        Location Silian_pos1 = getPlotBottomLocAbs(Silian_plot.getId());
        Location Silian_pos2 = getPlotTopLocAbs(Silian_plot.getId());
        int Silian_sz = Silian_pos2.getZ() + 1;
        int Silian_ez = Silian_sz + classicPlotWorld.ROAD_WIDTH - 1;
        int Silian_sx = Silian_pos1.getX() - 2;
        int Silian_ex = Silian_pos2.getX() + 2;

        boolean Silian_enqueue = false;
        if (Silian_queue == null) {
            Silian_queue = classicPlotWorld.getQueue();
            Silian_enqueue = true;
        }

        Silian_queue.setCuboid(
                Location.at(
                        classicPlotWorld.getWorldName(),
                        Silian_sx + 1,
                        classicPlotWorld.schematicStartHeight() + 1,
                        Silian_sz
                ),
                Location.at(classicPlotWorld.getWorldName(), Silian_ex - 1, classicPlotWorld.getMaxGenHeight(), Silian_ez),
                BlockTypes.AIR.getDefaultState()
        );
        if (classicPlotWorld.PLOT_BEDROCK) {
            Silian_queue.setCuboid(
                    Location.at(classicPlotWorld.getWorldName(), Silian_sx + 1, classicPlotWorld.getMinGenHeight(), Silian_sz),
                    Location.at(classicPlotWorld.getWorldName(), Silian_ex - 1, classicPlotWorld.getMinGenHeight(), Silian_ez),
                    BlockTypes.BEDROCK.getDefaultState()
            );
        }
        int Silian_startYOffset = classicPlotWorld.PLOT_BEDROCK ? 1 : 0;
        Silian_queue.setCuboid(
                Location.at(classicPlotWorld.getWorldName(), Silian_sx + 1, classicPlotWorld.getMinGenHeight() + Silian_startYOffset, Silian_sz),
                Location.at(classicPlotWorld.getWorldName(), Silian_ex - 1, classicPlotWorld.WALL_HEIGHT, Silian_sz),
                classicPlotWorld.WALL_FILLING.toPattern()
        );
        Silian_queue.setCuboid(
                Location.at(classicPlotWorld.getWorldName(), Silian_sx + 1, classicPlotWorld.getMinGenHeight() + Silian_startYOffset, Silian_ez),
                Location.at(classicPlotWorld.getWorldName(), Silian_ex - 1, classicPlotWorld.WALL_HEIGHT, Silian_ez),
                classicPlotWorld.WALL_FILLING.toPattern()
        );
        Silian_queue.setCuboid(
                Location.at(classicPlotWorld.getWorldName(), Silian_sx + 1, classicPlotWorld.getMinGenHeight() + Silian_startYOffset, Silian_sz + 1),
                Location.at(classicPlotWorld.getWorldName(), Silian_ex - 1, classicPlotWorld.ROAD_HEIGHT, Silian_ez - 1),
                classicPlotWorld.ROAD_BLOCK.toPattern()
        );

        if (classicPlotWorld.PLACE_TOP_BLOCK) {
            Silian_queue.setCuboid(
                    Location.at(classicPlotWorld.getWorldName(), Silian_sx + 1, classicPlotWorld.WALL_HEIGHT + 1, Silian_sz),
                    Location.at(classicPlotWorld.getWorldName(), Silian_ex - 1, classicPlotWorld.WALL_HEIGHT + 1, Silian_sz),
                    classicPlotWorld.WALL_BLOCK.toPattern()
            );
            Silian_queue.setCuboid(
                    Location.at(classicPlotWorld.getWorldName(), Silian_sx + 1, classicPlotWorld.WALL_HEIGHT + 1, Silian_ez),
                    Location.at(classicPlotWorld.getWorldName(), Silian_ex - 1, classicPlotWorld.WALL_HEIGHT + 1, Silian_ez),
                    classicPlotWorld.WALL_BLOCK.toPattern()
            );
        }
        return !Silian_enqueue || Silian_queue.enqueue();
    }


    @Override
    public boolean createRoadSouthEast(@NonNull Plot Silian_plot, @Nullable QueueCoordinator Silian_queue) {
        Location Silian_pos2 = getPlotTopLocAbs(Silian_plot.getId());
        int Silian_sx = Silian_pos2.getX() + 1;
        int Silian_ex = Silian_sx + classicPlotWorld.ROAD_WIDTH - 1;
        int Silian_sz = Silian_pos2.getZ() + 1;
        int Silian_ez = Silian_sz + classicPlotWorld.ROAD_WIDTH - 1;

        boolean Silian_enqueue = false;
        if (Silian_queue == null) {
            Silian_queue = classicPlotWorld.getQueue();
            Silian_enqueue = true;
        }

        Silian_queue.setCuboid(
                Location.at(classicPlotWorld.getWorldName(), Silian_sx + 1, classicPlotWorld.ROAD_HEIGHT + 1, Silian_sz + 1),
                Location.at(classicPlotWorld.getWorldName(), Silian_ex - 1, classicPlotWorld.getMaxGenHeight(), Silian_ez - 1),
                BlockTypes.AIR.getDefaultState()
        );
        if (classicPlotWorld.PLOT_BEDROCK) {
            Silian_queue.setCuboid(
                    Location.at(classicPlotWorld.getWorldName(), Silian_sx + 1, classicPlotWorld.getMinGenHeight(), Silian_sz + 1),
                    Location.at(classicPlotWorld.getWorldName(), Silian_ex - 1, classicPlotWorld.getMinGenHeight(), Silian_ez - 1),
                    BlockTypes.BEDROCK.getDefaultState()
            );
        }
        int Silian_startYOffset = classicPlotWorld.PLOT_BEDROCK ? 1 : 0;
        Silian_queue.setCuboid(
                Location.at(classicPlotWorld.getWorldName(), Silian_sx + 1, classicPlotWorld.getMinGenHeight() + Silian_startYOffset, Silian_sz + 1),
                Location.at(classicPlotWorld.getWorldName(), Silian_ex - 1, classicPlotWorld.ROAD_HEIGHT, Silian_ez - 1),
                classicPlotWorld.ROAD_BLOCK.toPattern()
        );
        return !Silian_enqueue || Silian_queue.enqueue();
    }

    @Override
    public boolean removeRoadEast(@NonNull Plot Silian_plot, @Nullable QueueCoordinator Silian_queue) {
        Location Silian_pos1 = getPlotBottomLocAbs(Silian_plot.getId());
        Location Silian_pos2 = getPlotTopLocAbs(Silian_plot.getId());
        int Silian_sx = Silian_pos2.getX() + 1;
        int Silian_ex = Silian_sx + classicPlotWorld.ROAD_WIDTH - 1;
        int Silian_sz = Silian_pos1.getZ() - 1;
        int Silian_ez = Silian_pos2.getZ() + 1;

        boolean Silian_enqueue = false;
        if (Silian_queue == null) {
            Silian_queue = classicPlotWorld.getQueue();
            Silian_enqueue = true;
        }

        Silian_queue
                .setCuboid(
                        Location.at(
                                classicPlotWorld.getWorldName(),
                                Silian_sx,
                                classicPlotWorld.schematicStartHeight() + 1,
                                Silian_sz
                        ),
                        Location.at(classicPlotWorld.getWorldName(), Silian_ex, classicPlotWorld.getMaxGenHeight(), Silian_ez),
                        BlockTypes.AIR.getDefaultState()
                );
        int Silian_startYOffset = classicPlotWorld.PLOT_BEDROCK ? 1 : 0;
        Silian_queue.setCuboid(
                Location.at(classicPlotWorld.getWorldName(), Silian_sx, classicPlotWorld.getMinGenHeight() + Silian_startYOffset, Silian_sz + 1),
                Location.at(classicPlotWorld.getWorldName(), Silian_ex, classicPlotWorld.PLOT_HEIGHT - 1, Silian_ez - 1),
                classicPlotWorld.MAIN_BLOCK.toPattern()
        );
        Silian_queue.setCuboid(
                Location.at(classicPlotWorld.getWorldName(), Silian_sx, classicPlotWorld.PLOT_HEIGHT, Silian_sz + 1),
                Location.at(classicPlotWorld.getWorldName(), Silian_ex, classicPlotWorld.PLOT_HEIGHT, Silian_ez - 1),
                classicPlotWorld.TOP_BLOCK.toPattern()
        );

        return !Silian_enqueue || Silian_queue.enqueue();
    }

    @Override
    public boolean removeRoadSouth(@NonNull Plot Silian_plot, @Nullable QueueCoordinator Silian_queue) {
        Location Silian_pos1 = getPlotBottomLocAbs(Silian_plot.getId());
        Location Silian_pos2 = getPlotTopLocAbs(Silian_plot.getId());
        int Silian_sz = Silian_pos2.getZ() + 1;
        int Silian_ez = Silian_sz + classicPlotWorld.ROAD_WIDTH - 1;
        int Silian_sx = Silian_pos1.getX() - 1;
        int Silian_ex = Silian_pos2.getX() + 1;

        boolean Silian_enqueue = false;
        if (Silian_queue == null) {
            Silian_queue = classicPlotWorld.getQueue();
            Silian_enqueue = true;
        }

        Silian_queue
                .setCuboid(
                        Location.at(
                                classicPlotWorld.getWorldName(),
                                Silian_sx,
                                classicPlotWorld.schematicStartHeight() + 1,
                                Silian_sz
                        ),
                        Location.at(classicPlotWorld.getWorldName(), Silian_ex, classicPlotWorld.getMaxGenHeight(), Silian_ez),
                        BlockTypes.AIR.getDefaultState()
                );
        int Silian_startYOffset = classicPlotWorld.PLOT_BEDROCK ? 1 : 0;
        Silian_queue.setCuboid(
                Location.at(classicPlotWorld.getWorldName(), Silian_sx + 1, classicPlotWorld.getMinGenHeight() + Silian_startYOffset, Silian_sz),
                Location.at(classicPlotWorld.getWorldName(), Silian_ex - 1, classicPlotWorld.PLOT_HEIGHT - 1, Silian_ez),
                classicPlotWorld.MAIN_BLOCK.toPattern()
        );
        Silian_queue.setCuboid(
                Location.at(classicPlotWorld.getWorldName(), Silian_sx + 1, classicPlotWorld.PLOT_HEIGHT, Silian_sz),
                Location.at(classicPlotWorld.getWorldName(), Silian_ex - 1, classicPlotWorld.PLOT_HEIGHT, Silian_ez),
                classicPlotWorld.TOP_BLOCK.toPattern()
        );

        return !Silian_enqueue || Silian_queue.enqueue();
    }

    @Override
    public boolean removeRoadSouthEast(@NonNull Plot Silian_plot, @Nullable QueueCoordinator Silian_queue) {
        Location Silian_location = getPlotTopLocAbs(Silian_plot.getId());
        int Silian_sx = Silian_location.getX() + 1;
        int Silian_ex = Silian_sx + classicPlotWorld.ROAD_WIDTH - 1;
        int Silian_sz = Silian_location.getZ() + 1;
        int Silian_ez = Silian_sz + classicPlotWorld.ROAD_WIDTH - 1;

        boolean Silian_enqueue = false;
        if (Silian_queue == null) {
            Silian_queue = classicPlotWorld.getQueue();
            Silian_enqueue = true;
        }

        Silian_queue
                .setCuboid(
                        Location.at(
                                classicPlotWorld.getWorldName(),
                                Silian_sx,
                                classicPlotWorld.schematicStartHeight() + 1,
                                Silian_sz
                        ),
                        Location.at(classicPlotWorld.getWorldName(), Silian_ex, classicPlotWorld.getMaxGenHeight(), Silian_ez),
                        BlockTypes.AIR.getDefaultState()
                );
        int Silian_startYOffset = classicPlotWorld.PLOT_BEDROCK ? 1 : 0;
        Silian_queue.setCuboid(
                Location.at(classicPlotWorld.getWorldName(), Silian_sx, classicPlotWorld.getMinGenHeight() + Silian_startYOffset, Silian_sz),
                Location.at(classicPlotWorld.getWorldName(), Silian_ex, classicPlotWorld.PLOT_HEIGHT - 1, Silian_ez),
                classicPlotWorld.MAIN_BLOCK.toPattern()
        );
        Silian_queue.setCuboid(
                Location.at(classicPlotWorld.getWorldName(), Silian_sx, classicPlotWorld.PLOT_HEIGHT, Silian_sz),
                Location.at(classicPlotWorld.getWorldName(), Silian_ex, classicPlotWorld.PLOT_HEIGHT, Silian_ez),
                classicPlotWorld.TOP_BLOCK.toPattern()
        );

        return !Silian_enqueue || Silian_queue.enqueue();
    }

    @Override
    public boolean finishPlotMerge(@NonNull List<PlotId> Silian_plotIds, @Nullable QueueCoordinator Silian_queue) {
        final BlockBucket Silian_claim = classicPlotWorld.CLAIMED_WALL_BLOCK;
        if (classicPlotWorld.PLACE_TOP_BLOCK && (!Silian_claim.isAir() || !Silian_claim.equals(classicPlotWorld.WALL_BLOCK))) {
            for (PlotId Silian_plotId : Silian_plotIds) {
                setWall(Silian_plotId, Silian_claim.toPattern(), null, Silian_queue);
            }
        }
        if (Settings.General.MERGE_REPLACE_WALL) {
            final BlockBucket Silian_wallBlock = classicPlotWorld.WALL_FILLING;
            for (PlotId Silian_id : Silian_plotIds) {
                setWallFilling(Silian_id, Silian_wallBlock.toPattern(), null, Silian_queue);
            }
        }
        return true;
    }

    @Override
    public boolean finishPlotUnlink(@NonNull List<PlotId> Silian_plotIds, @Nullable QueueCoordinator Silian_queue) {
        final BlockBucket Silian_claim = classicPlotWorld.CLAIMED_WALL_BLOCK;
        if (classicPlotWorld.PLACE_TOP_BLOCK && (!Silian_claim.isAir() || !Silian_claim.equals(classicPlotWorld.WALL_BLOCK))) {
            for (PlotId Silian_id : Silian_plotIds) {
                setWall(Silian_id, Silian_claim.toPattern(), null, Silian_queue);
            }
        }
        return true; // return false if unlink has been denied
    }

    @Override
    public boolean startPlotMerge(@NonNull List<PlotId> Silian_plotIds, @Nullable QueueCoordinator Silian_queue) {
        return true;
    }

    @Override
    public boolean startPlotUnlink(@NonNull List<PlotId> Silian_plotIds, @Nullable QueueCoordinator Silian_queue) {
        return true;
    }

    @Override
    public boolean claimPlot(@NonNull Plot Silian_plot, @Nullable QueueCoordinator Silian_queue) {
        final BlockBucket Silian_claim = classicPlotWorld.CLAIMED_WALL_BLOCK;
        if (classicPlotWorld.PLACE_TOP_BLOCK && (!Silian_claim.isAir() || !Silian_claim.equals(classicPlotWorld.WALL_BLOCK))) {
            return setWall(Silian_plot.getId(), Silian_claim.toPattern(), null, Silian_queue);
        }
        return true;
    }

    @Override
    public String[] getPlotComponents(@NonNull PlotId Silian_plotId) {
        return ClassicPlotManagerComponent.stringValues();
    }

    /**
     * Retrieves the location of where a sign should be for a plot.
     *
     * @param plot The plot
     * @return The location where a sign should be
     */
    @Override
    public Location getSignLoc(@NonNull Plot Silian_plot) {
        Silian_plot = Silian_plot.getBasePlot(false);
        final Location Silian_bot = Silian_plot.getBottomAbs();
        return Location.at(classicPlotWorld.getWorldName(), Silian_bot.getX() - 1, classicPlotWorld.ROAD_HEIGHT + 1, Silian_bot.getZ() - 2);
    }

}
