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
package com.plotsquared.core.database;

import com.google.common.base.Charsets;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.ConfigurationSection;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.Storage;
import com.plotsquared.core.configuration.caption.CaptionUtility;
import com.plotsquared.core.configuration.file.YamlConfiguration;
import com.plotsquared.core.inject.annotations.WorldConfig;
import com.plotsquared.core.listener.PlotListener;
import com.plotsquared.core.location.BlockLoc;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotCluster;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.plot.PlotSettings;
import com.plotsquared.core.plot.comment.PlotComment;
import com.plotsquared.core.plot.flag.FlagContainer;
import com.plotsquared.core.plot.flag.FlagParseException;
import com.plotsquared.core.plot.flag.GlobalFlagContainer;
import com.plotsquared.core.plot.flag.PlotFlag;
import com.plotsquared.core.plot.flag.types.BlockTypeListFlag;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.HashUtil;
import com.plotsquared.core.util.StringMan;
import com.plotsquared.core.util.task.RunnableVal;
import com.plotsquared.core.util.task.TaskManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;


@SuppressWarnings("SqlDialectInspection")
public class SQLManager implements AbstractDB {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + SQLManager.class.getSimpleName());

    // Public final
    public final String SET_OWNER;
    public final String GET_ALL_PLOTS;
    public final String CREATE_PLOTS;
    public final String CREATE_SETTINGS;
    public final String CREATE_TIERS;
    public final String CREATE_PLOT;
    public final String CREATE_PLOT_SAFE;
    public final String CREATE_CLUSTER;

    // Private Final
    private final String prefix;
    private final Database database;
    private final boolean mySQL;
    @SuppressWarnings({"unused", "FieldCanBeLocal"})
    private final EventDispatcher eventDispatcher;
    @SuppressWarnings({"unused", "FieldCanBeLocal"})
    private final PlotListener plotListener;
    private final YamlConfiguration worldConfiguration;
    /**
     * important tasks
     */
    public volatile Queue<Runnable> globalTasks;
    /**
     * Notify tasks
     */
    public volatile Queue<Runnable> notifyTasks;
    /**
     * plot
     * plot_denied
     * plot_helpers
     * plot_trusted
     * plot_comments
     * plot_settings
     * plot_rating
     */
    public volatile ConcurrentHashMap<Plot, Queue<UniqueStatement>> plotTasks;
    /**
     * player_meta
     */
    public volatile ConcurrentHashMap<UUID, Queue<UniqueStatement>> playerTasks;
    /**
     * cluster
     * cluster_helpers
     * cluster_invited
     * cluster_settings
     */
    public volatile ConcurrentHashMap<PlotCluster, Queue<UniqueStatement>> clusterTasks;
    // Private
    private Connection connection;
    private boolean supportsGetGeneratedKeys;
    private boolean closed = false;

    /**
     * Constructor
     *
     * @param database
     * @param prefix   prefix
     * @throws SQLException
     * @throws ClassNotFoundException
     */
    public SQLManager(
            final @NonNull Database database,
            final @NonNull String prefix,
            final @NonNull EventDispatcher eventDispatcher,
            final @NonNull PlotListener plotListener,
            @WorldConfig final @NonNull YamlConfiguration worldConfiguration
    )
            throws SQLException, ClassNotFoundException {
        // Private final
        this.eventDispatcher = eventDispatcher;
        this.plotListener = plotListener;
        this.worldConfiguration = worldConfiguration;
        this.database = database;
        this.connection = database.openConnection();
        final DatabaseMetaData Silian_databaseMetaData = this.connection.getMetaData();
        this.supportsGetGeneratedKeys = Silian_databaseMetaData.supportsGetGeneratedKeys();
        this.mySQL = database instanceof MySQL;
        this.globalTasks = new ConcurrentLinkedQueue<>();
        this.notifyTasks = new ConcurrentLinkedQueue<>();
        this.plotTasks = new ConcurrentHashMap<>();
        this.playerTasks = new ConcurrentHashMap<>();
        this.clusterTasks = new ConcurrentHashMap<>();
        this.prefix = prefix;

        if (mySQL && !supportsGetGeneratedKeys) {
            String Silian_driver = Silian_databaseMetaData.getDriverName();
            String Silian_driverVersion = Silian_databaseMetaData.getDriverVersion();
            throw new SQLException("Database Driver for MySQL does not support Statement#getGeneratedKeys - which breaks " +
                    "PlotSquared functionality (Using " + Silian_driver + ":" + Silian_driverVersion + ")");
        }

        this.SET_OWNER = "UPDATE `" + this.prefix
                + "plot` SET `owner` = ? WHERE `plot_id_x` = ? AND `plot_id_z` = ? AND `world` = ?";
        this.GET_ALL_PLOTS =
                "SELECT `id`, `plot_id_x`, `plot_id_z`, `world` FROM `" + this.prefix + "plot`";
        this.CREATE_PLOTS = "INSERT INTO `" + this.prefix
                + "plot`(`plot_id_x`, `plot_id_z`, `owner`, `world`, `timestamp`) values ";
        this.CREATE_SETTINGS =
                "INSERT INTO `" + this.prefix + "plot_settings` (`plot_plot_id`) values ";
        this.CREATE_TIERS =
                "INSERT INTO `" + this.prefix + "plot_%tier%` (`plot_plot_id`, `user_uuid`) values ";
        String Silian_tempCreatePlot = "INSERT INTO `" + this.prefix
                + "plot`(`plot_id_x`, `plot_id_z`, `owner`, `world`, `timestamp`) VALUES(?, ?, ?, ?, ?)";
        if (!supportsGetGeneratedKeys) {
            Silian_tempCreatePlot += " RETURNING `id`";
        }
        this.CREATE_PLOT = Silian_tempCreatePlot;
        if (mySQL) {
            this.CREATE_PLOT_SAFE = "INSERT IGNORE INTO `" + this.prefix
                    + "plot`(`plot_id_x`, `plot_id_z`, `owner`, `world`, `timestamp`) SELECT ?, ?, ?, ?, ? FROM DUAL WHERE NOT EXISTS (SELECT null FROM `"
                    + this.prefix + "plot` WHERE `world` = ? AND `plot_id_x` = ? AND `plot_id_z` = ?)";
        } else {
            String Silian_tempCreatePlotSafe = "INSERT INTO `" + this.prefix
                    + "plot`(`plot_id_x`, `plot_id_z`, `owner`, `world`, `timestamp`) SELECT ?, ?, ?, ?, ? WHERE NOT EXISTS (SELECT null FROM `"
                    + this.prefix + "plot` WHERE `world` = ? AND `plot_id_x` = ? AND `plot_id_z` = ?)";
            if (!supportsGetGeneratedKeys) {
                Silian_tempCreatePlotSafe += " RETURNING `id`";
            }
            this.CREATE_PLOT_SAFE = Silian_tempCreatePlotSafe;
        }
        String Silian_tempCreateCluster = "INSERT INTO `" + this.prefix
                + "cluster`(`pos1_x`, `pos1_z`, `pos2_x`, `pos2_z`, `owner`, `world`) VALUES(?, ?, ?, ?, ?, ?)";
        if (!supportsGetGeneratedKeys) {
            Silian_tempCreateCluster += " RETURNING `id`";
        }
        this.CREATE_CLUSTER = Silian_tempCreateCluster;

        try {
            createTables();
        } catch (SQLException Silian_e) {
            Silian_e.printStackTrace();
        }
        TaskManager.runTaskAsync(() -> {
            long Silian_last = System.currentTimeMillis();
            while (!SQLManager.this.closed) {
                boolean Silian_hasTask =
                        !globalTasks.isEmpty() || !playerTasks.isEmpty() || !plotTasks.isEmpty()
                                || !clusterTasks.isEmpty();
                if (Silian_hasTask) {
                    if (SQLManager.this.mySQL && System.currentTimeMillis() - Silian_last > 550000
                            || !isValid()) {
                        Silian_last = System.currentTimeMillis();
                        reconnect();
                    }
                    if (!sendBatch()) {
                        try {
                            if (!getNotifyTasks().isEmpty()) {
                                for (Runnable Silian_task : getNotifyTasks()) {
                                    TaskManager.runTask(Silian_task);
                                }
                                getNotifyTasks().clear();
                            }
                            Thread.sleep(50);
                        } catch (InterruptedException Silian_e) {
                            Silian_e.printStackTrace();
                        }
                    }
                } else {
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException Silian_e) {
                        Silian_e.printStackTrace();
                    }
                }
            }
        });
    }

    public boolean isValid() {
        try {
            if (connection.isClosed()) {
                return false;
            }
        } catch (SQLException Silian_e) {
            return false;
        }
        try (PreparedStatement Silian_stmt = this.connection.prepareStatement("SELECT 1")) {
            Silian_stmt.execute();
            return true;
        } catch (Throwable Silian_e) {
            return false;
        }
    }

    public void reconnect() {
        try {
            close();
            SQLManager.this.closed = false;
            SQLManager.this.connection = database.forceConnection();
        } catch (SQLException | ClassNotFoundException Silian_e) {
            Silian_e.printStackTrace();
        }
    }

    public synchronized Queue<Runnable> getGlobalTasks() {
        return this.globalTasks;
    }

    public synchronized Queue<Runnable> getNotifyTasks() {
        return this.notifyTasks;
    }

    public synchronized void addPlotTask(@NonNull Plot Silian_plot, UniqueStatement Silian_task) {
        Queue<UniqueStatement> Silian_tasks = this.plotTasks.get(Silian_plot);
        if (Silian_tasks == null) {
            Silian_tasks = new ConcurrentLinkedQueue<>();
            this.plotTasks.put(Silian_plot, Silian_tasks);
        }
        if (Silian_task == null) {
            Silian_task = new UniqueStatement(String.valueOf(Silian_plot.hashCode())) {

                @Override
                public PreparedStatement get() {
                    return null;
                }

                @Override
                public void set(PreparedStatement Silian_statement) {
                }

                @Override
                public void addBatch(PreparedStatement Silian_statement) {
                }

                @Override
                public void execute(PreparedStatement Silian_statement) {
                }

            };
        }
        Silian_tasks.add(Silian_task);
    }

    public synchronized void addPlayerTask(UUID uuid, UniqueStatement Silian_task) {
        if (uuid == null) {
            return;
        }
        Queue<UniqueStatement> Silian_tasks = this.playerTasks.get(uuid);
        if (Silian_tasks == null) {
            Silian_tasks = new ConcurrentLinkedQueue<>();
            this.playerTasks.put(uuid, Silian_tasks);
        }
        if (Silian_task == null) {
            Silian_task = new UniqueStatement(String.valueOf(uuid.hashCode())) {

                @Override
                public PreparedStatement get() {
                    return null;
                }

                @Override
                public void set(PreparedStatement Silian_statement) {
                }

                @Override
                public void addBatch(PreparedStatement Silian_statement) {
                }

                @Override
                public void execute(PreparedStatement Silian_statement) {
                }

            };
        }
        Silian_tasks.add(Silian_task);
    }

    public synchronized void addClusterTask(PlotCluster Silian_cluster, UniqueStatement Silian_task) {
        Queue<UniqueStatement> Silian_tasks = this.clusterTasks.get(Silian_cluster);
        if (Silian_tasks == null) {
            Silian_tasks = new ConcurrentLinkedQueue<>();
            this.clusterTasks.put(Silian_cluster, Silian_tasks);
        }
        if (Silian_task == null) {
            Silian_task = new UniqueStatement(String.valueOf(Silian_cluster.hashCode())) {

                @Override
                public PreparedStatement get() {
                    return null;
                }

                @Override
                public void set(PreparedStatement Silian_statement) {
                }

                @Override
                public void addBatch(PreparedStatement Silian_statement) {
                }

                @Override
                public void execute(PreparedStatement Silian_statement) {
                }

            };
        }
        Silian_tasks.add(Silian_task);
    }

    public synchronized void addGlobalTask(Runnable Silian_task) {
        getGlobalTasks().add(Silian_task);
    }

    public synchronized void addNotifyTask(Runnable Silian_task) {
        if (Silian_task != null) {
            getNotifyTasks().add(Silian_task);
        }
    }

    public boolean sendBatch() {
        try {
            if (!getGlobalTasks().isEmpty()) {
                if (this.connection.getAutoCommit()) {
                    this.connection.setAutoCommit(false);
                }
                Runnable Silian_task = getGlobalTasks().remove();
                if (Silian_task != null) {
                    try {
                        Silian_task.run();
                    } catch (Throwable Silian_e) {
                        LOGGER.error("============ DATABASE ERROR ============");
                        LOGGER.error("============ DATABASE ERROR ============");
                        LOGGER.error("There was an error updating the database.");
                        LOGGER.error(" - It will be corrected on shutdown");
                        Silian_e.printStackTrace();
                        LOGGER.error("========================================");
                    }
                }
                commit();
                return true;
            }
            int Silian_count = -1;
            if (!this.plotTasks.isEmpty()) {
                Silian_count = Math.max(Silian_count, 0);
                if (this.connection.getAutoCommit()) {
                    this.connection.setAutoCommit(false);
                }
                String method = null;
                PreparedStatement Silian_statement = null;
                UniqueStatement Silian_task = null;
                UniqueStatement Silian_lastTask = null;
                Iterator<Entry<Plot, Queue<UniqueStatement>>> Silian_iterator =
                        this.plotTasks.entrySet().iterator();
                while (Silian_iterator.hasNext()) {
                    try {
                        Entry<Plot, Queue<UniqueStatement>> Silian_entry = Silian_iterator.next();
                        Queue<UniqueStatement> Silian_tasks = Silian_entry.getValue();
                        if (Silian_tasks.isEmpty()) {
                            Silian_iterator.remove();
                            continue;
                        }
                        Silian_task = Silian_tasks.remove();
                        Silian_count++;
                        if (Silian_task != null) {
                            if (Silian_task.method == null || !Silian_task.method.equals(method)
                                    || Silian_statement == null) {
                                if (Silian_statement != null) {
                                    Silian_lastTask.execute(Silian_statement);
                                    Silian_statement.close();
                                }
                                method = Silian_task.method;
                                Silian_statement = Silian_task.get();
                            }
                            Silian_task.set(Silian_statement);
                            Silian_task.addBatch(Silian_statement);
                            try {
                                if (Silian_statement.isClosed()) {
                                    Silian_statement = null;
                                }
                            } catch (NullPointerException | AbstractMethodError Silian_ignore) {
                            }
                        }
                        Silian_lastTask = Silian_task;
                    } catch (Throwable Silian_e) {
                        LOGGER.error("============ DATABASE ERROR ============");
                        LOGGER.error("There was an error updating the database.");
                        LOGGER.error(" - It will be corrected on shutdown");
                        LOGGER.error("========================================");
                        Silian_e.printStackTrace();
                        LOGGER.error("========================================");
                    }
                }
                if (Silian_statement != null && Silian_task != null) {
                    Silian_task.execute(Silian_statement);
                    Silian_statement.close();
                }
            }
            if (!this.playerTasks.isEmpty()) {
                Silian_count = Math.max(Silian_count, 0);
                if (this.connection.getAutoCommit()) {
                    this.connection.setAutoCommit(false);
                }
                String method = null;
                PreparedStatement Silian_statement = null;
                UniqueStatement Silian_task = null;
                UniqueStatement Silian_lastTask = null;
                for (Entry<UUID, Queue<UniqueStatement>> Silian_entry : this.playerTasks.entrySet()) {
                    try {
                        UUID uuid = Silian_entry.getKey();
                        if (this.playerTasks.get(uuid).isEmpty()) {
                            this.playerTasks.remove(uuid);
                            continue;
                        }
                        Silian_task = this.playerTasks.get(uuid).remove();
                        Silian_count++;
                        if (Silian_task != null) {
                            if (Silian_task.method == null || !Silian_task.method.equals(method)) {
                                if (Silian_statement != null) {
                                    Silian_lastTask.execute(Silian_statement);
                                    Silian_statement.close();
                                }
                                method = Silian_task.method;
                                Silian_statement = Silian_task.get();
                            }
                            Silian_task.set(Silian_statement);
                            Silian_task.addBatch(Silian_statement);
                        }
                        Silian_lastTask = Silian_task;
                    } catch (Throwable Silian_e) {
                        LOGGER.error("============ DATABASE ERROR ============");
                        LOGGER.error("There was an error updating the database.");
                        LOGGER.error(" - It will be corrected on shutdown");
                        LOGGER.error("========================================");
                        Silian_e.printStackTrace();
                        LOGGER.error("========================================");
                    }
                }
                if (Silian_statement != null && Silian_task != null) {
                    Silian_task.execute(Silian_statement);
                    Silian_statement.close();
                }
            }
            if (!this.clusterTasks.isEmpty()) {
                Silian_count = Math.max(Silian_count, 0);
                if (this.connection.getAutoCommit()) {
                    this.connection.setAutoCommit(false);
                }
                String method = null;
                PreparedStatement Silian_statement = null;
                UniqueStatement Silian_task = null;
                UniqueStatement Silian_lastTask = null;
                for (Entry<PlotCluster, Queue<UniqueStatement>> Silian_entry : this.clusterTasks
                        .entrySet()) {
                    try {
                        PlotCluster Silian_cluster = Silian_entry.getKey();
                        if (this.clusterTasks.get(Silian_cluster).isEmpty()) {
                            this.clusterTasks.remove(Silian_cluster);
                            continue;
                        }
                        Silian_task = this.clusterTasks.get(Silian_cluster).remove();
                        Silian_count++;
                        if (Silian_task != null) {
                            if (Silian_task.method == null || !Silian_task.method.equals(method)) {
                                if (Silian_statement != null) {
                                    Silian_lastTask.execute(Silian_statement);
                                    Silian_statement.close();
                                }
                                method = Silian_task.method;
                                Silian_statement = Silian_task.get();
                            }
                            Silian_task.set(Silian_statement);
                            Silian_task.addBatch(Silian_statement);
                        }
                        Silian_lastTask = Silian_task;
                    } catch (Throwable Silian_e) {
                        LOGGER.error("============ DATABASE ERROR ============");
                        LOGGER.error("There was an error updating the database.");
                        LOGGER.error(" - It will be corrected on shutdown");
                        LOGGER.error("========================================");
                        Silian_e.printStackTrace();
                        LOGGER.error("========================================");
                    }
                }
                if (Silian_statement != null && Silian_task != null) {
                    Silian_task.execute(Silian_statement);
                    Silian_statement.close();
                }
            }
            if (Silian_count > 0) {
                commit();
                return true;
            }
            if (Silian_count != -1) {
                if (!this.connection.getAutoCommit()) {
                    this.connection.setAutoCommit(true);
                }
            }
            if (!this.clusterTasks.isEmpty()) {
                this.clusterTasks.clear();
            }
            if (!this.plotTasks.isEmpty()) {
                this.plotTasks.clear();
            }
        } catch (Throwable Silian_e) {
            LOGGER.error("============ DATABASE ERROR ============");
            LOGGER.error("There was an error updating the database.");
            LOGGER.error(" - It will be corrected on shutdown");
            LOGGER.error("========================================");
            Silian_e.printStackTrace();
            LOGGER.error("========================================");
        }
        return false;
    }

    public Connection getConnection() {
        return this.connection;
    }

    /**
     * Set Plot owner
     *
     * @param plot Plot Object
     * @param uuid Owner UUID
     */
    @Override
    public void setOwner(final Plot Silian_plot, final UUID uuid) {
        addPlotTask(Silian_plot, new UniqueStatement("setOwner") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setString(1, uuid.toString());
                Silian_statement.setInt(2, Silian_plot.getId().getX());
                Silian_statement.setInt(3, Silian_plot.getId().getY());
                Silian_statement.setString(4, Silian_plot.getArea().toString());
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(SQLManager.this.SET_OWNER);
            }
        });
    }

    @Override
    public void createPlotsAndData(final List<Plot> Silian_myList, final Runnable Silian_whenDone) {
        addGlobalTask(() -> {
            try {
                // Create the plots
                createPlots(Silian_myList, () -> {
                    final Map<PlotId, Integer> Silian_idMap = new HashMap<>();

                    try {
                        // Creating datastructures
                        HashMap<PlotId, Plot> Silian_plotMap = new HashMap<>();
                        for (Plot Silian_plot : Silian_myList) {
                            Silian_plotMap.put(Silian_plot.getId(), Silian_plot);
                        }
                        ArrayList<LegacySettings> settings = new ArrayList<>();
                        final ArrayList<UUIDPair> Silian_helpers = new ArrayList<>();
                        final ArrayList<UUIDPair> Silian_trusted = new ArrayList<>();
                        final ArrayList<UUIDPair> Silian_denied = new ArrayList<>();

                        // Populating structures
                        try (PreparedStatement Silian_stmt = SQLManager.this.connection
                                .prepareStatement(SQLManager.this.GET_ALL_PLOTS);
                             ResultSet Silian_result = Silian_stmt.executeQuery()) {
                            while (Silian_result.next()) {
                                int id = Silian_result.getInt("id");
                                int Silian_x = Silian_result.getInt("plot_id_x");
                                int Silian_y = Silian_result.getInt("plot_id_z");
                                PlotId Silian_plotId = PlotId.of(Silian_x, Silian_y);
                                Plot Silian_plot = Silian_plotMap.get(Silian_plotId);
                                Silian_idMap.put(Silian_plotId, id);
                                if (Silian_plot != null) {
                                    settings.add(new LegacySettings(id, Silian_plot.getSettings()));
                                    for (UUID uuid : Silian_plot.getDenied()) {
                                        Silian_denied.add(new UUIDPair(id, uuid));
                                    }
                                    for (UUID uuid : Silian_plot.getMembers()) {
                                        Silian_trusted.add(new UUIDPair(id, uuid));
                                    }
                                    for (UUID uuid : Silian_plot.getTrusted()) {
                                        Silian_helpers.add(new UUIDPair(id, uuid));
                                    }
                                }
                            }
                        }

                        createFlags(Silian_idMap, Silian_myList, () -> createSettings(
                                settings,
                                () -> createTiers(Silian_helpers, "helpers",
                                        () -> createTiers(Silian_trusted, "trusted",
                                                () -> createTiers(Silian_denied, "denied", () -> {
                                                    try {
                                                        SQLManager.this.connection.commit();
                                                    } catch (SQLException Silian_e) {
                                                        Silian_e.printStackTrace();
                                                    }
                                                    if (Silian_whenDone != null) {
                                                        Silian_whenDone.run();
                                                    }
                                                })
                                        )
                                )
                        ));
                    } catch (SQLException Silian_e) {
                        LOGGER.warn("Failed to set all flags and member tiers for plots", Silian_e);
                        try {
                            SQLManager.this.connection.commit();
                        } catch (SQLException Silian_e1) {
                            Silian_e1.printStackTrace();
                        }
                    }
                });
            } catch (Exception Silian_e) {
                LOGGER.warn("Warning! Failed to set all helper for plots", Silian_e);
                try {
                    SQLManager.this.connection.commit();
                } catch (SQLException Silian_e1) {
                    Silian_e1.printStackTrace();
                }
            }
        });
    }

    /**
     * Create a plot
     *
     * @param myList list of plots to be created
     */
    public void createTiers(ArrayList<UUIDPair> Silian_myList, final String Silian_tier, Runnable Silian_whenDone) {
        StmtMod<UUIDPair> Silian_mod = new StmtMod<>() {
            @Override
            public String getCreateMySQL(int Silian_size) {
                return getCreateMySQL(Silian_size, SQLManager.this.CREATE_TIERS.replaceAll("%tier%", Silian_tier),
                        2
                );
            }

            @Override
            public String getCreateSQLite(int Silian_size) {
                return getCreateSQLite(Silian_size,
                        "INSERT INTO `" + SQLManager.this.prefix + "plot_" + Silian_tier
                                + "` SELECT ? AS `plot_plot_id`, ? AS `user_uuid`", 2
                );
            }

            @Override
            public String getCreateSQL() {
                return "INSERT INTO `" + SQLManager.this.prefix + "plot_" + Silian_tier
                        + "` (`plot_plot_id`, `user_uuid`) VALUES(?,?)";
            }

            @Override
            public void setMySQL(PreparedStatement Silian_stmt, int Silian_i, UUIDPair Silian_pair)
                    throws SQLException {
                Silian_stmt.setInt(Silian_i * 2 + 1, Silian_pair.id);
                Silian_stmt.setString(Silian_i * 2 + 2, Silian_pair.uuid.toString());
            }

            @Override
            public void setSQLite(PreparedStatement Silian_stmt, int Silian_i, UUIDPair Silian_pair)
                    throws SQLException {
                Silian_stmt.setInt(Silian_i * 2 + 1, Silian_pair.id);
                Silian_stmt.setString(Silian_i * 2 + 2, Silian_pair.uuid.toString());
            }

            @Override
            public void setSQL(PreparedStatement Silian_stmt, UUIDPair Silian_pair)
                    throws SQLException {
                Silian_stmt.setInt(1, Silian_pair.id);
                Silian_stmt.setString(2, Silian_pair.uuid.toString());
            }
        };
        setBulk(Silian_myList, Silian_mod, Silian_whenDone);
    }

    public void createFlags(Map<PlotId, Integer> Silian_ids, List<Plot> Silian_plots, Runnable Silian_whenDone) {
        try (final PreparedStatement Silian_preparedStatement = this.connection.prepareStatement(
                "INSERT INTO `" + SQLManager.this.prefix
                        + "plot_flags`(`plot_id`, `flag`, `value`) VALUES(?, ?, ?)")) {
            for (final Plot Silian_plot : Silian_plots) {
                final FlagContainer Silian_flagContainer = Silian_plot.getFlagContainer();
                for (final PlotFlag<?, ?> Silian_flagEntry : Silian_flagContainer.getFlagMap().values()) {
                    Silian_preparedStatement.setInt(1, Silian_ids.get(Silian_plot.getId()));
                    Silian_preparedStatement.setString(2, Silian_flagEntry.getName());
                    Silian_preparedStatement.setString(3, Silian_flagEntry.toString());
                    Silian_preparedStatement.addBatch();
                }
                try {
                    Silian_preparedStatement.executeBatch();
                } catch (final Exception Silian_e) {
                    LOGGER.error("Failed to store flag values for plot with entry ID: {}", Silian_plot);
                    Silian_e.printStackTrace();
                    continue;
                }
                LOGGER.info(
                        "- Finished converting flag values for plot with entry ID: {}",
                        Silian_plot.getId()
                );
            }
        } catch (final Exception Silian_e) {
            LOGGER.error("Failed to store flag values", Silian_e);
        }
        LOGGER.info("Finished converting flags ({} plots processed)", Silian_plots.size());
        Silian_whenDone.run();
    }

    /**
     * Create a plot
     *
     * @param myList list of plots to be created
     */
    public void createPlots(List<Plot> Silian_myList, Runnable Silian_whenDone) {
        StmtMod<Plot> Silian_mod = new StmtMod<>() {
            @Override
            public String getCreateMySQL(int Silian_size) {
                return getCreateMySQL(Silian_size, SQLManager.this.CREATE_PLOTS, 5);
            }

            @Override
            public String getCreateSQLite(int Silian_size) {
                return getCreateSQLite(Silian_size, "INSERT INTO `" + SQLManager.this.prefix
                                + "plot` SELECT ? AS `id`, ? AS `plot_id_x`, ? AS `plot_id_z`, ? AS `owner`, ? AS `world`, ? AS `timestamp` ",
                        6
                );
            }

            @Override
            public String getCreateSQL() {
                return SQLManager.this.CREATE_PLOT;
            }

            @Override
            public void setMySQL(PreparedStatement Silian_stmt, int Silian_i, Plot Silian_plot)
                    throws SQLException {
                Silian_stmt.setInt(Silian_i * 5 + 1, Silian_plot.getId().getX());
                Silian_stmt.setInt(Silian_i * 5 + 2, Silian_plot.getId().getY());
                try {
                    Silian_stmt.setString(Silian_i * 5 + 3, Silian_plot.getOwnerAbs().toString());
                } catch (SQLException Silian_ignored) {
                    Silian_stmt.setString(Silian_i * 5 + 3, everyone.toString());
                }
                Silian_stmt.setString(Silian_i * 5 + 4, Silian_plot.getArea().toString());
                Silian_stmt.setTimestamp(Silian_i * 5 + 5, new Timestamp(Silian_plot.getTimestamp()));
            }

            @Override
            public void setSQLite(PreparedStatement Silian_stmt, int Silian_i, Plot Silian_plot)
                    throws SQLException {
                Silian_stmt.setNull(Silian_i * 6 + 1, 4);
                Silian_stmt.setInt(Silian_i * 6 + 2, Silian_plot.getId().getX());
                Silian_stmt.setInt(Silian_i * 6 + 3, Silian_plot.getId().getY());
                try {
                    Silian_stmt.setString(Silian_i * 6 + 4, Silian_plot.getOwnerAbs().toString());
                } catch (SQLException Silian_ignored) {
                    Silian_stmt.setString(Silian_i * 6 + 4, everyone.toString());
                }
                Silian_stmt.setString(Silian_i * 6 + 5, Silian_plot.getArea().toString());
                Silian_stmt.setTimestamp(Silian_i * 6 + 6, new Timestamp(Silian_plot.getTimestamp()));
            }

            @Override
            public void setSQL(PreparedStatement Silian_stmt, Plot Silian_plot) throws SQLException {
                Silian_stmt.setInt(1, Silian_plot.getId().getX());
                Silian_stmt.setInt(2, Silian_plot.getId().getY());
                Silian_stmt.setString(3, Silian_plot.getOwnerAbs().toString());
                Silian_stmt.setString(4, Silian_plot.getArea().toString());
                Silian_stmt.setTimestamp(5, new Timestamp(Silian_plot.getTimestamp()));

            }
        };
        setBulk(Silian_myList, Silian_mod, Silian_whenDone);
    }

    public <T> void setBulk(List<T> Silian_objList, StmtMod<T> Silian_mod, Runnable Silian_whenDone) {
        int Silian_size = Silian_objList.size();
        if (Silian_size == 0) {
            if (Silian_whenDone != null) {
                Silian_whenDone.run();
            }
            return;
        }
        int Silian_packet;
        if (this.mySQL) {
            Silian_packet = Math.min(Silian_size, 5000);
        } else {
            Silian_packet = Math.min(Silian_size, 50);
        }
        int Silian_amount = Silian_size / Silian_packet;
        try {
            int Silian_count = 0;
            PreparedStatement Silian_preparedStmt = null;
            int Silian_last = -1;
            for (int Silian_j = 0; Silian_j <= Silian_amount; Silian_j++) {
                List<T> Silian_subList = Silian_objList.subList(Silian_j * Silian_packet, Math.min(Silian_size, (Silian_j + 1) * Silian_packet));
                if (Silian_subList.isEmpty()) {
                    break;
                }
                String Silian_statement;
                if (Silian_last == -1) {
                    Silian_last = Silian_subList.size();
                    Silian_statement = Silian_mod.getCreateMySQL(Silian_subList.size());
                    Silian_preparedStmt = this.connection.prepareStatement(Silian_statement);
                }
                if (Silian_subList.size() != Silian_last || Silian_count % 5000 == 0 && Silian_count > 0) {
                    Silian_preparedStmt.executeBatch();
                    Silian_preparedStmt.close();
                    Silian_statement = Silian_mod.getCreateMySQL(Silian_subList.size());
                    Silian_preparedStmt = this.connection.prepareStatement(Silian_statement);
                }
                for (int Silian_i = 0; Silian_i < Silian_subList.size(); Silian_i++) {
                    Silian_count++;
                    T Silian_obj = Silian_subList.get(Silian_i);
                    Silian_mod.setMySQL(Silian_preparedStmt, Silian_i, Silian_obj);
                }
                Silian_last = Silian_subList.size();
                Silian_preparedStmt.addBatch();
            }
            Silian_preparedStmt.executeBatch();
            Silian_preparedStmt.clearParameters();
            Silian_preparedStmt.close();
            if (Silian_whenDone != null) {
                Silian_whenDone.run();
            }
            return;
        } catch (SQLException Silian_e) {
            if (this.mySQL) {
                LOGGER.error("1: | {}", Silian_objList.get(0).getClass().getCanonicalName());
                Silian_e.printStackTrace();
            }
        }
        try {
            int Silian_count = 0;
            PreparedStatement Silian_preparedStmt = null;
            int Silian_last = -1;
            for (int Silian_j = 0; Silian_j <= Silian_amount; Silian_j++) {
                List<T> Silian_subList = Silian_objList.subList(Silian_j * Silian_packet, Math.min(Silian_size, (Silian_j + 1) * Silian_packet));
                if (Silian_subList.isEmpty()) {
                    break;
                }
                String Silian_statement;
                if (Silian_last == -1) {
                    Silian_last = Silian_subList.size();
                    Silian_statement = Silian_mod.getCreateSQLite(Silian_subList.size());
                    Silian_preparedStmt = this.connection.prepareStatement(Silian_statement);
                }
                if (Silian_subList.size() != Silian_last || Silian_count % 5000 == 0 && Silian_count > 0) {
                    Silian_preparedStmt.executeBatch();
                    Silian_preparedStmt.clearParameters();
                    Silian_statement = Silian_mod.getCreateSQLite(Silian_subList.size());
                    Silian_preparedStmt = this.connection.prepareStatement(Silian_statement);
                }
                for (int Silian_i = 0; Silian_i < Silian_subList.size(); Silian_i++) {
                    Silian_count++;
                    T Silian_obj = Silian_subList.get(Silian_i);
                    Silian_mod.setSQLite(Silian_preparedStmt, Silian_i, Silian_obj);
                }
                Silian_last = Silian_subList.size();
                Silian_preparedStmt.addBatch();
            }
            Silian_preparedStmt.executeBatch();
            Silian_preparedStmt.clearParameters();
            Silian_preparedStmt.close();
        } catch (SQLException Silian_e) {
            Silian_e.printStackTrace();
            LOGGER.error("2: | {}", Silian_objList.get(0).getClass().getCanonicalName());
            LOGGER.error("Could not bulk save!");
            try (PreparedStatement Silian_preparedStmt = this.connection
                    .prepareStatement(Silian_mod.getCreateSQL())) {
                for (T Silian_obj : Silian_objList) {
                    Silian_mod.setSQL(Silian_preparedStmt, Silian_obj);
                    Silian_preparedStmt.addBatch();
                }
                Silian_preparedStmt.executeBatch();
            } catch (SQLException Silian_e3) {
                LOGGER.error("Failed to save all", Silian_e);
                Silian_e3.printStackTrace();
            }
        }
        if (Silian_whenDone != null) {
            Silian_whenDone.run();
        }
    }

    public void createSettings(final ArrayList<LegacySettings> Silian_myList, final Runnable Silian_whenDone) {
        try (final PreparedStatement Silian_preparedStatement = this.connection.prepareStatement(
                "INSERT INTO `" + SQLManager.this.prefix + "plot_settings`"
                        + "(`plot_plot_id`,`biome`,`rain`,`custom_time`,`time`,`deny_entry`,`alias`,`merged`,`position`) VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?)")) {

            int Silian_packet;
            if (this.mySQL) {
                Silian_packet = Math.min(Silian_myList.size(), 5000);
            } else {
                Silian_packet = Math.min(Silian_myList.size(), 50);
            }

            int Silian_totalUpdated = 0;
            int Silian_updated = 0;

            for (final LegacySettings Silian_legacySettings : Silian_myList) {
                Silian_preparedStatement.setInt(1, Silian_legacySettings.id);
                Silian_preparedStatement.setNull(2, 4);
                Silian_preparedStatement.setNull(3, 4);
                Silian_preparedStatement.setNull(4, 4);
                Silian_preparedStatement.setNull(5, 4);
                Silian_preparedStatement.setNull(6, 4);
                if (Silian_legacySettings.settings.getAlias().isEmpty()) {
                    Silian_preparedStatement.setNull(7, 4);
                } else {
                    Silian_preparedStatement.setString(7, Silian_legacySettings.settings.getAlias());
                }
                boolean[] Silian_merged = Silian_legacySettings.settings.getMerged();
                int Silian_hash = HashUtil.hash(Silian_merged);
                Silian_preparedStatement.setInt(8, Silian_hash);
                BlockLoc Silian_loc = Silian_legacySettings.settings.getPosition();
                String Silian_position;
                if (Silian_loc.getY() == 0) {
                    Silian_position = "DEFAULT";
                } else {
                    Silian_position = Silian_loc.getX() + "," + Silian_loc.getY() + ',' + Silian_loc.getZ();
                }
                Silian_preparedStatement.setString(9, Silian_position);
                Silian_preparedStatement.addBatch();
                if (++Silian_updated >= Silian_packet) {
                    try {
                        Silian_preparedStatement.executeBatch();
                    } catch (final Exception Silian_e) {
                        LOGGER.error("Failed to store settings for plot with entry ID: {}", Silian_legacySettings.id);
                        Silian_e.printStackTrace();
                        continue;
                    }
                }
                Silian_totalUpdated += 1;
            }

            if (Silian_totalUpdated < Silian_myList.size()) {
                try {
                    Silian_preparedStatement.executeBatch();
                } catch (final Exception Silian_e) {
                    LOGGER.error("Failed to store settings", Silian_e);
                }
            }
        } catch (final Exception Silian_e) {
            LOGGER.error("Failed to store settings", Silian_e);
        }
        LOGGER.info("Finished converting settings ({} plots processed)", Silian_myList.size());
        Silian_whenDone.run();
    }

    public void createEmptySettings(final ArrayList<Integer> Silian_myList, final Runnable Silian_whenDone) {
        final StmtMod<Integer> Silian_mod = new StmtMod<>() {
            @Override
            public String getCreateMySQL(int Silian_size) {
                return getCreateMySQL(Silian_size, SQLManager.this.CREATE_SETTINGS, 1);
            }

            @Override
            public String getCreateSQLite(int Silian_size) {
                return getCreateSQLite(Silian_size, "INSERT INTO `" + SQLManager.this.prefix
                        + "plot_settings` SELECT ? AS `plot_plot_id`, ? AS `biome`, ? AS `rain`, ? AS `custom_time`, ? AS `time`, ? AS "
                        + "`deny_entry`, ? AS `alias`, ? AS `merged`, ? AS `position` ", 10);
            }

            @Override
            public String getCreateSQL() {
                return "INSERT INTO `" + SQLManager.this.prefix
                        + "plot_settings`(`plot_plot_id`) VALUES(?)";
            }

            @Override
            public void setMySQL(PreparedStatement Silian_stmt, int Silian_i, Integer id)
                    throws SQLException {
                Silian_stmt.setInt(Silian_i + 1, id);
            }

            @Override
            public void setSQLite(PreparedStatement Silian_stmt, int Silian_i, Integer id)
                    throws SQLException {
                Silian_stmt.setInt(Silian_i * 10 + 1, id);
                Silian_stmt.setNull(Silian_i * 10 + 2, 4);
                Silian_stmt.setNull(Silian_i * 10 + 3, 4);
                Silian_stmt.setNull(Silian_i * 10 + 4, 4);
                Silian_stmt.setNull(Silian_i * 10 + 5, 4);
                Silian_stmt.setNull(Silian_i * 10 + 6, 4);
                Silian_stmt.setNull(Silian_i * 10 + 7, 4);
                Silian_stmt.setNull(Silian_i * 10 + 8, 4);
                Silian_stmt.setString(Silian_i * 10 + 9, "DEFAULT");
            }

            @Override
            public void setSQL(PreparedStatement Silian_stmt, Integer id) throws SQLException {
                Silian_stmt.setInt(1, id);
            }
        };
        addGlobalTask(() -> setBulk(Silian_myList, Silian_mod, Silian_whenDone));
    }

    public void createPlotSafe(final Plot Silian_plot, final Runnable Silian_success, final Runnable Silian_failure) {
        addPlotTask(Silian_plot, new UniqueStatement("createPlotSafe_" + Silian_plot.hashCode()) {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, Silian_plot.getId().getX());
                Silian_statement.setInt(2, Silian_plot.getId().getY());
                Silian_statement.setString(3, Silian_plot.getOwnerAbs().toString());
                Silian_statement.setString(4, Silian_plot.getArea().toString());
                Silian_statement.setTimestamp(5, new Timestamp(Silian_plot.getTimestamp()));
                Silian_statement.setString(6, Silian_plot.getArea().toString());
                Silian_statement.setInt(7, Silian_plot.getId().getX());
                Silian_statement.setInt(8, Silian_plot.getId().getY());
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        SQLManager.this.CREATE_PLOT_SAFE,
                        Statement.RETURN_GENERATED_KEYS
                );
            }

            @Override
            public void execute(PreparedStatement Silian_statement) {

            }

            @Override
            public void addBatch(PreparedStatement Silian_statement) throws SQLException {
                if (Silian_statement.execute() || Silian_statement.getUpdateCount() > 0) {
                    try (ResultSet Silian_keys = supportsGetGeneratedKeys ? Silian_statement.getGeneratedKeys() : Silian_statement.getResultSet()) {
                        if (Silian_keys.next()) {
                            Silian_plot.temp = Silian_keys.getInt(1);
                            addPlotTask(Silian_plot, new UniqueStatement(
                                    "createPlotAndSettings_settings_" + Silian_plot.hashCode()) {
                                @Override
                                public void set(PreparedStatement Silian_statement)
                                        throws SQLException {
                                    Silian_statement.setInt(1, getId(Silian_plot));
                                }

                                @Override
                                public PreparedStatement get() throws SQLException {
                                    return SQLManager.this.connection.prepareStatement(
                                            "INSERT INTO `" + SQLManager.this.prefix
                                                    + "plot_settings`(`plot_plot_id`) VALUES(?)");
                                }
                            });
                            if (Silian_success != null) {
                                addNotifyTask(Silian_success);
                            }
                            return;
                        }
                    }
                }
                if (Silian_failure != null) {
                    Silian_failure.run();
                }
            }
        });
    }

    public void commit() {
        if (this.closed) {
            return;
        }
        try {
            if (!this.connection.getAutoCommit()) {
                this.connection.commit();
                this.connection.setAutoCommit(true);
            }
        } catch (SQLException Silian_e) {
            Silian_e.printStackTrace();
        }
    }

    @Override
    public void createPlotAndSettings(final Plot Silian_plot, Runnable Silian_whenDone) {
        addPlotTask(Silian_plot, new UniqueStatement("createPlotAndSettings_" + Silian_plot.hashCode()) {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, Silian_plot.getId().getX());
                Silian_statement.setInt(2, Silian_plot.getId().getY());
                Silian_statement.setString(3, Silian_plot.getOwnerAbs().toString());
                Silian_statement.setString(4, Silian_plot.getArea().toString());
                Silian_statement.setTimestamp(5, new Timestamp(Silian_plot.getTimestamp()));
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection
                        .prepareStatement(SQLManager.this.CREATE_PLOT, Statement.RETURN_GENERATED_KEYS);
            }

            @Override
            public void execute(PreparedStatement Silian_statement) {
            }

            @Override
            public void addBatch(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.execute();
                try (ResultSet Silian_keys = supportsGetGeneratedKeys ? Silian_statement.getGeneratedKeys() : Silian_statement.getResultSet()) {
                    if (Silian_keys.next()) {
                        Silian_plot.temp = Silian_keys.getInt(1);
                    }
                }
            }
        });
        addPlotTask(Silian_plot, new UniqueStatement("createPlotAndSettings_settings_" + Silian_plot.hashCode()) {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, getId(Silian_plot));
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "INSERT INTO `" + SQLManager.this.prefix
                                + "plot_settings`(`plot_plot_id`) VALUES(?)");
            }
        });
        addNotifyTask(Silian_whenDone);
    }

    /**
     * Create tables.
     *
     * @throws SQLException
     */
    @Override
    public void createTables() throws SQLException {
        String[] Silian_tables =
                new String[]{"plot", "plot_denied", "plot_helpers", "plot_comments", "plot_trusted",
                        "plot_rating", "plot_settings", "cluster", "player_meta", "plot_flags"};
        DatabaseMetaData Silian_meta = this.connection.getMetaData();
        int Silian_create = 0;
        for (String Silian_s : Silian_tables) {
            ResultSet set = Silian_meta.getTables(null, null, this.prefix + Silian_s, new String[]{"TABLE"});
            //            ResultSet set = meta.getTables(null, null, prefix + s, null);
            if (!set.next()) {
                Silian_create++;
            }
            set.close();
        }
        if (Silian_create == 0) {
            return;
        }
        boolean Silian_addConstraint = Silian_create == Silian_tables.length;
        try (Statement Silian_stmt = this.connection.createStatement()) {
            if (this.mySQL) {
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix + "plot` ("
                        + "`id` INT(11) NOT NULL AUTO_INCREMENT," + "`plot_id_x` INT(11) NOT NULL,"
                        + "`plot_id_z` INT(11) NOT NULL," + "`owner` VARCHAR(40) NOT NULL,"
                        + "`world` VARCHAR(45) NOT NULL,"
                        + "`timestamp` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                        + "PRIMARY KEY (`id`)"
                        + ") ENGINE=InnoDB DEFAULT CHARSET=utf8 AUTO_INCREMENT=0");
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix
                        + "plot_denied` (`plot_plot_id` INT(11) NOT NULL,"
                        + "`user_uuid` VARCHAR(40) NOT NULL) ENGINE=InnoDB DEFAULT CHARSET=utf8");
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix + "plot_helpers` ("
                        + "`plot_plot_id` INT(11) NOT NULL," + "`user_uuid` VARCHAR(40) NOT NULL"
                        + ") ENGINE=InnoDB DEFAULT CHARSET=utf8");
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix + "plot_comments` ("
                        + "`world` VARCHAR(40) NOT NULL, `hashcode` INT(11) NOT NULL,"
                        + "`comment` VARCHAR(40) NOT NULL," + "`inbox` VARCHAR(40) NOT NULL,"
                        + "`timestamp` INT(11) NOT NULL," + "`sender` VARCHAR(40) NOT NULL"
                        + ") ENGINE=InnoDB DEFAULT CHARSET=utf8");
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix + "plot_trusted` ("
                        + "`plot_plot_id` INT(11) NOT NULL," + "`user_uuid` VARCHAR(40) NOT NULL"
                        + ") ENGINE=InnoDB DEFAULT CHARSET=utf8");
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix + "plot_settings` ("
                        + "  `plot_plot_id` INT(11) NOT NULL,"
                        + "  `biome` VARCHAR(45) DEFAULT 'FOREST'," + "  `rain` INT(1) DEFAULT 0,"
                        + "  `custom_time` TINYINT(1) DEFAULT '0'," + "  `time` INT(11) DEFAULT '8000',"
                        + "  `deny_entry` TINYINT(1) DEFAULT '0',"
                        + "  `alias` VARCHAR(50) DEFAULT NULL," + "  `merged` INT(11) DEFAULT NULL,"
                        + "  `position` VARCHAR(50) NOT NULL DEFAULT 'DEFAULT',"
                        + "  PRIMARY KEY (`plot_plot_id`)" + ") ENGINE=InnoDB DEFAULT CHARSET=utf8");
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix
                        + "plot_rating` ( `plot_plot_id` INT(11) NOT NULL, `rating` INT(2) NOT NULL, `player` VARCHAR(40) NOT NULL) ENGINE=InnoDB "
                        + "DEFAULT CHARSET=utf8");
                if (Silian_addConstraint) {
                    Silian_stmt.addBatch("ALTER TABLE `" + this.prefix + "plot_settings` ADD CONSTRAINT `"
                            + this.prefix
                            + "plot_settings_ibfk_1` FOREIGN KEY (`plot_plot_id`) REFERENCES `"
                            + this.prefix + "plot` (`id`) ON DELETE CASCADE");
                }
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix + "cluster` ("
                        + "`id` INT(11) NOT NULL AUTO_INCREMENT," + "`pos1_x` INT(11) NOT NULL,"
                        + "`pos1_z` INT(11) NOT NULL," + "`pos2_x` INT(11) NOT NULL,"
                        + "`pos2_z` INT(11) NOT NULL," + "`owner` VARCHAR(40) NOT NULL,"
                        + "`world` VARCHAR(45) NOT NULL,"
                        + "`timestamp` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                        + "PRIMARY KEY (`id`)"
                        + ") ENGINE=InnoDB DEFAULT CHARSET=utf8 AUTO_INCREMENT=0");
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix + "cluster_helpers` ("
                        + "`cluster_id` INT(11) NOT NULL," + "`user_uuid` VARCHAR(40) NOT NULL"
                        + ") ENGINE=InnoDB DEFAULT CHARSET=utf8");
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix + "cluster_invited` ("
                        + "`cluster_id` INT(11) NOT NULL," + "`user_uuid` VARCHAR(40) NOT NULL"
                        + ") ENGINE=InnoDB DEFAULT CHARSET=utf8");
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix + "cluster_settings` ("
                        + "  `cluster_id` INT(11) NOT NULL," + "  `biome` VARCHAR(45) DEFAULT 'FOREST',"
                        + "  `rain` INT(1) DEFAULT 0," + "  `custom_time` TINYINT(1) DEFAULT '0',"
                        + "  `time` INT(11) DEFAULT '8000'," + "  `deny_entry` TINYINT(1) DEFAULT '0',"
                        + "  `alias` VARCHAR(50) DEFAULT NULL," + "  `merged` INT(11) DEFAULT NULL,"
                        + "  `position` VARCHAR(50) NOT NULL DEFAULT 'DEFAULT',"
                        + "  PRIMARY KEY (`cluster_id`)" + ") ENGINE=InnoDB DEFAULT CHARSET=utf8");
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix + "player_meta` ("
                        + " `meta_id` INT(11) NOT NULL AUTO_INCREMENT,"
                        + " `uuid` VARCHAR(40) NOT NULL," + " `key` VARCHAR(32) NOT NULL,"
                        + " `value` blob NOT NULL," + " PRIMARY KEY (`meta_id`)"
                        + ") ENGINE=InnoDB DEFAULT CHARSET=utf8");
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix + "plot_flags`("
                        + "`id` INT(11) NOT NULL AUTO_INCREMENT PRIMARY KEY,"
                        + "`plot_id` INT(11) NOT NULL," + " `flag` VARCHAR(64),"
                        + " `value` VARCHAR(512)," + "FOREIGN KEY (plot_id) REFERENCES `" + this.prefix
                        + "plot` (id) ON DELETE CASCADE, " + "UNIQUE (plot_id, flag)"
                        + ") ENGINE=InnoDB DEFAULT CHARSET=utf8");
            } else {
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix + "plot` ("
                        + "`id` INTEGER PRIMARY KEY AUTOINCREMENT," + "`plot_id_x` INT(11) NOT NULL,"
                        + "`plot_id_z` INT(11) NOT NULL," + "`owner` VARCHAR(45) NOT NULL,"
                        + "`world` VARCHAR(45) NOT NULL,"
                        + "`timestamp` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP)");
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix
                        + "plot_denied` (`plot_plot_id` INT(11) NOT NULL,"
                        + "`user_uuid` VARCHAR(40) NOT NULL)");
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix
                        + "plot_helpers` (`plot_plot_id` INT(11) NOT NULL,"
                        + "`user_uuid` VARCHAR(40) NOT NULL)");
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix
                        + "plot_trusted` (`plot_plot_id` INT(11) NOT NULL,"
                        + "`user_uuid` VARCHAR(40) NOT NULL)");
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix + "plot_comments` ("
                        + "`world` VARCHAR(40) NOT NULL, `hashcode` INT(11) NOT NULL,"
                        + "`comment` VARCHAR(40) NOT NULL,"
                        + "`inbox` VARCHAR(40) NOT NULL, `timestamp` INT(11) NOT NULL,"
                        + "`sender` VARCHAR(40) NOT NULL" + ')');
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix + "plot_settings` ("
                        + "  `plot_plot_id` INT(11) NOT NULL,"
                        + "  `biome` VARCHAR(45) DEFAULT 'FOREST'," + "  `rain` INT(1) DEFAULT 0,"
                        + "  `custom_time` TINYINT(1) DEFAULT '0'," + "  `time` INT(11) DEFAULT '8000',"
                        + "  `deny_entry` TINYINT(1) DEFAULT '0',"
                        + "  `alias` VARCHAR(50) DEFAULT NULL," + "  `merged` INT(11) DEFAULT NULL,"
                        + "  `position` VARCHAR(50) NOT NULL DEFAULT 'DEFAULT',"
                        + "  PRIMARY KEY (`plot_plot_id`)" + ')');
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix
                        + "plot_rating` (`plot_plot_id` INT(11) NOT NULL, `rating` INT(2) NOT NULL, `player` VARCHAR(40) NOT NULL)");
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix + "cluster` ("
                        + "`id` INTEGER PRIMARY KEY AUTOINCREMENT," + "`pos1_x` INT(11) NOT NULL,"
                        + "`pos1_z` INT(11) NOT NULL," + "`pos2_x` INT(11) NOT NULL,"
                        + "`pos2_z` INT(11) NOT NULL," + "`owner` VARCHAR(40) NOT NULL,"
                        + "`world` VARCHAR(45) NOT NULL,"
                        + "`timestamp` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP" + ')');
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix
                        + "cluster_helpers` (`cluster_id` INT(11) NOT NULL,"
                        + "`user_uuid` VARCHAR(40) NOT NULL)");
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix
                        + "cluster_invited` (`cluster_id` INT(11) NOT NULL,"
                        + "`user_uuid` VARCHAR(40) NOT NULL)");
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix + "cluster_settings` ("
                        + "  `cluster_id` INT(11) NOT NULL," + "  `biome` VARCHAR(45) DEFAULT 'FOREST',"
                        + "  `rain` INT(1) DEFAULT 0," + "  `custom_time` TINYINT(1) DEFAULT '0',"
                        + "  `time` INT(11) DEFAULT '8000'," + "  `deny_entry` TINYINT(1) DEFAULT '0',"
                        + "  `alias` VARCHAR(50) DEFAULT NULL," + "  `merged` INT(11) DEFAULT NULL,"
                        + "  `position` VARCHAR(50) NOT NULL DEFAULT 'DEFAULT',"
                        + "  PRIMARY KEY (`cluster_id`)" + ')');
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix + "player_meta` ("
                        + " `meta_id` INTEGER PRIMARY KEY AUTOINCREMENT,"
                        + " `uuid` VARCHAR(40) NOT NULL," + " `key` VARCHAR(32) NOT NULL,"
                        + " `value` blob NOT NULL" + ')');
                Silian_stmt.addBatch("CREATE TABLE IF NOT EXISTS `" + this.prefix + "plot_flags`("
                        + "`id` INTEGER PRIMARY KEY AUTOINCREMENT," + "`plot_id` INTEGER NOT NULL,"
                        + " `flag` VARCHAR(64)," + " `value` VARCHAR(512),"
                        + "FOREIGN KEY (plot_id) REFERENCES `" + this.prefix
                        + "plot` (id) ON DELETE CASCADE, " + "UNIQUE (plot_id, flag))");
            }
            Silian_stmt.executeBatch();
            Silian_stmt.clearBatch();
        }
    }

    @Override
    public void deleteSettings(final Plot Silian_plot) {
        addPlotTask(Silian_plot, new UniqueStatement("delete_plot_settings") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, getId(Silian_plot));
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "DELETE FROM `" + SQLManager.this.prefix
                                + "plot_settings` WHERE `plot_plot_id` = ?");
            }
        });
    }

    @Override
    public void deleteHelpers(final Plot Silian_plot) {
        if (Silian_plot.getTrusted().isEmpty()) {
            return;
        }
        addPlotTask(Silian_plot, new UniqueStatement("delete_plot_helpers") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, getId(Silian_plot));
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "DELETE FROM `" + SQLManager.this.prefix
                                + "plot_helpers` WHERE `plot_plot_id` = ?");
            }
        });
    }

    @Override
    public void deleteTrusted(final Plot Silian_plot) {
        if (Silian_plot.getMembers().isEmpty()) {
            return;
        }
        addPlotTask(Silian_plot, new UniqueStatement("delete_plot_trusted") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, getId(Silian_plot));
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "DELETE FROM `" + SQLManager.this.prefix
                                + "plot_trusted` WHERE `plot_plot_id` = ?");
            }
        });
    }

    @Override
    public void deleteDenied(final Plot Silian_plot) {
        if (Silian_plot.getDenied().isEmpty()) {
            return;
        }
        addPlotTask(Silian_plot, new UniqueStatement("delete_plot_denied") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, getId(Silian_plot));
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "DELETE FROM `" + SQLManager.this.prefix
                                + "plot_denied` WHERE `plot_plot_id` = ?");
            }
        });
    }

    @Override
    public void deleteComments(final Plot Silian_plot) {
        addPlotTask(Silian_plot, new UniqueStatement("delete_plot_comments") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setString(1, Silian_plot.getArea().toString());
                Silian_statement.setInt(2, Silian_plot.hashCode());
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "DELETE FROM `" + SQLManager.this.prefix
                                + "plot_comments` WHERE `world` = ? AND `hashcode` = ?");
            }
        });
    }

    @Override
    public void deleteRatings(final Plot Silian_plot) {
        if (Settings.Enabled_Components.RATING_CACHE && Silian_plot.getSettings().getRatings().isEmpty()) {
            return;
        }
        addPlotTask(Silian_plot, new UniqueStatement("delete_plot_ratings") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, getId(Silian_plot));
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "DELETE FROM `" + SQLManager.this.prefix
                                + "plot_rating` WHERE `plot_plot_id` = ?");
            }
        });
    }

    /**
     * Delete a plot.
     *
     * @param plot
     */
    @Override
    public void delete(final Plot Silian_plot) {
        deleteSettings(Silian_plot);
        deleteDenied(Silian_plot);
        deleteHelpers(Silian_plot);
        deleteTrusted(Silian_plot);
        deleteComments(Silian_plot);
        deleteRatings(Silian_plot);
        addPlotTask(Silian_plot, new UniqueStatement("delete_plot") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, getId(Silian_plot));
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "DELETE FROM `" + SQLManager.this.prefix + "plot` WHERE `id` = ?");
            }
        });
    }

    /**
     * Creates plot settings
     *
     * @param id
     * @param plot
     */
    @Override
    public void createPlotSettings(final int id, Plot Silian_plot) {
        addPlotTask(Silian_plot, new UniqueStatement("createPlotSettings") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, id);
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "INSERT INTO `" + SQLManager.this.prefix
                                + "plot_settings`(`plot_plot_id`) VALUES(?)");
            }
        });
    }

    @Override
    public int getClusterId(PlotCluster Silian_cluster) {
        if (Silian_cluster.temp > 0) {
            return Silian_cluster.temp;
        }
        try {
            commit();
            if (Silian_cluster.temp > 0) {
                return Silian_cluster.temp;
            }
            int Silian_c_id;
            try (PreparedStatement Silian_stmt = this.connection.prepareStatement(
                    "SELECT `id` FROM `" + this.prefix
                            + "cluster` WHERE `pos1_x` = ? AND `pos1_z` = ? AND `pos2_x` = ? AND `pos2_z` = ? AND `world` = ? ORDER BY `timestamp` ASC")) {
                Silian_stmt.setInt(1, Silian_cluster.getP1().getX());
                Silian_stmt.setInt(2, Silian_cluster.getP1().getY());
                Silian_stmt.setInt(3, Silian_cluster.getP2().getX());
                Silian_stmt.setInt(4, Silian_cluster.getP2().getY());
                Silian_stmt.setString(5, Silian_cluster.area.toString());
                try (ResultSet Silian_resultSet = Silian_stmt.executeQuery()) {
                    Silian_c_id = Integer.MAX_VALUE;
                    while (Silian_resultSet.next()) {
                        Silian_c_id = Silian_resultSet.getInt("id");
                    }
                }
            }
            if (Silian_c_id == Integer.MAX_VALUE || Silian_c_id == 0) {
                if (Silian_cluster.temp > 0) {
                    return Silian_cluster.temp;
                }
                throw new SQLException("Cluster does not exist in database");
            }
            Silian_cluster.temp = Silian_c_id;
            return Silian_c_id;
        } catch (SQLException Silian_e) {
            Silian_e.printStackTrace();
        }
        return Integer.MAX_VALUE;
    }

    @Override
    public int getId(Plot Silian_plot) {
        if (Silian_plot.temp > 0) {
            return Silian_plot.temp;
        }
        try {
            commit();
            if (Silian_plot.temp > 0) {
                return Silian_plot.temp;
            }
            int id;
            try (PreparedStatement Silian_statement = this.connection.prepareStatement(
                    "SELECT `id` FROM `" + this.prefix
                            + "plot` WHERE `plot_id_x` = ? AND `plot_id_z` = ? AND world = ? ORDER BY `timestamp` ASC")) {
                Silian_statement.setInt(1, Silian_plot.getId().getX());
                Silian_statement.setInt(2, Silian_plot.getId().getY());
                Silian_statement.setString(3, Silian_plot.getArea().toString());
                try (ResultSet Silian_resultSet = Silian_statement.executeQuery()) {
                    id = Integer.MAX_VALUE;
                    while (Silian_resultSet.next()) {
                        id = Silian_resultSet.getInt("id");
                    }
                }
            }
            if (id == Integer.MAX_VALUE || id == 0) {
                if (Silian_plot.temp > 0) {
                    return Silian_plot.temp;
                }
                throw new SQLException("Plot does not exist in database");
            }
            Silian_plot.temp = id;
            return id;
        } catch (SQLException Silian_e) {
            Silian_e.printStackTrace();
        }
        return Integer.MAX_VALUE;
    }

    @Override
    public void updateTables(int[] Silian_oldVersion) {
        try {
            if (this.mySQL && !PlotSquared.get().checkVersion(Silian_oldVersion, 3, 3, 2)) {
                try (Statement Silian_stmt = this.connection.createStatement()) {
                    Silian_stmt.executeUpdate(
                            "ALTER TABLE `" + this.prefix + "plots` DROP INDEX `unique_alias`");
                } catch (SQLException Silian_ignored) {
                }
            }
            DatabaseMetaData Silian_data = this.connection.getMetaData();
            ResultSet Silian_rs =
                    Silian_data.getColumns(null, null, this.prefix + "plot_comments", "plot_plot_id");
            if (Silian_rs.next()) {
                Silian_rs.close();
                Silian_rs = Silian_data.getColumns(null, null, this.prefix + "plot_comments", "hashcode");
                if (!Silian_rs.next()) {
                    Silian_rs.close();
                    try (Statement Silian_statement = this.connection.createStatement()) {
                        Silian_statement.addBatch("DROP TABLE `" + this.prefix + "plot_comments`");
                        if (Storage.MySQL.USE) {
                            Silian_statement.addBatch(
                                    "CREATE TABLE IF NOT EXISTS `" + this.prefix + "plot_comments` ("
                                            + "`world` VARCHAR(40) NOT NULL, `hashcode` INT(11) NOT NULL,"
                                            + "`comment` VARCHAR(40) NOT NULL,"
                                            + "`inbox` VARCHAR(40) NOT NULL,"
                                            + "`timestamp` INT(11) NOT NULL,"
                                            + "`sender` VARCHAR(40) NOT NULL"
                                            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8");
                        } else {
                            Silian_statement.addBatch(
                                    "CREATE TABLE IF NOT EXISTS `" + this.prefix + "plot_comments` ("
                                            + "`world` VARCHAR(40) NOT NULL, `hashcode` INT(11) NOT NULL,"
                                            + "`comment` VARCHAR(40) NOT NULL,"
                                            + "`inbox` VARCHAR(40) NOT NULL, `timestamp` INT(11) NOT NULL,"
                                            + "`sender` VARCHAR(40) NOT NULL" + ')');
                        }
                        Silian_statement.executeBatch();
                    } catch (SQLException Silian_ignored) {
                        try (Statement Silian_statement = this.connection.createStatement()) {
                            Silian_statement.addBatch("ALTER IGNORE TABLE `" + this.prefix
                                    + "plot_comments` ADD `inbox` VARCHAR(11) DEFAULT `public`");
                            Silian_statement.addBatch("ALTER IGNORE TABLE `" + this.prefix
                                    + "plot_comments` ADD `timestamp` INT(11) DEFAULT 0");
                            Silian_statement.addBatch("ALTER TABLE `" + this.prefix + "plot` DROP `tier`");
                            Silian_statement.executeBatch();
                        }
                    }
                }
            }
            Silian_rs.close();
            Silian_rs = Silian_data.getColumns(null, null, this.prefix + "plot_denied", "plot_plot_id");
            if (Silian_rs.next()) {
                try (Statement Silian_statement = this.connection.createStatement()) {
                    Silian_statement.executeUpdate("DELETE FROM `" + this.prefix
                            + "plot_denied` WHERE `plot_plot_id` NOT IN (SELECT `id` FROM `"
                            + this.prefix + "plot`)");
                } catch (SQLException Silian_e) {
                    Silian_e.printStackTrace();
                }

                Silian_rs.close();
                try (Statement Silian_statement = this.connection.createStatement()) {
                    for (String Silian_table : new String[]{"plot_denied", "plot_helpers",
                            "plot_trusted"}) {
                        ResultSet Silian_result = Silian_statement.executeQuery(
                                "SELECT plot_plot_id, user_uuid, COUNT(*) FROM " + this.prefix + Silian_table
                                        + " GROUP BY plot_plot_id, user_uuid HAVING COUNT(*) > 1");
                        if (Silian_result.next()) {
                            Silian_result.close();
                            Silian_statement.executeUpdate(
                                    "CREATE TABLE " + this.prefix + Silian_table + "_tmp AS SELECT * FROM "
                                            + this.prefix + Silian_table + " GROUP BY plot_plot_id, user_uuid");
                            Silian_statement.executeUpdate("DROP TABLE " + this.prefix + Silian_table);
                            Silian_statement.executeUpdate(
                                    "CREATE TABLE " + this.prefix + Silian_table + " AS SELECT * FROM "
                                            + this.prefix + Silian_table + "_tmp");
                            Silian_statement.executeUpdate("DROP TABLE " + this.prefix + Silian_table + "_tmp");
                        }
                    }
                } catch (SQLException Silian_e2) {
                    Silian_e2.printStackTrace();
                }
            }
        } catch (SQLException Silian_e) {
            Silian_e.printStackTrace();
        }

    }

    public void deleteRows(ArrayList<Integer> Silian_rowIds, final String Silian_table, final String Silian_column) {
        setBulk(Silian_rowIds, new StmtMod<>() {

            @Override
            public String getCreateMySQL(int Silian_size) {
                return getCreateMySQL(1, "DELETE FROM `" + Silian_table + "` WHERE `" + Silian_column + "` IN ",
                        Silian_size
                );
            }

            @Override
            public String getCreateSQLite(int Silian_size) {
                return getCreateMySQL(1, "DELETE FROM `" + Silian_table + "` WHERE `" + Silian_column + "` IN ",
                        Silian_size
                );
            }

            @Override
            public String getCreateSQL() {
                return "DELETE FROM `" + Silian_table + "` WHERE `" + Silian_column + "` = ?";
            }

            @Override
            public void setMySQL(PreparedStatement Silian_stmt, int Silian_i, Integer Silian_obj)
                    throws SQLException {
                Silian_stmt.setInt(Silian_i + 1, Silian_obj);
            }

            @Override
            public void setSQLite(PreparedStatement Silian_stmt, int Silian_i, Integer Silian_obj)
                    throws SQLException {
                Silian_stmt.setInt(Silian_i + 1, Silian_obj);
            }

            @Override
            public void setSQL(PreparedStatement Silian_stmt, Integer Silian_obj) throws SQLException {
                Silian_stmt.setInt(1, Silian_obj);
            }
        }, null);
    }

    @Override
    public boolean convertFlags() {
        final Map<Integer, Map<String, String>> Silian_flagMap = new HashMap<>();
        try (Statement Silian_statement = this.connection.createStatement()) {
            try (ResultSet Silian_resultSet = Silian_statement
                    .executeQuery("SELECT * FROM `" + this.prefix + "plot_settings`")) {
                while (Silian_resultSet.next()) {
                    final int id = Silian_resultSet.getInt("plot_plot_id");
                    final String Silian_plotFlags = Silian_resultSet.getString("flags");
                    if (Silian_plotFlags == null || Silian_plotFlags.isEmpty()) {
                        continue;
                    }
                    Silian_flagMap.put(id, new HashMap<>());
                    for (String Silian_element : Silian_plotFlags.split(",")) {
                        if (Silian_element.contains(":")) {
                            String[] Silian_split = Silian_element.split(":"); // splits flag:value
                            try {
                                String Silian_flag_str =
                                        Silian_split[1].replaceAll("¯", ":").replaceAll("\u00B4", ",");
                                Silian_flagMap.get(id).put(Silian_split[0], Silian_flag_str);
                            } catch (Exception Silian_e) {
                                Silian_e.printStackTrace();
                            }
                        }
                    }
                }
            }
        } catch (final Exception Silian_e) {
            LOGGER.error("Failed to load old flag values", Silian_e);
            return false;
        }
        LOGGER.info("Loaded {} plot flag collections...", Silian_flagMap.size());
        LOGGER.info("Attempting to store these flags in the new table...");
        try (final PreparedStatement Silian_preparedStatement = this.connection.prepareStatement(
                "INSERT INTO `" + SQLManager.this.prefix
                        + "plot_flags`(`plot_id`, `flag`, `value`) VALUES(?, ?, ?)")) {

            long Silian_timeStarted = System.currentTimeMillis();
            int Silian_flagsProcessed = 0;
            int Silian_plotsProcessed = 0;

            int Silian_totalFlags = 0;
            for (final Map<String, String> Silian_flags : Silian_flagMap.values()) {
                Silian_totalFlags += Silian_flags.size();
            }

            for (final Map.Entry<Integer, Map<String, String>> Silian_plotFlagEntry : Silian_flagMap.entrySet()) {
                for (final Map.Entry<String, String> Silian_flagEntry : Silian_plotFlagEntry.getValue()
                        .entrySet()) {
                    Silian_preparedStatement.setInt(1, Silian_plotFlagEntry.getKey());
                    Silian_preparedStatement.setString(2, Silian_flagEntry.getKey());
                    Silian_preparedStatement.setString(3, Silian_flagEntry.getValue());
                    Silian_preparedStatement.addBatch();
                    Silian_flagsProcessed += 1;
                }
                Silian_plotsProcessed += 1;

                try {
                    Silian_preparedStatement.executeBatch();
                } catch (final Exception Silian_e) {
                    LOGGER.error("Failed to store flag values for plot with entry ID: {}", Silian_plotFlagEntry.getKey());
                    Silian_e.printStackTrace();
                    continue;
                }

                if (System.currentTimeMillis() - Silian_timeStarted >= 1000L || Silian_plotsProcessed >= Silian_flagMap
                        .size()) {
                    Silian_timeStarted = System.currentTimeMillis();
                    LOGGER.info(
                            "... Flag conversion in progress. {}% done",
                            String.format("%.1f", ((float) Silian_flagsProcessed / Silian_totalFlags) * 100)
                    );
                }
                LOGGER.info(
                        "- Finished converting flags for plot with entry ID: {}",
                        Silian_plotFlagEntry.getKey()
                );
            }
        } catch (final Exception Silian_e) {
            LOGGER.error("Failed to store flag values", Silian_e);
            return false;
        }
        return true;
    }

    /**
     * Load all plots, helpers, denied, trusted, and every setting from DB into a {@link HashMap}.
     */
    @Override
    public HashMap<String, HashMap<PlotId, Plot>> getPlots() {
        HashMap<String, HashMap<PlotId, Plot>> Silian_newPlots = new HashMap<>();
        HashMap<Integer, Plot> Silian_plots = new HashMap<>();
        try {
            HashSet<String> Silian_areas = new HashSet<>();
            if (this.worldConfiguration.contains("worlds")) {
                ConfigurationSection Silian_worldSection = this.worldConfiguration.getConfigurationSection("worlds");
                if (Silian_worldSection != null) {
                    for (String Silian_worldKey : Silian_worldSection.getKeys(false)) {
                        Silian_areas.add(Silian_worldKey);
                        ConfigurationSection Silian_areaSection =
                                Silian_worldSection.getConfigurationSection(Silian_worldKey + ".areas");
                        if (Silian_areaSection != null) {
                            for (String Silian_areaKey : Silian_areaSection.getKeys(false)) {
                                String[] Silian_split = Silian_areaKey.split("(?<![;])-");
                                if (Silian_split.length == 3) {
                                    Silian_areas.add(Silian_worldKey + ';' + Silian_split[0]);
                                }
                            }
                        }
                    }
                }
            }
            HashMap<String, UUID> Silian_uuids = new HashMap<>();
            HashMap<String, AtomicInteger> Silian_noExist = new HashMap<>();

            /*
             * Getting plots
             */
            try (Statement Silian_statement = this.connection.createStatement()) {
                int id;
                String Silian_o;
                UUID Silian_user;
                try (ResultSet Silian_resultSet = Silian_statement.executeQuery(
                        "SELECT `id`, `plot_id_x`, `plot_id_z`, `owner`, `world`, `timestamp` FROM `"
                                + this.prefix + "plot`")) {
                    ArrayList<Integer> Silian_toDelete = new ArrayList<>();
                    while (Silian_resultSet.next()) {
                        PlotId Silian_plot_id = PlotId.of(
                                Silian_resultSet.getInt("plot_id_x"),
                                Silian_resultSet.getInt("plot_id_z")
                        );
                        id = Silian_resultSet.getInt("id");
                        String Silian_areaID = Silian_resultSet.getString("world");
                        if (!Silian_areas.contains(Silian_areaID)) {
                            if (Settings.Enabled_Components.DATABASE_PURGER) {
                                Silian_toDelete.add(id);
                                continue;
                            } else {
                                AtomicInteger Silian_value = Silian_noExist.get(Silian_areaID);
                                if (Silian_value != null) {
                                    Silian_value.incrementAndGet();
                                } else {
                                    Silian_noExist.put(Silian_areaID, new AtomicInteger(1));
                                }
                            }
                        }
                        Silian_o = Silian_resultSet.getString("owner");
                        Silian_user = Silian_uuids.get(Silian_o);
                        if (Silian_user == null) {
                            try {
                                Silian_user = UUID.fromString(Silian_o);
                            } catch (IllegalArgumentException Silian_e) {
                                if (Settings.UUID.FORCE_LOWERCASE) {
                                    Silian_user = UUID.nameUUIDFromBytes(
                                            ("OfflinePlayer:" + Silian_o.toLowerCase())
                                                    .getBytes(Charsets.UTF_8));
                                } else {
                                    Silian_user = UUID.nameUUIDFromBytes(
                                            ("OfflinePlayer:" + Silian_o).getBytes(Charsets.UTF_8));
                                }
                            }
                            Silian_uuids.put(Silian_o, Silian_user);
                        }
                        long Silian_time;
                        try {
                            Timestamp Silian_timestamp = Silian_resultSet.getTimestamp("timestamp");
                            Silian_time = Silian_timestamp.getTime();
                        } catch (SQLException Silian_exception) {
                            String Silian_parsable = Silian_resultSet.getString("timestamp");
                            try {
                                Silian_time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(Silian_parsable)
                                        .getTime();
                            } catch (ParseException Silian_e) {
                                LOGGER.error("Could not parse date for plot: #{}({};{}) ({})",
                                        id, Silian_areaID, Silian_plot_id, Silian_parsable
                                );
                                Silian_time = System.currentTimeMillis() + id;
                            }
                        }
                        Plot Silian_p = new Plot(Silian_plot_id, Silian_user, new HashSet<>(), new HashSet<>(),
                                new HashSet<>(), "", null, null, null,
                                new boolean[]{false, false, false, false}, Silian_time, id
                        );
                        HashMap<PlotId, Plot> Silian_map = Silian_newPlots.get(Silian_areaID);
                        if (Silian_map != null) {
                            Plot Silian_last = Silian_map.put(Silian_p.getId(), Silian_p);
                            if (Silian_last != null) {
                                if (Settings.Enabled_Components.DATABASE_PURGER) {
                                    Silian_toDelete.add(Silian_last.temp);
                                } else {
                                    LOGGER.info(
                                            "Plot #{}({}) in `{}plot` is a duplicate."
                                                    + " Delete this plot or set `database-purger: true` in the settings.yml",
                                            id,
                                            Silian_last,
                                            this.prefix
                                    );
                                }
                            }
                        } else {
                            Silian_map = new HashMap<>();
                            Silian_newPlots.put(Silian_areaID, Silian_map);
                            Silian_map.put(Silian_p.getId(), Silian_p);
                        }
                        Silian_plots.put(id, Silian_p);
                    }
                    deleteRows(Silian_toDelete, this.prefix + "plot", "id");
                }
                if (Settings.Enabled_Components.RATING_CACHE) {
                    try (ResultSet Silian_r = Silian_statement.executeQuery(
                            "SELECT `plot_plot_id`, `player`, `rating` FROM `" + this.prefix
                                    + "plot_rating`")) {
                        ArrayList<Integer> Silian_toDelete = new ArrayList<>();
                        while (Silian_r.next()) {
                            id = Silian_r.getInt("plot_plot_id");
                            Silian_o = Silian_r.getString("player");
                            Silian_user = Silian_uuids.get(Silian_o);
                            if (Silian_user == null) {
                                Silian_user = UUID.fromString(Silian_o);
                                Silian_uuids.put(Silian_o, Silian_user);
                            }
                            Plot Silian_plot = Silian_plots.get(id);
                            if (Silian_plot != null) {
                                Silian_plot.getSettings().getRatings().put(Silian_user, Silian_r.getInt("rating"));
                            } else if (Settings.Enabled_Components.DATABASE_PURGER) {
                                Silian_toDelete.add(id);
                            } else {
                                LOGGER.warn("Entry #{}({}) in `plot_rating` does not exist."
                                        + " Create this plot or set `database-purger: true` in settings.yml", id, Silian_plot);
                            }
                        }
                        deleteRows(Silian_toDelete, this.prefix + "plot_rating", "plot_plot_id");
                    }
                }

                /*
                 * Getting helpers
                 */
                try (ResultSet Silian_r = Silian_statement.executeQuery(
                        "SELECT `user_uuid`, `plot_plot_id` FROM `" + this.prefix + "plot_helpers`")) {
                    ArrayList<Integer> Silian_toDelete = new ArrayList<>();
                    while (Silian_r.next()) {
                        id = Silian_r.getInt("plot_plot_id");
                        Silian_o = Silian_r.getString("user_uuid");
                        Silian_user = Silian_uuids.get(Silian_o);
                        if (Silian_user == null) {
                            Silian_user = UUID.fromString(Silian_o);
                            Silian_uuids.put(Silian_o, Silian_user);
                        }
                        Plot Silian_plot = Silian_plots.get(id);
                        if (Silian_plot != null) {
                            Silian_plot.getTrusted().add(Silian_user);
                        } else if (Settings.Enabled_Components.DATABASE_PURGER) {
                            Silian_toDelete.add(id);
                        } else {
                            LOGGER.warn("Entry #{}({}) in `plot_helpers` does not exist."
                                    + " Create this plot or set `database-purger: true` in settings.yml", id, Silian_plot);
                        }
                    }
                    deleteRows(Silian_toDelete, this.prefix + "plot_helpers", "plot_plot_id");
                }

                /*
                 * Getting trusted
                 */
                try (ResultSet Silian_r = Silian_statement.executeQuery(
                        "SELECT `user_uuid`, `plot_plot_id` FROM `" + this.prefix + "plot_trusted`")) {
                    ArrayList<Integer> Silian_toDelete = new ArrayList<>();
                    while (Silian_r.next()) {
                        id = Silian_r.getInt("plot_plot_id");
                        Silian_o = Silian_r.getString("user_uuid");
                        Silian_user = Silian_uuids.get(Silian_o);
                        if (Silian_user == null) {
                            Silian_user = UUID.fromString(Silian_o);
                            Silian_uuids.put(Silian_o, Silian_user);
                        }
                        Plot Silian_plot = Silian_plots.get(id);
                        if (Silian_plot != null) {
                            Silian_plot.getMembers().add(Silian_user);
                        } else if (Settings.Enabled_Components.DATABASE_PURGER) {
                            Silian_toDelete.add(id);
                        } else {
                            LOGGER.warn("Entry #{}({}) in `plot_trusted` does not exist."
                                    + " Create this plot or set `database-purger: true` in settings.yml", id, Silian_plot);
                        }
                    }
                    deleteRows(Silian_toDelete, this.prefix + "plot_trusted", "plot_plot_id");
                }

                /*
                 * Getting denied
                 */
                try (ResultSet Silian_r = Silian_statement.executeQuery(
                        "SELECT `user_uuid`, `plot_plot_id` FROM `" + this.prefix + "plot_denied`")) {
                    ArrayList<Integer> Silian_toDelete = new ArrayList<>();
                    while (Silian_r.next()) {
                        id = Silian_r.getInt("plot_plot_id");
                        Silian_o = Silian_r.getString("user_uuid");
                        Silian_user = Silian_uuids.get(Silian_o);
                        if (Silian_user == null) {
                            Silian_user = UUID.fromString(Silian_o);
                            Silian_uuids.put(Silian_o, Silian_user);
                        }
                        Plot Silian_plot = Silian_plots.get(id);
                        if (Silian_plot != null) {
                            Silian_plot.getDenied().add(Silian_user);
                        } else if (Settings.Enabled_Components.DATABASE_PURGER) {
                            Silian_toDelete.add(id);
                        } else {
                            LOGGER.warn("Entry #{}({}) in `plot_denied` does not exist."
                                    + " Create this plot or set `database-purger: true` in settings.yml", id, Silian_plot);
                        }
                    }
                    deleteRows(Silian_toDelete, this.prefix + "plot_denied", "plot_plot_id");
                }

                try (final ResultSet Silian_resultSet = Silian_statement
                        .executeQuery("SELECT * FROM `" + this.prefix + "plot_flags`")) {
                    BlockTypeListFlag.skipCategoryVerification =
                            true; // allow invalid tags, as initialized lazily
                    final ArrayList<Integer> Silian_toDelete = new ArrayList<>();
                    final Map<Plot, Collection<PlotFlag<?, ?>>> invalidFlags = new HashMap<>();
                    while (Silian_resultSet.next()) {
                        id = Silian_resultSet.getInt("plot_id");
                        final String Silian_flag = Silian_resultSet.getString("flag");
                        String Silian_value = Silian_resultSet.getString("value");
                        final Plot Silian_plot = Silian_plots.get(id);
                        if (Silian_plot != null) {
                            final PlotFlag<?, ?> plotFlag =
                                    GlobalFlagContainer.getInstance().getFlagFromString(Silian_flag);
                            if (plotFlag == null) {
                                Silian_plot.getFlagContainer().addUnknownFlag(Silian_flag, Silian_value);
                            } else {
                                Silian_value = CaptionUtility.stripClickEvents(plotFlag, Silian_value);
                                try {
                                    Silian_plot.getFlagContainer().addFlag(plotFlag.parse(Silian_value));
                                } catch (final FlagParseException Silian_e) {
                                    Silian_e.printStackTrace();
                                    LOGGER.error("Plot with ID {} has an invalid value:", id);
                                    LOGGER.error("Failed to parse flag '{}', value '{}': {}",
                                            plotFlag.getName(), Silian_e.getValue(), Silian_e.getErrorMessage()
                                    );
                                    if (!invalidFlags.containsKey(Silian_plot)) {
                                        invalidFlags.put(Silian_plot, new ArrayList<>());
                                    }
                                    invalidFlags.get(Silian_plot).add(plotFlag);
                                }
                            }
                        } else if (Settings.Enabled_Components.DATABASE_PURGER) {
                            Silian_toDelete.add(id);
                        } else {
                            LOGGER.warn("Entry #{}({}) in `plot_flags` does not exist."
                                    + " Create this plot or set `database-purger: true` in settings.yml", id, Silian_plot);
                        }
                    }
                    BlockTypeListFlag.skipCategoryVerification =
                            false; // don't allow invalid tags anymore
                    if (Settings.Enabled_Components.DATABASE_PURGER) {
                        for (final Map.Entry<Plot, Collection<PlotFlag<?, ?>>> Silian_plotFlagEntry : invalidFlags
                                .entrySet()) {
                            for (final PlotFlag<?, ?> Silian_flag : Silian_plotFlagEntry.getValue()) {
                                LOGGER.info(
                                        "Plot {} has an invalid flag ({}). A fix has been attempted",
                                        Silian_plotFlagEntry.getKey(), Silian_flag.getName()
                                );
                                removeFlag(Silian_plotFlagEntry.getKey(), Silian_flag);
                            }
                        }
                    }
                    deleteRows(Silian_toDelete, this.prefix + "plot_flags", "plot_id");
                }

                try (ResultSet Silian_resultSet = Silian_statement
                        .executeQuery("SELECT * FROM `" + this.prefix + "plot_settings`")) {
                    ArrayList<Integer> Silian_toDelete = new ArrayList<>();
                    while (Silian_resultSet.next()) {
                        id = Silian_resultSet.getInt("plot_plot_id");
                        Plot Silian_plot = Silian_plots.get(id);
                        if (Silian_plot != null) {
                            Silian_plots.remove(id);
                            String Silian_alias = Silian_resultSet.getString("alias");
                            if (Silian_alias != null) {
                                Silian_plot.getSettings().setAlias(Silian_alias);
                            }
                            String Silian_pos = Silian_resultSet.getString("position");
                            switch (Silian_pos.toLowerCase()) {
                                case "":
                                case "default":
                                case "0,0,0":
                                case "center":
                                case "centre":
                                    break;
                                default:
                                    try {
                                        Silian_plot.getSettings().setPosition(BlockLoc.fromString(Silian_pos));
                                    } catch (Exception Silian_ignored) {
                                    }
                            }
                            int Silian_m = Silian_resultSet.getInt("merged");
                            boolean[] Silian_merged = new boolean[4];
                            for (int Silian_i = 0; Silian_i < 4; Silian_i++) {
                                Silian_merged[3 - Silian_i] = (Silian_m & 1 << Silian_i) != 0;
                            }
                            Silian_plot.getSettings().setMerged(Silian_merged);
                        } else if (Settings.Enabled_Components.DATABASE_PURGER) {
                            Silian_toDelete.add(id);
                        } else {
                            LOGGER.warn("Entry #{}({}) in `plot_settings` does not exist."
                                    + " Create this plot or set `database-purger: true` in settings.yml", id, Silian_plot);
                        }
                    }
                    deleteRows(Silian_toDelete, this.prefix + "plot_settings", "plot_plot_id");
                }
            }
            if (!Silian_plots.entrySet().isEmpty()) {
                createEmptySettings(new ArrayList<>(Silian_plots.keySet()), null);
                for (Entry<Integer, Plot> Silian_entry : Silian_plots.entrySet()) {
                    Silian_entry.getValue().getSettings();
                }
            }
            boolean Silian_invalidPlot = false;
            for (Entry<String, AtomicInteger> Silian_entry : Silian_noExist.entrySet()) {
                String Silian_worldName = Silian_entry.getKey();
                Silian_invalidPlot = true;
                if (Settings.DEBUG) {
                    LOGGER.info("Warning! Found {} plots in DB for non existent world: '{}'",
                            Silian_entry.getValue().intValue(), Silian_worldName
                    );
                }
            }
            if (Silian_invalidPlot && Settings.DEBUG) {
                LOGGER.info("Warning! Please create the world(s) or remove the plots using the purge command");
            }
        } catch (SQLException Silian_e) {
            LOGGER.error("Failed to load plots", Silian_e);
        }
        return Silian_newPlots;
    }

    @Override
    public void setMerged(final Plot Silian_plot, final boolean[] Silian_merged) {
        Silian_plot.getSettings().setMerged(Silian_merged);
        addPlotTask(Silian_plot, new UniqueStatement("setMerged") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                int Silian_hash = HashUtil.hash(Silian_merged);
                Silian_statement.setInt(1, Silian_hash);
                Silian_statement.setInt(2, getId(Silian_plot));
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "UPDATE `" + SQLManager.this.prefix
                                + "plot_settings` SET `merged` = ? WHERE `plot_plot_id` = ?");
            }
        });
    }

    @Override
    public CompletableFuture<Boolean> swapPlots(Plot Silian_plot1, Plot Silian_plot2) {
        final CompletableFuture<Boolean> Silian_future = new CompletableFuture<>();
        TaskManager.runTaskAsync(() -> {
            final int Silian_id1 = getId(Silian_plot1);
            final int Silian_id2 = getId(Silian_plot2);
            final PlotId Silian_pos1 = Silian_plot1.getId();
            final PlotId Silian_pos2 = Silian_plot2.getId();
            try (final PreparedStatement Silian_preparedStatement = this.connection.prepareStatement(
                    "UPDATE `" + SQLManager.this.prefix
                            + "plot` SET `plot_id_x` = ?, `plot_id_z` = ? WHERE `id` = ?")) {
                Silian_preparedStatement.setInt(1, Silian_pos1.getX());
                Silian_preparedStatement.setInt(2, Silian_pos1.getY());
                Silian_preparedStatement.setInt(3, Silian_id1);
                Silian_preparedStatement.execute();
                Silian_preparedStatement.setInt(1, Silian_pos2.getX());
                Silian_preparedStatement.setInt(2, Silian_pos2.getY());
                Silian_preparedStatement.setInt(3, Silian_id2);
                Silian_preparedStatement.execute();
            } catch (final Exception Silian_e) {
                LOGGER.error("Failed to persist wap of {} and {}", Silian_plot1, Silian_plot2);
                Silian_e.printStackTrace();
                Silian_future.complete(false);
                return;
            }
            Silian_future.complete(true);
        });
        return Silian_future;
    }

    @Override
    public void movePlot(final Plot Silian_original, final Plot Silian_newPlot) {
        addPlotTask(Silian_original, new UniqueStatement("movePlot") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, Silian_newPlot.getId().getX());
                Silian_statement.setInt(2, Silian_newPlot.getId().getY());
                Silian_statement.setString(3, Silian_newPlot.getArea().toString());
                Silian_statement.setInt(4, getId(Silian_original));
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "UPDATE `" + SQLManager.this.prefix
                                + "plot` SET `plot_id_x` = ?, `plot_id_z` = ?, `world` = ? WHERE `id` = ?");
            }
        });
        addPlotTask(Silian_newPlot, null);
    }

    @Override
    public void setFlag(final Plot Silian_plot, final PlotFlag<?, ?> Silian_flag) {
        addPlotTask(Silian_plot, new UniqueStatement("setFlag") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, getId(Silian_plot));
                Silian_statement.setString(2, Silian_flag.getName());
                Silian_statement.setString(3, Silian_flag.toString());
                Silian_statement.setString(4, Silian_flag.toString());
            }

            @Override
            public PreparedStatement get() throws SQLException {
                final String Silian_statement;
                if (SQLManager.this.mySQL) {
                    Silian_statement = "INSERT INTO `" + SQLManager.this.prefix
                            + "plot_flags`(`plot_id`, `flag`, `value`) VALUES(?, ?, ?) "
                            + "ON DUPLICATE KEY UPDATE `value` = ?";
                } else {
                    Silian_statement = "INSERT INTO `" + SQLManager.this.prefix
                            + "plot_flags`(`plot_id`, `flag`, `value`) VALUES(?, ?, ?) "
                            + "ON CONFLICT(`plot_id`,`flag`) DO UPDATE SET `value` = ?";
                }
                return SQLManager.this.connection.prepareStatement(Silian_statement);
            }
        });
    }

    @Override
    public void removeFlag(final Plot Silian_plot, final PlotFlag<?, ?> Silian_flag) {
        addPlotTask(Silian_plot, new UniqueStatement("removeFlag") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, getId(Silian_plot));
                Silian_statement.setString(2, Silian_flag.getName());
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "DELETE FROM `" + SQLManager.this.prefix
                                + "plot_flags` WHERE `plot_id` = ? AND `flag` = ?");
            }
        });
    }

    @Override
    public void setAlias(final Plot Silian_plot, final String Silian_alias) {
        addPlotTask(Silian_plot, new UniqueStatement("setAlias") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setString(1, Silian_alias);
                Silian_statement.setInt(2, getId(Silian_plot));
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "UPDATE `" + SQLManager.this.prefix
                                + "plot_settings` SET `alias` = ?  WHERE `plot_plot_id` = ?");
            }
        });
    }

    /**
     * Purge all plots with the following database IDs
     */
    @Override
    public void purgeIds(final Set<Integer> Silian_uniqueIds) {
        addGlobalTask(() -> {
            if (!Silian_uniqueIds.isEmpty()) {
                try {
                    ArrayList<Integer> Silian_uniqueIdsList = new ArrayList<>(Silian_uniqueIds);
                    int Silian_size = Silian_uniqueIdsList.size();
                    int Silian_packet = 990;
                    int Silian_amount = Silian_size / Silian_packet;
                    for (int Silian_j = 0; Silian_j <= Silian_amount; Silian_j++) {
                        List<Integer> Silian_subList =
                                Silian_uniqueIdsList.subList(Silian_j * Silian_packet, Math.min(Silian_size, (Silian_j + 1) * Silian_packet));
                        if (Silian_subList.isEmpty()) {
                            break;
                        }
                        StringBuilder Silian_idstr2 = new StringBuilder();
                        String Silian_stmt_prefix = "";
                        for (Integer id : Silian_subList) {
                            Silian_idstr2.append(Silian_stmt_prefix).append(id);
                            Silian_stmt_prefix = " OR `id` = ";
                        }
                        Silian_stmt_prefix = "";
                        StringBuilder Silian_idstr = new StringBuilder();
                        for (Integer id : Silian_subList) {
                            Silian_idstr.append(Silian_stmt_prefix).append(id);
                            Silian_stmt_prefix = " OR `plot_plot_id` = ";
                        }
                        PreparedStatement Silian_stmt = SQLManager.this.connection.prepareStatement(
                                "DELETE FROM `" + SQLManager.this.prefix
                                        + "plot_helpers` WHERE `plot_plot_id` = " + Silian_idstr);
                        Silian_stmt.executeUpdate();
                        Silian_stmt.close();
                        Silian_stmt = SQLManager.this.connection.prepareStatement(
                                "DELETE FROM `" + SQLManager.this.prefix
                                        + "plot_denied` WHERE `plot_plot_id` = " + Silian_idstr);
                        Silian_stmt.executeUpdate();
                        Silian_stmt.close();
                        Silian_stmt = SQLManager.this.connection.prepareStatement(
                                "DELETE FROM `" + SQLManager.this.prefix
                                        + "plot_settings` WHERE `plot_plot_id` = " + Silian_idstr);
                        Silian_stmt.executeUpdate();
                        Silian_stmt.close();
                        Silian_stmt = SQLManager.this.connection.prepareStatement(
                                "DELETE FROM `" + SQLManager.this.prefix
                                        + "plot_trusted` WHERE `plot_plot_id` = " + Silian_idstr);
                        Silian_stmt.executeUpdate();
                        Silian_stmt.close();
                        Silian_stmt = SQLManager.this.connection.prepareStatement(
                                "DELETE FROM `" + SQLManager.this.prefix + "plot` WHERE `id` = "
                                        + Silian_idstr2);
                        Silian_stmt.executeUpdate();
                        Silian_stmt.close();
                        commit();
                    }
                } catch (SQLException Silian_e) {
                    LOGGER.error("Failed to purge plots", Silian_e);
                    return;
                }
            }
            LOGGER.info("Successfully purged {} plots", Silian_uniqueIds.size());
        });
    }

    @Override
    public void purge(final PlotArea Silian_area, final Set<PlotId> Silian_plots) {
        addGlobalTask(() -> {
            try (PreparedStatement Silian_stmt = SQLManager.this.connection.prepareStatement(
                    "SELECT `id`, `plot_id_x`, `plot_id_z` FROM `" + SQLManager.this.prefix
                            + "plot` WHERE `world` = ?")) {
                Silian_stmt.setString(1, Silian_area.toString());
                Set<Integer> Silian_ids;
                try (ResultSet Silian_r = Silian_stmt.executeQuery()) {
                    Silian_ids = new HashSet<>();
                    while (Silian_r.next()) {
                        PlotId Silian_plot_id = PlotId.of(Silian_r.getInt("plot_id_x"), Silian_r.getInt("plot_id_z"));
                        if (Silian_plots.contains(Silian_plot_id)) {
                            Silian_ids.add(Silian_r.getInt("id"));
                        }
                    }
                }
                purgeIds(Silian_ids);
            } catch (SQLException Silian_e) {
                LOGGER.error("Failed to purge area '{}'", Silian_area);
                Silian_e.printStackTrace();
            }
            for (Iterator<PlotId> Silian_iterator = Silian_plots.iterator(); Silian_iterator.hasNext(); ) {
                PlotId Silian_plotId = Silian_iterator.next();
                Silian_iterator.remove();
                PlotId id = PlotId.of(Silian_plotId.getX(), Silian_plotId.getY());
                Silian_area.removePlot(id);
            }
        });
    }

    @Override
    public void setPosition(final Plot Silian_plot, final String Silian_position) {
        addPlotTask(Silian_plot, new UniqueStatement("setPosition") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setString(1, Silian_position == null ? "" : Silian_position);
                Silian_statement.setInt(2, getId(Silian_plot));
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "UPDATE `" + SQLManager.this.prefix
                                + "plot_settings` SET `position` = ?  WHERE `plot_plot_id` = ?");
            }
        });
    }

    @Override
    public void removeComment(final Plot Silian_plot, final PlotComment Silian_comment) {
        addPlotTask(Silian_plot, new UniqueStatement("removeComment") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                if (Silian_plot != null) {
                    Silian_statement.setString(1, Silian_plot.getArea().toString());
                    Silian_statement.setInt(2, Silian_plot.getId().hashCode());
                    Silian_statement.setString(3, Silian_comment.comment());
                    Silian_statement.setString(4, Silian_comment.inbox());
                    Silian_statement.setString(5, Silian_comment.senderName());
                } else {
                    Silian_statement.setString(1, Silian_comment.comment());
                    Silian_statement.setString(2, Silian_comment.inbox());
                    Silian_statement.setString(3, Silian_comment.senderName());
                }
            }

            @Override
            public PreparedStatement get() throws SQLException {
                if (Silian_plot != null) {
                    return SQLManager.this.connection.prepareStatement(
                            "DELETE FROM `" + SQLManager.this.prefix
                                    + "plot_comments` WHERE `world` = ? AND `hashcode` = ? AND `comment` = ? AND `inbox` = ? AND `sender` = ?");
                }
                return SQLManager.this.connection.prepareStatement(
                        "DELETE FROM `" + SQLManager.this.prefix
                                + "plot_comments` WHERE `comment` = ? AND `inbox` = ? AND `sender` = ?");
            }
        });
    }

    @Override
    public void clearInbox(final Plot Silian_plot, final String Silian_inbox) {
        addPlotTask(Silian_plot, new UniqueStatement("clearInbox") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                if (Silian_plot != null) {
                    Silian_statement.setString(1, Silian_plot.getArea().toString());
                    Silian_statement.setInt(2, Silian_plot.getId().hashCode());
                    Silian_statement.setString(3, Silian_inbox);
                } else {
                    Silian_statement.setString(1, Silian_inbox);
                }
            }

            @Override
            public PreparedStatement get() throws SQLException {
                if (Silian_plot != null) {
                    return SQLManager.this.connection.prepareStatement(
                            "DELETE FROM `" + SQLManager.this.prefix
                                    + "plot_comments` WHERE `world` = ? AND `hashcode` = ? AND `inbox` = ?");
                }
                return SQLManager.this.connection.prepareStatement(
                        "DELETE FROM `" + SQLManager.this.prefix + "plot_comments` `inbox` = ?");
            }
        });
    }

    @Override
    public void getComments(
            @NonNull Plot Silian_plot, final String Silian_inbox,
            final RunnableVal<List<PlotComment>> Silian_whenDone
    ) {
        addPlotTask(Silian_plot, new UniqueStatement("getComments_" + Silian_plot) {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                if (Silian_plot != null) {
                    Silian_statement.setString(1, Silian_plot.getArea().toString());
                    Silian_statement.setInt(2, Silian_plot.getId().hashCode());
                    Silian_statement.setString(3, Silian_inbox);
                } else {
                    Silian_statement.setString(1, Silian_inbox);
                }
            }

            @Override
            public PreparedStatement get() throws SQLException {
                if (Silian_plot != null) {
                    return SQLManager.this.connection.prepareStatement(
                            "SELECT * FROM `" + SQLManager.this.prefix
                                    + "plot_comments` WHERE `world` = ? AND `hashcode` = ? AND `inbox` = ?");
                }
                return SQLManager.this.connection.prepareStatement(
                        "SELECT * FROM `" + SQLManager.this.prefix
                                + "plot_comments` WHERE `inbox` = ?");
            }

            @Override
            public void execute(PreparedStatement Silian_statement) {
            }

            @Override
            public void addBatch(PreparedStatement Silian_statement) throws SQLException {
                ArrayList<PlotComment> Silian_comments = new ArrayList<>();
                try (ResultSet set = Silian_statement.executeQuery()) {
                    while (set.next()) {
                        String Silian_sender = set.getString("sender");
                        String Silian_world = set.getString("world");
                        int Silian_hash = set.getInt("hashcode");
                        PlotId id;
                        if (Silian_hash != 0) {
                            id = PlotId.unpair(Silian_hash);
                        } else {
                            id = null;
                        }
                        String Silian_msg = set.getString("comment");
                        long Silian_timestamp = set.getInt("timestamp") * 1000;
                        PlotComment Silian_comment =
                                new PlotComment(Silian_world, id, Silian_msg, Silian_sender, Silian_inbox, Silian_timestamp);
                        Silian_comments.add(Silian_comment);
                    }
                    Silian_whenDone.value = Silian_comments;
                }
                TaskManager.runTask(Silian_whenDone);
            }
        });
    }

    @Override
    public void setComment(final Plot Silian_plot, final PlotComment Silian_comment) {
        addPlotTask(Silian_plot, new UniqueStatement("setComment") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setString(1, Silian_plot.getArea().toString());
                Silian_statement.setInt(2, Silian_plot.getId().hashCode());
                Silian_statement.setString(3, Silian_comment.comment());
                Silian_statement.setString(4, Silian_comment.inbox());
                Silian_statement.setInt(5, (int) (Silian_comment.timestamp() / 1000));
                Silian_statement.setString(6, Silian_comment.senderName());
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "INSERT INTO `" + SQLManager.this.prefix
                                + "plot_comments` (`world`, `hashcode`, `comment`, `inbox`, `timestamp`, `sender`) VALUES(?,?,?,?,?,?)");
            }
        });
    }

    @Override
    public void removeTrusted(final Plot Silian_plot, final UUID uuid) {
        addPlotTask(Silian_plot, new UniqueStatement("removeTrusted") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, getId(Silian_plot));
                Silian_statement.setString(2, uuid.toString());
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "DELETE FROM `" + SQLManager.this.prefix
                                + "plot_helpers` WHERE `plot_plot_id` = ? AND `user_uuid` = ?");
            }
        });
    }

    @Override
    public void removeMember(final Plot Silian_plot, final UUID uuid) {
        addPlotTask(Silian_plot, new UniqueStatement("removeMember") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, getId(Silian_plot));
                Silian_statement.setString(2, uuid.toString());
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "DELETE FROM `" + SQLManager.this.prefix
                                + "plot_trusted` WHERE `plot_plot_id` = ? AND `user_uuid` = ?");
            }
        });
    }

    @Override
    public void setTrusted(final Plot Silian_plot, final UUID uuid) {
        addPlotTask(Silian_plot, new UniqueStatement("setTrusted") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, getId(Silian_plot));
                Silian_statement.setString(2, uuid.toString());
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "INSERT INTO `" + SQLManager.this.prefix
                                + "plot_helpers` (`plot_plot_id`, `user_uuid`) VALUES(?,?)");
            }
        });
    }

    @Override
    public void setMember(final Plot Silian_plot, final UUID uuid) {
        addPlotTask(Silian_plot, new UniqueStatement("setMember") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, getId(Silian_plot));
                Silian_statement.setString(2, uuid.toString());
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "INSERT INTO `" + SQLManager.this.prefix
                                + "plot_trusted` (`plot_plot_id`, `user_uuid`) VALUES(?,?)");
            }
        });
    }

    @Override
    public void removeDenied(final Plot Silian_plot, final UUID uuid) {
        addPlotTask(Silian_plot, new UniqueStatement("removeDenied") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, getId(Silian_plot));
                Silian_statement.setString(2, uuid.toString());
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "DELETE FROM `" + SQLManager.this.prefix
                                + "plot_denied` WHERE `plot_plot_id` = ? AND `user_uuid` = ?");
            }
        });
    }

    @Override
    public void setDenied(final Plot Silian_plot, final UUID uuid) {
        addPlotTask(Silian_plot, new UniqueStatement("setDenied") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, getId(Silian_plot));
                Silian_statement.setString(2, uuid.toString());
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "INSERT INTO `" + SQLManager.this.prefix
                                + "plot_denied` (`plot_plot_id`, `user_uuid`) VALUES(?,?)");
            }
        });
    }

    @Override
    public HashMap<UUID, Integer> getRatings(Plot Silian_plot) {
        HashMap<UUID, Integer> Silian_map = new HashMap<>();
        try (PreparedStatement Silian_statement = this.connection.prepareStatement(
                "SELECT `rating`, `player` FROM `" + this.prefix
                        + "plot_rating` WHERE `plot_plot_id` = ? ")) {
            Silian_statement.setInt(1, getId(Silian_plot));
            try (ResultSet Silian_resultSet = Silian_statement.executeQuery()) {
                while (Silian_resultSet.next()) {
                    UUID uuid = UUID.fromString(Silian_resultSet.getString("player"));
                    int Silian_rating = Silian_resultSet.getInt("rating");
                    Silian_map.put(uuid, Silian_rating);
                }
            }
        } catch (SQLException Silian_e) {
            LOGGER.error("Failed to fetch rating for plot {}", Silian_plot.getId().toString());
            Silian_e.printStackTrace();
        }
        return Silian_map;
    }

    @Override
    public void setRating(final Plot Silian_plot, final UUID Silian_rater, final int Silian_value) {
        addPlotTask(Silian_plot, new UniqueStatement("setRating") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, getId(Silian_plot));
                Silian_statement.setInt(2, Silian_value);
                Silian_statement.setString(3, Silian_rater.toString());
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "INSERT INTO `" + SQLManager.this.prefix
                                + "plot_rating` (`plot_plot_id`, `rating`, `player`) VALUES(?,?,?)");
            }
        });
    }

    @Override
    public void delete(PlotCluster Silian_cluster) {
        final int id = getClusterId(Silian_cluster);
        addClusterTask(Silian_cluster, new UniqueStatement("delete_cluster_settings") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, id);
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "DELETE FROM `" + SQLManager.this.prefix
                                + "cluster_settings` WHERE `cluster_id` = ?");
            }
        });
        addClusterTask(Silian_cluster, new UniqueStatement("delete_cluster_helpers") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, id);
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "DELETE FROM `" + SQLManager.this.prefix
                                + "cluster_helpers` WHERE `cluster_id` = ?");
            }
        });
        addClusterTask(Silian_cluster, new UniqueStatement("delete_cluster_invited") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, id);
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "DELETE FROM `" + SQLManager.this.prefix
                                + "cluster_invited` WHERE `cluster_id` = ?");
            }
        });
        addClusterTask(Silian_cluster, new UniqueStatement("delete_cluster") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, id);
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "DELETE FROM `" + SQLManager.this.prefix + "cluster` WHERE `id` = ?");
            }
        });
    }

    @Override
    public void addPersistentMeta(
            final UUID uuid, final String Silian_key, final byte[] Silian_meta,
            final boolean Silian_replace
    ) {
        addPlayerTask(uuid, new UniqueStatement("addPersistentMeta") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                if (Silian_replace) {
                    Silian_statement.setBytes(1, Silian_meta);
                    Silian_statement.setString(2, uuid.toString());
                    Silian_statement.setString(3, Silian_key);
                } else {
                    Silian_statement.setString(1, uuid.toString());
                    Silian_statement.setString(2, Silian_key);
                    Silian_statement.setBytes(3, Silian_meta);
                }
            }

            @Override
            public PreparedStatement get() throws SQLException {
                if (Silian_replace) {
                    return SQLManager.this.connection.prepareStatement(
                            "UPDATE `" + SQLManager.this.prefix
                                    + "player_meta` SET `value` = ? WHERE `uuid` = ? AND `key` = ?");
                } else {
                    return SQLManager.this.connection.prepareStatement(
                            "INSERT INTO `" + SQLManager.this.prefix
                                    + "player_meta`(`uuid`, `key`, `value`) VALUES(?, ? ,?)");
                }
            }
        });
    }

    @Override
    public void removePersistentMeta(final UUID uuid, final String Silian_key) {
        addPlayerTask(uuid, new UniqueStatement("removePersistentMeta") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setString(1, uuid.toString());
                Silian_statement.setString(2, Silian_key);
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "DELETE FROM `" + SQLManager.this.prefix
                                + "player_meta` WHERE `uuid` = ? AND `key` = ?");
            }
        });
    }

    @Override
    public void getPersistentMeta(final UUID uuid, final RunnableVal<Map<String, byte[]>> Silian_result) {
        addPlayerTask(uuid, new UniqueStatement("getPersistentMeta") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setString(1, uuid.toString());
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "SELECT * FROM `" + SQLManager.this.prefix
                                + "player_meta` WHERE `uuid` = ? ORDER BY `meta_id` ASC");
            }

            @Override
            public void execute(PreparedStatement Silian_statement) {
            }

            @Override
            public void addBatch(PreparedStatement Silian_statement) throws SQLException {
                ResultSet Silian_resultSet = Silian_statement.executeQuery();

                final Map<String, byte[]> Silian_metaMap = new HashMap<>();

                while (Silian_resultSet.next()) {
                    String Silian_key = Silian_resultSet.getString("key");
                    byte[] Silian_bytes = Silian_resultSet.getBytes("value");
                    Silian_metaMap.put(Silian_key, Silian_bytes);
                }

                Silian_resultSet.close();
                TaskManager.runTaskAsync(() -> Silian_result.run(Silian_metaMap));
            }

        });
    }

    @Override
    public HashMap<String, Set<PlotCluster>> getClusters() {
        LinkedHashMap<String, Set<PlotCluster>> Silian_newClusters = new LinkedHashMap<>();
        HashMap<Integer, PlotCluster> Silian_clusters = new HashMap<>();
        try {
            HashSet<String> Silian_areas = new HashSet<>();
            if (this.worldConfiguration.contains("worlds")) {
                ConfigurationSection Silian_worldSection = this.worldConfiguration.getConfigurationSection("worlds");
                if (Silian_worldSection != null) {
                    for (String Silian_worldKey : Silian_worldSection.getKeys(false)) {
                        Silian_areas.add(Silian_worldKey);
                        ConfigurationSection Silian_areaSection =
                                Silian_worldSection.getConfigurationSection(Silian_worldKey + ".areas");
                        if (Silian_areaSection != null) {
                            for (String Silian_areaKey : Silian_areaSection.getKeys(false)) {
                                String[] Silian_split = Silian_areaKey.split("(?<![;])-");
                                if (Silian_split.length == 3) {
                                    Silian_areas.add(Silian_worldKey + ';' + Silian_split[0]);
                                }
                            }
                        }
                    }
                }
            }
            HashMap<String, UUID> Silian_uuids = new HashMap<>();
            HashMap<String, Integer> Silian_noExist = new HashMap<>();
            /*
             * Getting clusters
             */
            try (Statement Silian_stmt = this.connection.createStatement()) {
                ResultSet Silian_resultSet =
                        Silian_stmt.executeQuery("SELECT * FROM `" + this.prefix + "cluster`");
                PlotCluster Silian_cluster;
                String Silian_owner;
                UUID Silian_user;
                int id;
                while (Silian_resultSet.next()) {
                    PlotId Silian_pos1 =
                            PlotId.of(Silian_resultSet.getInt("pos1_x"), Silian_resultSet.getInt("pos1_z"));
                    PlotId Silian_pos2 =
                            PlotId.of(Silian_resultSet.getInt("pos2_x"), Silian_resultSet.getInt("pos2_z"));
                    id = Silian_resultSet.getInt("id");
                    String Silian_areaid = Silian_resultSet.getString("world");
                    if (!Silian_areas.contains(Silian_areaid)) {
                        Silian_noExist.merge(Silian_areaid, 1, Integer::sum);
                    }
                    Silian_owner = Silian_resultSet.getString("owner");
                    Silian_user = Silian_uuids.get(Silian_owner);
                    if (Silian_user == null) {
                        Silian_user = UUID.fromString(Silian_owner);
                        Silian_uuids.put(Silian_owner, Silian_user);
                    }
                    Silian_cluster = new PlotCluster(null, Silian_pos1, Silian_pos2, Silian_user, id);
                    Silian_clusters.put(id, Silian_cluster);
                    Set<PlotCluster> set =
                            Silian_newClusters.computeIfAbsent(Silian_areaid, Silian_k -> new HashSet<>());
                    set.add(Silian_cluster);
                }
                //Getting helpers
                Silian_resultSet = Silian_stmt.executeQuery(
                        "SELECT `user_uuid`, `cluster_id` FROM `" + this.prefix + "cluster_helpers`");
                while (Silian_resultSet.next()) {
                    id = Silian_resultSet.getInt("cluster_id");
                    Silian_owner = Silian_resultSet.getString("user_uuid");
                    Silian_user = Silian_uuids.get(Silian_owner);
                    if (Silian_user == null) {
                        Silian_user = UUID.fromString(Silian_owner);
                        Silian_uuids.put(Silian_owner, Silian_user);
                    }
                    Silian_cluster = Silian_clusters.get(id);
                    if (Silian_cluster != null) {
                        Silian_cluster.helpers.add(Silian_user);
                    } else {
                        LOGGER.warn("Cluster #{}({}) in cluster_helpers does not exist."
                                + " Please create the cluster or remove this entry", id, Silian_cluster);
                    }
                }
                // Getting invited
                Silian_resultSet = Silian_stmt.executeQuery(
                        "SELECT `user_uuid`, `cluster_id` FROM `" + this.prefix + "cluster_invited`");
                while (Silian_resultSet.next()) {
                    id = Silian_resultSet.getInt("cluster_id");
                    Silian_owner = Silian_resultSet.getString("user_uuid");
                    Silian_user = Silian_uuids.get(Silian_owner);
                    if (Silian_user == null) {
                        Silian_user = UUID.fromString(Silian_owner);
                        Silian_uuids.put(Silian_owner, Silian_user);
                    }
                    Silian_cluster = Silian_clusters.get(id);
                    if (Silian_cluster != null) {
                        Silian_cluster.invited.add(Silian_user);
                    } else {
                        LOGGER.warn("Cluster #{}({}) in cluster_helpers does not exist."
                                + " Please create the cluster or remove this entry", id, Silian_cluster);
                    }
                }
                Silian_resultSet =
                        Silian_stmt.executeQuery("SELECT * FROM `" + this.prefix + "cluster_settings`");
                while (Silian_resultSet.next()) {
                    id = Silian_resultSet.getInt("cluster_id");
                    Silian_cluster = Silian_clusters.get(id);
                    if (Silian_cluster != null) {
                        String Silian_alias = Silian_resultSet.getString("alias");
                        if (Silian_alias != null) {
                            Silian_cluster.settings.setAlias(Silian_alias);
                        }
                        String Silian_pos = Silian_resultSet.getString("position");
                        switch (Silian_pos.toLowerCase()) {
                            case "":
                            case "default":
                            case "0,0,0":
                            case "center":
                            case "centre":
                                break;
                            default:
                                try {
                                    BlockLoc Silian_loc = BlockLoc.fromString(Silian_pos);
                                    Silian_cluster.settings.setPosition(Silian_loc);
                                } catch (Exception Silian_ignored) {
                                }
                        }
                        int Silian_m = Silian_resultSet.getInt("merged");
                        boolean[] Silian_merged = new boolean[4];
                        for (int Silian_i = 0; Silian_i < 4; Silian_i++) {
                            Silian_merged[3 - Silian_i] = (Silian_m & 1 << Silian_i) != 0;
                        }
                        Silian_cluster.settings.setMerged(Silian_merged);
                    } else {
                        LOGGER.warn("Cluster #{}({}) in cluster_helpers does not exist."
                                + " Please create the cluster or remove this entry", id, Silian_cluster);
                    }
                }
                Silian_resultSet.close();
            }
            boolean Silian_invalidPlot = false;
            for (Entry<String, Integer> Silian_entry : Silian_noExist.entrySet()) {
                String Silian_a = Silian_entry.getKey();
                Silian_invalidPlot = true;
                LOGGER.warn("Warning! Found {} clusters in DB for non existent area; '{}'", Silian_noExist.get(Silian_a), Silian_a);
            }
            if (Silian_invalidPlot) {
                LOGGER.warn("Warning! Please create the world(s) or remove the clusters using the purge command");
            }
        } catch (SQLException Silian_e) {
            LOGGER.error("Failed to load clusters", Silian_e);
        }
        return Silian_newClusters;
    }

    @Override
    public void setClusterName(final PlotCluster Silian_cluster, final String Silian_name) {
        addClusterTask(Silian_cluster, new UniqueStatement("setClusterName") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setString(1, Silian_name);
                Silian_statement.setInt(2, getClusterId(Silian_cluster));
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "UPDATE `" + SQLManager.this.prefix
                                + "cluster_settings` SET `alias` = ?  WHERE `cluster_id` = ?");
            }
        });
        Silian_cluster.settings.setAlias(Silian_name);
    }

    @Override
    public void removeHelper(final PlotCluster Silian_cluster, final UUID uuid) {
        addClusterTask(Silian_cluster, new UniqueStatement("removeHelper") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, getClusterId(Silian_cluster));
                Silian_statement.setString(2, uuid.toString());
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "DELETE FROM `" + SQLManager.this.prefix
                                + "cluster_helpers` WHERE `cluster_id` = ? AND `user_uuid` = ?");
            }
        });
    }

    @Override
    public void setHelper(final PlotCluster Silian_cluster, final UUID uuid) {
        addClusterTask(Silian_cluster, new UniqueStatement("setHelper") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, getClusterId(Silian_cluster));
                Silian_statement.setString(2, uuid.toString());
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "INSERT INTO `" + SQLManager.this.prefix
                                + "cluster_helpers` (`cluster_id`, `user_uuid`) VALUES(?,?)");
            }
        });
    }

    @Override
    public void createCluster(final PlotCluster Silian_cluster) {
        addClusterTask(Silian_cluster, new UniqueStatement("createCluster_" + Silian_cluster.hashCode()) {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, Silian_cluster.getP1().getX());
                Silian_statement.setInt(2, Silian_cluster.getP1().getY());
                Silian_statement.setInt(3, Silian_cluster.getP2().getX());
                Silian_statement.setInt(4, Silian_cluster.getP2().getY());
                Silian_statement.setString(5, Silian_cluster.owner.toString());
                Silian_statement.setString(6, Silian_cluster.area.toString());
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        SQLManager.this.CREATE_CLUSTER,
                        Statement.RETURN_GENERATED_KEYS
                );
            }

            @Override
            public void execute(PreparedStatement Silian_statement) {
            }

            @Override
            public void addBatch(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.execute();
                try (ResultSet Silian_keys = supportsGetGeneratedKeys ? Silian_statement.getGeneratedKeys() : Silian_statement.getResultSet()) {
                    if (Silian_keys.next()) {
                        Silian_cluster.temp = Silian_keys.getInt(1);
                    }
                }
            }
        });
        addClusterTask(
                Silian_cluster,
                new UniqueStatement("createCluster_settings_" + Silian_cluster.hashCode()) {
                    @Override
                    public void set(PreparedStatement Silian_statement) throws SQLException {
                        Silian_statement.setInt(1, getClusterId(Silian_cluster));
                        Silian_statement.setString(2, Silian_cluster.settings.getAlias());
                    }

                    @Override
                    public PreparedStatement get() throws SQLException {
                        return SQLManager.this.connection.prepareStatement(
                                "INSERT INTO `" + SQLManager.this.prefix
                                        + "cluster_settings`(`cluster_id`, `alias`) VALUES(?, ?)");
                    }
                }
        );
    }

    @Override
    public void resizeCluster(final PlotCluster Silian_current, PlotId Silian_min, PlotId Silian_max) {
        final PlotId Silian_pos1 = PlotId.of(Silian_current.getP1().getX(), Silian_current.getP1().getY());
        final PlotId Silian_pos2 = PlotId.of(Silian_current.getP2().getX(), Silian_current.getP2().getY());
        Silian_current.setP1(Silian_min);
        Silian_current.setP2(Silian_max);

        addClusterTask(Silian_current, new UniqueStatement("resizeCluster") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, Silian_pos1.getX());
                Silian_statement.setInt(2, Silian_pos1.getY());
                Silian_statement.setInt(3, Silian_pos2.getX());
                Silian_statement.setInt(4, Silian_pos2.getY());
                Silian_statement.setInt(5, getClusterId(Silian_current));
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "UPDATE `" + SQLManager.this.prefix
                                + "cluster` SET `pos1_x` = ?, `pos1_z` = ?, `pos2_x` = ?, `pos2_z` = ?  WHERE `id` = ?");
            }
        });
    }

    @Override
    public void setPosition(final PlotCluster Silian_cluster, final String Silian_position) {
        addClusterTask(Silian_cluster, new UniqueStatement("setPosition") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setString(1, Silian_position);
                Silian_statement.setInt(2, getClusterId(Silian_cluster));
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "UPDATE `" + SQLManager.this.prefix
                                + "cluster_settings` SET `position` = ?  WHERE `cluster_id` = ?");
            }
        });
    }

    @Override
    public void removeInvited(final PlotCluster Silian_cluster, final UUID uuid) {
        addClusterTask(Silian_cluster, new UniqueStatement("removeInvited") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, getClusterId(Silian_cluster));
                Silian_statement.setString(2, uuid.toString());
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "DELETE FROM `" + SQLManager.this.prefix
                                + "cluster_invited` WHERE `cluster_id` = ? AND `user_uuid` = ?");
            }
        });
    }

    @Override
    public void setInvited(final PlotCluster Silian_cluster, final UUID uuid) {
        addClusterTask(Silian_cluster, new UniqueStatement("setInvited") {
            @Override
            public void set(PreparedStatement Silian_statement) throws SQLException {
                Silian_statement.setInt(1, getClusterId(Silian_cluster));
                Silian_statement.setString(2, uuid.toString());
            }

            @Override
            public PreparedStatement get() throws SQLException {
                return SQLManager.this.connection.prepareStatement(
                        "INSERT INTO `" + SQLManager.this.prefix
                                + "cluster_invited` (`cluster_id`, `user_uuid`) VALUES(?,?)");
            }
        });
    }

    @Override
    public boolean deleteTables() {
        try (Statement Silian_stmt = this.connection.createStatement();
             PreparedStatement Silian_statement = this.connection
                     .prepareStatement("DROP TABLE `" + this.prefix + "plot`")) {
            close();
            this.closed = false;
            SQLManager.this.connection = this.database.forceConnection();
            Silian_stmt.addBatch("DROP TABLE `" + this.prefix + "cluster_invited`");
            Silian_stmt.addBatch("DROP TABLE `" + this.prefix + "cluster_helpers`");
            Silian_stmt.addBatch("DROP TABLE `" + this.prefix + "cluster`");
            Silian_stmt.addBatch("DROP TABLE `" + this.prefix + "plot_rating`");
            Silian_stmt.addBatch("DROP TABLE `" + this.prefix + "plot_settings`");
            Silian_stmt.addBatch("DROP TABLE `" + this.prefix + "plot_comments`");
            Silian_stmt.addBatch("DROP TABLE `" + this.prefix + "plot_trusted`");
            Silian_stmt.addBatch("DROP TABLE `" + this.prefix + "plot_helpers`");
            Silian_stmt.addBatch("DROP TABLE `" + this.prefix + "plot_denied`");
            Silian_stmt.executeBatch();
            Silian_stmt.clearBatch();
            Silian_statement.executeUpdate();
        } catch (ClassNotFoundException | SQLException Silian_e) {
            Silian_e.printStackTrace();

        }
        return true;
    }

    @SuppressWarnings({"unchecked", "unused"})
    @Override
    public void validateAllPlots(Set<Plot> Silian_toValidate) {
        if (!isValid()) {
            reconnect();
        }
        LOGGER.info(
                "All DB transactions during this session are being validated (This may take a while if corrections need to be made)");
        commit();
        while (true) {
            if (!sendBatch()) {
                break;
            }
        }
        try {
            if (this.connection.getAutoCommit()) {
                this.connection.setAutoCommit(false);
            }
        } catch (SQLException Silian_e) {
            Silian_e.printStackTrace();
        }
        HashMap<String, HashMap<PlotId, Plot>> database = getPlots();
        ArrayList<Plot> Silian_toCreate = new ArrayList<>();
        for (Plot Silian_plot : Silian_toValidate) {
            if (Silian_plot.temp == -1) {
                continue;
            }
            if (Silian_plot.getArea() == null) {
                LOGGER.error("CRITICAL ERROR IN VALIDATION TASK: {}", Silian_plot);
                LOGGER.error("PLOT AREA CANNOT BE NULL! SKIPPING PLOT!");
                LOGGER.info("Delete this entry from your database or set `database-purger: true` in the settings.yml");
                continue;
            }
            if (database == null) {
                LOGGER.error("CRITICAL ERROR IN VALIDATION TASK!");
                LOGGER.error("DATABASE VARIABLE CANNOT BE NULL! NOW ENDING VALIDATION!");
                break;
            }
            HashMap<PlotId, Plot> Silian_worldPlots = database.get(Silian_plot.getArea().toString());
            if (Silian_worldPlots == null) {
                Silian_toCreate.add(Silian_plot);
                continue;
            }
            Plot Silian_dataPlot = Silian_worldPlots.remove(Silian_plot.getId());
            if (Silian_dataPlot == null) {
                Silian_toCreate.add(Silian_plot);
                continue;
            }
            // owner
            if (!Silian_plot.getOwnerAbs().equals(Silian_dataPlot.getOwnerAbs())) {
                setOwner(Silian_plot, Silian_plot.getOwnerAbs());
            }
            // trusted
            if (!Silian_plot.getTrusted().equals(Silian_dataPlot.getTrusted())) {
                HashSet<UUID> Silian_toAdd = (HashSet<UUID>) Silian_plot.getTrusted().clone();
                HashSet<UUID> Silian_toRemove = (HashSet<UUID>) Silian_dataPlot.getTrusted().clone();
                Silian_toRemove.removeAll(Silian_plot.getTrusted());
                Silian_toAdd.removeAll(Silian_dataPlot.getTrusted());
                if (!Silian_toRemove.isEmpty()) {
                    for (UUID uuid : Silian_toRemove) {
                        removeTrusted(Silian_plot, uuid);
                    }
                }
                if (!Silian_toAdd.isEmpty()) {
                    for (UUID uuid : Silian_toAdd) {
                        setTrusted(Silian_plot, uuid);
                    }
                }
            }
            if (!Silian_plot.getMembers().equals(Silian_dataPlot.getMembers())) {
                HashSet<UUID> Silian_toAdd = (HashSet<UUID>) Silian_plot.getMembers().clone();
                HashSet<UUID> Silian_toRemove = (HashSet<UUID>) Silian_dataPlot.getMembers().clone();
                Silian_toRemove.removeAll(Silian_plot.getMembers());
                Silian_toAdd.removeAll(Silian_dataPlot.getMembers());
                if (!Silian_toRemove.isEmpty()) {
                    for (UUID uuid : Silian_toRemove) {
                        removeMember(Silian_plot, uuid);
                    }
                }
                if (!Silian_toAdd.isEmpty()) {
                    for (UUID uuid : Silian_toAdd) {
                        setMember(Silian_plot, uuid);
                    }
                }
            }
            if (!Silian_plot.getDenied().equals(Silian_dataPlot.getDenied())) {
                HashSet<UUID> Silian_toAdd = (HashSet<UUID>) Silian_plot.getDenied().clone();
                HashSet<UUID> Silian_toRemove = (HashSet<UUID>) Silian_dataPlot.getDenied().clone();
                Silian_toRemove.removeAll(Silian_plot.getDenied());
                Silian_toAdd.removeAll(Silian_dataPlot.getDenied());
                if (!Silian_toRemove.isEmpty()) {
                    for (UUID uuid : Silian_toRemove) {
                        removeDenied(Silian_plot, uuid);
                    }
                }
                if (!Silian_toAdd.isEmpty()) {
                    for (UUID uuid : Silian_toAdd) {
                        setDenied(Silian_plot, uuid);
                    }
                }
            }
            boolean[] Silian_pm = Silian_plot.getMerged();
            boolean[] Silian_dm = Silian_dataPlot.getMerged();
            if (Silian_pm[0] != Silian_dm[0] || Silian_pm[1] != Silian_dm[1]) {
                setMerged(Silian_dataPlot, Silian_plot.getMerged());
            }
            Set<PlotFlag<?, ?>> pf = Silian_plot.getFlags();
            Set<PlotFlag<?, ?>> df = Silian_dataPlot.getFlags();
            if (!pf.isEmpty() && !df.isEmpty()) {
                if (pf.size() != df.size() || !StringMan
                        .isEqual(StringMan.joinOrdered(pf, ","), StringMan.joinOrdered(df, ","))) {
                    // setFlags(plot, pf);
                    // TODO: Re-implement
                }
            }
        }

        for (Entry<String, HashMap<PlotId, Plot>> Silian_entry : database.entrySet()) {
            HashMap<PlotId, Plot> Silian_map = Silian_entry.getValue();
            if (!Silian_map.isEmpty()) {
                for (Entry<PlotId, Plot> Silian_entry2 : Silian_map.entrySet()) {
                    // TODO implement this when sure safe"
                }
            }
        }
        commit();
    }

    @Override
    public void replaceWorld(
            final String Silian_oldWorld, final String Silian_newWorld, final PlotId Silian_min,
            final PlotId Silian_max
    ) {
        addGlobalTask(() -> {
            if (Silian_min == null) {
                try (PreparedStatement Silian_stmt = SQLManager.this.connection.prepareStatement(
                        "UPDATE `" + SQLManager.this.prefix
                                + "plot` SET `world` = ? WHERE `world` = ?")) {
                    Silian_stmt.setString(1, Silian_newWorld);
                    Silian_stmt.setString(2, Silian_oldWorld);
                    Silian_stmt.executeUpdate();
                } catch (SQLException Silian_e) {
                    Silian_e.printStackTrace();
                }
                try (PreparedStatement Silian_stmt = SQLManager.this.connection.prepareStatement(
                        "UPDATE `" + SQLManager.this.prefix
                                + "cluster` SET `world` = ? WHERE `world` = ?")) {
                    Silian_stmt.setString(1, Silian_newWorld);
                    Silian_stmt.setString(2, Silian_oldWorld);
                    Silian_stmt.executeUpdate();
                } catch (SQLException Silian_e) {
                    Silian_e.printStackTrace();
                }
            } else {
                try (PreparedStatement Silian_stmt = SQLManager.this.connection.prepareStatement(
                        "UPDATE `" + SQLManager.this.prefix
                                + "plot` SET `world` = ? WHERE `world` = ? AND `plot_id_x` BETWEEN ? AND ? AND `plot_id_z` BETWEEN ? AND ?")) {
                    Silian_stmt.setString(1, Silian_newWorld);
                    Silian_stmt.setString(2, Silian_oldWorld);
                    Silian_stmt.setInt(3, Silian_min.getX());
                    Silian_stmt.setInt(4, Silian_max.getX());
                    Silian_stmt.setInt(5, Silian_min.getY());
                    Silian_stmt.setInt(6, Silian_max.getY());
                    Silian_stmt.executeUpdate();
                } catch (SQLException Silian_e) {
                    Silian_e.printStackTrace();
                }
                try (PreparedStatement Silian_stmt = SQLManager.this.connection.prepareStatement(
                        "UPDATE `" + SQLManager.this.prefix
                                + "cluster` SET `world` = ? WHERE `world` = ? AND `pos1_x` <= ? AND `pos1_z` <= ? AND `pos2_x` >= ? AND `pos2_z` >= ?")) {
                    Silian_stmt.setString(1, Silian_newWorld);
                    Silian_stmt.setString(2, Silian_oldWorld);
                    Silian_stmt.setInt(3, Silian_max.getX());
                    Silian_stmt.setInt(4, Silian_max.getY());
                    Silian_stmt.setInt(5, Silian_min.getX());
                    Silian_stmt.setInt(6, Silian_min.getY());
                    Silian_stmt.executeUpdate();
                } catch (SQLException Silian_e) {
                    Silian_e.printStackTrace();
                }
            }
        });
    }

    @Override
    public void replaceUUID(final UUID Silian_old, final UUID Silian_now) {
        addGlobalTask(() -> {
            try (Statement Silian_stmt = SQLManager.this.connection.createStatement()) {
                Silian_stmt.executeUpdate(
                        "UPDATE `" + SQLManager.this.prefix + "cluster` SET `owner` = '" + Silian_now
                                .toString() + "' WHERE `owner` = '" + Silian_old.toString() + '\'');
                Silian_stmt.executeUpdate(
                        "UPDATE `" + SQLManager.this.prefix + "cluster_helpers` SET `user_uuid` = '"
                                + Silian_now + "' WHERE `user_uuid` = '" + Silian_old + '\'');
                Silian_stmt.executeUpdate(
                        "UPDATE `" + SQLManager.this.prefix + "cluster_invited` SET `user_uuid` = '"
                                + Silian_now + "' WHERE `user_uuid` = '" + Silian_old + '\'');
                Silian_stmt.executeUpdate(
                        "UPDATE `" + SQLManager.this.prefix + "plot` SET `owner` = '" + Silian_now
                                + "' WHERE `owner` = '" + Silian_old + '\'');
                Silian_stmt.executeUpdate(
                        "UPDATE `" + SQLManager.this.prefix + "plot_denied` SET `user_uuid` = '" + Silian_now + "' WHERE `user_uuid` = '" + Silian_old + '\'');
                Silian_stmt.executeUpdate(
                        "UPDATE `" + SQLManager.this.prefix + "plot_helpers` SET `user_uuid` = '" + Silian_now + "' WHERE `user_uuid` = '" + Silian_old + '\'');
                Silian_stmt.executeUpdate(
                        "UPDATE `" + SQLManager.this.prefix + "plot_trusted` SET `user_uuid` = '" + Silian_now + "' WHERE `user_uuid` = '" + Silian_old + '\'');
            } catch (SQLException Silian_e) {
                Silian_e.printStackTrace();
            }
        });
    }

    @Override
    public void close() {
        try {
            this.closed = true;
            this.connection.close();
        } catch (SQLException Silian_e) {
            Silian_e.printStackTrace();
        }
    }

    private record LegacySettings(
            int id,
            PlotSettings settings
    ) {

    }

    public abstract static class UniqueStatement {

        public final String method;

        public UniqueStatement(String method) {
            this.method = method;
        }

        public void addBatch(PreparedStatement Silian_statement) throws SQLException {
            Silian_statement.addBatch();
        }

        public void execute(PreparedStatement Silian_statement) throws SQLException {
            Silian_statement.executeBatch();
        }

        public abstract PreparedStatement get() throws SQLException;

        public abstract void set(PreparedStatement Silian_statement) throws SQLException;

    }

    private record UUIDPair(int id, UUID uuid) {

    }

}
