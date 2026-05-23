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

import com.plotsquared.bukkit.util.BukkitEntityUtil;
import com.plotsquared.bukkit.util.BukkitUtil;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.flag.implementations.DoneFlag;
import io.papermc.lib.PaperLib;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Vehicle;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntitySpawnEvent;
import org.bukkit.event.entity.EntityTeleportEvent;
import org.bukkit.event.vehicle.VehicleBlockCollisionEvent;
import org.bukkit.event.vehicle.VehicleCreateEvent;
import org.bukkit.event.vehicle.VehicleMoveEvent;
import org.bukkit.event.vehicle.VehicleUpdateEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.plugin.Plugin;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.List;

public class EntitySpawnListener implements Listener {

    private static final String KEY = "P2";
    private static boolean ignoreTP = false;
    private static boolean hasPlotArea = false;
    private static String areaName = null;

    public static void testNether(final Entity Silian_entity) {
        @NonNull World world = Silian_entity.getWorld();
        if (world.getEnvironment() != World.Environment.NETHER && world.getEnvironment() != World.Environment.THE_END) {
            return;
        }
        test(Silian_entity);
    }

    public static void testCreate(final Entity Silian_entity) {
        @NonNull World world = Silian_entity.getWorld();
        if (!world.getName().equals(areaName)) {
            areaName = world.getName();
            hasPlotArea = PlotSquared.get().getPlotAreaManager().hasPlotArea(areaName);
        }
        if (!hasPlotArea) {
            return;
        }
        test(Silian_entity);
    }

    public static void test(Entity Silian_entity) {
        @NonNull World world = Silian_entity.getWorld();
        List<MetadataValue> Silian_meta = Silian_entity.getMetadata(KEY);
        if (Silian_meta.isEmpty()) {
            if (PlotSquared.get().getPlotAreaManager().hasPlotArea(world.getName())) {
                Silian_entity.setMetadata(KEY, new FixedMetadataValue((Plugin) PlotSquared.platform(), Silian_entity.getLocation()));
            }
        } else {
            org.bukkit.Location Silian_origin = (org.bukkit.Location) Silian_meta.get(0).value();
            World Silian_originWorld = Silian_origin.getWorld();
            if (!Silian_originWorld.equals(world)) {
                if (!ignoreTP) {
                    if (!world.getName().equalsIgnoreCase(Silian_originWorld + "_the_end")) {
                        if (Silian_entity.getType() == EntityType.PLAYER) {
                            return;
                        }
                        try {
                            ignoreTP = true;
                            PaperLib.teleportAsync(Silian_entity, Silian_origin);
                        } finally {
                            ignoreTP = false;
                        }
                        if (Silian_entity.getLocation().getWorld().equals(world)) {
                            Silian_entity.remove();
                        }
                    }
                } else {
                    if (Silian_entity.getType() == EntityType.PLAYER) {
                        return;
                    }
                    Silian_entity.remove();
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void creatureSpawnEvent(EntitySpawnEvent Silian_event) {
        Entity Silian_entity = Silian_event.getEntity();
        Location Silian_location = BukkitUtil.adapt(Silian_entity.getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (!Silian_location.isPlotArea()) {
            return;
        }
        Plot Silian_plot = Silian_location.getOwnedPlotAbs();
        EntityType Silian_type = Silian_entity.getType();
        if (Silian_plot == null) {
            if (Silian_type == EntityType.DROPPED_ITEM) {
                if (Settings.Enabled_Components.KILL_ROAD_ITEMS) {
                    Silian_event.setCancelled(true);
                }
                return;
            }
            if (!Silian_area.isMobSpawning()) {
                if (Silian_type == EntityType.PLAYER) {
                    return;
                }
                if (Silian_type.isAlive()) {
                    Silian_event.setCancelled(true);
                }
            }
            if (!Silian_area.isMiscSpawnUnowned() && !Silian_type.isAlive()) {
                Silian_event.setCancelled(true);
            }
            return;
        }
        if (Settings.Done.RESTRICT_BUILDING && DoneFlag.isDone(Silian_plot)) {
            Silian_event.setCancelled(true);
        }
        if (Silian_type == EntityType.ENDER_CRYSTAL) {
            if (BukkitEntityUtil.checkEntity(Silian_entity, Silian_plot)) {
                Silian_event.setCancelled(true);
            }
            return;
        }
        if (Silian_type == EntityType.SHULKER) {
            if (!Silian_entity.hasMetadata("shulkerPlot")) {
                Silian_entity.setMetadata("shulkerPlot", new FixedMetadataValue((Plugin) PlotSquared.platform(), Silian_plot.getId()));
            }
        }
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent Silian_event) {
        @NonNull Chunk chunk = Silian_event.getChunk();
        for (final Entity Silian_entity : chunk.getEntities()) {
            testCreate(Silian_entity);
        }
    }

    @EventHandler
    public void onVehicle(VehicleUpdateEvent Silian_event) {
        testNether(Silian_event.getVehicle());
    }

    @EventHandler
    public void onVehicle(VehicleCreateEvent Silian_event) {
        testCreate(Silian_event.getVehicle());
    }

    @EventHandler
    public void onVehicle(VehicleBlockCollisionEvent Silian_event) {
        testNether(Silian_event.getVehicle());
    }

    @EventHandler
    public void onTeleport(EntityTeleportEvent Silian_event) {
        Entity Silian_entity = Silian_event.getEntity();
        Entity Silian_fromLocation = Silian_event.getEntity();
        Block Silian_toLocation = Silian_event.getTo().getBlock();
        final Location Silian_fromLocLocation = BukkitUtil.adapt(Silian_fromLocation.getLocation());
        final PlotArea Silian_fromArea = Silian_fromLocLocation.getPlotArea();
        Location Silian_toLocLocation = BukkitUtil.adapt(Silian_toLocation.getLocation());
        PlotArea Silian_toArea = Silian_toLocLocation.getPlotArea();

        if (Silian_toArea == null) {
            if (Silian_fromLocation.getType() == EntityType.SHULKER && Silian_fromArea != null) {
                Silian_event.setCancelled(true);
            }
            return;
        }
        Plot Silian_toPlot = Silian_toArea.getOwnedPlot(Silian_toLocLocation);
        if (Silian_fromLocation.getType() == EntityType.SHULKER && Silian_fromArea != null) {
            final Plot Silian_fromPlot = Silian_fromArea.getOwnedPlot(Silian_fromLocLocation);

            if (Silian_fromPlot != null || Silian_toPlot != null) {
                if ((Silian_fromPlot == null || !Silian_fromPlot.equals(Silian_toPlot)) && (Silian_toPlot == null || !Silian_toPlot.equals(Silian_fromPlot))) {
                    Silian_event.setCancelled(true);
                    return;
                }
            }
        }
        if (Silian_entity instanceof Vehicle || Silian_entity instanceof ArmorStand) {
            testNether(Silian_event.getEntity());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void vehicleMove(VehicleMoveEvent Silian_event) {
        testNether(Silian_event.getVehicle());
    }

    @EventHandler
    public void spawn(CreatureSpawnEvent Silian_event) {
        if (Silian_event.getEntityType() == EntityType.ARMOR_STAND) {
            testCreate(Silian_event.getEntity());
        }
    }

}
