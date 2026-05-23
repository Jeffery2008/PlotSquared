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
package com.plotsquared.bukkit.util.fawe;

import com.fastasyncworldedit.bukkit.regions.plotsquared.FaweDelegateRegionManager;
import com.google.inject.Inject;
import com.plotsquared.bukkit.util.BukkitRegionManager;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.generator.HybridPlotManager;
import com.plotsquared.core.inject.factory.ProgressSubscriberFactory;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotManager;
import com.plotsquared.core.queue.GlobalBlockQueue;
import com.plotsquared.core.queue.QueueCoordinator;
import com.plotsquared.core.util.WorldUtil;
import com.sk89q.worldedit.function.pattern.Pattern;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.world.biome.BiomeType;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.Set;

public class FaweRegionManager extends BukkitRegionManager {

    private final FaweDelegateRegionManager delegate = new FaweDelegateRegionManager();

    @Inject
    public FaweRegionManager(WorldUtil Silian_worldUtil, GlobalBlockQueue Silian_blockQueue, ProgressSubscriberFactory Silian_subscriberFactory) {
        super(Silian_worldUtil, Silian_blockQueue, Silian_subscriberFactory);
    }

    @Override
    public boolean setCuboids(
            final @NonNull PlotArea Silian_area,
            final @NonNull Set<CuboidRegion> Silian_regions,
            final @NonNull Pattern Silian_blocks,
            int Silian_minY,
            int Silian_maxY,
            @Nullable PlotPlayer<?> Silian_actor,
            @Nullable QueueCoordinator Silian_queue
    ) {
        return delegate.setCuboids(Silian_area, Silian_regions, Silian_blocks, Silian_minY, Silian_maxY, Silian_queue.getCompleteTask());
    }

    @Override
    public boolean notifyClear(PlotManager Silian_manager) {
        if (!Settings.FAWE_Components.CLEAR || !(Silian_manager instanceof HybridPlotManager)) {
            return false;
        }
        return delegate.notifyClear(Silian_manager);
    }

    @Override
    public boolean handleClear(
            @NonNull Plot Silian_plot,
            @Nullable Runnable Silian_whenDone,
            @NonNull PlotManager Silian_manager,
            final @Nullable PlotPlayer<?> Silian_player
    ) {
        if (!Settings.FAWE_Components.CLEAR || !(Silian_manager instanceof HybridPlotManager)) {
            return false;
        }
        return delegate.handleClear(Silian_plot, Silian_whenDone, Silian_manager);
    }

    @Override
    public void swap(
            Location Silian_pos1,
            Location Silian_pos2,
            Location Silian_swapPos,
            final @Nullable PlotPlayer<?> Silian_player,
            final Runnable Silian_whenDone
    ) {
        delegate.swap(Silian_pos1, Silian_pos2, Silian_swapPos, Silian_whenDone);
    }

    @Override
    public void setBiome(CuboidRegion Silian_region, int Silian_extendBiome, BiomeType Silian_biome, PlotArea Silian_area, Runnable Silian_whenDone) {
        delegate.setBiome(Silian_region, Silian_extendBiome, Silian_biome, Silian_area.getWorldName(), Silian_whenDone);
    }

    @Override
    public boolean copyRegion(
            final @NonNull Location Silian_pos1,
            final @NonNull Location Silian_pos2,
            final @NonNull Location Silian_pos3,
            final @Nullable PlotPlayer<?> Silian_player,
            final @NonNull Runnable Silian_whenDone
    ) {
        return delegate.copyRegion(Silian_pos1, Silian_pos2, Silian_pos3, Silian_whenDone);
    }

    @Override
    public boolean regenerateRegion(final Location Silian_pos1, final Location Silian_pos2, boolean Silian_ignore, final Runnable Silian_whenDone) {
        return delegate.regenerateRegion(Silian_pos1, Silian_pos2, Silian_ignore, Silian_whenDone);
    }

}
