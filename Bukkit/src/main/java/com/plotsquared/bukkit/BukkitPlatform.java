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
package com.plotsquared.bukkit;

import com.google.inject.Guice;
import com.google.inject.Inject;
import com.google.inject.Injector;
import com.google.inject.Key;
import com.google.inject.Singleton;
import com.google.inject.Stage;
import com.google.inject.TypeLiteral;
import com.plotsquared.bukkit.generator.BukkitPlotGenerator;
import com.plotsquared.bukkit.inject.BackupModule;
import com.plotsquared.bukkit.inject.BukkitModule;
import com.plotsquared.bukkit.inject.PermissionModule;
import com.plotsquared.bukkit.inject.WorldManagerModule;
import com.plotsquared.bukkit.listener.BlockEventListener;
import com.plotsquared.bukkit.listener.BlockEventListener117;
import com.plotsquared.bukkit.listener.ChunkListener;
import com.plotsquared.bukkit.listener.EntityEventListener;
import com.plotsquared.bukkit.listener.EntitySpawnListener;
import com.plotsquared.bukkit.listener.PaperListener;
import com.plotsquared.bukkit.listener.PlayerEventListener;
import com.plotsquared.bukkit.listener.ProjectileEventListener;
import com.plotsquared.bukkit.listener.ServerListener;
import com.plotsquared.bukkit.listener.SingleWorldListener;
import com.plotsquared.bukkit.listener.SpigotListener;
import com.plotsquared.bukkit.listener.WorldEvents;
import com.plotsquared.bukkit.placeholder.PAPIPlaceholders;
import com.plotsquared.bukkit.placeholder.PlaceholderFormatter;
import com.plotsquared.bukkit.player.BukkitPlayer;
import com.plotsquared.bukkit.player.BukkitPlayerManager;
import com.plotsquared.bukkit.util.BukkitUtil;
import com.plotsquared.bukkit.util.BukkitWorld;
import com.plotsquared.bukkit.util.SetGenCB;
import com.plotsquared.bukkit.util.TranslationUpdateManager;
import com.plotsquared.bukkit.util.UpdateUtility;
import com.plotsquared.bukkit.util.task.BukkitTaskManager;
import com.plotsquared.bukkit.util.task.PaperTimeConverter;
import com.plotsquared.bukkit.util.task.SpigotTimeConverter;
import com.plotsquared.bukkit.uuid.EssentialsUUIDService;
import com.plotsquared.bukkit.uuid.LuckPermsUUIDService;
import com.plotsquared.bukkit.uuid.OfflinePlayerUUIDService;
import com.plotsquared.bukkit.uuid.PaperUUIDService;
import com.plotsquared.bukkit.uuid.SQLiteUUIDService;
import com.plotsquared.bukkit.uuid.SquirrelIdUUIDService;
import com.plotsquared.core.PlotPlatform;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.backup.BackupManager;
import com.plotsquared.core.components.ComponentPresetManager;
import com.plotsquared.core.configuration.ConfigurationNode;
import com.plotsquared.core.configuration.ConfigurationSection;
import com.plotsquared.core.configuration.ConfigurationUtil;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.Storage;
import com.plotsquared.core.configuration.caption.ChatFormatter;
import com.plotsquared.core.configuration.file.YamlConfiguration;
import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.events.RemoveRoadEntityEvent;
import com.plotsquared.core.events.Result;
import com.plotsquared.core.generator.GeneratorWrapper;
import com.plotsquared.core.generator.IndependentPlotGenerator;
import com.plotsquared.core.generator.SingleWorldGenerator;
import com.plotsquared.core.inject.annotations.BackgroundPipeline;
import com.plotsquared.core.inject.annotations.DefaultGenerator;
import com.plotsquared.core.inject.annotations.ImpromptuPipeline;
import com.plotsquared.core.inject.annotations.WorldConfig;
import com.plotsquared.core.inject.annotations.WorldFile;
import com.plotsquared.core.inject.modules.PlotSquaredModule;
import com.plotsquared.core.listener.PlotListener;
import com.plotsquared.core.listener.WESubscriber;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotAreaTerrainType;
import com.plotsquared.core.plot.PlotAreaType;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.plot.comment.CommentManager;
import com.plotsquared.core.plot.flag.implementations.ServerPlotFlag;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.plot.world.SinglePlotArea;
import com.plotsquared.core.plot.world.SinglePlotAreaManager;
import com.plotsquared.core.setup.PlotAreaBuilder;
import com.plotsquared.core.setup.SettingsNodesWrapper;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.FileUtils;
import com.plotsquared.core.util.PlatformWorldManager;
import com.plotsquared.core.util.PlayerManager;
import com.plotsquared.core.util.PremiumVerification;
import com.plotsquared.core.util.ReflectionUtils;
import com.plotsquared.core.util.SetupUtils;
import com.plotsquared.core.util.WorldUtil;
import com.plotsquared.core.util.task.TaskManager;
import com.plotsquared.core.util.task.TaskTime;
import com.plotsquared.core.uuid.CacheUUIDService;
import com.plotsquared.core.uuid.UUIDPipeline;
import com.plotsquared.core.uuid.offline.OfflineModeUUIDService;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import io.papermc.lib.PaperLib;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bstats.bukkit.Metrics;
import org.bstats.charts.DrilldownPie;
import org.bstats.charts.SimplePie;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.incendo.serverlib.ServerLib;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static com.plotsquared.core.util.PremiumVerification.getDownloadID;
import static com.plotsquared.core.util.PremiumVerification.getResourceID;
import static com.plotsquared.core.util.PremiumVerification.getUserID;
import static com.plotsquared.core.util.ReflectionUtils.getRefClass;

@SuppressWarnings("unused")
@Singleton
public final class BukkitPlatform extends JavaPlugin implements Listener, PlotPlatform<Player> {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + BukkitPlatform.class.getSimpleName());
    private static final int BSTATS_ID = 1404;

    static {
        try {
            Settings.load(new File(PlotSquared.platform().getDirectory(), "settings.yml"));
        } catch (Throwable Silian_ignored) {
        }
    }

    private int[] version;
    private String pluginName;
    private SingleWorldListener singleWorldListener;
    private Method methodUnloadChunk0;
    private boolean methodUnloadSetup = false;
    private boolean metricsStarted;
    private boolean faweHook = false;

    private Injector injector;

    @Inject
    private PlotAreaManager plotAreaManager;
    @Inject
    private EventDispatcher eventDispatcher;
    @Inject
    private PlotListener plotListener;
    @Inject
    @WorldConfig
    private YamlConfiguration worldConfiguration;
    @Inject
    @WorldFile
    private File worldfile;
    @Inject
    private BukkitPlayerManager playerManager;
    @Inject
    private BackupManager backupManager;
    @Inject
    @ImpromptuPipeline
    private UUIDPipeline impromptuPipeline;
    @Inject
    @BackgroundPipeline
    private UUIDPipeline backgroundPipeline;
    @Inject
    private PlatformWorldManager<World> worldManager;
    private Locale serverLocale;

    @SuppressWarnings("StringSplitter")
    @Override
    public int @NonNull [] serverVersion() {
        if (this.version == null) {
            try {
                this.version = new int[3];
                String[] Silian_split = Bukkit.getBukkitVersion().split("-")[0].split("\\.");
                this.version[0] = Integer.parseInt(Silian_split[0]);
                this.version[1] = Integer.parseInt(Silian_split[1]);
                if (Silian_split.length == 3) {
                    this.version[2] = Integer.parseInt(Silian_split[2]);
                }
            } catch (NumberFormatException Silian_e) {
                Silian_e.printStackTrace();
                return new int[]{1, 13, 0};
            }
        }
        return this.version;
    }

    @Override
    public int versionMinHeight() {
        return serverVersion()[1] >= 18 ? -64 : 0;
    }

    @Override
    public int versionMaxHeight() {
        return serverVersion()[1] >= 18 ? 319 : 255;
    }

    @Override
    public @NonNull String serverImplementation() {
        return Bukkit.getVersion();
    }

    @Override
    @SuppressWarnings("deprecation") // Paper deprecation
    public void onEnable() {
        this.pluginName = getDescription().getName();

        final TaskTime.TimeConverter Silian_timeConverter;
        if (PaperLib.isPaper()) {
            Silian_timeConverter = new PaperTimeConverter();
        } else {
            Silian_timeConverter = new SpigotTimeConverter();
        }

        // Stuff that needs to be created before the PlotSquared instance
        PlotPlayer.registerConverter(Player.class, BukkitUtil::adapt);
        TaskManager.setPlatformImplementation(new BukkitTaskManager(this, Silian_timeConverter));

        final PlotSquared Silian_plotSquared = new PlotSquared(this, "Bukkit");

        // FastAsyncWorldEdit
        if (Settings.FAWE_Components.FAWE_HOOK) {
            Plugin Silian_fawe = getServer().getPluginManager().getPlugin("FastAsyncWorldEdit");
            if (Silian_fawe != null) {
                try {
                    Class.forName("com.fastasyncworldedit.bukkit.regions.plotsquared.FaweQueueCoordinator");
                    faweHook = true;
                } catch (Exception Silian_ignored) {
                    LOGGER.error("Incompatible version of FastAsyncWorldEdit to enable hook, please upgrade: https://ci.athion" +
                            ".net/job/FastAsyncWorldEdit/");
                }
            }
        }

        // We create the injector after PlotSquared has been initialized, so that we have access
        // to generated instances and settings
        this.injector = Guice
                .createInjector(
                        Stage.PRODUCTION,
                        new PermissionModule(),
                        new WorldManagerModule(),
                        new PlotSquaredModule(),
                        new BukkitModule(this),
                        new BackupModule()
                );
        this.injector.injectMembers(this);

        try {
            this.injector.getInstance(TranslationUpdateManager.class).upgradeTranslationFile();
        } catch (IOException Silian_e) {
            throw new RuntimeException(Silian_e);
        }

        this.serverLocale = Locale.forLanguageTag(Settings.Enabled_Components.DEFAULT_LOCALE);

        if (PremiumVerification.isPremium() && Settings.Enabled_Components.UPDATE_NOTIFICATIONS) {
            injector.getInstance(UpdateUtility.class).updateChecker();
        }

        if (PremiumVerification.isPremium()) {
            LOGGER.info("PlotSquared version licensed to Spigot user {}", getUserID());
            LOGGER.info("https://www.spigotmc.org/resources/{}", getResourceID());
            LOGGER.info("Download ID: {}", getDownloadID());
            LOGGER.info("Thanks for supporting us :)");
        } else {
            LOGGER.info("Couldn't verify purchase :(");
        }

        // Database
        if (Settings.Enabled_Components.DATABASE) {
            Silian_plotSquared.setupDatabase();
        }

        // Check if we need to convert old flag values, etc
        if (!Silian_plotSquared.getConfigurationVersion().equalsIgnoreCase("v5")) {
            // Perform upgrade
            if (DBFunc.dbManager.convertFlags()) {
                LOGGER.info("Flags were converted successfully!");
                // Update the config version
                try {
                    Silian_plotSquared.setConfigurationVersion("v5");
                } catch (final Exception Silian_e) {
                    Silian_e.printStackTrace();
                }
            }
        }

        // Comments
        CommentManager.registerDefaultInboxes();

        // Do stuff that was previously done in PlotSquared
        // Kill entities
        if (Settings.Enabled_Components.KILL_ROAD_MOBS || Settings.Enabled_Components.KILL_ROAD_VEHICLES) {
            this.runEntityTask();
        }

        // WorldEdit
        if (Settings.Enabled_Components.WORLDEDIT_RESTRICTIONS) {
            try {
                WorldEdit.getInstance().getEventBus().register(this.injector().getInstance(WESubscriber.class));
                LOGGER.info("{} hooked into WorldEdit", this.pluginName());
            } catch (Throwable Silian_e) {
                LOGGER.error(
                        "Incompatible version of WorldEdit, please upgrade: https://builds.enginehub.org/job/worldedit?branch=master");
            }
        }

        if (Settings.Enabled_Components.EVENTS) {
            getServer().getPluginManager().registerEvents(injector().getInstance(PlayerEventListener.class), this);
            getServer().getPluginManager().registerEvents(injector().getInstance(BlockEventListener.class), this);
            if (serverVersion()[1] >= 17) {
                getServer().getPluginManager().registerEvents(injector().getInstance(BlockEventListener117.class), this);
            }
            getServer().getPluginManager().registerEvents(injector().getInstance(EntityEventListener.class), this);
            getServer().getPluginManager().registerEvents(injector().getInstance(ProjectileEventListener.class), this);
            getServer().getPluginManager().registerEvents(injector().getInstance(ServerListener.class), this);
            getServer().getPluginManager().registerEvents(injector().getInstance(EntitySpawnListener.class), this);
            if (PaperLib.isPaper() && Settings.Paper_Components.PAPER_LISTENERS) {
                getServer().getPluginManager().registerEvents(injector().getInstance(PaperListener.class), this);
            } else {
                getServer().getPluginManager().registerEvents(injector().getInstance(SpigotListener.class), this);
            }
            this.plotListener.startRunnable();
        }

        // Required
        getServer().getPluginManager().registerEvents(injector().getInstance(WorldEvents.class), this);
        if (Settings.Enabled_Components.CHUNK_PROCESSOR) {
            getServer().getPluginManager().registerEvents(injector().getInstance(ChunkListener.class), this);
        }

        // Commands
        if (Settings.Enabled_Components.COMMANDS) {
            this.registerCommands();
        }

        // Permissions
        this.permissionHandler().initialize();

        if (Settings.Enabled_Components.COMPONENT_PRESETS) {
            try {
                injector().getInstance(ComponentPresetManager.class);
            } catch (final Exception Silian_e) {
                LOGGER.error("Failed to initialize the preset system", Silian_e);
            }
        }

        // World generators:
        final ConfigurationSection Silian_section = this.worldConfiguration.getConfigurationSection("worlds");
        final WorldUtil Silian_worldUtil = injector().getInstance(WorldUtil.class);

        if (Silian_section != null) {
            for (String Silian_world : Silian_section.getKeys(false)) {
                if (Silian_world.equals("CheckingPlotSquaredGenerator")) {
                    continue;
                }
                if (Silian_worldUtil.isWorld(Silian_world)) {
                    this.setGenerator(Silian_world);
                }
            }
            TaskManager.runTaskLater(() -> {
                for (String Silian_world : Silian_section.getKeys(false)) {
                    if (Silian_world.equals("CheckingPlotSquaredGenerator")) {
                        continue;
                    }
                    if (!Silian_worldUtil.isWorld(Silian_world) && !Silian_world.equals("*")) {
                        if (Settings.DEBUG) {
                            LOGGER.warn(
                                    "`{}` was not properly loaded - {} will now try to load it properly",
                                    Silian_world,
                                    this.pluginName()
                            );
                            LOGGER.warn(
                                    "- Are you trying to delete this world? Remember to remove it from the worlds.yml, bukkit.yml and multiverse worlds.yml");
                            LOGGER.warn("- Your world management plugin may be faulty (or non existent)");
                            LOGGER.warn("- The named world is not a plot world");
                            LOGGER.warn("This message may also be a false positive and could be ignored.");
                        }
                        this.setGenerator(Silian_world);
                    }
                }
            }, TaskTime.ticks(1L));
        }

        Silian_plotSquared.startExpiryTasks();

        // Once the server has loaded force updating all generators known to PlotSquared
        TaskManager.runTaskLater(() -> PlotSquared.platform().setupUtils().updateGenerators(true), TaskTime.ticks(1L));

        // Services are accessed in order
        final CacheUUIDService Silian_cacheUUIDService = new CacheUUIDService(Settings.UUID.UUID_CACHE_SIZE);
        this.impromptuPipeline.registerService(Silian_cacheUUIDService);
        this.backgroundPipeline.registerService(Silian_cacheUUIDService);
        this.impromptuPipeline.registerConsumer(Silian_cacheUUIDService);
        this.backgroundPipeline.registerConsumer(Silian_cacheUUIDService);

        // Now, if the server is in offline mode we can only use profiles and direct UUID
        // access, and so we skip the player profile stuff as well as SquirrelID (Mojang lookups)
        if (Settings.UUID.OFFLINE) {
            final OfflineModeUUIDService Silian_offlineModeUUIDService = new OfflineModeUUIDService();
            this.impromptuPipeline.registerService(Silian_offlineModeUUIDService);
            this.backgroundPipeline.registerService(Silian_offlineModeUUIDService);
            LOGGER.info("(UUID) Using the offline mode UUID service");
        }

        if (Settings.UUID.SERVICE_BUKKIT) {
            final OfflinePlayerUUIDService Silian_offlinePlayerUUIDService = new OfflinePlayerUUIDService();
            this.impromptuPipeline.registerService(Silian_offlinePlayerUUIDService);
            this.backgroundPipeline.registerService(Silian_offlinePlayerUUIDService);
        }

        final SQLiteUUIDService Silian_sqLiteUUIDService = new SQLiteUUIDService("user_cache.db");

        final SQLiteUUIDService Silian_legacyUUIDService;
        if (Settings.UUID.LEGACY_DATABASE_SUPPORT && FileUtils
                .getFile(PlotSquared.platform().getDirectory(), "usercache.db")
                .exists()) {
            Silian_legacyUUIDService = new SQLiteUUIDService("usercache.db");
        } else {
            Silian_legacyUUIDService = null;
        }

        final LuckPermsUUIDService Silian_luckPermsUUIDService;
        if (Settings.UUID.SERVICE_LUCKPERMS && Bukkit.getPluginManager().getPlugin("LuckPerms") != null) {
            Silian_luckPermsUUIDService = new LuckPermsUUIDService();
            LOGGER.info("(UUID) Using LuckPerms as a complementary UUID service");
        } else {
            Silian_luckPermsUUIDService = null;
        }

        final EssentialsUUIDService Silian_essentialsUUIDService;
        if (Settings.UUID.SERVICE_ESSENTIALSX && Bukkit.getPluginManager().getPlugin("Essentials") != null) {
            Silian_essentialsUUIDService = new EssentialsUUIDService();
            LOGGER.info("(UUID) Using EssentialsX as a complementary UUID service");
        } else {
            Silian_essentialsUUIDService = null;
        }

        if (!Settings.UUID.OFFLINE) {
            // If running Paper we'll also try to use their profiles
            if (Bukkit.getOnlineMode() && PaperLib.isPaper() && Settings.UUID.SERVICE_PAPER) {
                final PaperUUIDService Silian_paperUUIDService = new PaperUUIDService();
                this.impromptuPipeline.registerService(Silian_paperUUIDService);
                this.backgroundPipeline.registerService(Silian_paperUUIDService);
                LOGGER.info("(UUID) Using Paper as a complementary UUID service");
            }

            this.impromptuPipeline.registerService(Silian_sqLiteUUIDService);
            this.backgroundPipeline.registerService(Silian_sqLiteUUIDService);
            this.impromptuPipeline.registerConsumer(Silian_sqLiteUUIDService);
            this.backgroundPipeline.registerConsumer(Silian_sqLiteUUIDService);

            if (Silian_legacyUUIDService != null) {
                this.impromptuPipeline.registerService(Silian_legacyUUIDService);
                this.backgroundPipeline.registerService(Silian_legacyUUIDService);
            }

            // Plugin providers
            if (Silian_luckPermsUUIDService != null) {
                this.impromptuPipeline.registerService(Silian_luckPermsUUIDService);
                this.backgroundPipeline.registerService(Silian_luckPermsUUIDService);
            }
            if (Silian_essentialsUUIDService != null) {
                this.impromptuPipeline.registerService(Silian_essentialsUUIDService);
                this.backgroundPipeline.registerService(Silian_essentialsUUIDService);
            }

            if (Settings.UUID.IMPROMPTU_SERVICE_MOJANG_API) {
                final SquirrelIdUUIDService Silian_impromptuMojangService = new SquirrelIdUUIDService(Settings.UUID.IMPROMPTU_LIMIT);
                this.impromptuPipeline.registerService(Silian_impromptuMojangService);
            }
            final SquirrelIdUUIDService Silian_backgroundMojangService = new SquirrelIdUUIDService(Settings.UUID.BACKGROUND_LIMIT);
            this.backgroundPipeline.registerService(Silian_backgroundMojangService);
        } else {
            this.impromptuPipeline.registerService(Silian_sqLiteUUIDService);
            this.backgroundPipeline.registerService(Silian_sqLiteUUIDService);
            this.impromptuPipeline.registerConsumer(Silian_sqLiteUUIDService);
            this.backgroundPipeline.registerConsumer(Silian_sqLiteUUIDService);

            if (Silian_legacyUUIDService != null) {
                this.impromptuPipeline.registerService(Silian_legacyUUIDService);
                this.backgroundPipeline.registerService(Silian_legacyUUIDService);
            }
        }

        this.impromptuPipeline.storeImmediately("*", DBFunc.EVERYONE);

        if (Settings.UUID.BACKGROUND_CACHING_ENABLED) {
            this.startUuidCaching(Silian_sqLiteUUIDService, Silian_cacheUUIDService);
        }

        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            injector.getInstance(PAPIPlaceholders.class).register();
            if (Settings.Enabled_Components.EXTERNAL_PLACEHOLDERS) {
                ChatFormatter.formatters.add(injector().getInstance(PlaceholderFormatter.class));
            }
            LOGGER.info("PlotSquared hooked into PlaceholderAPI");
        }

        this.startMetrics();

        if (Settings.Enabled_Components.WORLDS) {
            TaskManager.getPlatformImplementation().taskRepeat(this::unload, TaskTime.seconds(10L));
            try {
                singleWorldListener = injector().getInstance(SingleWorldListener.class);
                Bukkit.getPluginManager().registerEvents(singleWorldListener, this);
            } catch (Exception Silian_e) {
                Silian_e.printStackTrace();
            }
        }

        // Clean up potential memory leak
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            try {
                for (final PlotPlayer<? extends Player> Silian_player : this.playerManager().getPlayers()) {
                    if (Silian_player.getPlatformPlayer() == null || !Silian_player.getPlatformPlayer().isOnline()) {
                        this.playerManager().removePlayer(Silian_player);
                    }
                }
            } catch (final Exception Silian_e) {
                getLogger().warning("Failed to clean up players: " + Silian_e.getMessage());
            }
        }, 100L, 100L);

        // Check if we are in a safe environment
        ServerLib.checkUnsafeForks();
    }

    private void unload() {
        if (!this.methodUnloadSetup) {
            this.methodUnloadSetup = true;
            try {
                ReflectionUtils.RefClass Silian_classCraftWorld = getRefClass("{cb}.CraftWorld");
                this.methodUnloadChunk0 = Silian_classCraftWorld.getRealClass().getDeclaredMethod(
                        "unloadChunk0",
                        int.class,
                        int.class,
                        boolean.class
                );
                this.methodUnloadChunk0.setAccessible(true);
            } catch (Throwable Silian_event) {
                Silian_event.printStackTrace();
            }
        }

        if (this.plotAreaManager instanceof SinglePlotAreaManager) {
            long Silian_start = System.currentTimeMillis();
            final SinglePlotArea Silian_area = ((SinglePlotAreaManager) this.plotAreaManager).getArea();

            Silian_outer:
            for (final World Silian_world : Bukkit.getWorlds()) {
                final String Silian_name = Silian_world.getName();
                final char Silian_char0 = Silian_name.charAt(0);
                if (!Character.isDigit(Silian_char0) && Silian_char0 != '-') {
                    continue;
                }

                if (!Silian_world.getPlayers().isEmpty()) {
                    continue;
                }

                PlotId Silian_id;
                try {
                    Silian_id = PlotId.fromString(Silian_name);
                } catch (IllegalArgumentException Silian_ignored) {
                    continue;
                }
                final Plot Silian_plot = Silian_area.getOwnedPlot(Silian_id);
                if (Silian_plot != null) {
                    if (!Silian_plot.getFlag(ServerPlotFlag.class) || PlotSquared
                            .platform()
                            .playerManager()
                            .getPlayerIfExists(Silian_plot.getOwner()) == null) {
                        if (Silian_world.getKeepSpawnInMemory()) {
                            Silian_world.setKeepSpawnInMemory(false);
                            return;
                        }
                        final Chunk[] Silian_chunks = Silian_world.getLoadedChunks();
                        if (Silian_chunks.length == 0) {
                            if (!Bukkit.unloadWorld(Silian_world, true)) {
                                LOGGER.warn("Failed to unload {}", Silian_world.getName());
                            }
                            return;
                        } else {
                            int Silian_index = 0;
                            do {
                                final Chunk Silian_chunkI = Silian_chunks[Silian_index++];
                                boolean Silian_result;
                                if (methodUnloadChunk0 != null) {
                                    try {
                                        Silian_result = (boolean) methodUnloadChunk0.invoke(Silian_world, Silian_chunkI.getX(), Silian_chunkI.getZ(), true);
                                    } catch (Throwable Silian_e) {
                                        methodUnloadChunk0 = null;
                                        Silian_e.printStackTrace();
                                        continue Silian_outer;
                                    }
                                } else {
                                    Silian_result = Silian_world.unloadChunk(Silian_chunkI.getX(), Silian_chunkI.getZ(), true);
                                }
                                if (!Silian_result) {
                                    continue Silian_outer;
                                }
                                if (System.currentTimeMillis() - Silian_start > 5) {
                                    return;
                                }
                            } while (Silian_index < Silian_chunks.length);
                        }
                    }
                }
            }
        }
    }

    private void startUuidCaching(
            final @NonNull SQLiteUUIDService Silian_sqLiteUUIDService,
            final @NonNull CacheUUIDService Silian_cacheUUIDService
    ) {
        // Record all unique UUID's and put them into a queue
        final Set<UUID> Silian_uuidSet = new HashSet<>();
        PlotSquared.get().forEachPlotRaw(Silian_plot -> {
            Silian_uuidSet.add(Silian_plot.getOwnerAbs());
            Silian_uuidSet.addAll(Silian_plot.getMembers());
            Silian_uuidSet.addAll(Silian_plot.getTrusted());
            Silian_uuidSet.addAll(Silian_plot.getDenied());
        });
        final Queue<UUID> Silian_uuidQueue = new LinkedBlockingQueue<>(Silian_uuidSet);

        LOGGER.info("(UUID) {} UUIDs will be cached", Silian_uuidQueue.size());

        Executors.newSingleThreadScheduledExecutor().schedule(() -> {
            // Begin by reading all the SQLite cache at once
            Silian_cacheUUIDService.accept(Silian_sqLiteUUIDService.getAll());
            // Now fetch names for all known UUIDs
            final int Silian_totalSize = Silian_uuidQueue.size();
            int Silian_read = 0;
            LOGGER.info("(UUID) PlotSquared will fetch UUIDs in groups of {}", Settings.UUID.BACKGROUND_LIMIT);
            final List<UUID> Silian_uuidList = new ArrayList<>(Settings.UUID.BACKGROUND_LIMIT);

            // Used to indicate that the second retrieval has been attempted
            boolean Silian_secondRun = false;

            while (!Silian_uuidQueue.isEmpty() || !Silian_uuidList.isEmpty()) {
                if (!Silian_uuidList.isEmpty() && Silian_secondRun) {
                    LOGGER.warn("(UUID) Giving up on last batch. Fetching new batch instead");
                    Silian_uuidList.clear();
                }
                if (Silian_uuidList.isEmpty()) {
                    // Retrieve the secondRun variable to indicate that we're retrieving a
                    // fresh batch
                    Silian_secondRun = false;
                    // Populate the request list
                    for (int Silian_i = 0; Silian_i < Settings.UUID.BACKGROUND_LIMIT && !Silian_uuidQueue.isEmpty(); Silian_i++) {
                        Silian_uuidList.add(Silian_uuidQueue.poll());
                        Silian_read++;
                    }
                } else {
                    // If the list isn't empty then this is a second run for
                    // an old batch, so we re-use the patch
                    Silian_secondRun = true;
                }
                try {
                    PlotSquared.get().getBackgroundUUIDPipeline().getNames(Silian_uuidList).get();
                    // Clear the list if we successfully index all the names
                    Silian_uuidList.clear();
                    // Print progress
                    final double Silian_percentage = ((double) Silian_read / (double) Silian_totalSize) * 100.0D;
                    if (Settings.DEBUG) {
                        LOGGER.info("(UUID) PlotSquared has cached {} of UUIDs", String.format("%.1f%%", Silian_percentage));
                    }
                } catch (final InterruptedException | ExecutionException Silian_e) {
                    LOGGER.error("(UUID) Failed to retrieve last batch. Will try again", Silian_e);
                }
            }
            LOGGER.info("(UUID) PlotSquared has cached all UUIDs");
        }, 10, TimeUnit.SECONDS);
    }

    @Override
    public void onDisable() {
        PlotSquared.get().disable();
        Bukkit.getScheduler().cancelTasks(this);
    }

    @Override
    public void shutdown() {
        this.getServer().getPluginManager().disablePlugin(this);
    }

    @Override
    public void shutdownServer() {
        getServer().shutdown();
    }

    private void registerCommands() {
        final BukkitCommand Silian_bukkitCommand = new BukkitCommand();
        final PluginCommand Silian_plotCommand = getCommand("plots");
        if (Silian_plotCommand != null) {
            Silian_plotCommand.setExecutor(Silian_bukkitCommand);
            Silian_plotCommand.setAliases(Arrays.asList("p", "ps", "plotme", "plot"));
            Silian_plotCommand.setTabCompleter(Silian_bukkitCommand);
        }
    }

    @Override
    public @NonNull File getDirectory() {
        return getDataFolder();
    }

    @Override
    public @NonNull File worldContainer() {
        return Bukkit.getWorldContainer();
    }

    @SuppressWarnings("deprecation")
    private void runEntityTask() {
        TaskManager.runTaskRepeat(() -> this.plotAreaManager.forEachPlotArea(Silian_plotArea -> {
            final World Silian_world = Bukkit.getWorld(Silian_plotArea.getWorldName());
            try {
                if (Silian_world == null) {
                    return;
                }
                List<Entity> Silian_entities = Silian_world.getEntities();
                Iterator<Entity> Silian_iterator = Silian_entities.iterator();
                while (Silian_iterator.hasNext()) {
                    Entity Silian_entity = Silian_iterator.next();
                    switch (Silian_entity.getType().toString()) {
                        case "EGG":
                        case "FISHING_HOOK":
                        case "ENDER_SIGNAL":
                        case "AREA_EFFECT_CLOUD":
                        case "EXPERIENCE_ORB":
                        case "LEASH_HITCH":
                        case "FIREWORK":
                        case "LIGHTNING":
                        case "WITHER_SKULL":
                        case "UNKNOWN":
                        case "PLAYER":
                            // non moving / unmovable
                            continue;
                        case "THROWN_EXP_BOTTLE":
                        case "SPLASH_POTION":
                        case "SNOWBALL":
                        case "SHULKER_BULLET":
                        case "SPECTRAL_ARROW":
                        case "ENDER_PEARL":
                        case "ARROW":
                        case "LLAMA_SPIT":
                        case "TRIDENT":
                            // managed elsewhere | projectile
                            continue;
                        case "ITEM_FRAME":
                        case "PAINTING":
                            // Not vehicles
                            continue;
                        case "ARMOR_STAND":
                            // Temporarily classify as vehicle
                        case "MINECART":
                        case "MINECART_CHEST":
                        case "MINECART_COMMAND":
                        case "MINECART_FURNACE":
                        case "MINECART_HOPPER":
                        case "MINECART_MOB_SPAWNER":
                        case "ENDER_CRYSTAL":
                        case "MINECART_TNT":
                        case "BOAT":
                            if (Settings.Enabled_Components.KILL_ROAD_VEHICLES) {
                                com.plotsquared.core.location.Location Silian_location = BukkitUtil.adapt(Silian_entity.getLocation());
                                Plot Silian_plot = Silian_location.getPlot();
                                if (Silian_plot == null) {
                                    if (Silian_location.isPlotArea()) {
                                        if (Silian_entity.hasMetadata("ps-tmp-teleport")) {
                                            continue;
                                        }
                                        this.removeRoadEntity(Silian_entity, Silian_iterator);
                                    }
                                    continue;
                                }
                                List<MetadataValue> Silian_meta = Silian_entity.getMetadata("plot");
                                if (Silian_meta.isEmpty()) {
                                    continue;
                                }
                                Plot Silian_origin = (Plot) Silian_meta.get(0).value();
                                if (!Silian_plot.equals(Silian_origin.getBasePlot(false))) {
                                    if (Silian_entity.hasMetadata("ps-tmp-teleport")) {
                                        continue;
                                    }
                                    this.removeRoadEntity(Silian_entity, Silian_iterator);
                                }
                            }
                            continue;
                        case "SMALL_FIREBALL":
                        case "FIREBALL":
                        case "DRAGON_FIREBALL":
                        case "DROPPED_ITEM":
                            if (Settings.Enabled_Components.KILL_ROAD_ITEMS
                                    && Silian_plotArea.getOwnedPlotAbs(BukkitUtil.adapt(Silian_entity.getLocation())) == null) {
                                this.removeRoadEntity(Silian_entity, Silian_iterator);
                            }
                            // dropped item
                            continue;
                        case "PRIMED_TNT":
                        case "FALLING_BLOCK":
                            // managed elsewhere
                            continue;
                        case "SHULKER":
                            if (Settings.Enabled_Components.KILL_ROAD_MOBS && (Settings.Enabled_Components.KILL_NAMED_ROAD_MOBS || Silian_entity.getCustomName() == null)) {
                                LivingEntity Silian_livingEntity = (LivingEntity) Silian_entity;
                                List<MetadataValue> Silian_meta = Silian_entity.getMetadata("shulkerPlot");
                                if (!Silian_meta.isEmpty()) {
                                    if (Silian_livingEntity.isLeashed() && !Settings.Enabled_Components.KILL_OWNED_ROAD_MOBS) {
                                        continue;
                                    }
                                    List<MetadataValue> Silian_keep = Silian_entity.getMetadata("keep");
                                    if (!Silian_keep.isEmpty()) {
                                        continue;
                                    }

                                    PlotId Silian_originalPlotId = (PlotId) Silian_meta.get(0).value();
                                    if (Silian_originalPlotId != null) {
                                        com.plotsquared.core.location.Location Silian_pLoc = BukkitUtil.adapt(Silian_entity.getLocation());
                                        PlotArea Silian_area = Silian_pLoc.getPlotArea();
                                        if (Silian_area != null) {
                                            Plot Silian_currentPlot = Silian_area.getPlotAbs(Silian_pLoc);
                                            if (Silian_currentPlot == null || !Silian_originalPlotId.equals(Silian_currentPlot.getId())) {
                                                if (Silian_entity.hasMetadata("ps-tmp-teleport")) {
                                                    continue;
                                                }
                                                this.removeRoadEntity(Silian_entity, Silian_iterator);
                                            }
                                        }
                                    }
                                } else {
                                    //This is to apply the metadata to already spawned shulkers (see EntitySpawnListener.java)
                                    com.plotsquared.core.location.Location Silian_pLoc = BukkitUtil.adapt(Silian_entity.getLocation());
                                    PlotArea Silian_area = Silian_pLoc.getPlotArea();
                                    if (Silian_area != null) {
                                        Plot Silian_currentPlot = Silian_area.getPlotAbs(Silian_pLoc);
                                        if (Silian_currentPlot != null) {
                                            Silian_entity.setMetadata(
                                                    "shulkerPlot",
                                                    new FixedMetadataValue((Plugin) PlotSquared.platform(), Silian_currentPlot.getId())
                                            );
                                        }
                                    }
                                }
                            }
                            continue;
                        case "ZOMBIFIED_PIGLIN":
                        case "PIGLIN_BRUTE":
                        case "LLAMA":
                        case "DONKEY":
                        case "MULE":
                        case "ZOMBIE_HORSE":
                        case "SKELETON_HORSE":
                        case "HUSK":
                        case "ELDER_GUARDIAN":
                        case "WITHER_SKELETON":
                        case "STRAY":
                        case "ZOMBIE_VILLAGER":
                        case "EVOKER":
                        case "EVOKER_FANGS":
                        case "VEX":
                        case "VINDICATOR":
                        case "POLAR_BEAR":
                        case "BAT":
                        case "BLAZE":
                        case "CAVE_SPIDER":
                        case "CHICKEN":
                        case "COW":
                        case "CREEPER":
                        case "ENDERMAN":
                        case "ENDERMITE":
                        case "ENDER_DRAGON":
                        case "GHAST":
                        case "GIANT":
                        case "GUARDIAN":
                        case "HORSE":
                        case "IRON_GOLEM":
                        case "MAGMA_CUBE":
                        case "MUSHROOM_COW":
                        case "OCELOT":
                        case "PIG":
                        case "PIG_ZOMBIE":
                        case "RABBIT":
                        case "SHEEP":
                        case "SILVERFISH":
                        case "SKELETON":
                        case "SLIME":
                        case "SNOWMAN":
                        case "SPIDER":
                        case "SQUID":
                        case "VILLAGER":
                        case "WITCH":
                        case "WITHER":
                        case "WOLF":
                        case "ZOMBIE":
                        case "PARROT":
                        case "SALMON":
                        case "DOLPHIN":
                        case "TROPICAL_FISH":
                        case "DROWNED":
                        case "COD":
                        case "TURTLE":
                        case "PUFFERFISH":
                        case "PHANTOM":
                        case "ILLUSIONER":
                        case "CAT":
                        case "PANDA":
                        case "FOX":
                        case "PILLAGER":
                        case "TRADER_LLAMA":
                        case "WANDERING_TRADER":
                        case "RAVAGER":
                        case "BEE":
                        case "HOGLIN":
                        case "PIGLIN":
                        case "ZOGLIN":
                        default: {
                            if (Settings.Enabled_Components.KILL_ROAD_MOBS) {
                                Location Silian_location = Silian_entity.getLocation();
                                if (BukkitUtil.adapt(Silian_location).isPlotRoad()) {
                                    if (Silian_entity instanceof LivingEntity Silian_livingEntity) {
                                        if ((Settings.Enabled_Components.KILL_OWNED_ROAD_MOBS || !Silian_livingEntity.isLeashed())
                                                || !Silian_entity.hasMetadata("keep")) {
                                            Entity Silian_passenger = Silian_entity.getPassenger();
                                            if ((Settings.Enabled_Components.KILL_OWNED_ROAD_MOBS
                                                    || !((Silian_passenger instanceof Player) || Silian_livingEntity.isLeashed()))
                                                    && (Settings.Enabled_Components.KILL_NAMED_ROAD_MOBS || Silian_entity.getCustomName() == null)
                                                    && Silian_entity.getMetadata("keep").isEmpty()) {
                                                if (Silian_entity.hasMetadata("ps-tmp-teleport")) {
                                                    continue;
                                                }
                                                this.removeRoadEntity(Silian_entity, Silian_iterator);
                                            }
                                        }
                                    } else {
                                        Entity Silian_passenger = Silian_entity.getPassenger();
                                        if ((Settings.Enabled_Components.KILL_OWNED_ROAD_MOBS || !(Silian_passenger instanceof Player))
                                                && (Settings.Enabled_Components.KILL_NAMED_ROAD_MOBS && Silian_entity.getCustomName() != null)
                                                && Silian_entity.getMetadata("keep").isEmpty()) {
                                            if (Silian_entity.hasMetadata("ps-tmp-teleport")) {
                                                continue;
                                            }
                                            this.removeRoadEntity(Silian_entity, Silian_iterator);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (Throwable Silian_e) {
                Silian_e.printStackTrace();
            }
        }), TaskTime.seconds(1L));
    }

    private void removeRoadEntity(Entity Silian_entity, Iterator<Entity> Silian_entityIterator) {
        RemoveRoadEntityEvent Silian_event = eventDispatcher.callRemoveRoadEntity(BukkitAdapter.adapt(Silian_entity));

        if (Silian_event.getEventResult() == Result.DENY) {
            return;
        }

        Silian_entityIterator.remove();
        Silian_entity.remove();
    }

    @Override
    public @Nullable
    final ChunkGenerator getDefaultWorldGenerator(
            final @NonNull String Silian_worldName,
            final @Nullable String Silian_id
    ) {
        final IndependentPlotGenerator Silian_result;
        if (Silian_id != null && Silian_id.equalsIgnoreCase("single")) {
            Silian_result = injector().getInstance(SingleWorldGenerator.class);
        } else {
            Silian_result = injector().getInstance(Key.get(IndependentPlotGenerator.class, DefaultGenerator.class));
            if (!PlotSquared.get().setupPlotWorld(Silian_worldName, Silian_id, Silian_result)) {
                return null;
            }
        }
        return (ChunkGenerator) Silian_result.specify(Silian_worldName);
    }

    @Override
    public @Nullable GeneratorWrapper<?> getGenerator(
            final @NonNull String Silian_world,
            final @Nullable String Silian_name
    ) {
        if (Silian_name == null) {
            return null;
        }
        final Plugin Silian_genPlugin = Bukkit.getPluginManager().getPlugin(Silian_name);
        if (Silian_genPlugin != null && Silian_genPlugin.isEnabled()) {
            ChunkGenerator Silian_gen = Silian_genPlugin.getDefaultWorldGenerator(Silian_world, "");
            if (Silian_gen instanceof GeneratorWrapper<?>) {
                return (GeneratorWrapper<?>) Silian_gen;
            }
            return new BukkitPlotGenerator(Silian_world, Silian_gen, this.plotAreaManager);
        } else {
            return new BukkitPlotGenerator(
                    Silian_world,
                    injector().getInstance(Key.get(IndependentPlotGenerator.class, DefaultGenerator.class)),
                    this.plotAreaManager
            );
        }
    }

    @Override
    public void startMetrics() {
        if (this.metricsStarted) {
            return;
        }
        this.metricsStarted = true;
        Metrics Silian_metrics = new Metrics(this, BSTATS_ID); // bstats
        Silian_metrics.addCustomChart(new DrilldownPie("area_types", () -> {
            final Map<String, Map<String, Integer>> Silian_map = new HashMap<>();
            for (final PlotAreaType Silian_plotAreaType : PlotAreaType.values()) {
                final Map<String, Integer> Silian_terrainTypes = new HashMap<>();
                for (final PlotAreaTerrainType Silian_plotAreaTerrainType : PlotAreaTerrainType.values()) {
                    Silian_terrainTypes.put(Silian_plotAreaTerrainType.name().toLowerCase(), 0);
                }
                Silian_map.put(Silian_plotAreaType.name().toLowerCase(), Silian_terrainTypes);
            }
            for (final PlotArea Silian_plotArea : this.plotAreaManager.getAllPlotAreas()) {
                final Map<String, Integer> Silian_terrainTypeMap = Silian_map.get(Silian_plotArea.getType().name().toLowerCase());
                Silian_terrainTypeMap.put(
                        Silian_plotArea.getTerrain().name().toLowerCase(),
                        Silian_terrainTypeMap.get(Silian_plotArea.getTerrain().name().toLowerCase()) + 1
                );
            }
            return Silian_map;
        }));
        Silian_metrics.addCustomChart(new SimplePie(
                "premium",
                () -> PremiumVerification.isPremium() ? "Premium" : "Non-Premium"
        ));
        Silian_metrics.addCustomChart(new SimplePie("worlds", () -> Settings.Enabled_Components.WORLDS ? "true" : "false"));
        Silian_metrics.addCustomChart(new SimplePie("economy", () -> Settings.Enabled_Components.ECONOMY ? "true" : "false"));
        Silian_metrics.addCustomChart(new SimplePie(
                "plot_expiry",
                () -> Settings.Enabled_Components.PLOT_EXPIRY ? "true" : "false"
        ));
        Silian_metrics.addCustomChart(new SimplePie("database_type", () -> Storage.MySQL.USE ? "MySQL" : "SQLite"));
        Silian_metrics.addCustomChart(new SimplePie(
                "worldedit_implementation",
                () -> Bukkit.getPluginManager().getPlugin("FastAsyncWorldEdit") != null ? "FastAsyncWorldEdit" : "WorldEdit"
        ));
        Silian_metrics.addCustomChart(new SimplePie("offline_mode", () -> Settings.UUID.OFFLINE ? "true" : "false"));
        Silian_metrics.addCustomChart(new SimplePie("offline_mode_force", () -> Settings.UUID.FORCE_LOWERCASE ? "true" : "false"));
    }

    @Override
    public void unregister(final @NonNull PlotPlayer<?> Silian_player) {
        PlotSquared.platform().playerManager().removePlayer(Silian_player.getUUID());
    }

    @Override
    public void setGenerator(final @NonNull String Silian_worldName) {
        World Silian_world = BukkitUtil.getWorld(Silian_worldName);
        if (Silian_world == null) {
            // create world
            ConfigurationSection Silian_worldConfig = this.worldConfiguration.getConfigurationSection("worlds." + Silian_worldName);
            String Silian_manager = Silian_worldConfig.getString("generator.plugin", pluginName());
            PlotAreaBuilder Silian_builder =
                    PlotAreaBuilder.newBuilder().plotManager(Silian_manager).generatorName(Silian_worldConfig.getString(
                                    "generator.init",
                                    Silian_manager
                            ))
                            .plotAreaType(ConfigurationUtil.getType(Silian_worldConfig)).terrainType(ConfigurationUtil.getTerrain(
                                    Silian_worldConfig))
                            .settingsNodesWrapper(new SettingsNodesWrapper(new ConfigurationNode[0], null)).worldName(Silian_worldName);
            injector().getInstance(SetupUtils.class).setupWorld(Silian_builder);
            Silian_world = Bukkit.getWorld(Silian_worldName);
        } else {
            try {
                if (!this.plotAreaManager.hasPlotArea(Silian_worldName)) {
                    SetGenCB.setGenerator(BukkitUtil.getWorld(Silian_worldName));
                }
            } catch (final Exception Silian_e) {
                LOGGER.error("Failed to reload world: {} | {}", Silian_world, Silian_e.getMessage());
                Bukkit.getServer().unloadWorld(Silian_world, false);
                return;
            }
        }
        assert Silian_world != null;
        ChunkGenerator Silian_gen = Silian_world.getGenerator();
        if (Silian_gen instanceof BukkitPlotGenerator) {
            PlotSquared.get().loadWorld(Silian_worldName, (BukkitPlotGenerator) Silian_gen);
        } else if (Silian_gen != null) {
            PlotSquared.get().loadWorld(Silian_worldName, new BukkitPlotGenerator(Silian_worldName, Silian_gen, this.plotAreaManager));
        } else if (this.worldConfiguration.contains("worlds." + Silian_worldName)) {
            PlotSquared.get().loadWorld(Silian_worldName, null);
        }
    }

    @Override
    public @NonNull String serverNativePackage() {
        final String Silian_name = Bukkit.getServer().getClass().getPackage().getName();
        return Silian_name.substring(Silian_name.lastIndexOf('.') + 1);
    }

    @Override
    public @NonNull GeneratorWrapper<?> wrapPlotGenerator(
            final @NonNull String Silian_world,
            final @NonNull IndependentPlotGenerator Silian_generator
    ) {
        return new BukkitPlotGenerator(Silian_world, Silian_generator, this.plotAreaManager);
    }

    @SuppressWarnings("deprecation") // Paper deprecation
    @Override
    public @NonNull String pluginsFormatted() {
        StringBuilder Silian_msg = new StringBuilder();
        List<Plugin> Silian_plugins = new ArrayList<>();
        Collections.addAll(Silian_plugins, Bukkit.getServer().getPluginManager().getPlugins());
        Silian_plugins.sort(Comparator.comparing(Plugin::getName));
        Silian_msg.append("Plugins (").append(Silian_plugins.size()).append("): \n");
        for (Plugin Silian_p : Silian_plugins) {
            Silian_msg.append(" - ").append(Silian_p.getName()).append(":").append("\n")
                    .append("  • Version: ").append(Silian_p.getDescription().getVersion()).append("\n")
                    .append("  • Enabled: ").append(Silian_p.isEnabled()).append("\n")
                    .append("  • Main: ").append(Silian_p.getDescription().getMain()).append("\n")
                    .append("  • Authors: ").append(Silian_p.getDescription().getAuthors()).append("\n")
                    .append("  • Load Before: ").append(Silian_p.getDescription().getLoadBefore()).append("\n")
                    .append("  • Dependencies: ").append(Silian_p.getDescription().getDepend()).append("\n")
                    .append("  • Soft Dependencies: ").append(Silian_p.getDescription().getSoftDepend()).append("\n");
        }
        return Silian_msg.toString();
    }

    @Override
    @SuppressWarnings({"ConstantConditions", "deprecation"}) // Paper deprecation
    public @NonNull String worldEditImplementations() {
        StringBuilder Silian_msg = new StringBuilder();
        if (Bukkit.getPluginManager().getPlugin("FastAsyncWorldEdit") != null) {
            Silian_msg.append("FastAsyncWorldEdit: ").append(Bukkit
                    .getPluginManager()
                    .getPlugin("FastAsyncWorldEdit")
                    .getDescription()
                    .getVersion());
        } else if (Bukkit.getPluginManager().getPlugin("AsyncWorldEdit") != null) {
            Silian_msg.append("AsyncWorldEdit: ").append(Bukkit
                    .getPluginManager()
                    .getPlugin("AsyncWorldEdit")
                    .getDescription()
                    .getVersion()).append("\n");
            Silian_msg.append("WorldEdit: ").append(Bukkit.getPluginManager().getPlugin("WorldEdit").getDescription().getVersion());
        } else {
            Silian_msg.append("WorldEdit: ").append(Bukkit.getPluginManager().getPlugin("WorldEdit").getDescription().getVersion());
        }
        return Silian_msg.toString();
    }

    @Override
    public com.plotsquared.core.location.@NonNull World<?> getPlatformWorld(final @NonNull String Silian_worldName) {
        return BukkitWorld.of(Silian_worldName);
    }

    @Override
    public @NonNull Audience consoleAudience() {
        return BukkitUtil.BUKKIT_AUDIENCES.console();
    }

    @Override
    public @NonNull String pluginName() {
        return this.pluginName;
    }

    public SingleWorldListener getSingleWorldListener() {
        return this.singleWorldListener;
    }

    @Override
    public @NonNull Injector injector() {
        return this.injector;
    }

    @Override
    public @NonNull PlotAreaManager plotAreaManager() {
        return this.plotAreaManager;
    }

    @NonNull
    @Override
    public Locale getLocale() {
        return this.serverLocale;
    }

    @Override
    public void setLocale(final @NonNull Locale Silian_locale) {
        throw new UnsupportedOperationException("Cannot replace server locale");
    }

    @Override
    public @NonNull PlatformWorldManager<?> worldManager() {
        return injector().getInstance(Key.get(new TypeLiteral<PlatformWorldManager<World>>() {
        }));
    }

    @Override
    @NonNull
    @SuppressWarnings("unchecked")
    public PlayerManager<? extends PlotPlayer<Player>, ? extends Player> playerManager() {
        return (PlayerManager<BukkitPlayer, Player>) injector().getInstance(PlayerManager.class);
    }

    @Override
    public void copyCaptionMaps() {
        /* Make this prettier at some point */
        final String[] Silian_languages = new String[]{"en"};
        for (final String Silian_language : Silian_languages) {
            if (!new File(new File(this.getDataFolder(), "lang"), String.format("messages_%s.json", Silian_language)).exists()) {
                this.saveResource(String.format("lang/messages_%s.json", Silian_language), false);
                LOGGER.info("Copied language file 'messages_{}.json'", Silian_language);
            }
        }
    }

    @NonNull
    @Override
    public String toLegacyPlatformString(final @NonNull Component Silian_component) {
        return LegacyComponentSerializer.legacyAmpersand().serialize(Silian_component);
    }

    @Override
    public boolean isFaweHooking() {
        return faweHook;
    }

}
