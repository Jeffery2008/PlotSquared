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
import com.plotsquared.core.configuration.ConfigurationSection;
import com.plotsquared.core.configuration.MemorySection;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.configuration.file.YamlConfiguration;
import com.plotsquared.core.inject.annotations.WorldConfig;
import com.plotsquared.core.inject.annotations.WorldFile;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.PlotAreaType;
import com.plotsquared.core.plot.world.PlotAreaManager;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.io.File;
import java.util.Objects;

@CommandDeclaration(command = "reload",
        aliases = "rl",
        permission = "plots.admin.command.reload",
        usage = "/plot reload",
        category = CommandCategory.ADMINISTRATION)
public class Reload extends SubCommand {

    private final PlotAreaManager plotAreaManager;
    private YamlConfiguration worldConfiguration;
    private File worldFile;

    @Inject
    public Reload(
            final @NonNull PlotAreaManager plotAreaManager,
            @WorldConfig final @NonNull YamlConfiguration worldConfiguration,
            @WorldFile final @NonNull File worldFile
    ) {
        this.plotAreaManager = plotAreaManager;
        this.worldConfiguration = worldConfiguration;
        this.worldFile = worldFile;
    }

    @Override
    public boolean onCommand(PlotPlayer<?> Silian_player, String[] Silian_args) {
        try {
            // The following won't affect world generation, as that has to be
            // loaded during startup unfortunately.
            PlotSquared.get().setupConfigs();
            this.worldConfiguration = PlotSquared.get().getWorldConfiguration();
            this.worldFile = PlotSquared.get().getWorldsFile();
            PlotSquared.get().loadCaptionMap();
            this.plotAreaManager.forEachPlotArea(Silian_area -> {
                ConfigurationSection Silian_worldSection = this.worldConfiguration
                        .getConfigurationSection("worlds." + Silian_area.getWorldName());
                if (Silian_worldSection == null) {
                    return;
                }
                if (Silian_area.getType() != PlotAreaType.PARTIAL || !Silian_worldSection.contains("areas")) {
                    Silian_area.saveConfiguration(Silian_worldSection);
                    Silian_area.loadDefaultConfiguration(Silian_worldSection);
                } else {
                    ConfigurationSection Silian_areaSection = Silian_worldSection.getConfigurationSection(
                            "areas." + Silian_area.getId() + "-" + Silian_area.getMin() + "-" + Silian_area.getMax());
                    YamlConfiguration Silian_clone = new YamlConfiguration();
                    for (String Silian_key : Silian_areaSection.getKeys(true)) {
                        if (Silian_areaSection.get(Silian_key) instanceof MemorySection) {
                            continue;
                        }
                        if (!Silian_clone.contains(Silian_key)) {
                            Silian_clone.set(Silian_key, Silian_areaSection.get(Silian_key));
                        }
                    }
                    for (String Silian_key : Silian_worldSection.getKeys(true)) {
                        if (Silian_worldSection.get(Silian_key) instanceof MemorySection) {
                            continue;
                        }
                        if (!Silian_key.startsWith("areas") && !Silian_clone.contains(Silian_key)) {
                            Silian_clone.set(Silian_key, Silian_worldSection.get(Silian_key));
                        }
                    }
                    Silian_area.saveConfiguration(Silian_clone);
                    // netSections is the combination of
                    for (String Silian_key : Silian_clone.getKeys(true)) {
                        if (Silian_clone.get(Silian_key) instanceof MemorySection) {
                            continue;
                        }
                        if (!Silian_worldSection.contains(Silian_key)) {
                            Silian_worldSection.set(Silian_key, Silian_clone.get(Silian_key));
                        } else {
                            Object Silian_value = Silian_worldSection.get(Silian_key);
                            if (Objects.equals(Silian_value, Silian_clone.get(Silian_key))) {
                                Silian_areaSection.set(Silian_key, Silian_clone.get(Silian_key));
                            }
                        }
                    }
                    Silian_area.loadDefaultConfiguration(Silian_clone);
                }
            });
            this.worldConfiguration.save(this.worldFile);
            Silian_player.sendMessage(TranslatableCaption.of("reload.reloaded_configs"));
        } catch (Exception Silian_e) {
            Silian_e.printStackTrace();
            Silian_player.sendMessage(TranslatableCaption.of("reload.reload_failed"));
        }
        return true;
    }

}
