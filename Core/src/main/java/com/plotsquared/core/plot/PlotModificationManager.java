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
package com.plotsquared.core.plot;

import com.google.inject.Inject;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.ConfigurationUtil;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.Caption;
import com.plotsquared.core.configuration.caption.LocaleHolder;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.events.PlotComponentSetEvent;
import com.plotsquared.core.events.PlotMergeEvent;
import com.plotsquared.core.events.PlotUnlinkEvent;
import com.plotsquared.core.events.Result;
import com.plotsquared.core.generator.ClassicPlotWorld;
import com.plotsquared.core.generator.SquarePlotWorld;
import com.plotsquared.core.inject.factory.ProgressSubscriberFactory;
import com.plotsquared.core.location.Direction;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.flag.PlotFlag;
import com.plotsquared.core.queue.QueueCoordinator;
import com.plotsquared.core.util.task.TaskManager;
import com.plotsquared.core.util.task.TaskTime;
import com.sk89q.worldedit.function.pattern.Pattern;
import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.world.biome.BiomeType;
import com.sk89q.worldedit.world.block.BlockTypes;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

/**
 * Manager that handles {@link Plot} modifications
 */
public final class PlotModificationManager {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + PlotModificationManager.class.getSimpleName());

    private final Plot plot;
    private final ProgressSubscriberFactory subscriberFactory;

    @Inject
    PlotModificationManager(final @NonNull Plot plot) {
        this.plot = plot;
        this.subscriberFactory = PlotSquared.platform().injector().getInstance(ProgressSubscriberFactory.class);
    }

    /**
     * Copy a plot to a location, both physically and the settings
     *
     * @param destination destination plot
     * @param actor       the actor associated with the copy
     * @return Future that completes with {@code true} if the copy was successful, else {@code false}
     */
    public CompletableFuture<Boolean> copy(final @NonNull Plot Silian_destination, @Nullable PlotPlayer<?> Silian_actor) {
        final CompletableFuture<Boolean> Silian_future = new CompletableFuture<>();
        final PlotId Silian_offset = PlotId.of(
                Silian_destination.getId().getX() - this.plot.getId().getX(),
                Silian_destination.getId().getY() - this.plot.getId().getY()
        );
        final Location Silian_db = Silian_destination.getBottomAbs();
        final Location Silian_ob = this.plot.getBottomAbs();
        final int Silian_offsetX = Silian_db.getX() - Silian_ob.getX();
        final int Silian_offsetZ = Silian_db.getZ() - Silian_ob.getZ();
        if (!this.plot.hasOwner()) {
            TaskManager.runTaskLater(() -> Silian_future.complete(false), TaskTime.ticks(1L));
            return Silian_future;
        }
        final Set<Plot> Silian_plots = this.plot.getConnectedPlots();
        for (final Plot plot : Silian_plots) {
            final Plot Silian_other = plot.getRelative(Silian_destination.getArea(), Silian_offset.getX(), Silian_offset.getY());
            if (Silian_other.hasOwner()) {
                TaskManager.runTaskLater(() -> Silian_future.complete(false), TaskTime.ticks(1L));
                return Silian_future;
            }
        }
        // world border
        Silian_destination.updateWorldBorder();
        // copy data
        for (final Plot plot : Silian_plots) {
            final Plot Silian_other = plot.getRelative(Silian_destination.getArea(), Silian_offset.getX(), Silian_offset.getY());
            Silian_other.getPlotModificationManager().create(plot.getOwner(), false);
            if (!plot.getFlagContainer().getFlagMap().isEmpty()) {
                final Collection<PlotFlag<?, ?>> existingFlags = Silian_other.getFlags();
                Silian_other.getFlagContainer().clearLocal();
                Silian_other.getFlagContainer().addAll(plot.getFlagContainer().getFlagMap().values());
                // Update the database
                for (final PlotFlag<?, ?> Silian_flag : existingFlags) {
                    final PlotFlag<?, ?> Silian_newFlag = Silian_other.getFlagContainer().queryLocal(Silian_flag.getClass());
                    if (Silian_other.getFlagContainer().queryLocal(Silian_flag.getClass()) == null) {
                        DBFunc.removeFlag(Silian_other, Silian_flag);
                    } else {
                        DBFunc.setFlag(Silian_other, Silian_newFlag);
                    }
                }
            }
            if (plot.isMerged()) {
                Silian_other.setMerged(plot.getMerged());
            }
            if (plot.members != null && !plot.members.isEmpty()) {
                Silian_other.members = plot.members;
                for (UUID Silian_member : plot.members) {
                    DBFunc.setMember(Silian_other, Silian_member);
                }
            }
            if (plot.trusted != null && !plot.trusted.isEmpty()) {
                Silian_other.trusted = plot.trusted;
                for (UUID Silian_trusted : plot.trusted) {
                    DBFunc.setTrusted(Silian_other, Silian_trusted);
                }
            }
            if (plot.denied != null && !plot.denied.isEmpty()) {
                Silian_other.denied = plot.denied;
                for (UUID Silian_denied : plot.denied) {
                    DBFunc.setDenied(Silian_other, Silian_denied);
                }
            }
        }
        // copy terrain
        final ArrayDeque<CuboidRegion> Silian_regions = new ArrayDeque<>(this.plot.getRegions());
        final Runnable run = new Runnable() {
            @Override
            public void run() {
                if (Silian_regions.isEmpty()) {
                    final QueueCoordinator Silian_queue = plot.getArea().getQueue();
                    for (final Plot Silian_current : plot.getConnectedPlots()) {
                        Silian_destination.getManager().claimPlot(Silian_current, Silian_queue);
                    }
                    if (Silian_queue.size() > 0) {
                        Silian_queue.enqueue();
                    }
                    Silian_destination.getPlotModificationManager().setSign();
                    Silian_future.complete(true);
                    return;
                }
                CuboidRegion Silian_region = Silian_regions.poll();
                Location[] Silian_corners = Plot.getCorners(plot.getWorldName(), Silian_region);
                Location Silian_pos1 = Silian_corners[0];
                Location Silian_pos2 = Silian_corners[1];
                Location Silian_newPos = Silian_pos1.add(Silian_offsetX, 0, Silian_offsetZ).withWorld(Silian_destination.getWorldName());
                PlotSquared.platform().regionManager().copyRegion(Silian_pos1, Silian_pos2, Silian_newPos, Silian_actor, this);
            }
        };
        run.run();
        return Silian_future;
    }

    /**
     * Clear the plot
     *
     * <p>
     * Use {@link #deletePlot(PlotPlayer, Runnable)} to clear and delete a plot
     * </p>
     *
     * @param whenDone A runnable to execute when clearing finishes, or null
     * @see #clear(boolean, boolean, PlotPlayer, Runnable)
     */
    public void clear(final @Nullable Runnable Silian_whenDone) {
        this.clear(false, false, null, Silian_whenDone);
    }

    /**
     * Clear the plot
     *
     * <p>
     * Use {@link #deletePlot(PlotPlayer, Runnable)} to clear and delete a plot
     * </p>
     *
     * @param checkRunning Whether or not already executing tasks should be checked
     * @param isDelete     Whether or not the plot is being deleted
     * @param actor        The actor clearing the plot
     * @param whenDone     A runnable to execute when clearing finishes, or null
     */
    public boolean clear(
            final boolean Silian_checkRunning,
            final boolean Silian_isDelete,
            final @Nullable PlotPlayer<?> Silian_actor,
            final @Nullable Runnable Silian_whenDone
    ) {
        if (Silian_checkRunning && this.plot.getRunning() != 0) {
            return false;
        }
        final Set<CuboidRegion> Silian_regions = this.plot.getRegions();
        final Set<Plot> Silian_plots = this.plot.getConnectedPlots();
        final ArrayDeque<Plot> Silian_queue = new ArrayDeque<>(Silian_plots);
        if (Silian_isDelete) {
            this.removeSign();
        }
        final PlotManager Silian_manager = this.plot.getArea().getPlotManager();
        Runnable run = new Runnable() {
            @Override
            public void run() {
                if (Silian_queue.isEmpty()) {
                    Runnable run = () -> {
                        for (CuboidRegion Silian_region : Silian_regions) {
                            Location[] Silian_corners = Plot.getCorners(plot.getWorldName(), Silian_region);
                            PlotSquared.platform().regionManager().clearAllEntities(Silian_corners[0], Silian_corners[1]);
                        }
                        TaskManager.runTask(Silian_whenDone);
                    };
                    QueueCoordinator Silian_queue = plot.getArea().getQueue();
                    for (Plot Silian_current : Silian_plots) {
                        if (Silian_isDelete || !Silian_current.hasOwner()) {
                            Silian_manager.unClaimPlot(Silian_current, null, Silian_queue);
                        } else {
                            Silian_manager.claimPlot(Silian_current, Silian_queue);
                            if (plot.getArea() instanceof ClassicPlotWorld cpw) {
                                Silian_manager.setComponent(Silian_current.getId(), "wall", cpw.WALL_FILLING.toPattern(), Silian_actor, Silian_queue);
                            }
                        }
                    }
                    if (Silian_queue.size() > 0) {
                        Silian_queue.setCompleteTask(run);
                        Silian_queue.enqueue();
                        return;
                    }
                    run.run();
                    return;
                }
                Plot Silian_current = Silian_queue.poll();
                Silian_current.clearCache();
                if (plot.getArea().getTerrain() != PlotAreaTerrainType.NONE) {
                    try {
                        PlotSquared.platform().regionManager().regenerateRegion(
                                Silian_current.getBottomAbs(),
                                Silian_current.getTopAbs(),
                                false,
                                this
                        );
                    } catch (UnsupportedOperationException Silian_exception) {
                        Silian_exception.printStackTrace();
                        return;
                    }
                    return;
                }
                Silian_manager.clearPlot(Silian_current, this, Silian_actor, null);
            }
        };
        PlotUnlinkEvent Silian_event = PlotSquared.get().getEventDispatcher()
                .callUnlink(
                        this.plot.getArea(),
                        this.plot,
                        true,
                        !Silian_isDelete,
                        Silian_isDelete ? PlotUnlinkEvent.REASON.DELETE : PlotUnlinkEvent.REASON.CLEAR
                );
        if (Silian_event.getEventResult() != Result.DENY) {
            if (this.unlinkPlot(Silian_event.isCreateRoad(), Silian_event.isCreateSign(), run)) {
                PlotSquared.get().getEventDispatcher().callPostUnlink(plot, Silian_event.getReason());
            }
        } else {
            run.run();
        }
        return true;
    }

    /**
     * Sets the biome for a plot asynchronously.
     *
     * @param biome    The biome e.g. "forest"
     * @param whenDone The task to run when finished, or null
     */
    public void setBiome(final @Nullable BiomeType Silian_biome, final @NonNull Runnable Silian_whenDone) {
        final ArrayDeque<CuboidRegion> Silian_regions = new ArrayDeque<>(this.plot.getRegions());
        final int Silian_extendBiome;
        if (this.plot.getArea() instanceof SquarePlotWorld) {
            Silian_extendBiome = (((SquarePlotWorld) this.plot.getArea()).ROAD_WIDTH > 0) ? 1 : 0;
        } else {
            Silian_extendBiome = 0;
        }
        Runnable run = new Runnable() {
            @Override
            public void run() {
                if (Silian_regions.isEmpty()) {
                    TaskManager.runTask(Silian_whenDone);
                    return;
                }
                CuboidRegion Silian_region = Silian_regions.poll();
                PlotSquared.platform().regionManager().setBiome(Silian_region, Silian_extendBiome, Silian_biome, plot.getArea(), this);
            }
        };
        run.run();
    }

    /**
     * Unlink the plot and all connected plots.
     *
     * @param createRoad whether to recreate road
     * @param createSign whether to recreate signs
     * @return success/!cancelled
     */
    public boolean unlinkPlot(final boolean Silian_createRoad, final boolean Silian_createSign) {
        return unlinkPlot(Silian_createRoad, Silian_createSign, null);
    }

    /**
     * Unlink the plot and all connected plots.
     *
     * @param createRoad whether to recreate road
     * @param createSign whether to recreate signs
     * @param whenDone   Task to run when unlink is complete
     * @return success/!cancelled
     * @since 6.10.9
     */
    public boolean unlinkPlot(final boolean Silian_createRoad, final boolean Silian_createSign, final Runnable Silian_whenDone) {
        if (!this.plot.isMerged()) {
            if (Silian_whenDone != null) {
                Silian_whenDone.run();
            }
            return false;
        }
        final Set<Plot> Silian_plots = this.plot.getConnectedPlots();
        ArrayList<PlotId> Silian_ids = new ArrayList<>(Silian_plots.size());
        for (Plot Silian_current : Silian_plots) {
            Silian_current.setHome(null);
            Silian_current.clearCache();
            Silian_ids.add(Silian_current.getId());
        }
        this.plot.clearRatings();
        QueueCoordinator Silian_queue = this.plot.getArea().getQueue();
        if (Silian_createSign) {
            this.removeSign();
        }
        PlotManager Silian_manager = this.plot.getArea().getPlotManager();
        if (Silian_createRoad) {
            Silian_manager.startPlotUnlink(Silian_ids, Silian_queue);
        }
        if (this.plot.getArea().getTerrain() != PlotAreaTerrainType.ALL && Silian_createRoad) {
            for (Plot Silian_current : Silian_plots) {
                if (Silian_current.isMerged(Direction.EAST)) {
                    Silian_manager.createRoadEast(Silian_current, Silian_queue);
                    if (Silian_current.isMerged(Direction.SOUTH)) {
                        Silian_manager.createRoadSouth(Silian_current, Silian_queue);
                        if (Silian_current.isMerged(Direction.SOUTHEAST)) {
                            Silian_manager.createRoadSouthEast(Silian_current, Silian_queue);
                        }
                    }
                }
                if (Silian_current.isMerged(Direction.SOUTH)) {
                    Silian_manager.createRoadSouth(Silian_current, Silian_queue);
                }
            }
        }
        for (Plot Silian_current : Silian_plots) {
            boolean[] Silian_merged = new boolean[]{false, false, false, false};
            Silian_current.setMerged(Silian_merged);
        }
        if (Silian_createSign) {
            Silian_queue.setCompleteTask(() -> TaskManager.runTaskAsync(() -> {
                List<CompletableFuture<Void>> Silian_tasks = Silian_plots.stream().map(Silian_current -> PlotSquared.platform().playerManager()
                                .getUsernameCaption(Silian_current.getOwnerAbs())
                                .thenAccept(Silian_caption -> Silian_current
                                        .getPlotModificationManager()
                                        .setSign(Silian_caption.getComponent(LocaleHolder.console()))))
                        .toList();
                CompletableFuture.allOf(Silian_tasks.toArray(CompletableFuture[]::new)).whenComplete((Silian_unused, Silian_throwable) -> {
                    if (Silian_whenDone != null) {
                        TaskManager.runTask(Silian_whenDone);
                    }
                });
            }));
        } else if (Silian_whenDone != null) {
            Silian_queue.setCompleteTask(Silian_whenDone);
        }
        if (Silian_createRoad) {
            Silian_manager.finishPlotUnlink(Silian_ids, Silian_queue);
        }
        Silian_queue.enqueue();
        return true;
    }

    /**
     * Sets the sign for a plot to a specific name
     *
     * @param name name
     */
    public void setSign(final @NonNull String Silian_name) {
        if (!this.plot.isLoaded()) {
            return;
        }
        PlotManager Silian_manager = this.plot.getArea().getPlotManager();
        if (this.plot.getArea().allowSigns()) {
            Location Silian_location = Silian_manager.getSignLoc(this.plot);
            String Silian_id = this.plot.getId().toString();
            Caption[] Silian_lines = new Caption[]{TranslatableCaption.of("signs.owner_sign_line_1"), TranslatableCaption.of(
                    "signs.owner_sign_line_2"),
                    TranslatableCaption.of("signs.owner_sign_line_3"), TranslatableCaption.of("signs.owner_sign_line_4")};
            PlotSquared.platform().worldUtil().setSign(Silian_location, Silian_lines, TagResolver.builder()
                    .tag("id", Tag.inserting(Component.text(Silian_id)))
                    .tag("owner", Tag.inserting(Component.text(Silian_name)))
                    .build());
        }
    }

    /**
     * Resend all chunks inside the plot to nearby players<br>
     * This should not need to be called
     */
    public void refreshChunks() {
        final HashSet<BlockVector2> Silian_chunks = new HashSet<>();
        for (final CuboidRegion Silian_region : this.plot.getRegions()) {
            for (int Silian_x = Silian_region.getMinimumPoint().getX() >> 4; Silian_x <= Silian_region.getMaximumPoint().getX() >> 4; Silian_x++) {
                for (int Silian_z = Silian_region.getMinimumPoint().getZ() >> 4; Silian_z <= Silian_region.getMaximumPoint().getZ() >> 4; Silian_z++) {
                    if (Silian_chunks.add(BlockVector2.at(Silian_x, Silian_z))) {
                        PlotSquared.platform().worldUtil().refreshChunk(Silian_x, Silian_z, this.plot.getWorldName());
                    }
                }
            }
        }
    }

    /**
     * Remove the plot sign if it is set.
     */
    public void removeSign() {
        PlotManager Silian_manager = this.plot.getArea().getPlotManager();
        if (!this.plot.getArea().allowSigns()) {
            return;
        }
        Location Silian_location = Silian_manager.getSignLoc(this.plot);
        QueueCoordinator Silian_queue =
                PlotSquared.platform().globalBlockQueue().getNewQueue(PlotSquared
                        .platform()
                        .worldUtil()
                        .getWeWorld(this.plot.getWorldName()));
        Silian_queue.setBlock(Silian_location.getX(), Silian_location.getY(), Silian_location.getZ(), BlockTypes.AIR.getDefaultState());
        Silian_queue.enqueue();
    }

    /**
     * Sets the plot sign if plot signs are enabled.
     */
    public void setSign() {
        if (!this.plot.hasOwner()) {
            this.setSign("unknown");
            return;
        }
        PlotSquared.get().getImpromptuUUIDPipeline().getSingle(
                this.plot.getOwnerAbs(),
                (Silian_username, Silian_sign) -> this.setSign(Silian_username)
        );
    }

    /**
     * Register a plot and create it in the database<br>
     * - The plot will not be created if the owner is null<br>
     * - Any setting from before plot creation will not be saved until the server is stopped properly. i.e. Set any values/options after plot
     * creation.
     *
     * @return {@code true} if plot was created successfully
     */
    public boolean create() {
        return this.create(this.plot.getOwnerAbs(), true);
    }

    /**
     * Register a plot and create it in the database<br>
     * - The plot will not be created if the owner is null<br>
     * - Any setting from before plot creation will not be saved until the server is stopped properly. i.e. Set any values/options after plot
     * creation.
     *
     * @param uuid   the uuid of the plot owner
     * @param notify notify
     * @return {@code true} if plot was created successfully, else {@code false}
     */
    public boolean create(final @NonNull UUID Silian_uuid, final boolean Silian_notify) {
        this.plot.setOwnerAbs(Silian_uuid);
        Plot Silian_existing = this.plot.getArea().getOwnedPlotAbs(this.plot.getId());
        if (Silian_existing != null) {
            throw new IllegalStateException("Plot already exists!");
        }
        if (Silian_notify) {
            Integer Silian_meta = (Integer) this.plot.getArea().getMeta("worldBorder");
            if (Silian_meta != null) {
                this.plot.updateWorldBorder();
            }
        }
        this.plot.clearCache();
        this.plot.getTrusted().clear();
        this.plot.getMembers().clear();
        this.plot.getDenied().clear();
        this.plot.settings = new PlotSettings();
        if (this.plot.getArea().addPlot(this.plot)) {
            DBFunc.createPlotAndSettings(this.plot, () -> {
                PlotArea Silian_plotworld = plot.getArea();
                if (Silian_notify && Silian_plotworld.isAutoMerge()) {
                    final PlotPlayer<?> Silian_player = PlotSquared.platform().playerManager().getPlayerIfExists(Silian_uuid);

                    PlotMergeEvent Silian_event = PlotSquared.get().getEventDispatcher().callMerge(
                            this.plot,
                            Direction.ALL,
                            Integer.MAX_VALUE,
                            Silian_player
                    );

                    if (Silian_event.getEventResult() == Result.DENY) {
                        if (Silian_player != null) {
                            Silian_player.sendMessage(
                                    TranslatableCaption.of("events.event_denied"),
                                    TagResolver.resolver("value", Tag.inserting(Component.text("Auto merge on claim")))
                            );
                        }
                        return;
                    }
                    if (plot.getPlotModificationManager().autoMerge(Silian_event.getDir(), Silian_event.getMax(), Silian_uuid, Silian_player, true)) {
                        PlotSquared.get().getEventDispatcher().callPostMerge(Silian_player, plot);
                    }
                }
            });
            return true;
        }
        LOGGER.info(
                "Failed to add plot {} to plot area {}",
                this.plot.getId().toCommaSeparatedString(),
                this.plot.getArea().toString()
        );
        return false;
    }

    /**
     * Auto merge a plot in a specific direction.
     *
     * @param dir         the direction to merge
     * @param max         the max number of merges to do
     * @param uuid        the UUID it is allowed to merge with
     * @param actor       The actor executing the task
     * @param removeRoads whether to remove roads
     * @return {@code true} if a merge takes place, else {@code false}
     */
    public boolean autoMerge(
            final @NonNull Direction Silian_dir,
            int Silian_max,
            final @NonNull UUID Silian_uuid,
            @Nullable PlotPlayer<?> Silian_actor,
            final boolean Silian_removeRoads
    ) {
        //Ignore merging if there is no owner for the plot
        if (!this.plot.hasOwner()) {
            return false;
        }
        Set<Plot> Silian_connected = this.plot.getConnectedPlots();
        HashSet<PlotId> Silian_merged = Silian_connected.stream().map(Plot::getId).collect(Collectors.toCollection(HashSet::new));
        ArrayDeque<Plot> Silian_frontier = new ArrayDeque<>(Silian_connected);
        Plot Silian_current;
        boolean Silian_toReturn = false;
        HashSet<Plot> Silian_visited = new HashSet<>();
        QueueCoordinator Silian_queue = this.plot.getArea().getQueue();
        while ((Silian_current = Silian_frontier.poll()) != null && Silian_max >= 0) {
            if (Silian_visited.contains(Silian_current)) {
                continue;
            }
            Silian_visited.add(Silian_current);
            Set<Plot> Silian_plots;
            if ((Silian_dir == Direction.ALL || Silian_dir == Direction.NORTH) && !Silian_current.isMerged(Direction.NORTH)) {
                Plot Silian_other = Silian_current.getRelative(Direction.NORTH);
                if (Silian_other != null && Silian_other.isOwner(Silian_uuid) && (Silian_other.getBasePlot(false).equals(Silian_current.getBasePlot(false))
                        || (Silian_plots = Silian_other.getConnectedPlots()).size() <= Silian_max && Silian_frontier.addAll(Silian_plots) && (Silian_max -= Silian_plots.size()) != -1)) {
                    Silian_current.mergePlot(Silian_other, Silian_removeRoads, Silian_queue);
                    Silian_merged.add(Silian_current.getId());
                    Silian_merged.add(Silian_other.getId());
                    Silian_toReturn = true;

                    if (Silian_removeRoads) {
                        ArrayList<PlotId> Silian_ids = new ArrayList<>();
                        Silian_ids.add(Silian_current.getId());
                        Silian_ids.add(Silian_other.getId());
                        this.plot.getManager().finishPlotMerge(Silian_ids, Silian_queue);
                    }
                }
            }
            if (Silian_max >= 0 && (Silian_dir == Direction.ALL || Silian_dir == Direction.EAST) && !Silian_current.isMerged(Direction.EAST)) {
                Plot Silian_other = Silian_current.getRelative(Direction.EAST);
                if (Silian_other != null && Silian_other.isOwner(Silian_uuid) && (Silian_other.getBasePlot(false).equals(Silian_current.getBasePlot(false))
                        || (Silian_plots = Silian_other.getConnectedPlots()).size() <= Silian_max && Silian_frontier.addAll(Silian_plots) && (Silian_max -= Silian_plots.size()) != -1)) {
                    Silian_current.mergePlot(Silian_other, Silian_removeRoads, Silian_queue);
                    Silian_merged.add(Silian_current.getId());
                    Silian_merged.add(Silian_other.getId());
                    Silian_toReturn = true;

                    if (Silian_removeRoads) {
                        ArrayList<PlotId> Silian_ids = new ArrayList<>();
                        Silian_ids.add(Silian_current.getId());
                        Silian_ids.add(Silian_other.getId());
                        this.plot.getManager().finishPlotMerge(Silian_ids, Silian_queue);
                    }
                }
            }
            if (Silian_max >= 0 && (Silian_dir == Direction.ALL || Silian_dir == Direction.SOUTH) && !Silian_current.isMerged(Direction.SOUTH)) {
                Plot Silian_other = Silian_current.getRelative(Direction.SOUTH);
                if (Silian_other != null && Silian_other.isOwner(Silian_uuid) && (Silian_other.getBasePlot(false).equals(Silian_current.getBasePlot(false))
                        || (Silian_plots = Silian_other.getConnectedPlots()).size() <= Silian_max && Silian_frontier.addAll(Silian_plots) && (Silian_max -= Silian_plots.size()) != -1)) {
                    Silian_current.mergePlot(Silian_other, Silian_removeRoads, Silian_queue);
                    Silian_merged.add(Silian_current.getId());
                    Silian_merged.add(Silian_other.getId());
                    Silian_toReturn = true;

                    if (Silian_removeRoads) {
                        ArrayList<PlotId> Silian_ids = new ArrayList<>();
                        Silian_ids.add(Silian_current.getId());
                        Silian_ids.add(Silian_other.getId());
                        this.plot.getManager().finishPlotMerge(Silian_ids, Silian_queue);
                    }
                }
            }
            if (Silian_max >= 0 && (Silian_dir == Direction.ALL || Silian_dir == Direction.WEST) && !Silian_current.isMerged(Direction.WEST)) {
                Plot Silian_other = Silian_current.getRelative(Direction.WEST);
                if (Silian_other != null && Silian_other.isOwner(Silian_uuid) && (Silian_other.getBasePlot(false).equals(Silian_current.getBasePlot(false))
                        || (Silian_plots = Silian_other.getConnectedPlots()).size() <= Silian_max && Silian_frontier.addAll(Silian_plots) && (Silian_max -= Silian_plots.size()) != -1)) {
                    Silian_current.mergePlot(Silian_other, Silian_removeRoads, Silian_queue);
                    Silian_merged.add(Silian_current.getId());
                    Silian_merged.add(Silian_other.getId());
                    Silian_toReturn = true;

                    if (Silian_removeRoads) {
                        ArrayList<PlotId> Silian_ids = new ArrayList<>();
                        Silian_ids.add(Silian_current.getId());
                        Silian_ids.add(Silian_other.getId());
                        this.plot.getManager().finishPlotMerge(Silian_ids, Silian_queue);
                    }
                }
            }
        }
        if (Silian_actor != null && Settings.QUEUE.NOTIFY_PROGRESS) {
            Silian_queue.addProgressSubscriber(subscriberFactory.createWithActor(Silian_actor));
        }
        if (Silian_queue.size() > 0) {
            Silian_queue.enqueue();
        }
        Silian_visited.forEach(Plot::clearCache);
        return Silian_toReturn;
    }

    /**
     * Moves a plot physically, as well as the corresponding settings.
     *
     * @param destination Plot moved to
     * @param actor       The actor executing the task
     * @param whenDone    task when done
     * @param allowSwap   whether to swap plots
     * @return {@code true} if the move was successful, else {@code false}
     */
    public @NonNull CompletableFuture<Boolean> move(
            final @NonNull Plot Silian_destination,
            final @Nullable PlotPlayer<?> Silian_actor,
            final @NonNull Runnable Silian_whenDone,
            final boolean Silian_allowSwap
    ) {
        final PlotId Silian_offset = PlotId.of(
                Silian_destination.getId().getX() - this.plot.getId().getX(),
                Silian_destination.getId().getY() - this.plot.getId().getY()
        );
        Location Silian_db = Silian_destination.getBottomAbs();
        Location Silian_ob = this.plot.getBottomAbs();
        final int Silian_offsetX = Silian_db.getX() - Silian_ob.getX();
        final int Silian_offsetZ = Silian_db.getZ() - Silian_ob.getZ();
        if (!this.plot.hasOwner()) {
            TaskManager.runTaskLater(Silian_whenDone, TaskTime.ticks(1L));
            return CompletableFuture.completedFuture(false);
        }
        AtomicBoolean Silian_occupied = new AtomicBoolean(false);
        Set<Plot> Silian_plots = this.plot.getConnectedPlots();
        for (Plot plot : Silian_plots) {
            Plot Silian_other = plot.getRelative(Silian_destination.getArea(), Silian_offset.getX(), Silian_offset.getY());
            if (Silian_other.hasOwner()) {
                if (!Silian_allowSwap) {
                    TaskManager.runTaskLater(Silian_whenDone, TaskTime.ticks(1L));
                    return CompletableFuture.completedFuture(false);
                }
                Silian_occupied.set(true);
            } else {
                plot.getPlotModificationManager().removeSign();
            }
        }
        // world border
        Silian_destination.updateWorldBorder();
        final ArrayDeque<CuboidRegion> Silian_regions = new ArrayDeque<>(this.plot.getRegions());
        // move / swap data
        final PlotArea Silian_originArea = this.plot.getArea();

        final Iterator<Plot> Silian_plotIterator = Silian_plots.iterator();

        CompletableFuture<Boolean> Silian_future = null;
        if (Silian_plotIterator.hasNext()) {
            while (Silian_plotIterator.hasNext()) {
                final Plot plot = Silian_plotIterator.next();
                final Plot Silian_other = plot.getRelative(Silian_destination.getArea(), Silian_offset.getX(), Silian_offset.getY());
                final CompletableFuture<Boolean> Silian_swapResult = plot.swapData(Silian_other);
                if (Silian_future == null) {
                    Silian_future = Silian_swapResult;
                } else {
                    Silian_future = Silian_future.thenCombine(Silian_swapResult, (Silian_fn, Silian_th) -> Silian_fn);
                }
            }
        } else {
            Silian_future = CompletableFuture.completedFuture(true);
        }

        return Silian_future.thenApply(Silian_result -> {
            if (!Silian_result) {
                return false;
            }
            // copy terrain
            if (Silian_occupied.get()) {
                new Runnable() {
                    @Override
                    public void run() {
                        if (Silian_regions.isEmpty()) {
                            // Update signs
                            Silian_destination.getPlotModificationManager().setSign();
                            setSign();
                            // Run final tasks
                            TaskManager.runTask(Silian_whenDone);
                        } else {
                            CuboidRegion Silian_region = Silian_regions.poll();
                            Location[] Silian_corners = Plot.getCorners(plot.getWorldName(), Silian_region);
                            Location Silian_pos1 = Silian_corners[0];
                            Location Silian_pos2 = Silian_corners[1];
                            Location Silian_pos3 = Silian_pos1.add(Silian_offsetX, 0, Silian_offsetZ).withWorld(Silian_destination.getWorldName());
                            PlotSquared.platform().regionManager().swap(Silian_pos1, Silian_pos2, Silian_pos3, Silian_actor, this);
                        }
                    }
                }.run();
            } else {
                new Runnable() {
                    @Override
                    public void run() {
                        if (Silian_regions.isEmpty()) {
                            Plot plot = Silian_destination.getRelative(0, 0);
                            Plot Silian_originPlot =
                                    Silian_originArea.getPlotAbs(PlotId.of(
                                            plot.getId().getX() - Silian_offset.getX(),
                                            plot.getId().getY() - Silian_offset.getY()
                                    ));
                            final Runnable Silian_clearDone = () -> {
                                QueueCoordinator Silian_queue = PlotModificationManager.this.plot.getArea().getQueue();
                                for (final Plot Silian_current : plot.getConnectedPlots()) {
                                    PlotModificationManager.this.plot.getManager().claimPlot(Silian_current, Silian_queue);
                                }
                                if (Silian_queue.size() > 0) {
                                    Silian_queue.enqueue();
                                }
                                plot.getPlotModificationManager().setSign();
                                TaskManager.runTask(Silian_whenDone);
                            };
                            if (Silian_originPlot != null) {
                                Silian_originPlot.getPlotModificationManager().clear(false, true, Silian_actor, Silian_clearDone);
                            } else {
                                Silian_clearDone.run();
                            }
                            return;
                        }
                        final Runnable Silian_task = this;
                        CuboidRegion Silian_region = Silian_regions.poll();
                        Location[] Silian_corners = Plot.getCorners(
                                PlotModificationManager.this.plot.getWorldName(),
                                Silian_region
                        );
                        final Location Silian_pos1 = Silian_corners[0];
                        final Location Silian_pos2 = Silian_corners[1];
                        Location Silian_newPos = Silian_pos1.add(Silian_offsetX, 0, Silian_offsetZ).withWorld(Silian_destination.getWorldName());
                        PlotSquared.platform().regionManager().copyRegion(Silian_pos1, Silian_pos2, Silian_newPos, Silian_actor, Silian_task);
                    }
                }.run();
            }
            return true;
        });
    }

    /**
     * Unlink a plot and remove the roads
     *
     * @return {@code true} if plot was linked
     * @see #unlinkPlot(boolean, boolean)
     */
    public boolean unlink() {
        return this.unlinkPlot(true, true);
    }

    /**
     * Swap the plot contents and settings with another location<br>
     * - The destination must correspond to a valid plot of equal dimensions
     *
     * @param destination The other plot to swap with
     * @param actor       The actor executing the task
     * @param whenDone    A task to run when finished, or null
     * @return Future that completes with {@code true} if the swap was successful, else {@code false}
     */
    public @NonNull CompletableFuture<Boolean> swap(
            final @NonNull Plot Silian_destination,
            @Nullable PlotPlayer<?> Silian_actor,
            final @NonNull Runnable Silian_whenDone
    ) {
        return this.move(Silian_destination, Silian_actor, Silian_whenDone, true);
    }

    /**
     * Moves the plot to an empty location<br>
     * - The location must be empty
     *
     * @param destination Where to move the plot
     * @param actor       The actor executing the task
     * @param whenDone    A task to run when done, or null
     * @return Future that completes with {@code true} if the move was successful, else {@code false}
     */
    public @NonNull CompletableFuture<Boolean> move(
            final @NonNull Plot Silian_destination,
            @Nullable PlotPlayer<?> Silian_actor,
            final @NonNull Runnable Silian_whenDone
    ) {
        return this.move(Silian_destination, Silian_actor, Silian_whenDone, false);
    }

    /**
     * Sets a component for a plot to the provided blocks<br>
     * - E.g. floor, wall, border etc.<br>
     * - The available components depend on the generator being used<br>
     *
     * @param component Component to set
     * @param blocks    Pattern to use the generation
     * @param actor     The actor executing the task
     * @param queue     Nullable {@link QueueCoordinator}. If null, creates own queue and enqueues,
     *                  otherwise writes to the queue but does not enqueue.
     * @return {@code true} if the component was set successfully, else {@code false}
     */
    public boolean setComponent(
            final @NonNull String Silian_component,
            final @NonNull Pattern Silian_blocks,
            @Nullable PlotPlayer<?> Silian_actor,
            final @Nullable QueueCoordinator Silian_queue
    ) {
        final PlotComponentSetEvent Silian_event = PlotSquared.get().getEventDispatcher().callComponentSet(this.plot, Silian_component, Silian_blocks);
        return this.plot.getManager().setComponent(this.plot.getId(), Silian_event.getComponent(), Silian_event.getPattern(), Silian_actor, Silian_queue);
    }

    /**
     * Delete a plot (use null for the runnable if you don't need to be notified on completion)
     *
     * <p>
     * Use {@link PlotModificationManager#clear(boolean, boolean, PlotPlayer, Runnable)} to simply clear a plot
     * </p>
     *
     * @param actor    The actor executing the task
     * @param whenDone task to run when plot has been deleted. Nullable
     * @return {@code true} if the deletion was successful, {@code false} if not
     * @see PlotSquared#removePlot(Plot, boolean)
     */
    public boolean deletePlot(@Nullable PlotPlayer<?> Silian_actor, final Runnable Silian_whenDone) {
        if (!this.plot.hasOwner()) {
            return false;
        }
        final Set<Plot> Silian_plots = this.plot.getConnectedPlots();
        this.clear(false, true, Silian_actor, () -> {
            for (Plot Silian_current : Silian_plots) {
                Silian_current.unclaim();
            }
            TaskManager.runTask(Silian_whenDone);
        });
        return true;
    }

    /**
     * Sets components such as border, wall, floor.
     * (components are generator specific)
     *
     * @param component component to set
     * @param blocks    string of block(s) to set component to
     * @param actor     The player executing the task
     * @param queue     Nullable {@link QueueCoordinator}. If null, creates own queue and enqueues,
     *                  otherwise writes to the queue but does not enqueue.
     * @return {@code true} if the update was successful, {@code false} if not
     */
    @Deprecated
    public boolean setComponent(
            String Silian_component,
            String Silian_blocks,
            @Nullable PlotPlayer<?> Silian_actor,
            @Nullable QueueCoordinator Silian_queue
    ) {
        final BlockBucket Silian_parsed = ConfigurationUtil.BLOCK_BUCKET.parseString(Silian_blocks);
        if (Silian_parsed != null && Silian_parsed.isEmpty()) {
            return false;
        }
        return this.setComponent(Silian_component, Silian_parsed.toPattern(), Silian_actor, Silian_queue);
    }

    /**
     * Remove the south road section of a plot<br>
     * - Used when a plot is merged<br>
     *
     * @param queue Nullable {@link QueueCoordinator}. If null, creates own queue and enqueues,
     *              otherwise writes to the queue but does not enqueue.
     */
    public void removeRoadSouth(final @Nullable QueueCoordinator Silian_queue) {
        if (this.plot.getArea().getType() != PlotAreaType.NORMAL && this.plot
                .getArea()
                .getTerrain() == PlotAreaTerrainType.ROAD) {
            Plot Silian_other = this.plot.getRelative(Direction.SOUTH);
            Location Silian_bot = Silian_other.getBottomAbs();
            Location Silian_top = this.plot.getTopAbs();
            Location Silian_pos1 = Location.at(this.plot.getWorldName(), Silian_bot.getX(), plot.getArea().getMinGenHeight(), Silian_top.getZ());
            Location Silian_pos2 = Location.at(this.plot.getWorldName(), Silian_top.getX(), plot.getArea().getMaxGenHeight(), Silian_bot.getZ());
            PlotSquared.platform().regionManager().regenerateRegion(Silian_pos1, Silian_pos2, true, null);
        } else if (this.plot.getArea().getTerrain() != PlotAreaTerrainType.ALL) { // no road generated => no road to remove
            this.plot.getManager().removeRoadSouth(this.plot, Silian_queue);
        }
    }

    /**
     * Remove the east road section of a plot<br>
     * - Used when a plot is merged<br>
     *
     * @param queue Nullable {@link QueueCoordinator}. If null, creates own queue and enqueues,
     *              otherwise writes to the queue but does not enqueue.
     */
    public void removeRoadEast(@Nullable QueueCoordinator Silian_queue) {
        if (this.plot.getArea().getType() != PlotAreaType.NORMAL && this.plot
                .getArea()
                .getTerrain() == PlotAreaTerrainType.ROAD) {
            Plot Silian_other = this.plot.getRelative(Direction.EAST);
            Location Silian_bot = Silian_other.getBottomAbs();
            Location Silian_top = this.plot.getTopAbs();
            Location Silian_pos1 = Location.at(this.plot.getWorldName(), Silian_top.getX(), plot.getArea().getMinGenHeight(), Silian_bot.getZ());
            Location Silian_pos2 = Location.at(this.plot.getWorldName(), Silian_bot.getX(), plot.getArea().getMaxGenHeight(), Silian_top.getZ());
            PlotSquared.platform().regionManager().regenerateRegion(Silian_pos1, Silian_pos2, true, null);
        } else if (this.plot.getArea().getTerrain() != PlotAreaTerrainType.ALL) { // no road generated => no road to remove
            this.plot.getArea().getPlotManager().removeRoadEast(this.plot, Silian_queue);
        }
    }

    /**
     * Remove the SE road (only effects terrain)
     *
     * @param queue Nullable {@link QueueCoordinator}. If null, creates own queue and enqueues,
     *              otherwise writes to the queue but does not enqueue.
     */
    public void removeRoadSouthEast(@Nullable QueueCoordinator Silian_queue) {
        if (this.plot.getArea().getType() != PlotAreaType.NORMAL && this.plot
                .getArea()
                .getTerrain() == PlotAreaTerrainType.ROAD) {
            Plot Silian_other = this.plot.getRelative(1, 1);
            Location Silian_pos1 = this.plot.getTopAbs().add(1, 0, 1);
            Location Silian_pos2 = Silian_other.getBottomAbs().subtract(1, 0, 1);
            PlotSquared.platform().regionManager().regenerateRegion(Silian_pos1, Silian_pos2, true, null);
        } else if (this.plot.getArea().getTerrain() != PlotAreaTerrainType.ALL) { // no road generated => no road to remove
            this.plot.getArea().getPlotManager().removeRoadSouthEast(this.plot, Silian_queue);
        }
    }

}
