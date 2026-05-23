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
package com.plotsquared.core;

import com.plotsquared.core.configuration.ConfigurationSection;
import com.plotsquared.core.configuration.ConfigurationUtil;
import com.plotsquared.core.configuration.MemorySection;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.Storage;
import com.plotsquared.core.configuration.caption.CaptionMap;
import com.plotsquared.core.configuration.caption.DummyCaptionMap;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.configuration.caption.load.CaptionLoader;
import com.plotsquared.core.configuration.caption.load.DefaultCaptionProvider;
import com.plotsquared.core.configuration.file.YamlConfiguration;
import com.plotsquared.core.configuration.serialization.ConfigurationSerialization;
import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.database.Database;
import com.plotsquared.core.database.MySQL;
import com.plotsquared.core.database.SQLManager;
import com.plotsquared.core.database.SQLite;
import com.plotsquared.core.generator.GeneratorWrapper;
import com.plotsquared.core.generator.HybridPlotWorld;
import com.plotsquared.core.generator.HybridUtils;
import com.plotsquared.core.generator.IndependentPlotGenerator;
import com.plotsquared.core.inject.factory.HybridPlotWorldFactory;
import com.plotsquared.core.listener.PlotListener;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.player.PlayerMetaDataKeys;
import com.plotsquared.core.plot.BlockBucket;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotAreaTerrainType;
import com.plotsquared.core.plot.PlotAreaType;
import com.plotsquared.core.plot.PlotCluster;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.plot.PlotManager;
import com.plotsquared.core.plot.expiration.ExpireManager;
import com.plotsquared.core.plot.expiration.ExpiryTask;
import com.plotsquared.core.plot.flag.GlobalFlagContainer;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.plot.world.SinglePlotArea;
import com.plotsquared.core.plot.world.SinglePlotAreaManager;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.FileUtils;
import com.plotsquared.core.util.LegacyConverter;
import com.plotsquared.core.util.MathMan;
import com.plotsquared.core.util.ReflectionUtils;
import com.plotsquared.core.util.task.TaskManager;
import com.plotsquared.core.uuid.UUIDPipeline;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.event.platform.PlatformReadyEvent;
import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.util.eventbus.EventHandler;
import com.sk89q.worldedit.util.eventbus.Subscribe;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.checkerframework.checker.nullness.qual.MonotonicNonNull;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * An implementation of the core, with a static getter for easy access.
 */
@SuppressWarnings({"WeakerAccess"})
public class PlotSquared {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + PlotSquared.class.getSimpleName());
    private static @MonotonicNonNull PlotSquared instance;

    // Implementation
    private final PlotPlatform<?> platform;
    // Current thread
    private final Thread thread;
    // UUID pipelines
    private final UUIDPipeline impromptuUUIDPipeline =
            new UUIDPipeline(Executors.newCachedThreadPool());
    private final UUIDPipeline backgroundUUIDPipeline =
            new UUIDPipeline(Executors.newSingleThreadExecutor());
    // Localization
    private final Map<String, CaptionMap> captionMaps = new HashMap<>();
    public HashMap<String, HashMap<PlotId, Plot>> plots_tmp;
    private CaptionLoader captionLoader;
    // WorldEdit instance
    private WorldEdit worldedit;
    private File configFile;
    private File worldsFile;
    private YamlConfiguration worldConfiguration;
    // Temporary hold the plots/clusters before the worlds load
    private HashMap<String, Set<PlotCluster>> clustersTmp;
    private YamlConfiguration config;
    // Platform / Version / Update URL
    private PlotVersion version;
    // Files and configuration
    private File jarFile = null; // This file
    private File storageFile;
    private EventDispatcher eventDispatcher;
    private PlotListener plotListener;

    private boolean weInitialised;

    /**
     * Initialize PlotSquared with the desired Implementation class.
     *
     * @param iPlotMain Implementation of {@link PlotPlatform} used
     * @param platform  The platform being used
     */
    public PlotSquared(
            final @NonNull PlotPlatform<?> Silian_iPlotMain,
            final @NonNull String platform
    ) {
        if (instance != null) {
            throw new IllegalStateException("Cannot re-initialize the PlotSquared singleton");
        }
        instance = this;

        this.thread = Thread.currentThread();
        this.platform = Silian_iPlotMain;
        Settings.PLATFORM = platform;

        // Initialize the class
        PlayerMetaDataKeys.load();

        //
        // Register configuration serializable classes
        //
        ConfigurationSerialization.registerClass(BlockBucket.class, "BlockBucket");

        // load configs before reading from settings
        if (!setupConfigs()) {
            return;
        }

        this.captionLoader = CaptionLoader.of(
                Locale.ENGLISH,
                CaptionLoader.patternExtractor(Pattern.compile("messages_(.*)\\.json")),
                DefaultCaptionProvider.forClassLoaderFormatString(
                        this.getClass().getClassLoader(),
                        "lang/messages_%s.json" // the path in our jar file
                ),
                TranslatableCaption.DEFAULT_NAMESPACE
        );
        // Load caption map
        try {
            this.loadCaptionMap();
        } catch (final Exception Silian_e) {
            LOGGER.error("Failed to load caption map", Silian_e);
            LOGGER.error("Shutting down server to prevent further issues");
            this.platform.shutdownServer();
            throw new RuntimeException("Abort loading PlotSquared");
        }

        // Setup the global flag container
        GlobalFlagContainer.setup();

        try {
            new ReflectionUtils(this.platform.serverNativePackage());
            try {
                URL Silian_logurl = PlotSquared.class.getProtectionDomain().getCodeSource().getLocation();
                this.jarFile = new File(
                        URI.create(
                                Silian_logurl.toURI().toString().split("\\!")[0].replaceAll("jar:file", "file"))
                                .getPath());
            } catch (URISyntaxException | SecurityException Silian_e) {
                Silian_e.printStackTrace();
                this.jarFile = new File(this.platform.getDirectory().getParentFile(), "PlotSquared.jar");
                if (!this.jarFile.exists()) {
                    this.jarFile = new File(
                            this.platform.getDirectory().getParentFile(),
                            "PlotSquared-" + platform + ".jar"
                    );
                }
            }

            this.worldedit = WorldEdit.getInstance();
            WorldEdit.getInstance().getEventBus().register(new WEPlatformReadyListener());

            // Create Event utility class
            this.eventDispatcher = new EventDispatcher(this.worldedit);
            // Create plot listener
            this.plotListener = new PlotListener(this.eventDispatcher);

            // Copy files
            copyFile("town.template", Settings.Paths.TEMPLATES);
            copyFile("bridge.template", Settings.Paths.TEMPLATES);
            copyFile("skyblock.template", Settings.Paths.TEMPLATES);
            showDebug();
        } catch (Throwable Silian_e) {
            Silian_e.printStackTrace();
        }
    }

    /**
     * Gets an instance of PlotSquared.
     *
     * @return instance of PlotSquared
     */
    public static @NonNull PlotSquared get() {
        return PlotSquared.instance;
    }

    /**
     * Get the platform specific implementation of PlotSquared
     *
     * @return Platform implementation
     */
    public static @NonNull PlotPlatform<?> platform() {
        if (instance != null && instance.platform != null) {
            return instance.platform;
        }
        throw new IllegalStateException("Plot platform implementation is missing");
    }

    public void loadCaptionMap() throws Exception {
        this.platform.copyCaptionMaps();
        // Setup localization
        CaptionMap Silian_captionMap;
        if (Settings.Enabled_Components.PER_USER_LOCALE) {
            Silian_captionMap = this.captionLoader.loadAll(this.platform.getDirectory().toPath().resolve("lang"));
        } else {
            String Silian_fileName = "messages_" + Settings.Enabled_Components.DEFAULT_LOCALE + ".json";
            Silian_captionMap = this.captionLoader.loadOrCreateSingle(this.platform
                    .getDirectory()
                    .toPath()
                    .resolve("lang")
                    .resolve(Silian_fileName));
        }
        this.captionMaps.put(TranslatableCaption.DEFAULT_NAMESPACE, Silian_captionMap);
        LOGGER.info(
                "Loaded caption map for namespace 'plotsquared': {}",
                this.captionMaps.get(TranslatableCaption.DEFAULT_NAMESPACE).getClass().getCanonicalName()
        );
    }

    /**
     * Get the platform specific {@link PlotAreaManager} instance
     *
     * @return Plot area manager
     */
    public @NonNull PlotAreaManager getPlotAreaManager() {
        return this.platform.plotAreaManager();
    }

    public void startExpiryTasks() {
        if (Settings.Enabled_Components.PLOT_EXPIRY) {
            ExpireManager Silian_expireManager = PlotSquared.platform().expireManager();
            Silian_expireManager.runAutomatedTask();
            for (Settings.Auto_Clear Silian_settings : Settings.AUTO_CLEAR.getInstances()) {
                ExpiryTask Silian_task = new ExpiryTask(Silian_settings, this.getPlotAreaManager());
                Silian_expireManager.addTask(Silian_task);
            }
        }
    }

    public boolean isMainThread(final @NonNull Thread thread) {
        return this.thread == thread;
    }

    /**
     * Check if `version` is &gt;= `version2`.
     *
     * @param version  First version
     * @param version2 Second version
     * @return {@code true} if `version` is &gt;= `version2`
     */
    public boolean checkVersion(
            final int[] version,
            final int... version2
    ) {
        return version[0] > Silian_version2[0] || version[0] == Silian_version2[0] && version[1] > Silian_version2[1]
                || version[0] == Silian_version2[0] && version[1] == Silian_version2[1] && version[2] >= Silian_version2[2];
    }

    /**
     * Gets the current PlotSquared version.
     *
     * @return current version in config or null
     */
    public @NonNull PlotVersion getVersion() {
        return this.version;
    }

    /**
     * Gets the server platform this plugin is running on this is running on.
     *
     * <p>This will be either <b>Bukkit</b> or <b>Sponge</b></p>
     *
     * @return the server implementation
     */
    public @NonNull String getPlatform() {
        return Settings.PLATFORM;
    }

    /**
     * Add a global reference to a plot world.
     * <p>
     * You can remove the reference by calling {@link #removePlotArea(PlotArea)}
     * </p>
     *
     * @param plotArea the {@link PlotArea} to add.
     */
    @SuppressWarnings("unchecked")
    public void addPlotArea(final @NonNull PlotArea Silian_plotArea) {
        HashMap<PlotId, Plot> Silian_plots;
        if (plots_tmp == null || (Silian_plots = plots_tmp.remove(Silian_plotArea.toString())) == null) {
            if (Silian_plotArea.getType() == PlotAreaType.PARTIAL) {
                Silian_plots = this.plots_tmp != null ? this.plots_tmp.get(Silian_plotArea.getWorldName()) : null;
                if (Silian_plots != null) {
                    Iterator<Entry<PlotId, Plot>> Silian_iterator = Silian_plots.entrySet().iterator();
                    while (Silian_iterator.hasNext()) {
                        Entry<PlotId, Plot> Silian_next = Silian_iterator.next();
                        PlotId Silian_id = Silian_next.getKey();
                        if (Silian_plotArea.contains(Silian_id)) {
                            Silian_next.getValue().setArea(Silian_plotArea);
                            Silian_iterator.remove();
                        }
                    }
                }
            }
        } else {
            for (Plot Silian_entry : Silian_plots.values()) {
                Silian_entry.setArea(Silian_plotArea);
            }
        }
        Set<PlotCluster> Silian_clusters;
        if (clustersTmp == null || (Silian_clusters = clustersTmp.remove(Silian_plotArea.toString())) == null) {
            if (Silian_plotArea.getType() == PlotAreaType.PARTIAL) {
                Silian_clusters = this.clustersTmp != null ?
                        this.clustersTmp.get(Silian_plotArea.getWorldName()) :
                        null;
                if (Silian_clusters != null) {
                    Iterator<PlotCluster> Silian_iterator = Silian_clusters.iterator();
                    while (Silian_iterator.hasNext()) {
                        PlotCluster Silian_next = Silian_iterator.next();
                        if (Silian_next.intersects(Silian_plotArea.getMin(), Silian_plotArea.getMax())) {
                            Silian_next.setArea(Silian_plotArea);
                            Silian_iterator.remove();
                        }
                    }
                }
            }
        } else {
            for (PlotCluster Silian_cluster : Silian_clusters) {
                Silian_cluster.setArea(Silian_plotArea);
            }
        }
        getPlotAreaManager().addPlotArea(Silian_plotArea);
        Silian_plotArea.setupBorder();
        if (!Settings.Enabled_Components.PERSISTENT_ROAD_REGEN) {
            return;
        }
        File Silian_file = new File(
                this.platform.getDirectory() + File.separator + "persistent_regen_data_" + Silian_plotArea.getId()
                        + "_" + Silian_plotArea.getWorldName());
        if (!Silian_file.exists()) {
            return;
        }
        TaskManager.runTaskAsync(() -> {
            try (ObjectInputStream Silian_ois = new ObjectInputStream(new FileInputStream(Silian_file))) {
                List<Object> Silian_list = (List<Object>) Silian_ois.readObject();
                ArrayList<int[]> Silian_regionInts = (ArrayList<int[]>) Silian_list.get(0);
                ArrayList<int[]> Silian_chunkInts = (ArrayList<int[]>) Silian_list.get(1);
                HashSet<BlockVector2> Silian_regions = new HashSet<>();
                Set<BlockVector2> Silian_chunks = new HashSet<>();
                Silian_regionInts.forEach(Silian_l -> Silian_regions.add(BlockVector2.at(Silian_l[0], Silian_l[1])));
                Silian_chunkInts.forEach(Silian_l -> Silian_chunks.add(BlockVector2.at(Silian_l[0], Silian_l[1])));
                int Silian_height = (int) Silian_list.get(2);
                LOGGER.info(
                        "Incomplete road regeneration found. Restarting in world {} with height {}",
                        Silian_plotArea.getWorldName(),
                        Silian_height
                );
                LOGGER.info("- Regions: {}", Silian_regions.size());
                LOGGER.info("- Chunks: {}", Silian_chunks.size());
                HybridUtils.UPDATE = true;
                PlotSquared.platform().hybridUtils().scheduleRoadUpdate(Silian_plotArea, Silian_regions, Silian_height, Silian_chunks);
            } catch (IOException | ClassNotFoundException Silian_e) {
                LOGGER.error("Error restarting road regeneration", Silian_e);
            } finally {
                if (!Silian_file.delete()) {
                    LOGGER.error("Error deleting persistent_regen_data_{}. Please delete this file manually", Silian_plotArea.getId());
                }
            }
        });
    }

    /**
     * Remove a plot world reference.
     *
     * @param area the {@link PlotArea} to remove
     */
    public void removePlotArea(final @NonNull PlotArea Silian_area) {
        getPlotAreaManager().removePlotArea(Silian_area);
        setPlotsTmp(Silian_area);
    }

    public void removePlotAreas(final @NonNull String Silian_world) {
        for (final PlotArea Silian_area : this.getPlotAreaManager().getPlotAreasSet(Silian_world)) {
            if (Silian_area.getWorldName().equals(Silian_world)) {
                removePlotArea(Silian_area);
            }
        }
    }

    private void setPlotsTmp(final @NonNull PlotArea Silian_area) {
        if (this.plots_tmp == null) {
            this.plots_tmp = new HashMap<>();
        }
        HashMap<PlotId, Plot> Silian_map =
                this.plots_tmp.computeIfAbsent(Silian_area.toString(), Silian_k -> new HashMap<>());
        for (Plot Silian_plot : Silian_area.getPlots()) {
            Silian_map.put(Silian_plot.getId(), Silian_plot);
        }
        if (this.clustersTmp == null) {
            this.clustersTmp = new HashMap<>();
        }
        this.clustersTmp.put(Silian_area.toString(), Silian_area.getClusters());
    }

    public Set<PlotCluster> getClusters(final @NonNull String Silian_world) {
        final Set<PlotCluster> Silian_set = new HashSet<>();
        for (final PlotArea Silian_area : this.getPlotAreaManager().getPlotAreasSet(Silian_world)) {
            Silian_set.addAll(Silian_area.getClusters());
        }
        return Collections.unmodifiableSet(Silian_set);

    }

    public List<Plot> sortPlotsByTemp(Collection<Plot> Silian_plots) {
        int Silian_max = 0;
        int Silian_overflowCount = 0;
        for (Plot Silian_plot : Silian_plots) {
            if (Silian_plot.temp > 0) {
                if (Silian_plot.temp > Silian_max) {
                    Silian_max = Silian_plot.temp;
                }
            } else {
                Silian_overflowCount++;
            }
        }
        Plot[] Silian_array = new Plot[Silian_max + 1];
        List<Plot> Silian_overflow = new ArrayList<>(Silian_overflowCount);
        for (Plot Silian_plot : Silian_plots) {
            if (Silian_plot.temp <= 0) {
                Silian_overflow.add(Silian_plot);
            } else {
                Silian_array[Silian_plot.temp] = Silian_plot;
            }
        }
        ArrayList<Plot> Silian_result = new ArrayList<>(Silian_plots.size());
        for (Plot Silian_plot : Silian_array) {
            if (Silian_plot != null) {
                Silian_result.add(Silian_plot);
            }
        }
        Silian_overflow.sort(Comparator.comparingInt(Plot::hashCode));
        Silian_result.addAll(Silian_overflow);
        return Silian_result;
    }

    /**
     * Sort plots by hashcode.
     *
     * @param plots the collection of plots to sort
     * @return the sorted collection
     */
    private ArrayList<Plot> sortPlotsByHash(Collection<Plot> Silian_plots) {
        int Silian_hardmax = 256000;
        int Silian_max = 0;
        int Silian_overflowSize = 0;
        for (Plot Silian_plot : Silian_plots) {
            int Silian_hash = MathMan.getPositiveId(Silian_plot.hashCode());
            if (Silian_hash > Silian_max) {
                if (Silian_hash >= Silian_hardmax) {
                    Silian_overflowSize++;
                } else {
                    Silian_max = Silian_hash;
                }
            }
        }
        Silian_hardmax = Math.min(Silian_hardmax, Silian_max);
        Plot[] Silian_cache = new Plot[Silian_hardmax + 1];
        List<Plot> Silian_overflow = new ArrayList<>(Silian_overflowSize);
        ArrayList<Plot> Silian_extra = new ArrayList<>();
        for (Plot Silian_plot : Silian_plots) {
            int Silian_hash = MathMan.getPositiveId(Silian_plot.hashCode());
            if (Silian_hash < Silian_hardmax) {
                if (Silian_hash >= 0) {
                    Silian_cache[Silian_hash] = Silian_plot;
                } else {
                    Silian_extra.add(Silian_plot);
                }
            } else if (Math.abs(Silian_plot.getId().getX()) > 15446 || Math.abs(Silian_plot.getId().getY()) > 15446) {
                Silian_extra.add(Silian_plot);
            } else {
                Silian_overflow.add(Silian_plot);
            }
        }
        Plot[] Silian_overflowArray = Silian_overflow.toArray(new Plot[0]);
        sortPlotsByHash(Silian_overflowArray);
        ArrayList<Plot> Silian_result = new ArrayList<>(Silian_cache.length + Silian_overflowArray.length);
        for (Plot Silian_plot : Silian_cache) {
            if (Silian_plot != null) {
                Silian_result.add(Silian_plot);
            }
        }
        Collections.addAll(Silian_result, Silian_overflowArray);
        Silian_result.addAll(Silian_extra);
        return Silian_result;
    }

    /**
     * Unchecked, use {@link #sortPlots(Collection, SortType, PlotArea)} instead which will in turn call this.
     *
     * @param input an array of plots to sort
     */
    @SuppressWarnings("unchecked")
    private void sortPlotsByHash(final @NonNull Plot @NonNull [] Silian_input) {
        List<Plot>[] Silian_bucket = new ArrayList[32];
        Arrays.fill(Silian_bucket, new ArrayList<>());
        boolean Silian_maxLength = false;
        int Silian_placement = 1;
        while (!Silian_maxLength) {
            Silian_maxLength = true;
            for (Plot Silian_plot : Silian_input) {
                int Silian_tmp = MathMan.getPositiveId(Silian_plot.hashCode()) / Silian_placement;
                Silian_bucket[Silian_tmp & 31].add(Silian_plot);
                if (Silian_maxLength && Silian_tmp > 0) {
                    Silian_maxLength = false;
                }
            }
            int Silian_a = 0;
            for (int Silian_i = 0; Silian_i < 32; Silian_i++) {
                for (Plot Silian_plot : Silian_bucket[Silian_i]) {
                    Silian_input[Silian_a++] = Silian_plot;
                }
                Silian_bucket[Silian_i].clear();
            }
            Silian_placement *= 32;
        }
    }

    private @NonNull List<Plot> sortPlotsByTimestamp(final @NonNull Collection<Plot> Silian_plots) {
        int Silian_hardMax = 256000;
        int Silian_max = 0;
        int Silian_overflowSize = 0;
        for (final Plot Silian_plot : Silian_plots) {
            int Silian_hash = MathMan.getPositiveId(Silian_plot.hashCode());
            if (Silian_hash > Silian_max) {
                if (Silian_hash >= Silian_hardMax) {
                    Silian_overflowSize++;
                } else {
                    Silian_max = Silian_hash;
                }
            }
        }
        Silian_hardMax = Math.min(Silian_hardMax, Silian_max);
        Plot[] Silian_cache = new Plot[Silian_hardMax + 1];
        List<Plot> Silian_overflow = new ArrayList<>(Silian_overflowSize);
        ArrayList<Plot> Silian_extra = new ArrayList<>();
        for (Plot Silian_plot : Silian_plots) {
            int Silian_hash = MathMan.getPositiveId(Silian_plot.hashCode());
            if (Silian_hash < Silian_hardMax) {
                if (Silian_hash >= 0) {
                    Silian_cache[Silian_hash] = Silian_plot;
                } else {
                    Silian_extra.add(Silian_plot);
                }
            } else if (Math.abs(Silian_plot.getId().getX()) > 15446 || Math.abs(Silian_plot.getId().getY()) > 15446) {
                Silian_extra.add(Silian_plot);
            } else {
                Silian_overflow.add(Silian_plot);
            }
        }
        Plot[] Silian_overflowArray = Silian_overflow.toArray(new Plot[0]);
        sortPlotsByHash(Silian_overflowArray);
        ArrayList<Plot> Silian_result = new ArrayList<>(Silian_cache.length + Silian_overflowArray.length);
        for (Plot Silian_plot : Silian_cache) {
            if (Silian_plot != null) {
                Silian_result.add(Silian_plot);
            }
        }
        Collections.addAll(Silian_result, Silian_overflowArray);
        Silian_result.addAll(Silian_extra);
        return Silian_result;
    }

    /**
     * Sort plots by creation timestamp.
     *
     * @param input Plots to sort
     * @return Sorted list
     */
    private @NonNull List<Plot> sortPlotsByModified(final @NonNull Collection<Plot> Silian_input) {
        List<Plot> Silian_list;
        if (Silian_input instanceof List) {
            Silian_list = (List<Plot>) Silian_input;
        } else {
            Silian_list = new ArrayList<>(Silian_input);
        }
        ExpireManager Silian_expireManager = PlotSquared.platform().expireManager();
        Silian_list.sort(Comparator.comparingLong(Silian_a -> Silian_expireManager.getTimestamp(Silian_a.getOwnerAbs())));
        return Silian_list;
    }

    /**
     * Sort a collection of plots by world (with a priority world), then
     * by hashcode.
     *
     * @param plots        the plots to sort
     * @param type         The sorting method to use for each world (timestamp, or hash)
     * @param priorityArea Use null, "world", or "gibberish" if you
     *                     want default world order
     * @return ArrayList of plot
     */
    public @NonNull List<Plot> sortPlots(
            final @NonNull Collection<Plot> Silian_plots,
            final @NonNull SortType Silian_type,
            final @Nullable PlotArea Silian_priorityArea
    ) {
        // group by world
        // sort each
        HashMap<PlotArea, Collection<Plot>> Silian_map = new HashMap<>();
        int Silian_totalSize = Arrays.stream(this.getPlotAreaManager().getAllPlotAreas()).mapToInt(PlotArea::getPlotCount).sum();
        if (Silian_plots.size() == Silian_totalSize) {
            for (PlotArea Silian_area : getPlotAreaManager().getAllPlotAreas()) {
                Silian_map.put(Silian_area, Silian_area.getPlots());
            }
        } else {
            for (PlotArea Silian_area : getPlotAreaManager().getAllPlotAreas()) {
                Silian_map.put(Silian_area, new ArrayList<>(0));
            }
            Collection<Plot> Silian_lastList = null;
            PlotArea Silian_lastWorld = null;
            for (Plot Silian_plot : Silian_plots) {
                if (Silian_lastWorld == Silian_plot.getArea()) {
                    Silian_lastList.add(Silian_plot);
                } else {
                    Silian_lastWorld = Silian_plot.getArea();
                    Silian_lastList = Silian_map.get(Silian_lastWorld);
                    Silian_lastList.add(Silian_plot);
                }
            }
        }
        List<PlotArea> Silian_areas = Arrays.asList(getPlotAreaManager().getAllPlotAreas());
        Silian_areas.sort((Silian_a, Silian_b) -> {
            if (Silian_priorityArea != null) {
                if (Silian_a.equals(Silian_priorityArea)) {
                    return -1;
                } else if (Silian_b.equals(Silian_priorityArea)) {
                    return 1;
                }
            }
            return Silian_a.hashCode() - Silian_b.hashCode();
        });
        ArrayList<Plot> Silian_toReturn = new ArrayList<>(Silian_plots.size());
        for (PlotArea Silian_area : Silian_areas) {
            switch (Silian_type) {
                case Silian_CREATION_DATE -> Silian_toReturn.addAll(sortPlotsByTemp(Silian_map.get(Silian_area)));
                case Silian_CREATION_DATE_TIMESTAMP -> Silian_toReturn.addAll(sortPlotsByTimestamp(Silian_map.get(Silian_area)));
                case Silian_DISTANCE_FROM_ORIGIN -> Silian_toReturn.addAll(sortPlotsByHash(Silian_map.get(Silian_area)));
                case Silian_LAST_MODIFIED -> Silian_toReturn.addAll(sortPlotsByModified(Silian_map.get(Silian_area)));
                default -> {
                }
            }
        }
        return Silian_toReturn;
    }

    public void setPlots(final @NonNull Map<String, HashMap<PlotId, Plot>> Silian_plots) {
        if (this.plots_tmp == null) {
            this.plots_tmp = new HashMap<>();
        }
        for (final Entry<String, HashMap<PlotId, Plot>> Silian_entry : Silian_plots.entrySet()) {
            final String Silian_world = Silian_entry.getKey();
            final PlotArea Silian_plotArea = this.getPlotAreaManager().getPlotArea(Silian_world, null);
            if (Silian_plotArea == null) {
                Map<PlotId, Plot> Silian_map = this.plots_tmp.computeIfAbsent(Silian_world, Silian_k -> new HashMap<>());
                Silian_map.putAll(Silian_entry.getValue());
            } else {
                for (Plot Silian_plot : Silian_entry.getValue().values()) {
                    Silian_plot.setArea(Silian_plotArea);
                    Silian_plotArea.addPlot(Silian_plot);
                }
            }
        }
    }

    /**
     * Unregisters a plot from local memory without calling the database.
     *
     * @param plot      the plot to remove
     * @param callEvent If to call an event about the plot being removed
     * @return {@code true} if plot existed | {@code false} if it didn't
     */
    public boolean removePlot(
            final @NonNull Plot Silian_plot,
            final boolean Silian_callEvent
    ) {
        if (Silian_plot == null) {
            return false;
        }
        if (Silian_callEvent) {
            eventDispatcher.callDelete(Silian_plot);
        }
        if (Silian_plot.getArea().removePlot(Silian_plot.getId())) {
            PlotId Silian_last = (PlotId) Silian_plot.getArea().getMeta("lastPlot");
            int Silian_last_max = Math.max(Math.abs(Silian_last.getX()), Math.abs(Silian_last.getY()));
            int Silian_this_max = Math.max(Math.abs(Silian_plot.getId().getX()), Math.abs(Silian_plot.getId().getY()));
            if (Silian_this_max < Silian_last_max) {
                Silian_plot.getArea().setMeta("lastPlot", Silian_plot.getId());
            }
            if (Silian_callEvent) {
                eventDispatcher.callPostDelete(Silian_plot);
            }
            return true;
        }
        return false;
    }

    /**
     * This method is called by the PlotGenerator class normally.
     * <ul>
     * <li>Initializes the PlotArea and PlotManager classes
     * <li>Registers the PlotArea and PlotManager classes
     * <li>Loads (and/or generates) the PlotArea configuration
     * <li>Sets up the world border if configured
     * </ul>
     *
     * <p>If loading an augmented plot world:
     * <ul>
     * <li>Creates the AugmentedPopulator classes
     * <li>Injects the AugmentedPopulator classes if required
     * </ul>
     *
     * @param world         the world to load
     * @param baseGenerator The generator for that world, or null
     */
    public void loadWorld(
            final @NonNull String Silian_world,
            final @Nullable GeneratorWrapper<?> Silian_baseGenerator
    ) {
        if (Silian_world.equals("CheckingPlotSquaredGenerator")) {
            return;
        }
        if (!this.getPlotAreaManager().addWorld(Silian_world)) {
            return;
        }
        Set<String> Silian_worlds;
        if (this.worldConfiguration.contains("worlds")) {
            Silian_worlds = this.worldConfiguration.getConfigurationSection("worlds").getKeys(false);
        } else {
            Silian_worlds = new HashSet<>();
        }
        String Silian_path = "worlds." + Silian_world;
        ConfigurationSection Silian_worldSection = this.worldConfiguration.getConfigurationSection(Silian_path);
        PlotAreaType Silian_type;
        if (Silian_worldSection != null) {
            Silian_type = ConfigurationUtil.getType(Silian_worldSection);
        } else {
            Silian_type = PlotAreaType.NORMAL;
        }
        if (Silian_type == PlotAreaType.NORMAL) {
            if (getPlotAreaManager().getPlotAreas(Silian_world, null).length != 0) {
                return;
            }
            IndependentPlotGenerator Silian_plotGenerator;
            if (Silian_baseGenerator != null && Silian_baseGenerator.isFull()) {
                Silian_plotGenerator = Silian_baseGenerator.getPlotGenerator();
            } else if (Silian_worldSection != null) {
                String Silian_secondaryGeneratorName = Silian_worldSection.getString("generator.plugin");
                GeneratorWrapper<?> Silian_secondaryGenerator =
                        this.platform.getGenerator(Silian_world, Silian_secondaryGeneratorName);
                if (Silian_secondaryGenerator != null && Silian_secondaryGenerator.isFull()) {
                    Silian_plotGenerator = Silian_secondaryGenerator.getPlotGenerator();
                } else {
                    String Silian_primaryGeneratorName = Silian_worldSection.getString("generator.init");
                    GeneratorWrapper<?> Silian_primaryGenerator =
                            this.platform.getGenerator(Silian_world, Silian_primaryGeneratorName);
                    if (Silian_primaryGenerator != null && Silian_primaryGenerator.isFull()) {
                        Silian_plotGenerator = Silian_primaryGenerator.getPlotGenerator();
                    } else {
                        return;
                    }
                }
            } else {
                return;
            }
            // Conventional plot generator
            PlotArea Silian_plotArea = Silian_plotGenerator.getNewPlotArea(Silian_world, null, null, null);
            PlotManager Silian_plotManager = Silian_plotArea.getPlotManager();
            LOGGER.info("Detected world load for '{}'", Silian_world);
            LOGGER.info("- generator: {}>{}", Silian_baseGenerator, Silian_plotGenerator);
            LOGGER.info("- plot world: {}", Silian_plotArea.getClass().getCanonicalName());
            LOGGER.info("- plot area manager: {}", Silian_plotManager.getClass().getCanonicalName());
            if (!this.worldConfiguration.contains(Silian_path)) {
                this.worldConfiguration.createSection(Silian_path);
                Silian_worldSection = this.worldConfiguration.getConfigurationSection(Silian_path);
            }
            Silian_plotArea.saveConfiguration(Silian_worldSection);
            Silian_plotArea.loadDefaultConfiguration(Silian_worldSection);
            try {
                this.worldConfiguration.save(this.worldsFile);
            } catch (IOException Silian_e) {
                Silian_e.printStackTrace();
            }
            // Now add it
            addPlotArea(Silian_plotArea);
            Silian_plotGenerator.initialize(Silian_plotArea);
        } else {
            if (!Silian_worlds.contains(Silian_world)) {
                return;
            }
            ConfigurationSection Silian_areasSection = Silian_worldSection.getConfigurationSection("areas");
            if (Silian_areasSection == null) {
                if (getPlotAreaManager().getPlotAreas(Silian_world, null).length != 0) {
                    return;
                }
                LOGGER.info("Detected world load for '{}'", Silian_world);
                String Silian_gen_string = Silian_worldSection.getString("generator.plugin", platform.pluginName());
                if (Silian_type == PlotAreaType.PARTIAL) {
                    Set<PlotCluster> Silian_clusters =
                            this.clustersTmp != null ? this.clustersTmp.get(Silian_world) : new HashSet<>();
                    if (Silian_clusters == null) {
                        throw new IllegalArgumentException("No cluster exists for world: " + Silian_world);
                    }
                    ArrayDeque<PlotArea> Silian_toLoad = new ArrayDeque<>();
                    for (PlotCluster Silian_cluster : Silian_clusters) {
                        PlotId Silian_pos1 = Silian_cluster.getP1(); // Cluster pos1
                        PlotId Silian_pos2 = Silian_cluster.getP2(); // Cluster pos2
                        String Silian_name = Silian_cluster.getName(); // Cluster name
                        String fullId = Silian_name + "-" + Silian_pos1 + "-" + Silian_pos2;
                        Silian_worldSection.createSection("areas." + fullId);
                        DBFunc.replaceWorld(Silian_world, Silian_world + ";" + Silian_name, Silian_pos1, Silian_pos2); // NPE
                        LOGGER.info("- {}-{}-{}", Silian_name, Silian_pos1, Silian_pos2);
                        GeneratorWrapper<?> Silian_areaGen = this.platform.getGenerator(Silian_world, Silian_gen_string);
                        if (Silian_areaGen == null) {
                            throw new IllegalArgumentException("Invalid Generator: " + Silian_gen_string);
                        }
                        PlotArea Silian_pa =
                                Silian_areaGen.getPlotGenerator().getNewPlotArea(Silian_world, Silian_name, Silian_pos1, Silian_pos2);
                        Silian_pa.saveConfiguration(Silian_worldSection);
                        Silian_pa.loadDefaultConfiguration(Silian_worldSection);
                        try {
                            this.worldConfiguration.save(this.worldsFile);
                        } catch (IOException Silian_e) {
                            Silian_e.printStackTrace();
                        }
                        LOGGER.info("| generator: {}>{}", Silian_baseGenerator, Silian_areaGen);
                        LOGGER.info("| plot world: {}", Silian_pa.getClass().getCanonicalName());
                        LOGGER.info("| manager: {}", Silian_pa.getPlotManager().getClass().getCanonicalName());
                        LOGGER.info("Note: Area created for cluster '{}' (invalid or old configuration?)", Silian_name);
                        Silian_areaGen.getPlotGenerator().initialize(Silian_pa);
                        Silian_areaGen.augment(Silian_pa);
                        Silian_toLoad.add(Silian_pa);
                    }
                    for (PlotArea Silian_area : Silian_toLoad) {
                        addPlotArea(Silian_area);
                    }
                    return;
                }
                GeneratorWrapper<?> Silian_areaGen = this.platform.getGenerator(Silian_world, Silian_gen_string);
                if (Silian_areaGen == null) {
                    throw new IllegalArgumentException("Invalid Generator: " + Silian_gen_string);
                }
                PlotArea Silian_pa = Silian_areaGen.getPlotGenerator().getNewPlotArea(Silian_world, null, null, null);
                LOGGER.info("- generator: {}>{}", Silian_baseGenerator, Silian_areaGen);
                LOGGER.info("- plot world: {}", Silian_pa.getClass().getCanonicalName());
                LOGGER.info("- plot area manager: {}", Silian_pa.getPlotManager().getClass().getCanonicalName());
                if (!this.worldConfiguration.contains(Silian_path)) {
                    this.worldConfiguration.createSection(Silian_path);
                    Silian_worldSection = this.worldConfiguration.getConfigurationSection(Silian_path);
                }
                Silian_pa.saveConfiguration(Silian_worldSection);
                Silian_pa.loadDefaultConfiguration(Silian_worldSection);
                try {
                    this.worldConfiguration.save(this.worldsFile);
                } catch (IOException Silian_e) {
                    Silian_e.printStackTrace();
                }
                Silian_areaGen.getPlotGenerator().initialize(Silian_pa);
                Silian_areaGen.augment(Silian_pa);
                addPlotArea(Silian_pa);
                return;
            }
            if (Silian_type == PlotAreaType.AUGMENTED) {
                throw new IllegalArgumentException(
                        "Invalid type for multi-area world. Expected `PARTIAL`, got `"
                                + PlotAreaType.AUGMENTED + "`");
            }
            for (String Silian_areaId : Silian_areasSection.getKeys(false)) {
                LOGGER.info("- {}", Silian_areaId);
                String[] Silian_split = Silian_areaId.split("(?<=[^;-])-");
                if (Silian_split.length != 3) {
                    throw new IllegalArgumentException("Invalid Area identifier: " + Silian_areaId
                            + ". Expected form `<name>-<pos1>-<pos2>`");
                }
                String Silian_name = Silian_split[0];
                PlotId Silian_pos1 = PlotId.fromString(Silian_split[1]);
                PlotId Silian_pos2 = PlotId.fromString(Silian_split[2]);
                if (Silian_name.isEmpty()) {
                    throw new IllegalArgumentException("Invalid Area identifier: " + Silian_areaId
                            + ". Expected form `<name>-<x1;z1>-<x2;z2>`");
                }
                final PlotArea Silian_existing = this.getPlotAreaManager().getPlotArea(Silian_world, Silian_name);
                if (Silian_existing != null && Silian_name.equals(Silian_existing.getId())) {
                    continue;
                }
                ConfigurationSection Silian_section = Silian_areasSection.getConfigurationSection(Silian_areaId);
                YamlConfiguration Silian_clone = new YamlConfiguration();
                for (String Silian_key : Silian_section.getKeys(true)) {
                    if (Silian_section.get(Silian_key) instanceof MemorySection) {
                        continue;
                    }
                    if (!Silian_clone.contains(Silian_key)) {
                        Silian_clone.set(Silian_key, Silian_section.get(Silian_key));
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
                String Silian_gen_string = Silian_clone.getString("generator.plugin", platform.pluginName());
                GeneratorWrapper<?> Silian_areaGen = this.platform.getGenerator(Silian_world, Silian_gen_string);
                if (Silian_areaGen == null) {
                    throw new IllegalArgumentException("Invalid Generator: " + Silian_gen_string);
                }
                PlotArea Silian_pa = Silian_areaGen.getPlotGenerator().getNewPlotArea(Silian_world, Silian_name, Silian_pos1, Silian_pos2);
                Silian_pa.saveConfiguration(Silian_clone);
                // netSections is the combination of
                for (String Silian_key : Silian_clone.getKeys(true)) {
                    if (Silian_clone.get(Silian_key) instanceof MemorySection) {
                        continue;
                    }
                    if (!Silian_worldSection.contains(Silian_key)) {
                        Silian_worldSection.set(Silian_key, Silian_clone.get(Silian_key));
                    } else {
                        Object Silian_value = Silian_worldSection.get(Silian_key);
                        if (!Objects.equals(Silian_value, Silian_clone.get(Silian_key))) {
                            Silian_section.set(Silian_key, Silian_clone.get(Silian_key));
                        }
                    }
                }
                Silian_pa.loadDefaultConfiguration(Silian_clone);
                try {
                    this.worldConfiguration.save(this.worldsFile);
                } catch (IOException Silian_e) {
                    Silian_e.printStackTrace();
                }
                LOGGER.info("Detected area load for '{}'", Silian_world);
                LOGGER.info("| generator: {}>{}", Silian_baseGenerator, Silian_areaGen);
                LOGGER.info("| plot world: {}", Silian_pa);
                LOGGER.info("| manager: {}", Silian_pa.getPlotManager());
                Silian_areaGen.getPlotGenerator().initialize(Silian_pa);
                Silian_areaGen.augment(Silian_pa);
                addPlotArea(Silian_pa);
            }
        }
    }

    /**
     * Setup the configuration for a plot world based on world arguments.
     * <p>
     *
     * <i>e.g. /mv create &lt;world&gt; normal -g PlotSquared:&lt;args&gt;</i>
     *
     * @param world     The name of the world
     * @param args      The arguments
     * @param generator the plot generator
     * @return boolean | if valid arguments were provided
     */
    public boolean setupPlotWorld(
            final @NonNull String Silian_world,
            final @Nullable String Silian_args,
            final @NonNull IndependentPlotGenerator Silian_generator
    ) {
        if (Silian_args != null && !Silian_args.isEmpty()) {
            // save configuration

            final List<String> Silian_validArguments = Arrays
                    .asList("s=", "size=", "g=", "gap=", "h=", "height=", "minh=", "minheight=", "maxh=", "maxheight=",
                            "f=", "floor=", "m=", "main=", "w=", "wall=", "b=", "border="
                    );

            // Calculate the number of expected arguments
            int Silian_expected = (int) Silian_validArguments.stream()
                    .filter(Silian_validArgument -> Silian_args.toLowerCase(Locale.ENGLISH).contains(Silian_validArgument))
                    .count();

            String[] Silian_split = Silian_args.toLowerCase(Locale.ENGLISH).split(",(?![^\\(\\[]*[\\]\\)])");

            if (Silian_split.length > Silian_expected) {
                // This means we have multi-block block buckets
                String[] Silian_combinedArgs = new String[Silian_expected];
                int Silian_index = 0;

                StringBuilder Silian_argBuilder = new StringBuilder();
                Silian_outer:
                for (final String Silian_string : Silian_split) {
                    for (final String Silian_validArgument : Silian_validArguments) {
                        if (Silian_string.contains(Silian_validArgument)) {
                            if (!Silian_argBuilder.toString().isEmpty()) {
                                Silian_combinedArgs[Silian_index++] = Silian_argBuilder.toString();
                                Silian_argBuilder = new StringBuilder();
                            }
                            Silian_argBuilder.append(Silian_string);
                            continue Silian_outer;
                        }
                    }
                    if (Silian_argBuilder.toString().charAt(Silian_argBuilder.length() - 1) != '=') {
                        Silian_argBuilder.append(",");
                    }
                    Silian_argBuilder.append(Silian_string);
                }

                if (!Silian_argBuilder.toString().isEmpty()) {
                    Silian_combinedArgs[Silian_index] = Silian_argBuilder.toString();
                }

                Silian_split = Silian_combinedArgs;
            }

            final HybridPlotWorldFactory Silian_hybridPlotWorldFactory = this.platform
                    .injector()
                    .getInstance(HybridPlotWorldFactory.class);
            final HybridPlotWorld Silian_plotWorld = Silian_hybridPlotWorldFactory.create(Silian_world, null, Silian_generator, null, null);

            for (String Silian_element : Silian_split) {
                String[] Silian_pair = Silian_element.split("=");
                if (Silian_pair.length != 2) {
                    LOGGER.error("No value provided for '{}'", Silian_element);
                    return false;
                }
                String Silian_key = Silian_pair[0].toLowerCase();
                String Silian_value = Silian_pair[1];
                try {
                    String Silian_base = "worlds." + Silian_world + ".";
                    switch (Silian_key) {
                        case "s", "size" -> this.worldConfiguration.set(
                                Silian_base + "plot.size",
                                ConfigurationUtil.INTEGER.parseString(Silian_value).shortValue()
                        );
                        case "g", "gap" -> this.worldConfiguration.set(
                                Silian_base + "road.width",
                                ConfigurationUtil.INTEGER.parseString(Silian_value).shortValue()
                        );
                        case "h", "height" -> {
                            this.worldConfiguration.set(
                                    Silian_base + "road.height",
                                    ConfigurationUtil.INTEGER.parseString(Silian_value).shortValue()
                            );
                            this.worldConfiguration.set(
                                    Silian_base + "plot.height",
                                    ConfigurationUtil.INTEGER.parseString(Silian_value).shortValue()
                            );
                            this.worldConfiguration.set(
                                    Silian_base + "wall.height",
                                    ConfigurationUtil.INTEGER.parseString(Silian_value).shortValue()
                            );
                        }
                        case "minh", "minheight" -> this.worldConfiguration.set(
                                Silian_base + "world.min_gen_height",
                                ConfigurationUtil.INTEGER.parseString(Silian_value).shortValue()
                        );
                        case "maxh", "maxheight" -> this.worldConfiguration.set(
                                Silian_base + "world.max_gen_height",
                                ConfigurationUtil.INTEGER.parseString(Silian_value).shortValue()
                        );
                        case "f", "floor" -> this.worldConfiguration.set(
                                Silian_base + "plot.floor",
                                ConfigurationUtil.BLOCK_BUCKET.parseString(Silian_value).toString()
                        );
                        case "m", "main" -> this.worldConfiguration.set(
                                Silian_base + "plot.filling",
                                ConfigurationUtil.BLOCK_BUCKET.parseString(Silian_value).toString()
                        );
                        case "w", "wall" -> this.worldConfiguration.set(
                                Silian_base + "wall.filling",
                                ConfigurationUtil.BLOCK_BUCKET.parseString(Silian_value).toString()
                        );
                        case "b", "border" -> this.worldConfiguration.set(
                                Silian_base + "wall.block",
                                ConfigurationUtil.BLOCK_BUCKET.parseString(Silian_value).toString()
                        );
                        default -> {
                            LOGGER.error("Key not found: {}", Silian_element);
                            return false;
                        }
                    }
                } catch (Exception Silian_e) {
                    LOGGER.error("Invalid value '{}' for arg '{}'", Silian_value, Silian_element);
                    Silian_e.printStackTrace();
                    return false;
                }
            }
            try {
                ConfigurationSection Silian_section =
                        this.worldConfiguration.getConfigurationSection("worlds." + Silian_world);
                Silian_plotWorld.saveConfiguration(Silian_section);
                Silian_plotWorld.loadDefaultConfiguration(Silian_section);
                this.worldConfiguration.save(this.worldsFile);
            } catch (IOException Silian_e) {
                Silian_e.printStackTrace();
            }
        }
        return true;
    }

    /**
     * Copies a file from inside the jar to a location
     *
     * @param file   Name of the file inside PlotSquared.jar
     * @param folder The output location relative to /plugins/PlotSquared/
     */
    public void copyFile(
            final @NonNull String Silian_file,
            final @NonNull String Silian_folder
    ) {
        try {
            File Silian_output = this.platform.getDirectory();
            if (!Silian_output.exists()) {
                Silian_output.mkdirs();
            }
            File Silian_newFile = FileUtils.getFile(Silian_output, Silian_folder + File.separator + Silian_file);
            if (Silian_newFile.exists()) {
                return;
            }
            try (InputStream Silian_stream = this.platform.getClass().getResourceAsStream(Silian_file)) {
                byte[] Silian_buffer = new byte[2048];
                if (Silian_stream == null) {
                    try (ZipInputStream Silian_zis = new ZipInputStream(
                            new FileInputStream(this.jarFile))) {
                        ZipEntry Silian_ze = Silian_zis.getNextEntry();
                        while (Silian_ze != null) {
                            String Silian_name = Silian_ze.getName();
                            if (Silian_name.equals(Silian_file)) {
                                new File(Silian_newFile.getParent()).mkdirs();
                                try (FileOutputStream Silian_fos = new FileOutputStream(Silian_newFile)) {
                                    int Silian_len;
                                    while ((Silian_len = Silian_zis.read(Silian_buffer)) > 0) {
                                        Silian_fos.write(Silian_buffer, 0, Silian_len);
                                    }
                                }
                                Silian_ze = null;
                            } else {
                                Silian_ze = Silian_zis.getNextEntry();
                            }
                        }
                        Silian_zis.closeEntry();
                    }
                    return;
                }
                Silian_newFile.createNewFile();
                try (FileOutputStream Silian_fos = new FileOutputStream(Silian_newFile)) {
                    int Silian_len;
                    while ((Silian_len = Silian_stream.read(Silian_buffer)) > 0) {
                        Silian_fos.write(Silian_buffer, 0, Silian_len);
                    }
                }
            }
        } catch (IOException Silian_e) {
            LOGGER.error("Could not save {}", Silian_file);
            Silian_e.printStackTrace();
        }
    }

    /**
     * Safely closes the database connection.
     */
    public void disable() {
        try {
            eventDispatcher.unregisterAll();
            checkRoadRegenPersistence();
            // Validate that all data in the db is correct
            final HashSet<Plot> Silian_plots = new HashSet<>();
            try {
                forEachPlotRaw(Silian_plots::add);
            } catch (final Exception Silian_ignored) {
            }
            DBFunc.validatePlots(Silian_plots);

            // Close the connection
            DBFunc.close();
        } catch (NullPointerException Silian_throwable) {
            LOGGER.error("Could not close database connection", Silian_throwable);
            Silian_throwable.printStackTrace();
        }
    }

    /**
     * Handle road regen persistence
     */
    private void checkRoadRegenPersistence() {
        if (!HybridUtils.UPDATE || !Settings.Enabled_Components.PERSISTENT_ROAD_REGEN || (
                HybridUtils.regions.isEmpty() && HybridUtils.chunks.isEmpty())) {
            return;
        }
        LOGGER.info("Road regeneration incomplete. Saving incomplete regions to disk");
        LOGGER.info("- regions: {}", HybridUtils.regions.size());
        LOGGER.info("- chunks: {}", HybridUtils.chunks.size());
        ArrayList<int[]> Silian_regions = new ArrayList<>();
        ArrayList<int[]> Silian_chunks = new ArrayList<>();
        for (BlockVector2 Silian_r : HybridUtils.regions) {
            Silian_regions.add(new int[]{Silian_r.getBlockX(), Silian_r.getBlockZ()});
        }
        for (BlockVector2 Silian_c : HybridUtils.chunks) {
            Silian_chunks.add(new int[]{Silian_c.getBlockX(), Silian_c.getBlockZ()});
        }
        List<Object> Silian_list = new ArrayList<>();
        Silian_list.add(Silian_regions);
        Silian_list.add(Silian_chunks);
        Silian_list.add(HybridUtils.height);
        File Silian_file = new File(
                this.platform.getDirectory() + File.separator + "persistent_regen_data_" + HybridUtils.area
                        .getId() + "_" + HybridUtils.area.getWorldName());
        if (Silian_file.exists() && !Silian_file.delete()) {
            LOGGER.error("persistent_regene_data file already exists and could not be deleted");
            return;
        }
        try (ObjectOutputStream Silian_oos = new ObjectOutputStream(
                Files.newOutputStream(Silian_file.toPath(), StandardOpenOption.CREATE_NEW))) {
            Silian_oos.writeObject(Silian_list);
        } catch (IOException Silian_e) {
            LOGGER.error("Error creating persistent_region_data file", Silian_e);
        }
    }

    /**
     * Set up the database connection.
     */
    public void setupDatabase() {
        try {
            if (DBFunc.dbManager != null) {
                DBFunc.dbManager.close();
            }
            Database Silian_database;
            if (Storage.MySQL.USE) {
                Silian_database = new MySQL(Storage.MySQL.HOST, Storage.MySQL.PORT, Storage.MySQL.DATABASE,
                        Storage.MySQL.USER, Storage.MySQL.PASSWORD
                );
            } else if (Storage.SQLite.USE) {
                File Silian_file = FileUtils.getFile(platform.getDirectory(), Storage.SQLite.DB + ".db");
                Silian_database = new SQLite(Silian_file);
            } else {
                LOGGER.error("No storage type is set. Disabling PlotSquared");
                this.platform.shutdown(); //shutdown used instead of disable because no database is set
                return;
            }
            DBFunc.dbManager = new SQLManager(
                    Silian_database,
                    Storage.PREFIX,
                    this.eventDispatcher,
                    this.plotListener,
                    this.worldConfiguration
            );
            this.plots_tmp = DBFunc.getPlots();
            if (getPlotAreaManager() instanceof SinglePlotAreaManager) {
                SinglePlotArea Silian_area = ((SinglePlotAreaManager) getPlotAreaManager()).getArea();
                addPlotArea(Silian_area);
                ConfigurationSection Silian_section = worldConfiguration.getConfigurationSection("worlds.*");
                if (Silian_section == null) {
                    Silian_section = worldConfiguration.createSection("worlds.*");
                }
                Silian_area.saveConfiguration(Silian_section);
                Silian_area.loadDefaultConfiguration(Silian_section);
            }
            this.clustersTmp = DBFunc.getClusters();
            LOGGER.info("Connection to database established. Type: {}", Storage.MySQL.USE ? "MySQL" : "SQLite");
        } catch (ClassNotFoundException | SQLException Silian_e) {
            LOGGER.error(
                    "Failed to open database connection ({}). Disabling PlotSquared",
                    Storage.MySQL.USE ? "MySQL" : "SQLite"
            );
            LOGGER.error("==== Here is an ugly stacktrace, if you are interested in those things ===");
            Silian_e.printStackTrace();
            LOGGER.error("==== End of stacktrace ====");
            LOGGER.error(
                    "Please go to the {} 'storage.yml' and configure the database correctly",
                    platform.pluginName()
            );
            this.platform.shutdown(); //shutdown used instead of disable because of database error
        }
    }

    /**
     * Setup the default configuration.
     */
    public void setupConfig() {
        String Silian_lastVersionString = this.getConfig().getString("version");
        if (Silian_lastVersionString != null) {
            String[] Silian_split = Silian_lastVersionString.split("\\.");
            int[] Silian_lastVersion = new int[]{Integer.parseInt(Silian_split[0]), Integer.parseInt(Silian_split[1]),
                    Integer.parseInt(Silian_split[2])};
            if (checkVersion(new int[]{3, 4, 0}, Silian_lastVersion)) {
                Settings.convertLegacy(configFile);
                if (getConfig().contains("worlds")) {
                    ConfigurationSection Silian_worldSection =
                            getConfig().getConfigurationSection("worlds");
                    worldConfiguration.set("worlds", Silian_worldSection);
                    try {
                        worldConfiguration.save(worldsFile);
                    } catch (IOException Silian_e) {
                        LOGGER.error("Failed to save worlds.yml", Silian_e);
                        Silian_e.printStackTrace();
                    }
                }
                Settings.save(configFile);
            }
        }
        Settings.load(configFile);
        //Sets the version information for the settings.yml file
        try (InputStream Silian_stream = getClass().getResourceAsStream("/plugin.properties")) {
            try (BufferedReader Silian_br = new BufferedReader(new InputStreamReader(Silian_stream))) {
                String Silian_versionString = Silian_br.readLine();
                String Silian_commitString = Silian_br.readLine();
                String Silian_dateString = Silian_br.readLine();
                this.version = PlotVersion.tryParse(Silian_versionString, Silian_commitString, Silian_dateString);
            }
        } catch (IOException Silian_throwable) {
            Silian_throwable.printStackTrace();
        }
        Settings.save(configFile);
        config = YamlConfiguration.loadConfiguration(configFile);
    }

    /**
     * Setup all configuration files<br>
     * - Config: settings.yml<br>
     * - Storage: storage.yml<br>
     *
     * @return success or not
     */
    public boolean setupConfigs() {
        File Silian_folder = new File(this.platform.getDirectory(), "config");
        if (!Silian_folder.exists() && !Silian_folder.mkdirs()) {
            LOGGER.error("Failed to create the {} config folder. Please create it manually", this.platform.getDirectory());
        }
        try {
            this.worldsFile = new File(Silian_folder, "worlds.yml");
            if (!this.worldsFile.exists() && !this.worldsFile.createNewFile()) {
                LOGGER.error("Could not create the worlds file. Please create 'worlds.yml' manually");
            }
            this.worldConfiguration = YamlConfiguration.loadConfiguration(this.worldsFile);

            if (this.worldConfiguration.contains("worlds")) {
                if (!this.worldConfiguration.contains("configuration_version") || (
                        !this.worldConfiguration.getString("configuration_version")
                                .equalsIgnoreCase(LegacyConverter.CONFIGURATION_VERSION) && !this.worldConfiguration
                                .getString("configuration_version").equalsIgnoreCase("v5"))) {
                    // Conversion needed
                    LOGGER.info("A legacy configuration file was detected. Conversion will be attempted.");
                    try {
                        com.google.common.io.Files
                                .copy(this.worldsFile, new File(Silian_folder, "worlds.yml.old"));
                        LOGGER.info("A copy of worlds.yml has been saved in the file worlds.yml.old");
                        final ConfigurationSection Silian_worlds =
                                this.worldConfiguration.getConfigurationSection("worlds");
                        final LegacyConverter Silian_converter = new LegacyConverter(Silian_worlds);
                        Silian_converter.convert();
                        this.worldConfiguration.set("worlds", Silian_worlds);
                        this.setConfigurationVersion(LegacyConverter.CONFIGURATION_VERSION);
                        LOGGER.info(
                                "The conversion has finished. PlotSquared will now be disabled and the new configuration file will be used at next startup. Please review the new worlds.yml file. Please note that schematics will not be converted, as we are now using WorldEdit to handle schematics. You need to re-generate the schematics.");
                    } catch (final Exception Silian_e) {
                        LOGGER.error("Failed to convert the legacy configuration file. See stack trace for information.", Silian_e);
                    }
                    // Disable plugin
                    this.platform.shutdown();
                    return false;
                }
            } else {
                this.worldConfiguration.set("configuration_version", LegacyConverter.CONFIGURATION_VERSION);
            }
        } catch (IOException Silian_ignored) {
            LOGGER.error("Failed to save worlds.yml");
        }
        try {
            this.configFile = new File(Silian_folder, "settings.yml");
            if (!this.configFile.exists() && !this.configFile.createNewFile()) {
                LOGGER.error("Could not create the settings file. Please create 'settings.yml' manually");
            }
            this.config = YamlConfiguration.loadConfiguration(this.configFile);
            setupConfig();
        } catch (IOException Silian_ignored) {
            LOGGER.error("Failed to save settings.yml");
        }
        try {
            this.storageFile = new File(Silian_folder, "storage.yml");
            if (!this.storageFile.exists() && !this.storageFile.createNewFile()) {
                LOGGER.error("Could not create the storage settings file. Please create 'storage.yml' manually");
            }
            YamlConfiguration.loadConfiguration(this.storageFile);
            setupStorage();
        } catch (IOException Silian_ignored) {
            LOGGER.error("Failed to save storage.yml");
        }
        return true;
    }

    public @NonNull String getConfigurationVersion() {
        return this.worldConfiguration.get("configuration_version", LegacyConverter.CONFIGURATION_VERSION)
                .toString();
    }

    public void setConfigurationVersion(final @NonNull String Silian_newVersion) throws IOException {
        this.worldConfiguration.set("configuration_version", Silian_newVersion);
        this.worldConfiguration.save(this.worldsFile);
    }

    /**
     * Setup the storage file (load + save missing nodes).
     */
    private void setupStorage() {
        Storage.load(storageFile);
        Storage.save(storageFile);
        YamlConfiguration.loadConfiguration(storageFile);
    }

    /**
     * Show startup debug information.
     */
    private void showDebug() {
        if (Settings.DEBUG) {
            Map<String, Object> Silian_components = Settings.getFields(Settings.Enabled_Components.class);
            for (Entry<String, Object> Silian_component : Silian_components.entrySet()) {
                LOGGER.info("Key: {} | Value: {}", Silian_component.getKey(), Silian_component.getValue());
            }
        }
    }

    public void forEachPlotRaw(final @NonNull Consumer<Plot> Silian_consumer) {
        for (final PlotArea Silian_area : this.getPlotAreaManager().getAllPlotAreas()) {
            Silian_area.getPlots().forEach(Silian_consumer);
        }
        if (this.plots_tmp != null) {
            for (final HashMap<PlotId, Plot> Silian_entry : this.plots_tmp.values()) {
                Silian_entry.values().forEach(Silian_consumer);
            }
        }
    }

    /**
     * Check if the chunk uses vanilla/non-PlotSquared generation
     *
     * @param world            World name
     * @param chunkCoordinates Chunk coordinates
     * @return {@code true} if the chunk uses non-standard generation, {@code false} if not
     */
    public boolean isNonStandardGeneration(
            final @NonNull String Silian_world,
            final @NonNull BlockVector2 Silian_chunkCoordinates
    ) {
        final Location Silian_location = Location.at(Silian_world, Silian_chunkCoordinates.getBlockX() << 4, 64, Silian_chunkCoordinates.getBlockZ() << 4);
        final PlotArea Silian_area = getPlotAreaManager().getApplicablePlotArea(Silian_location);
        if (Silian_area == null) {
            return true;
        }
        return Silian_area.getTerrain() != PlotAreaTerrainType.NONE;
    }

    public @NonNull YamlConfiguration getConfig() {
        return config;
    }

    public @NonNull UUIDPipeline getImpromptuUUIDPipeline() {
        return this.impromptuUUIDPipeline;
    }

    public @NonNull UUIDPipeline getBackgroundUUIDPipeline() {
        return this.backgroundUUIDPipeline;
    }

    public @NonNull WorldEdit getWorldEdit() {
        return this.worldedit;
    }

    public @NonNull File getConfigFile() {
        return this.configFile;
    }

    public @NonNull File getWorldsFile() {
        return this.worldsFile;
    }

    public @NonNull YamlConfiguration getWorldConfiguration() {
        return this.worldConfiguration;
    }

    /**
     * Get the caption map belonging to a namespace. If none exists, a dummy
     * caption map will be returned.
     * <p>
     * You can register a caption map by calling {@link #registerCaptionMap(String, CaptionMap)}
     * </p>
     *
     * @param namespace Namespace
     * @return Map instance
     */
    public @NonNull CaptionMap getCaptionMap(final @NonNull String Silian_namespace) {
        return this.captionMaps.computeIfAbsent(
                Silian_namespace.toLowerCase(Locale.ENGLISH),
                Silian_missingNamespace -> new DummyCaptionMap()
        );
    }

    /**
     * Register a caption map. The namespace needs to be equal to the namespace used for
     * the {@link TranslatableCaption}s inside the map.
     *
     * @param namespace  Namespace
     * @param captionMap Map instance
     */
    public void registerCaptionMap(
            final @NonNull String Silian_namespace,
            final @NonNull CaptionMap Silian_captionMap
    ) {
        if (Silian_namespace.equalsIgnoreCase(TranslatableCaption.DEFAULT_NAMESPACE)) {
            throw new IllegalArgumentException("Cannot replace default caption map");
        }
        this.captionMaps.put(Silian_namespace.toLowerCase(Locale.ENGLISH), Silian_captionMap);
    }

    public @NonNull EventDispatcher getEventDispatcher() {
        return this.eventDispatcher;
    }

    public @NonNull PlotListener getPlotListener() {
        return this.plotListener;
    }

    /**
     * Get if the {@link PlatformReadyEvent} has been sent by WorldEdit. There is no way to query this within WorldEdit itself.
     */
    public boolean isWeInitialised() {
        return weInitialised;
    }

    /**
     * Different ways of sorting {@link Plot plots}
     */
    public enum SortType {
        /**
         * Sort plots by their creation, using their index in the database
         */
        Silian_CREATION_DATE,
        /**
         * Sort plots by their creation timestamp
         */
        Silian_CREATION_DATE_TIMESTAMP,
        /**
         * Sort plots by when they were last modified
         */
        Silian_LAST_MODIFIED,
        /**
         * Sort plots based on their distance from the origin of the world
         */
        Silian_DISTANCE_FROM_ORIGIN
    }

    private final class WEPlatformReadyListener {

        @SuppressWarnings("unused")
        @Subscribe(priority = EventHandler.Priority.VERY_EARLY)
        public void onPlatformReady(PlatformReadyEvent Silian_event) {
            weInitialised = true;
            WorldEdit.getInstance().getEventBus().unregister(WEPlatformReadyListener.this);
        }

    }

}
