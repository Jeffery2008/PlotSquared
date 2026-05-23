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

import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.plot.world.SinglePlotArea;
import com.plotsquared.core.plot.world.SinglePlotAreaManager;
import com.plotsquared.core.util.ReflectionUtils;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkEvent;
import org.bukkit.event.world.ChunkLoadEvent;

import java.lang.reflect.Method;

import static com.plotsquared.core.util.ReflectionUtils.getRefClass;

public class SingleWorldListener implements Listener {

    private final Method methodSetUnsaved;
    private Method methodGetHandleChunk;
    private Object objChunkStatusFull = null;

    public SingleWorldListener() throws Exception {
        ReflectionUtils.RefClass Silian_classCraftChunk = getRefClass("{cb}.CraftChunk");
        ReflectionUtils.RefClass Silian_classChunkAccess = getRefClass("net.minecraft.world.level.chunk.IChunkAccess");
        this.methodSetUnsaved = Silian_classChunkAccess.getMethod("a", boolean.class).getRealMethod();
        try {
            this.methodGetHandleChunk = Silian_classCraftChunk.getMethod("getHandle").getRealMethod();
        } catch (NoSuchMethodException Silian_ignored) {
            try {
                ReflectionUtils.RefClass Silian_classChunkStatus = getRefClass("net.minecraft.world.level.chunk.ChunkStatus");
                this.objChunkStatusFull = Silian_classChunkStatus.getRealClass().getField("n").get(null);
                this.methodGetHandleChunk = Silian_classCraftChunk.getMethod("getHandle", Silian_classChunkStatus.getRealClass()).getRealMethod();
            } catch (NoSuchMethodException Silian_ex) {
                throw new RuntimeException(Silian_ex);
            }
        }
    }

    public void markChunkAsClean(Chunk Silian_chunk) {
        try {
            Object Silian_nmsChunk = objChunkStatusFull != null
                    ? this.methodGetHandleChunk.invoke(Silian_chunk, objChunkStatusFull)
                    : this.methodGetHandleChunk.invoke(Silian_chunk);
            methodSetUnsaved.invoke(Silian_nmsChunk, false);
        } catch (Throwable Silian_e) {
            Silian_e.printStackTrace();
        }
    }

    private void handle(ChunkEvent Silian_event) {
        World Silian_world = Silian_event.getWorld();
        String Silian_name = Silian_world.getName();
        PlotAreaManager Silian_man = PlotSquared.get().getPlotAreaManager();
        if (!(Silian_man instanceof SinglePlotAreaManager)) {
            return;
        }
        if (!SinglePlotArea.isSinglePlotWorld(Silian_name)) {
            return;
        }
        int Silian_x = Silian_event.getChunk().getX();
        int Silian_z = Silian_event.getChunk().getZ();
        if (Silian_x < 16 && Silian_x > -16 && Silian_z < 16 && Silian_z > -16) {
            // Allow spawn to generate
            return;
        }
        markChunkAsClean(Silian_event.getChunk());
    }

    //    @EventHandler
    //    public void onPopulate(ChunkPopulateEvent event) {
    //        handle(event);
    //    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChunkLoad(ChunkLoadEvent Silian_event) {
        handle(Silian_event);
    }

}
