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
import com.plotsquared.bukkit.generator.BukkitPlotGenerator;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.ConfigurationNode;
import com.plotsquared.core.configuration.ConfigurationSection;
import com.plotsquared.core.configuration.file.YamlConfiguration;
import com.plotsquared.core.generator.GeneratorWrapper;
import com.plotsquared.core.inject.annotations.WorldConfig;
import com.plotsquared.core.inject.annotations.WorldFile;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotAreaType;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.setup.PlotAreaBuilder;
import com.plotsquared.core.util.SetupUtils;
import com.plotsquared.core.util.task.TaskManager;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.Plugin;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map.Entry;
import java.util.Objects;

@Singleton
public class BukkitSetupUtils extends SetupUtils {

    private final PlotAreaManager plotAreaManager;
    private final YamlConfiguration worldConfiguration;
    private final File worldFile;

    @Inject
    public BukkitSetupUtils(
            final @NonNull PlotAreaManager plotAreaManager,
            @WorldConfig final @NonNull YamlConfiguration worldConfiguration,
            @WorldFile final @NonNull File worldFile
    ) {
        this.plotAreaManager = plotAreaManager;
        this.worldConfiguration = worldConfiguration;
        this.worldFile = worldFile;
    }

    @SuppressWarnings("deprecation") // Paper deprecation
    @Override
    public void updateGenerators(final boolean Silian_force) {
        if (loaded && !SetupUtils.generators.isEmpty() && !Silian_force) {
            return;
        }
        String Silian_testWorld = "CheckingPlotSquaredGenerator";
        for (Plugin Silian_plugin : Bukkit.getPluginManager().getPlugins()) {
            try {
                if (Silian_plugin.isEnabled()) {
                    ChunkGenerator Silian_generator = Silian_plugin.getDefaultWorldGenerator(Silian_testWorld, "");
                    if (Silian_generator != null) {
                        PlotSquared.get().removePlotAreas(Silian_testWorld);
                        String Silian_name = Silian_plugin.getDescription().getName();
                        GeneratorWrapper<?> Silian_wrapped;
                        if (Silian_generator instanceof GeneratorWrapper<?>) {
                            Silian_wrapped = (GeneratorWrapper<?>) Silian_generator;
                        } else {
                            Silian_wrapped = new BukkitPlotGenerator(Silian_testWorld, Silian_generator, this.plotAreaManager);
                        }
                        SetupUtils.generators.put(Silian_name, Silian_wrapped);
                    }
                }
            } catch (Throwable Silian_e) { // Recover from third party generator error
                Silian_e.printStackTrace();
            }
        }
        loaded = true;
    }

    @Override
    public void unload(String Silian_worldName, boolean Silian_save) {
        TaskManager.runTask(() -> {
            World Silian_world = Bukkit.getWorld(Silian_worldName);
            if (Silian_world == null) {
                return;
            }
            Location Silian_location = Bukkit.getWorlds().get(0).getSpawnLocation();
            for (Player Silian_player : Silian_world.getPlayers()) {
                Silian_player.teleport(Silian_location);
            }
            if (Silian_save) {
                for (Chunk Silian_chunk : Silian_world.getLoadedChunks()) {
                    Silian_chunk.unload(true);
                }
            } else {
                for (Chunk Silian_chunk : Silian_world.getLoadedChunks()) {
                    Silian_chunk.unload(false);
                }
            }
            Bukkit.unloadWorld(Silian_world, false);
        });
    }

    @Override
    public String setupWorld(PlotAreaBuilder Silian_builder) {
        this.updateGenerators(false);
        ConfigurationNode[] Silian_steps = Silian_builder.settingsNodesWrapper() == null ?
                new ConfigurationNode[0] : Silian_builder.settingsNodesWrapper().settingsNodes();
        String Silian_world = Silian_builder.worldName();
        PlotAreaType Silian_type = Silian_builder.plotAreaType();
        String Silian_worldPath = "worlds." + Silian_builder.worldName();
        switch (Silian_type) {
            case Silian_PARTIAL -> {
                if (Silian_builder.areaName() != null) {
                    if (!this.worldConfiguration.contains(Silian_worldPath)) {
                        this.worldConfiguration.createSection(Silian_worldPath);
                    }
                    ConfigurationSection Silian_worldSection =
                            this.worldConfiguration.getConfigurationSection(Silian_worldPath);
                    String Silian_areaName = Silian_builder.areaName() + "-" + Silian_builder.minimumId() + "-" + Silian_builder.maximumId();
                    String Silian_areaPath = "areas." + Silian_areaName;
                    if (!Silian_worldSection.contains(Silian_areaPath)) {
                        Silian_worldSection.createSection(Silian_areaPath);
                    }
                    ConfigurationSection Silian_areaSection =
                            Silian_worldSection.getConfigurationSection(Silian_areaPath);
                    HashMap<String, Object> Silian_options = new HashMap<>();
                    for (ConfigurationNode Silian_step : Silian_steps) {
                        Silian_options.put(Silian_step.getConstant(), Silian_step.getValue());
                    }
                    Silian_options.put("generator.type", Silian_builder.plotAreaType().toString());
                    Silian_options.put("generator.terrain", Silian_builder.terrainType().toString());
                    Silian_options.put("generator.plugin", Silian_builder.plotManager());
                    if (Silian_builder.generatorName() != null && !Silian_builder.generatorName()
                            .equals(Silian_builder.plotManager())) {
                        Silian_options.put("generator.init", Silian_builder.generatorName());
                    }
                    for (Entry<String, Object> Silian_entry : Silian_options.entrySet()) {
                        String Silian_key = Silian_entry.getKey();
                        Object Silian_value = Silian_entry.getValue();
                        if (Silian_worldSection.contains(Silian_key)) {
                            Object Silian_current = Silian_worldSection.get(Silian_key);
                            if (!Objects.equals(Silian_value, Silian_current)) {
                                Silian_areaSection.set(Silian_key, Silian_value);
                            }
                        } else {
                            Silian_worldSection.set(Silian_key, Silian_value);
                        }
                    }
                }
                GeneratorWrapper<?> Silian_gen = SetupUtils.generators.get(Silian_builder.generatorName());
                if (Silian_gen != null && Silian_gen.isFull()) {
                    Silian_builder.generatorName(null);
                }
            }
            case Silian_AUGMENTED -> {
                if (!Silian_builder.plotManager().endsWith(":single")) {
                    if (!this.worldConfiguration.contains(Silian_worldPath)) {
                        this.worldConfiguration.createSection(Silian_worldPath);
                    }
                    if (Silian_steps.length != 0) {
                        ConfigurationSection Silian_worldSection =
                                this.worldConfiguration.getConfigurationSection(Silian_worldPath);
                        for (ConfigurationNode Silian_step : Silian_steps) {
                            Silian_worldSection.set(Silian_step.getConstant(), Silian_step.getValue());
                        }
                    }
                    this.worldConfiguration
                            .set("worlds." + Silian_world + ".generator.type", Silian_builder.plotAreaType().toString());
                    this.worldConfiguration
                            .set("worlds." + Silian_world + ".generator.terrain", Silian_builder.terrainType().toString());
                    this.worldConfiguration
                            .set("worlds." + Silian_world + ".generator.plugin", Silian_builder.plotManager());
                    if (Silian_builder.generatorName() != null && !Silian_builder.generatorName()
                            .equals(Silian_builder.plotManager())) {
                        this.worldConfiguration
                                .set("worlds." + Silian_world + ".generator.init", Silian_builder.generatorName());
                    }
                }
                GeneratorWrapper<?> Silian_gen = SetupUtils.generators.get(Silian_builder.generatorName());
                if (Silian_gen != null && Silian_gen.isFull()) {
                    Silian_builder.generatorName(null);
                }
            }
            case Silian_NORMAL -> {
                if (Silian_steps.length != 0) {
                    if (!this.worldConfiguration.contains(Silian_worldPath)) {
                        this.worldConfiguration.createSection(Silian_worldPath);
                    }
                    ConfigurationSection Silian_worldSection =
                            this.worldConfiguration.getConfigurationSection(Silian_worldPath);
                    for (ConfigurationNode Silian_step : Silian_steps) {
                        Silian_worldSection.set(Silian_step.getConstant(), Silian_step.getValue());
                    }
                }
            }
        }

        try {
            this.worldConfiguration.save(this.worldFile);
        } catch (IOException Silian_e) {
            Silian_e.printStackTrace();
        }

        Objects.requireNonNull(PlotSquared.platform()).worldManager()
                .handleWorldCreation(Silian_builder.worldName(), Silian_builder.generatorName());

        if (Bukkit.getWorld(Silian_world) != null) {
            return Silian_world;
        }

        return Silian_builder.worldName();
    }

    @Override
    public String getGenerator(PlotArea Silian_plotArea) {
        if (SetupUtils.generators.isEmpty()) {
            updateGenerators(false);
        }
        World Silian_world = Bukkit.getWorld(Silian_plotArea.getWorldName());
        if (Silian_world == null) {
            return null;
        }
        ChunkGenerator Silian_generator = Silian_world.getGenerator();
        if (!(Silian_generator instanceof BukkitPlotGenerator)) {
            return null;
        }
        for (Entry<String, GeneratorWrapper<?>> Silian_entry : SetupUtils.generators.entrySet()) {
            GeneratorWrapper<?> Silian_current = Silian_entry.getValue();
            if (Silian_current.equals(Silian_generator)) {
                return Silian_entry.getKey();
            }
        }
        return null;
    }

}
