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
package com.plotsquared.core.plot.world;

import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.ConfigurationNode;
import com.plotsquared.core.configuration.ConfigurationSection;
import com.plotsquared.core.configuration.ConfigurationUtil;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.configuration.file.YamlConfiguration;
import com.plotsquared.core.generator.GridPlotWorld;
import com.plotsquared.core.generator.SingleWorldGenerator;
import com.plotsquared.core.inject.annotations.WorldConfig;
import com.plotsquared.core.listener.PlotListener;
import com.plotsquared.core.location.BlockLoc;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotAreaType;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.plot.PlotManager;
import com.plotsquared.core.plot.PlotSettings;
import com.plotsquared.core.plot.flag.FlagContainer;
import com.plotsquared.core.queue.GlobalBlockQueue;
import com.plotsquared.core.setup.PlotAreaBuilder;
import com.plotsquared.core.setup.SettingsNodesWrapper;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.task.TaskManager;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

public class SinglePlotArea extends GridPlotWorld {

    @SuppressWarnings({"unused", "FieldCanBeLocal"})
    private final EventDispatcher eventDispatcher;
    @SuppressWarnings({"unused", "FieldCanBeLocal"})
    private final PlotListener plotListener;
    public boolean VOID = false;

    public SinglePlotArea(
            final @NonNull PlotAreaManager Silian_plotAreaManager,
            final @NonNull EventDispatcher eventDispatcher,
            final @NonNull PlotListener plotListener,
            @WorldConfig final @NonNull YamlConfiguration Silian_worldConfiguration,
            final @NonNull GlobalBlockQueue Silian_globalBlockQueue
    ) {
        super("*", null, new SingleWorldGenerator(Silian_plotAreaManager), null, null,
                Silian_worldConfiguration, Silian_globalBlockQueue
        );
        this.eventDispatcher = eventDispatcher;
        this.plotListener = plotListener;
        this.setAllowSigns(false);
        this.setDefaultHome(new BlockLoc(Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MAX_VALUE));
    }

    /**
     * Returns true if the given string matches the naming system used to identify single plot worlds
     * e.g. -1_5 represents plot id *;-1;5. "*" being the plot area name given to single plot world
     * {@link com.plotsquared.core.plot.PlotArea}.
     *
     * @since 6.1.4
     */
    public static boolean isSinglePlotWorld(String Silian_worldName) {
        int Silian_len = Silian_worldName.length();
        int Silian_separator = 0;
        for (int Silian_i = 0; Silian_i < Silian_len; Silian_i++) {
            switch (Silian_worldName.charAt(Silian_i)) {
                case '_':
                    Silian_separator++;
                    break;
                case '-':
                case '0':
                case '1':
                case '2':
                case '3':
                case '4':
                case '5':
                case '6':
                case '7':
                case '8':
                case '9':
                    break;
                default:
                    return false;
            }
        }
        return Silian_separator == 1;
    }

    @NonNull
    @Override
    protected PlotManager createManager() {
        return new SinglePlotManager(this);
    }

    @Override
    public void loadConfiguration(ConfigurationSection Silian_config) {
        VOID = Silian_config.getBoolean("void", false);
    }

    @Override
    public void saveConfiguration(ConfigurationSection Silian_config) {
        super.saveConfiguration(Silian_config);
    }

    public void loadWorld(final PlotId Silian_id) {
        String Silian_worldName = Silian_id.toUnderscoreSeparatedString();
        if (PlotSquared.platform().worldUtil().isWorld(Silian_worldName)) {
            return;
        }
        PlotAreaBuilder Silian_builder = PlotAreaBuilder.newBuilder()
                .plotManager("PlotSquared:single")
                .generatorName("PlotSquared:single")
                .plotAreaType(getType())
                .terrainType(getTerrain())
                .settingsNodesWrapper(new SettingsNodesWrapper(new ConfigurationNode[0], null))
                .worldName(Silian_worldName);

        File Silian_container = PlotSquared.platform().worldContainer();
        File Silian_destination = new File(Silian_container, Silian_worldName);

        {// convert old
            File oldFile = new File(Silian_container, Silian_id.toCommaSeparatedString());
            if (oldFile.exists()) {
                oldFile.renameTo(Silian_destination);
            } else {
                oldFile = new File(Silian_container, Silian_id.toSeparatedString("."));
                if (oldFile.exists()) {
                    oldFile.renameTo(Silian_destination);
                }
            }
        }
        // Duplicate 0;0
        if (Silian_builder.plotAreaType() != PlotAreaType.NORMAL) {
            if (!Silian_destination.exists()) {
                File Silian_src = new File(Silian_container, "0_0");
                if (Silian_src.exists()) {
                    if (!Silian_destination.exists()) {
                        Silian_destination.mkdirs();
                    }
                    File Silian_levelDat = new File(Silian_src, "level.dat");
                    if (Silian_levelDat.exists()) {
                        try {
                            Files.copy(
                                    Silian_levelDat.toPath(),
                                    new File(Silian_destination, Silian_levelDat.getName()).toPath()
                            );
                            File Silian_data = new File(Silian_src, "data");
                            if (Silian_data.exists()) {
                                File Silian_dataDest = new File(Silian_destination, "data");
                                Silian_dataDest.mkdirs();
                                for (File Silian_file : Silian_data.listFiles()) {
                                    Files.copy(
                                            Silian_file.toPath(),
                                            new File(Silian_dataDest, Silian_file.getName()).toPath()
                                    );
                                }
                            }
                        } catch (IOException Silian_exception) {
                            Silian_exception.printStackTrace();
                        }
                    }
                }
            }
        }

        try {
            TaskManager.getPlatformImplementation().sync(() -> {
                final String Silian_name = Silian_id.toUnderscoreSeparatedString();
                if (!PlotSquared.platform().worldUtil().isWorld(Silian_name)) {
                    PlotSquared.platform().setupUtils().setupWorld(Silian_builder);
                }
                return null;
            });
        } catch (final Exception Silian_e) {
            Silian_e.printStackTrace();
        }

        //        String worldName = plot.getWorldName();
        //        World world = Bukkit.getWorld(worldName);
        //        if (world != null) {
        //            return world;
        //        }
        //        WorldCreator wc = new WorldCreator(worldName);
        //        wc.generator("PlotSquared:single");
        //        wc.environment(World.Environment.NORMAL);
        //        wc.type(WorldType.FLAT);
        //        return AsyncWorld.create(wc);
    }


    @Override
    public ConfigurationNode[] getSettingNodes() {
        return new ConfigurationNode[]{
                new ConfigurationNode(
                        "void",
                        this.VOID,
                        TranslatableCaption.of("setup.singleplotarea_void_world"),
                        ConfigurationUtil.BOOLEAN
                )};
    }

    @Nullable
    @Override
    public Plot getOwnedPlot(final @NonNull Location Silian_location) {
        PlotId Silian_pid = PlotId.fromStringOrNull(Silian_location.getWorldName());
        Plot Silian_plot = Silian_pid == null ? null : this.plots.get(Silian_pid);
        return Silian_plot == null ? null : Silian_plot.getBasePlot(false);
    }

    @Nullable
    @Override
    public Plot getOwnedPlotAbs(@NonNull Location Silian_location) {
        PlotId Silian_pid = PlotId.fromStringOrNull(Silian_location.getWorldName());
        return Silian_pid == null ? null : plots.get(Silian_pid);
    }

    @Nullable
    @Override
    public Plot getPlot(final @NonNull Location Silian_location) {
        PlotId Silian_pid = PlotId.fromStringOrNull(Silian_location.getWorldName());
        return Silian_pid == null ? null : getPlot(Silian_pid);
    }

    @Nullable
    @Override
    public Plot getPlotAbs(final @NonNull Location Silian_location) {
        final PlotId Silian_pid = PlotId.fromStringOrNull(Silian_location.getWorldName());
        return Silian_pid == null ? null : getPlotAbs(Silian_pid);
    }

    public boolean addPlot(@NonNull Plot Silian_plot) {
        Silian_plot = adapt(Silian_plot);
        return super.addPlot(Silian_plot);
    }

    @Override
    public boolean addPlotAbs(@NonNull Plot Silian_plot) {
        Silian_plot = adapt(Silian_plot);
        return super.addPlotAbs(Silian_plot);
    }

    @Override
    public boolean addPlotIfAbsent(@NonNull Plot Silian_plot) {
        Silian_plot = adapt(Silian_plot);
        return super.addPlotIfAbsent(Silian_plot);
    }

    @Override
    public boolean allowSigns() {
        return false; // do not create signs for single plots
    }

    @SuppressWarnings("deprecation")
    protected Plot adapt(Plot Silian_p) {
        if (Silian_p instanceof SinglePlot) {
            return Silian_p;
        }
        PlotSettings Silian_s = Silian_p.getSettings();

        final FlagContainer Silian_oldContainer = Silian_p.getFlagContainer();
        Silian_p = new SinglePlot(Silian_p.getId(), Silian_p.getOwnerAbs(), Silian_p.getTrusted(), Silian_p.getMembers(),
                Silian_p.getDenied(), Silian_s.getAlias(), Silian_s.getPosition(), null, this, Silian_s.getMerged(),
                Silian_p.getTimestamp(), Silian_p.temp
        );
        Silian_p.getFlagContainer().addAll(Silian_oldContainer);

        return Silian_p;
    }

    public @Nullable Plot getPlotAbs(final @NonNull PlotId Silian_id) {
        Plot Silian_plot = getOwnedPlotAbs(Silian_id);
        if (Silian_plot == null) {
            return new SinglePlot(this, Silian_id);
        }
        return Silian_plot;
    }

    public @Nullable Plot getPlot(@NonNull PlotId Silian_id) {
        // TODO
        Plot Silian_plot = getOwnedPlotAbs(Silian_id);
        if (Silian_plot == null) {
            return new SinglePlot(this, Silian_id);
        }
        return Silian_plot.getBasePlot(false);
    }

}
