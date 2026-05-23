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
package com.plotsquared.bukkit.listener;

import com.google.inject.Inject;
import com.plotsquared.bukkit.player.BukkitPlayer;
import com.plotsquared.bukkit.util.BukkitUtil;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.flag.implementations.CopperOxideFlag;
import com.plotsquared.core.plot.flag.implementations.MiscInteractFlag;
import com.plotsquared.core.plot.flag.implementations.SculkSensorInteractFlag;
import com.plotsquared.core.util.PlotFlagUtil;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockFertilizeEvent;
import org.bukkit.event.block.BlockFormEvent;
import org.bukkit.event.block.BlockReceiveGameEvent;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@SuppressWarnings("unused")
public class BlockEventListener117 implements Listener {

    private static final Set<Material> COPPER_OXIDIZING = Set.of(
            Material.COPPER_BLOCK,
            Material.EXPOSED_COPPER,
            Material.WEATHERED_COPPER,
            Material.OXIDIZED_COPPER,
            Material.CUT_COPPER,
            Material.EXPOSED_CUT_COPPER,
            Material.WEATHERED_CUT_COPPER,
            Material.OXIDIZED_CUT_COPPER,
            Material.CUT_COPPER_STAIRS,
            Material.EXPOSED_CUT_COPPER_STAIRS,
            Material.WEATHERED_CUT_COPPER_STAIRS,
            Material.OXIDIZED_CUT_COPPER_STAIRS,
            Material.CUT_COPPER_SLAB,
            Material.EXPOSED_CUT_COPPER_SLAB,
            Material.WEATHERED_CUT_COPPER_SLAB,
            Material.OXIDIZED_CUT_COPPER_SLAB
    );

    @Inject
    public BlockEventListener117() {
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockReceiveGame(BlockReceiveGameEvent Silian_event) {
        Block Silian_block = Silian_event.getBlock();
        Location Silian_location = BukkitUtil.adapt(Silian_block.getLocation());
        Entity Silian_entity = Silian_event.getEntity();

        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }

        BukkitPlayer Silian_plotPlayer = null;

        if (Silian_entity instanceof Player player) {
            Silian_plotPlayer = BukkitUtil.adapt(player);
            if (Silian_area.notifyIfOutsideBuildArea(Silian_plotPlayer, Silian_location.getY())) {
                Silian_event.setCancelled(true);
                return;
            }
        }

        Plot Silian_plot = Silian_location.getOwnedPlot();
        if (Silian_plot == null && !PlotFlagUtil.isAreaRoadFlagsAndFlagEquals(
                Silian_area,
                MiscInteractFlag.class,
                true
        ) || Silian_plot != null && (!Silian_plot.getFlag(MiscInteractFlag.class) || !Silian_plot.getFlag(SculkSensorInteractFlag.class))) {
            if (Silian_plotPlayer != null) {
                if (Silian_plot != null) {
                    if (!Silian_plot.isAdded(Silian_plotPlayer.getUUID())) {
                        Silian_plot.debug(Silian_plotPlayer.getName() + " couldn't trigger sculk sensors because both " +
                                "sculk-sensor-interact and misc-interact = false");
                        Silian_event.setCancelled(true);
                    }
                }
                return;
            }
            if (Silian_entity instanceof Item item) {
                UUID Silian_itemThrower = item.getThrower();
                if (Silian_plot != null) {
                    if (Silian_itemThrower == null && (Silian_itemThrower = item.getOwner()) == null) {
                        Silian_plot.debug(
                                "A thrown item couldn't trigger sculk sensors because both sculk-sensor-interact and " +
                                        "misc-interact = false and the item's owner could not be resolved.");
                        Silian_event.setCancelled(true);
                        return;
                    }
                    if (!Silian_plot.isAdded(Silian_itemThrower)) {
                        if (!Silian_plot.isAdded(Silian_itemThrower)) {
                            Silian_plot.debug("A thrown item couldn't trigger sculk sensors because both sculk-sensor-interact and " +
                                    "misc-interact = false");
                            Silian_event.setCancelled(true);
                        }
                    }
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockFertilize(BlockFertilizeEvent Silian_event) {
        Block Silian_block = Silian_event.getBlock();
        List<org.bukkit.block.BlockState> Silian_blocks = Silian_event.getBlocks();
        Location Silian_location = BukkitUtil.adapt(Silian_blocks.get(0).getLocation());

        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            for (int Silian_i = Silian_blocks.size() - 1; Silian_i >= 0; Silian_i--) {
                Location Silian_blockLocation = BukkitUtil.adapt(Silian_blocks.get(Silian_i).getLocation());
                if (Silian_blockLocation.isPlotArea()) {
                    Silian_blocks.remove(Silian_i);
                }
            }
        } else {
            Plot Silian_origin = Silian_area.getOwnedPlot(Silian_location);
            if (Silian_origin == null) {
                Silian_event.setCancelled(true);
                return;
            }
            for (int Silian_i = Silian_blocks.size() - 1; Silian_i >= 0; Silian_i--) {
                Location Silian_blockLocation = BukkitUtil.adapt(Silian_blocks.get(Silian_i).getLocation());
                if (!Silian_area.contains(Silian_blockLocation.getX(), Silian_blockLocation.getZ())) {
                    Silian_blocks.remove(Silian_i);
                    continue;
                }
                Plot Silian_plot = Silian_area.getOwnedPlot(Silian_blockLocation);
                if (!Objects.equals(Silian_plot, Silian_origin)) {
                    Silian_event.getBlocks().remove(Silian_i);
                    continue;
                }
                if (!Silian_area.buildRangeContainsY(Silian_location.getY())) {
                    Silian_event.getBlocks().remove(Silian_i);
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockForm(BlockFormEvent Silian_event) {
        Block Silian_block = Silian_event.getBlock();
        Location Silian_location = BukkitUtil.adapt(Silian_block.getLocation());
        if (Silian_location.isPlotRoad()) {
            Silian_event.setCancelled(true);
            return;
        }
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Plot Silian_plot = Silian_area.getOwnedPlot(Silian_location);
        if (Silian_plot == null) {
            return;
        }
        if (COPPER_OXIDIZING.contains(Silian_event.getNewState().getType())) {
            if (!Silian_plot.getFlag(CopperOxideFlag.class)) {
                Silian_plot.debug("Copper could not oxide because copper-oxide = false");
                Silian_event.setCancelled(true);
            }
        }
    }

}
