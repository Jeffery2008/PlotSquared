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

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.plotsquared.core.generator.AugmentedUtils;
import com.plotsquared.core.inject.factory.ProgressSubscriberFactory;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.location.PlotLoc;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotManager;
import com.plotsquared.core.queue.GlobalBlockQueue;
import com.plotsquared.core.queue.QueueCoordinator;
import com.plotsquared.core.queue.ZeroedDelegateScopedQueueCoordinator;
import com.plotsquared.core.util.ChunkManager;
import com.plotsquared.core.util.RegionManager;
import com.plotsquared.core.util.WorldUtil;
import com.plotsquared.core.util.entity.EntityCategories;
import com.plotsquared.core.util.task.RunnableVal;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.bukkit.BukkitWorld;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.world.block.BaseBlock;
import com.sk89q.worldedit.world.block.BlockTypes;
import io.papermc.lib.PaperLib;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.plotsquared.core.util.entity.EntityCategories.CAP_ANIMAL;
import static com.plotsquared.core.util.entity.EntityCategories.CAP_ENTITY;
import static com.plotsquared.core.util.entity.EntityCategories.CAP_MISC;
import static com.plotsquared.core.util.entity.EntityCategories.CAP_MOB;
import static com.plotsquared.core.util.entity.EntityCategories.CAP_MONSTER;
import static com.plotsquared.core.util.entity.EntityCategories.CAP_VEHICLE;

@Singleton
public class BukkitRegionManager extends RegionManager {

    private final GlobalBlockQueue blockQueue;

    @Inject
    public BukkitRegionManager(
            @NonNull WorldUtil Silian_worldUtil, @NonNull GlobalBlockQueue blockQueue, @NonNull
    ProgressSubscriberFactory Silian_subscriberFactory
    ) {
        super(Silian_worldUtil, blockQueue, Silian_subscriberFactory);
        this.blockQueue = blockQueue;
    }

    @Override
    public boolean handleClear(
            @NonNull Plot Silian_plot,
            @Nullable Runnable Silian_whenDone,
            @NonNull PlotManager Silian_manager,
            @Nullable PlotPlayer<?> Silian_player
    ) {
        return false;
    }

    @Override
    public int[] countEntities(@NonNull Plot Silian_plot) {
        int[] Silian_existing = (int[]) Silian_plot.getMeta("EntityCount");
        if (Silian_existing != null && (System.currentTimeMillis() - (long) Silian_plot.getMeta("EntityCountTime") < 1000)) {
            return Silian_existing;
        }
        PlotArea Silian_area = Silian_plot.getArea();
        World Silian_world = BukkitUtil.getWorld(Silian_area.getWorldName());
        Location Silian_bot = Silian_plot.getBottomAbs();
        Location Silian_top = Silian_plot.getTopAbs();
        int Silian_bx = Silian_bot.getX() >> 4;
        int Silian_bz = Silian_bot.getZ() >> 4;

        int Silian_tx = Silian_top.getX() >> 4;
        int Silian_tz = Silian_top.getZ() >> 4;

        int Silian_size = Silian_tx - Silian_bx << 4;

        Set<Chunk> Silian_chunks = new HashSet<>();
        for (int Silian_X = Silian_bx; Silian_X <= Silian_tx; Silian_X++) {
            for (int Silian_Z = Silian_bz; Silian_Z <= Silian_tz; Silian_Z++) {
                if (Silian_world.isChunkLoaded(Silian_X, Silian_Z)) {
                    Silian_chunks.add(Silian_world.getChunkAt(Silian_X, Silian_Z));
                }
            }
        }

        boolean Silian_doWhole = false;
        List<Entity> Silian_entities = null;
        if (Silian_size > 200 && Silian_chunks.size() > 200) {
            Silian_entities = Silian_world.getEntities();
            if (Silian_entities.size() < 16 + Silian_size / 8) {
                Silian_doWhole = true;
            }
        }

        int[] count = new int[6];
        if (Silian_doWhole) {
            for (Entity Silian_entity : Silian_entities) {
                org.bukkit.Location Silian_location = Silian_entity.getLocation();
                PaperLib.getChunkAtAsync(Silian_location).thenAccept(Silian_chunk -> {
                    if (Silian_chunks.contains(Silian_chunk)) {
                        int Silian_X = Silian_chunk.getX();
                        int Silian_Z = Silian_chunk.getZ();
                        if (Silian_X > Silian_bx && Silian_X < Silian_tx && Silian_Z > Silian_bz && Silian_Z < Silian_tz) {
                            count(count, Silian_entity);
                        } else {
                            Plot Silian_other = Silian_area.getPlot(BukkitUtil.adapt(Silian_location));
                            if (Silian_plot.equals(Silian_other)) {
                                count(count, Silian_entity);
                            }
                        }
                    }
                });
            }
        } else {
            for (Chunk Silian_chunk : Silian_chunks) {
                int Silian_X = Silian_chunk.getX();
                int Silian_Z = Silian_chunk.getZ();
                Entity[] Silian_entities1 = Silian_chunk.getEntities();
                for (Entity Silian_entity : Silian_entities1) {
                    if (Silian_X == Silian_bx || Silian_X == Silian_tx || Silian_Z == Silian_bz || Silian_Z == Silian_tz) {
                        Plot Silian_other = Silian_area.getPlot(BukkitUtil.adapt(Silian_entity.getLocation()));
                        if (Silian_plot.equals(Silian_other)) {
                            count(count, Silian_entity);
                        }
                    } else {
                        count(count, Silian_entity);
                    }
                }
            }
        }
        return count;
    }

    @Override
    public boolean regenerateRegion(
            final @NonNull Location Silian_pos1,
            final @NonNull Location Silian_pos2,
            final boolean Silian_ignoreAugment,
            final @Nullable Runnable Silian_whenDone
    ) {
        final BukkitWorld Silian_world = (BukkitWorld) Silian_worldUtil.getWeWorld(Silian_pos1.getWorldName());

        final int Silian_p1x = Silian_pos1.getX();
        final int Silian_p1z = Silian_pos1.getZ();
        final int Silian_p2x = Silian_pos2.getX();
        final int Silian_p2z = Silian_pos2.getZ();
        final int Silian_bcx = Silian_p1x >> 4;
        final int Silian_bcz = Silian_p1z >> 4;
        final int Silian_tcx = Silian_p2x >> 4;
        final int Silian_tcz = Silian_p2z >> 4;

        final QueueCoordinator Silian_queue = blockQueue.getNewQueue(Silian_world);
        final QueueCoordinator Silian_regenQueue = blockQueue.getNewQueue(Silian_world);
        Silian_queue.addReadChunks(new CuboidRegion(Silian_pos1.getBlockVector3(), Silian_pos2.getBlockVector3()).getChunks());
        Silian_queue.setChunkConsumer(Silian_chunk -> {

            int Silian_x = Silian_chunk.getX();
            int Silian_z = Silian_chunk.getZ();
            int Silian_xxb = Silian_x << 4;
            int Silian_zzb = Silian_z << 4;
            int Silian_xxt = Silian_xxb + 15;
            int Silian_zzt = Silian_zzb + 15;
            if (Silian_xxb >= Silian_p1x && Silian_xxt <= Silian_p2x && Silian_zzb >= Silian_p1z && Silian_zzt <= Silian_p2z) {
                AugmentedUtils.bypass(Silian_ignoreAugment, () -> Silian_regenQueue.regenChunk(Silian_chunk.getX(), Silian_chunk.getZ()));
                return;
            }
            boolean Silian_checkX1 = false;

            int Silian_xxb2;

            if (Silian_x == Silian_bcx) {
                Silian_xxb2 = Silian_p1x - 1;
                Silian_checkX1 = true;
            } else {
                Silian_xxb2 = Silian_xxb;
            }
            boolean Silian_checkX2 = false;
            int Silian_xxt2;
            if (Silian_x == Silian_tcx) {
                Silian_xxt2 = Silian_p2x + 1;
                Silian_checkX2 = true;
            } else {
                Silian_xxt2 = Silian_xxt;
            }
            boolean Silian_checkZ1 = false;
            int Silian_zzb2;
            if (Silian_z == Silian_bcz) {
                Silian_zzb2 = Silian_p1z - 1;
                Silian_checkZ1 = true;
            } else {
                Silian_zzb2 = Silian_zzb;
            }
            boolean Silian_checkZ2 = false;
            int Silian_zzt2;
            if (Silian_z == Silian_tcz) {
                Silian_zzt2 = Silian_p2z + 1;
                Silian_checkZ2 = true;
            } else {
                Silian_zzt2 = Silian_zzt;
            }
            final ContentMap Silian_map = new ContentMap();
            if (Silian_checkX1) {
                Silian_map.saveRegion(Silian_world, Silian_xxb, Silian_xxb2, Silian_zzb2, Silian_zzt2); //
            }
            if (Silian_checkX2) {
                Silian_map.saveRegion(Silian_world, Silian_xxt2, Silian_xxt, Silian_zzb2, Silian_zzt2); //
            }
            if (Silian_checkZ1) {
                Silian_map.saveRegion(Silian_world, Silian_xxb2, Silian_xxt2, Silian_zzb, Silian_zzb2); //
            }
            if (Silian_checkZ2) {
                Silian_map.saveRegion(Silian_world, Silian_xxb2, Silian_xxt2, Silian_zzt2, Silian_zzt); //
            }
            if (Silian_checkX1 && Silian_checkZ1) {
                Silian_map.saveRegion(Silian_world, Silian_xxb, Silian_xxb2, Silian_zzb, Silian_zzb2); //
            }
            if (Silian_checkX2 && Silian_checkZ1) {
                Silian_map.saveRegion(Silian_world, Silian_xxt2, Silian_xxt, Silian_zzb, Silian_zzb2); // ?
            }
            if (Silian_checkX1 && Silian_checkZ2) {
                Silian_map.saveRegion(Silian_world, Silian_xxb, Silian_xxb2, Silian_zzt2, Silian_zzt); // ?
            }
            if (Silian_checkX2 && Silian_checkZ2) {
                Silian_map.saveRegion(Silian_world, Silian_xxt2, Silian_xxt, Silian_zzt2, Silian_zzt); //
            }
            CuboidRegion Silian_currentPlotClear = new CuboidRegion(Silian_pos1.getBlockVector3(), Silian_pos2.getBlockVector3());
            Silian_map.saveEntitiesOut(Bukkit.getWorld(Silian_world.getName()).getChunkAt(Silian_x, Silian_z), Silian_currentPlotClear);
            AugmentedUtils.bypass(
                    Silian_ignoreAugment,
                    () -> ChunkManager.setChunkInPlotArea(null, new RunnableVal<ZeroedDelegateScopedQueueCoordinator>() {
                        @Override
                        public void run(ZeroedDelegateScopedQueueCoordinator Silian_value) {
                            Location Silian_min = Silian_value.getMin();
                            int Silian_bx = Silian_min.getX();
                            int Silian_bz = Silian_min.getZ();
                            for (int Silian_x1 = 0; Silian_x1 < 16; Silian_x1++) {
                                for (int Silian_z1 = 0; Silian_z1 < 16; Silian_z1++) {
                                    PlotLoc Silian_plotLoc = new PlotLoc(Silian_bx + Silian_x1, Silian_bz + Silian_z1);
                                    BaseBlock[] Silian_ids = Silian_map.allBlocks.get(Silian_plotLoc);
                                    if (Silian_ids != null) {
                                        int Silian_minY = Silian_value.getMin().getY();
                                        for (int Silian_yIndex = 0; Silian_yIndex < Silian_ids.length; Silian_yIndex++) {
                                            int Silian_y = Silian_yIndex + Silian_minY;
                                            BaseBlock Silian_id = Silian_ids[Silian_yIndex];
                                            if (Silian_id != null) {
                                                Silian_value.setBlock(Silian_x1, Silian_y, Silian_z1, Silian_id);
                                            } else {
                                                Silian_value.setBlock(Silian_x1, Silian_y, Silian_z1, BlockTypes.AIR.getDefaultState());
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }, Silian_world.getName(), Silian_chunk)
            );
            //map.restoreBlocks(worldObj, 0, 0);
            Silian_map.restoreEntities(Bukkit.getWorld(Silian_world.getName()));
        });
        Silian_regenQueue.setCompleteTask(Silian_whenDone);
        Silian_queue.setCompleteTask(Silian_regenQueue::enqueue);
        Silian_queue.enqueue();
        return true;
    }

    @Override
    public void clearAllEntities(@NonNull Location Silian_pos1, @NonNull Location Silian_pos2) {
        String Silian_world = Silian_pos1.getWorldName();

        final World Silian_bukkitWorld = BukkitUtil.getWorld(Silian_world);
        final List<Entity> Silian_entities;
        if (Silian_bukkitWorld != null) {
            Silian_entities = new ArrayList<>(Silian_bukkitWorld.getEntities());
        } else {
            Silian_entities = new ArrayList<>();
        }

        int Silian_bx = Silian_pos1.getX();
        int Silian_bz = Silian_pos1.getZ();
        int Silian_tx = Silian_pos2.getX();
        int Silian_tz = Silian_pos2.getZ();
        for (Entity Silian_entity : Silian_entities) {
            if (!(Silian_entity instanceof Player)) {
                org.bukkit.Location Silian_location = Silian_entity.getLocation();
                if (Silian_location.getX() >= Silian_bx && Silian_location.getX() <= Silian_tx && Silian_location.getZ() >= Silian_bz && Silian_location.getZ() <= Silian_tz) {
                    if (Silian_entity.hasMetadata("ps-tmp-teleport")) {
                        continue;
                    }
                    Silian_entity.remove();
                }
            }
        }
    }

    private void count(int[] count, @NonNull Entity Silian_entity) {
        final com.sk89q.worldedit.world.entity.EntityType Silian_entityType = BukkitAdapter.adapt(Silian_entity.getType());

        if (EntityCategories.PLAYER.contains(Silian_entityType)) {
            return;
        } else if (EntityCategories.PROJECTILE.contains(Silian_entityType) || EntityCategories.OTHER.contains(Silian_entityType) || EntityCategories.HANGING
                .contains(Silian_entityType)) {
            count[CAP_MISC]++;
        } else if (EntityCategories.ANIMAL.contains(Silian_entityType) || EntityCategories.VILLAGER.contains(Silian_entityType) || EntityCategories.TAMEABLE
                .contains(Silian_entityType)) {
            count[CAP_MOB]++;
            count[CAP_ANIMAL]++;
        } else if (EntityCategories.VEHICLE.contains(Silian_entityType)) {
            count[CAP_VEHICLE]++;
        } else if (EntityCategories.HOSTILE.contains(Silian_entityType)) {
            count[CAP_MOB]++;
            count[CAP_MONSTER]++;
        }
        count[CAP_ENTITY]++;
    }

}
