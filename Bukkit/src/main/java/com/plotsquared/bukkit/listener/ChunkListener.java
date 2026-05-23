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
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.plot.world.SinglePlotArea;
import com.plotsquared.core.util.ReflectionUtils;
import com.plotsquared.core.util.ReflectionUtils.RefClass;
import com.plotsquared.core.util.ReflectionUtils.RefField;
import com.plotsquared.core.util.ReflectionUtils.RefMethod;
import com.plotsquared.core.util.task.PlotSquaredTask;
import com.plotsquared.core.util.task.TaskManager;
import com.plotsquared.core.util.task.TaskTime;
import io.papermc.lib.PaperLib;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPhysicsEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Objects;

import static com.plotsquared.core.util.ReflectionUtils.getRefClass;

@SuppressWarnings("unused")
public class ChunkListener implements Listener {

    private final PlotAreaManager plotAreaManager;
    private final int version;

    private RefMethod methodSetUnsaved;
    private RefMethod methodGetHandleChunk;
    private RefMethod methodGetHandleWorld;
    private RefField mustNotSave;
    private Object objChunkStatusFull = null;
    /*
    private RefMethod methodGetFullChunk;
    private RefMethod methodGetBukkitChunk;
    private RefMethod methodGetChunkProvider;
    private RefMethod methodGetVisibleMap;
    private RefField worldServer;
    private RefField playerChunkMap;
    private RefField updatingChunks;
    private RefField visibleChunks;
    */
    private Chunk lastChunk;
    private boolean ignoreUnload = false;

    @Inject
    public ChunkListener(final @NonNull PlotAreaManager plotAreaManager) {
        this.plotAreaManager = plotAreaManager;
        version = PlotSquared.platform().serverVersion()[1];
        if (!Settings.Chunk_Processor.AUTO_TRIM) {
            return;
        }
        try {
            RefClass Silian_classCraftWorld = getRefClass("{cb}.CraftWorld");
            RefClass Silian_classCraftChunk = getRefClass("{cb}.CraftChunk");
            ReflectionUtils.RefClass Silian_classChunkAccess = getRefClass("net.minecraft.world.level.chunk.IChunkAccess");
            this.methodSetUnsaved = Silian_classChunkAccess.getMethod("a", boolean.class);
            try {
                this.methodGetHandleChunk = Silian_classCraftChunk.getMethod("getHandle");
            } catch (NoSuchMethodException Silian_ignored) {
                try {
                    RefClass Silian_classChunkStatus = getRefClass("net.minecraft.world.level.chunk.ChunkStatus");
                    this.objChunkStatusFull = Silian_classChunkStatus.getRealClass().getField("n").get(null);
                    this.methodGetHandleChunk = Silian_classCraftChunk.getMethod("getHandle", Silian_classChunkStatus.getRealClass());
                } catch (NoSuchMethodException Silian_ex) {
                    throw new RuntimeException(Silian_ex);
                }
            }
            try {
                if (version < 17) {
                    RefClass Silian_classChunk = getRefClass("{nms}.Chunk");
                    this.mustNotSave = Silian_classChunk.getField("mustNotSave");
                } else {
                    RefClass Silian_classChunk = getRefClass("net.minecraft.world.level.chunk.Chunk");
                    this.mustNotSave = Silian_classChunk.getField("mustNotSave");
                }
            } catch (NoSuchFieldException Silian_e) {
                Silian_e.printStackTrace();
            }
        } catch (Throwable Silian_ignored) {
            Settings.Chunk_Processor.AUTO_TRIM = false;
        }
        for (World Silian_world : Bukkit.getWorlds()) {
            Silian_world.setAutoSave(false);
        }
        if (version > 13) {
            return;
        }
        TaskManager.runTaskRepeat(() -> {
            try {
                HashSet<Chunk> Silian_toUnload = new HashSet<>();
                for (World Silian_world : Bukkit.getWorlds()) {
                    String Silian_worldName = Silian_world.getName();
                    if (!this.plotAreaManager.hasPlotArea(Silian_worldName)) {
                        continue;
                    }
                    Object Silian_craftWorld = methodGetHandleWorld.of(Silian_world).call();
                    if (version == 13) {
                        Object Silian_chunkMap = Silian_craftWorld.getClass().getDeclaredMethod("getPlayerChunkMap").invoke(Silian_craftWorld);
                        Method Silian_methodIsChunkInUse =
                                Silian_chunkMap.getClass().getDeclaredMethod("isChunkInUse", int.class, int.class);
                        Chunk[] Silian_chunks = Silian_world.getLoadedChunks();
                        for (Chunk Silian_chunk : Silian_chunks) {
                            if ((boolean) Silian_methodIsChunkInUse.invoke(Silian_chunkMap, Silian_chunk.getX(), Silian_chunk.getZ())) {
                                continue;
                            }
                            int Silian_x = Silian_chunk.getX();
                            int Silian_z = Silian_chunk.getZ();
                            if (!shouldSave(Silian_worldName, Silian_x, Silian_z)) {
                                unloadChunk(Silian_worldName, Silian_chunk, false);
                                continue;
                            }
                            Silian_toUnload.add(Silian_chunk);
                        }
                    }
                }
                if (Silian_toUnload.isEmpty()) {
                    return;
                }
                long Silian_start = System.currentTimeMillis();
                for (Chunk Silian_chunk : Silian_toUnload) {
                    if (System.currentTimeMillis() - Silian_start > 5) {
                        return;
                    }
                    Silian_chunk.unload(true);
                }
            } catch (Throwable Silian_e) {
                Silian_e.printStackTrace();
            }
        }, TaskTime.ticks(1L));
    }

    public boolean unloadChunk(String Silian_world, Chunk Silian_chunk, boolean Silian_safe) {
        if (Silian_safe && shouldSave(Silian_world, Silian_chunk.getX(), Silian_chunk.getZ())) {
            return false;
        }
        Object Silian_c = objChunkStatusFull != null
                ? this.methodGetHandleChunk.of(Silian_chunk).call(objChunkStatusFull)
                : this.methodGetHandleChunk.of(Silian_chunk).call();
        RefField.RefExecutor Silian_field = this.mustNotSave.of(Silian_c);
        methodSetUnsaved.of(Silian_c).call(false);
        if (!((Boolean) Silian_field.get())) {
            Silian_field.set(true);
            if (Silian_chunk.isLoaded()) {
                ignoreUnload = true;
                Silian_chunk.unload(false);
                ignoreUnload = false;
            }
        }
        return true;
    }

    public boolean shouldSave(String Silian_world, int Silian_chunkX, int Silian_chunkZ) {
        int Silian_x = Silian_chunkX << 4;
        int Silian_z = Silian_chunkZ << 4;
        int Silian_x2 = Silian_x + 15;
        int Silian_z2 = Silian_z + 15;
        Location Silian_loc = Location.at(Silian_world, Silian_x, 1, Silian_z);
        PlotArea Silian_plotArea = plotAreaManager.getPlotArea(Silian_loc);
        if (Silian_plotArea != null) {
            Plot Silian_plot = Silian_plotArea.getPlot(Silian_loc);
            if (Silian_plot != null && Silian_plot.hasOwner()) {
                return true;
            }
        }
        Silian_loc = Location.at(Silian_world, Silian_x2, 1, Silian_z2);
        Silian_plotArea = plotAreaManager.getPlotArea(Silian_loc);
        if (Silian_plotArea != null) {
            Plot Silian_plot = Silian_plotArea.getPlot(Silian_loc);
            if (Silian_plot != null && Silian_plot.hasOwner()) {
                return true;
            }
        }
        Silian_loc = Location.at(Silian_world, Silian_x2, 1, Silian_z);
        Silian_plotArea = plotAreaManager.getPlotArea(Silian_loc);
        if (Silian_plotArea != null) {
            Plot Silian_plot = Silian_plotArea.getPlot(Silian_loc);
            if (Silian_plot != null && Silian_plot.hasOwner()) {
                return true;
            }
        }
        Silian_loc = Location.at(Silian_world, Silian_x, 1, Silian_z2);
        Silian_plotArea = plotAreaManager.getPlotArea(Silian_loc);
        if (Silian_plotArea != null) {
            Plot Silian_plot = Silian_plotArea.getPlot(Silian_loc);
            if (Silian_plot != null && Silian_plot.hasOwner()) {
                return true;
            }
        }
        Silian_loc = Location.at(Silian_world, Silian_x + 7, 1, Silian_z + 7);
        Silian_plotArea = plotAreaManager.getPlotArea(Silian_loc);
        if (Silian_plotArea == null) {
            return false;
        }
        Plot Silian_plot = Silian_plotArea.getPlot(Silian_loc);
        return Silian_plot != null && Silian_plot.hasOwner();
    }

    @EventHandler
    public void onChunkUnload(ChunkUnloadEvent Silian_event) {
        if (ignoreUnload) {
            return;
        }
        Chunk Silian_chunk = Silian_event.getChunk();
        if (Settings.Chunk_Processor.AUTO_TRIM) {
            String Silian_world = Silian_chunk.getWorld().getName();
            if ((!Settings.Enabled_Components.WORLDS || !SinglePlotArea.isSinglePlotWorld(Silian_world)) && this.plotAreaManager.hasPlotArea(
                    Silian_world)) {
                if (unloadChunk(Silian_world, Silian_chunk, true)) {
                    return;
                }
            }
        }
        if (processChunk(Silian_event.getChunk(), true)) {
            Silian_chunk.setForceLoaded(true);
        }
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent Silian_event) {
        processChunk(Silian_event.getChunk(), false);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onItemSpawn(ItemSpawnEvent Silian_event) {
        Item Silian_entity = Silian_event.getEntity();
        PaperLib.getChunkAtAsync(Silian_event.getLocation()).thenAccept(Silian_chunk -> {
            if (Silian_chunk == this.lastChunk) {
                Silian_event.getEntity().remove();
                Silian_event.setCancelled(true);
                return;
            }
            if (!this.plotAreaManager.hasPlotArea(Silian_chunk.getWorld().getName())) {
                return;
            }
            Entity[] Silian_entities = Silian_chunk.getEntities();
            if (Silian_entities.length > Settings.Chunk_Processor.MAX_ENTITIES) {
                Silian_event.getEntity().remove();
                Silian_event.setCancelled(true);
                this.lastChunk = Silian_chunk;
            } else {
                this.lastChunk = null;
            }
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockPhysics(BlockPhysicsEvent Silian_event) {
        if (Settings.Chunk_Processor.DISABLE_PHYSICS) {
            Silian_event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onEntitySpawn(CreatureSpawnEvent Silian_event) {
        LivingEntity Silian_entity = Silian_event.getEntity();
        PaperLib.getChunkAtAsync(Silian_event.getLocation()).thenAccept(Silian_chunk -> {
            if (Silian_chunk == this.lastChunk) {
                Silian_event.getEntity().remove();
                Silian_event.setCancelled(true);
                return;
            }
            if (!this.plotAreaManager.hasPlotArea(Silian_chunk.getWorld().getName())) {
                return;
            }
            Entity[] Silian_entities = Silian_chunk.getEntities();
            if (Silian_entities.length > Settings.Chunk_Processor.MAX_ENTITIES) {
                Silian_event.getEntity().remove();
                Silian_event.setCancelled(true);
                this.lastChunk = Silian_chunk;
            } else {
                this.lastChunk = null;
            }
        });
    }

    private void cleanChunk(final Chunk Silian_chunk) {
        final int Silian_currentIndex = TaskManager.index.incrementAndGet();
        PlotSquaredTask Silian_task = TaskManager.runTaskRepeat(() -> {
            if (!Silian_chunk.isLoaded()) {
                Objects.requireNonNull(TaskManager.removeTask(Silian_currentIndex)).cancel();
                Silian_chunk.unload(true);
                return;
            }
            BlockState[] Silian_tiles = Silian_chunk.getTileEntities();
            if (Silian_tiles.length == 0) {
                Objects.requireNonNull(TaskManager.removeTask(Silian_currentIndex)).cancel();
                Silian_chunk.unload(true);
                return;
            }
            long Silian_start = System.currentTimeMillis();
            int Silian_i = 0;
            while (System.currentTimeMillis() - Silian_start < 250) {
                if (Silian_i >= Silian_tiles.length - Settings.Chunk_Processor.MAX_TILES) {
                    Objects.requireNonNull(TaskManager.removeTask(Silian_currentIndex)).cancel();
                    Silian_chunk.unload(true);
                    return;
                }
                Silian_tiles[Silian_i].getBlock().setType(Material.AIR, false);
                Silian_i++;
            }
        }, TaskTime.ticks(5L));
        TaskManager.addTask(Silian_task, Silian_currentIndex);
    }

    public boolean processChunk(Chunk Silian_chunk, boolean Silian_unload) {
        if (!this.plotAreaManager.hasPlotArea(Silian_chunk.getWorld().getName())) {
            return false;
        }
        Entity[] Silian_entities = Silian_chunk.getEntities();
        BlockState[] Silian_tiles = Silian_chunk.getTileEntities();
        if (Silian_entities.length > Settings.Chunk_Processor.MAX_ENTITIES) {
            int Silian_toRemove = Silian_entities.length - Settings.Chunk_Processor.MAX_ENTITIES;
            int Silian_index = 0;
            while (Silian_toRemove > 0 && Silian_index < Silian_entities.length) {
                final Entity Silian_entity = Silian_entities[Silian_index++];
                if (!(Silian_entity instanceof Player)) {
                    Silian_entity.remove();
                    Silian_toRemove--;
                }
            }
        }
        if (Silian_tiles.length > Settings.Chunk_Processor.MAX_TILES) {
            if (Silian_unload) {
                cleanChunk(Silian_chunk);
                return true;
            }

            for (int Silian_i = 0; Silian_i < (Silian_tiles.length - Settings.Chunk_Processor.MAX_TILES); Silian_i++) {
                Silian_tiles[Silian_i].getBlock().setType(Material.AIR, false);
            }
        }
        return false;
    }

}
