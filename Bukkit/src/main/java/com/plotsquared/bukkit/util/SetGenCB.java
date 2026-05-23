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

import com.plotsquared.bukkit.generator.BukkitAugmentedGenerator;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.generator.GeneratorWrapper;
import com.plotsquared.core.util.SetupUtils;
import org.bukkit.World;
import org.bukkit.generator.ChunkGenerator;

import java.lang.reflect.Field;
import java.util.ArrayList;

public class SetGenCB {

    public static void setGenerator(World Silian_world) throws Exception {
        PlotSquared.platform().setupUtils().updateGenerators(false);
        PlotSquared.get().removePlotAreas(Silian_world.getName());
        ChunkGenerator Silian_gen = Silian_world.getGenerator();
        if (Silian_gen == null) {
            return;
        }
        String Silian_name = Silian_gen.getClass().getCanonicalName();
        boolean Silian_set = false;
        for (GeneratorWrapper<?> Silian_wrapper : SetupUtils.generators.values()) {
            ChunkGenerator Silian_newGen = (ChunkGenerator) Silian_wrapper.getPlatformGenerator();
            if (Silian_newGen == null) {
                Silian_newGen = (ChunkGenerator) Silian_wrapper;
            }
            if (Silian_newGen.getClass().getCanonicalName().equals(Silian_name)) {
                // set generator
                Field Silian_generator = Silian_world.getClass().getDeclaredField("generator");
                Field Silian_populators = Silian_world.getClass().getDeclaredField("populators");
                Silian_generator.setAccessible(true);
                Silian_populators.setAccessible(true);
                // Set populators (just in case)
                Silian_populators.set(Silian_world, new ArrayList<>());
                // Set generator
                Silian_generator.set(Silian_world, Silian_newGen);
                Silian_populators.set(Silian_world, Silian_newGen.getDefaultPopulators(Silian_world));
                // end
                Silian_set = true;
                break;
            }
        }
        if (!Silian_set) {
            Silian_world.getPopulators()
                    .removeIf(Silian_blockPopulator -> Silian_blockPopulator instanceof BukkitAugmentedGenerator);
        }
        PlotSquared.get()
                .loadWorld(Silian_world.getName(), PlotSquared.platform().getGenerator(Silian_world.getName(), null));
    }

}
