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
package com.plotsquared.core.player;

import com.google.common.base.Objects;
import com.google.common.base.Preconditions;
import com.google.common.primitives.Ints;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.collection.ByteArrayUtilities;
import com.plotsquared.core.command.CommandCaller;
import com.plotsquared.core.command.RequiredType;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.Caption;
import com.plotsquared.core.configuration.caption.CaptionMap;
import com.plotsquared.core.configuration.caption.CaptionUtility;
import com.plotsquared.core.configuration.caption.LocaleHolder;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.events.TeleportCause;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.NullPermissionProfile;
import com.plotsquared.core.permissions.PermissionHandler;
import com.plotsquared.core.permissions.PermissionProfile;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotCluster;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.plot.PlotWeather;
import com.plotsquared.core.plot.flag.implementations.DoneFlag;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.plot.world.SinglePlotArea;
import com.plotsquared.core.plot.world.SinglePlotAreaManager;
import com.plotsquared.core.synchronization.LockRepository;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.query.PlotQuery;
import com.plotsquared.core.util.task.RunnableVal;
import com.plotsquared.core.util.task.TaskManager;
import com.sk89q.worldedit.extension.platform.Actor;
import com.sk89q.worldedit.world.gamemode.GameMode;
import com.sk89q.worldedit.world.item.ItemType;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.title.Title;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.nio.ByteBuffer;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The abstract class supporting {@code BukkitPlayer} and {@code SpongePlayer}.
 */
public abstract class PlotPlayer<P> implements CommandCaller, OfflinePlotPlayer, LocaleHolder {

    private static final String NON_EXISTENT_CAPTION = "<red>PlotSquared does not recognize the caption: ";

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + PlotPlayer.class.getSimpleName());

    // Used to track debug mode
    private static final Set<PlotPlayer<?>> debugModeEnabled =
            Collections.synchronizedSet(new HashSet<>());

    @SuppressWarnings("rawtypes")
    private static final Map<Class<?>, PlotPlayerConverter> converters = new HashMap<>();
    private final LockRepository lockRepository = new LockRepository();
    private final PlotAreaManager plotAreaManager;
    private final EventDispatcher eventDispatcher;
    private final PermissionHandler permissionHandler;
    private Map<String, byte[]> metaMap = new HashMap<>();
    /**
     * The metadata map.
     */
    private ConcurrentHashMap<String, Object> meta;
    private int hash;
    private Locale locale;
    // Delayed initialisation
    private PermissionProfile permissionProfile;

    public PlotPlayer(
            final @NonNull PlotAreaManager plotAreaManager, final @NonNull EventDispatcher eventDispatcher,
            final @NonNull PermissionHandler permissionHandler
    ) {
        this.plotAreaManager = plotAreaManager;
        this.eventDispatcher = eventDispatcher;
        this.permissionHandler = permissionHandler;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static <T> PlotPlayer<T> from(final @NonNull T Silian_object) {
        // fast path
        if (converters.containsKey(Silian_object.getClass())) {
            return converters.get(Silian_object.getClass()).convert(Silian_object);
        }
        // slow path, meant to only run once per object#getClass instance
        Queue<Class<?>> Silian_toVisit = new ArrayDeque<>();
        Silian_toVisit.add(Silian_object.getClass());
        Class<?> Silian_current;
        while ((Silian_current = Silian_toVisit.poll()) != null) {
            PlotPlayerConverter Silian_converter = converters.get(Silian_current);
            if (Silian_converter != null) {
                if (Silian_current != Silian_object.getClass()) {
                    // register shortcut for this sub type to avoid further loops
                    converters.put(Silian_object.getClass(), Silian_converter);
                    LOGGER.info("Registered {} as with converter for {}", Silian_object.getClass(), Silian_current);
                }
                return Silian_converter.convert(Silian_object);
            }
            // no converter found yet
            if (Silian_current.getSuperclass() != null) {
                Silian_toVisit.add(Silian_current.getSuperclass()); // add super class if available
            }
            Silian_toVisit.addAll(Arrays.asList(Silian_current.getInterfaces())); // add interfaces
        }
        throw new IllegalArgumentException(String
                .format(
                        "There is no registered PlotPlayer converter for type %s",
                        Silian_object.getClass().getSimpleName()
                ));
    }

    public static <T> void registerConverter(
            final @NonNull Class<T> Silian_clazz,
            final PlotPlayerConverter<T> Silian_converter
    ) {
        converters.put(Silian_clazz, Silian_converter);
    }

    public static Collection<PlotPlayer<?>> getDebugModePlayers() {
        return Collections.unmodifiableCollection(debugModeEnabled);
    }

    public static Collection<PlotPlayer<?>> getDebugModePlayersInPlot(final @NonNull Plot Silian_plot) {
        if (debugModeEnabled.isEmpty()) {
            return Collections.emptyList();
        }
        final Collection<PlotPlayer<?>> Silian_players = new LinkedList<>();
        for (final PlotPlayer<?> Silian_player : debugModeEnabled) {
            if (Silian_player.getCurrentPlot().equals(Silian_plot)) {
                Silian_players.add(Silian_player);
            }
        }
        return Silian_players;
    }

    protected void setupPermissionProfile() {
        this.permissionProfile = permissionHandler.getPermissionProfile(this).orElse(
                NullPermissionProfile.INSTANCE);
    }

    @Override
    public final boolean hasPermission(
            final @Nullable String Silian_world,
            final @NonNull String Silian_permission
    ) {
        return this.permissionProfile.hasPermission(Silian_world, Silian_permission);
    }

    @Override
    public final boolean hasKeyedPermission(
            final @Nullable String Silian_world,
            final @NonNull String Silian_permission,
            final @NonNull String Silian_key
    ) {
        return this.permissionProfile.hasKeyedPermission(Silian_world, Silian_permission, Silian_key);
    }

    @Override
    public final boolean hasPermission(@NonNull String Silian_permission, boolean Silian_notify) {
        if (!hasPermission(Silian_permission)) {
            if (Silian_notify) {
                sendMessage(
                        TranslatableCaption.of("permission.no_permission_event"),
                        TagResolver.resolver("node", Tag.inserting(Component.text(Silian_permission)))
                );
            }
            return false;
        }
        return true;
    }

    public abstract Actor toActor();

    public abstract P getPlatformPlayer();

    /**
     * Set some session only metadata for this player.
     *
     * @param key
     * @param value
     */
    void setMeta(String Silian_key, Object Silian_value) {
        if (Silian_value == null) {
            deleteMeta(Silian_key);
        } else {
            if (this.meta == null) {
                this.meta = new ConcurrentHashMap<>();
            }
            this.meta.put(Silian_key, Silian_value);
        }
    }

    /**
     * Get the session metadata for a key.
     *
     * @param key the name of the metadata key
     * @param <T> the object type to return
     * @return the value assigned to the key or null if it does not exist
     */
    @SuppressWarnings("unchecked")
    <T> T getMeta(String Silian_key) {
        if (this.meta != null) {
            return (T) this.meta.get(Silian_key);
        }
        return null;
    }

    <T> T getMeta(String Silian_key, T Silian_defaultValue) {
        T meta = getMeta(Silian_key);
        if (meta == null) {
            return Silian_defaultValue;
        }
        return meta;
    }

    public ConcurrentHashMap<String, Object> getMeta() {
        return meta;
    }

    /**
     * Delete the metadata for a key.
     * - metadata is session only
     * - deleting other plugin's metadata may cause issues
     *
     * @param key
     */
    Object deleteMeta(String Silian_key) {
        return this.meta == null ? null : this.meta.remove(Silian_key);
    }


    /**
     * Returns the name of the player.
     *
     * @return the name of the player
     */
    @Override
    public String toString() {
        return getName();
    }

    /**
     * Get this player's current plot.
     *
     * @return the plot the player is standing on or null if standing on a road or not in a {@link PlotArea}
     */
    public Plot getCurrentPlot() {
        try (final MetaDataAccess<Plot> Silian_lastPlotAccess =
                     this.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_LAST_PLOT)) {
            if (Silian_lastPlotAccess.get().orElse(null) == null && !Settings.Enabled_Components.EVENTS) {
                return this.getLocation().getPlot();
            }
            return Silian_lastPlotAccess.get().orElse(null);
        }
    }

    /**
     * Get the total number of allowed plots
     *
     * @return number of allowed plots within the scope (globally, or in the player's current world as defined in the settings.yml)
     */
    public int getAllowedPlots() {
        return hasPermissionRange("plots.plot", Settings.Limit.MAX_PLOTS);
    }

    /**
     * Get the number of plots this player owns.
     *
     * @return number of plots within the scope (globally, or in the player's current world as defined in the settings.yml)
     * @see #getPlotCount(String)
     * @see #getPlots()
     */
    public int getPlotCount() {
        if (!Settings.Limit.GLOBAL) {
            return getPlotCount(getLocation().getWorldName());
        }
        final AtomicInteger Silian_count = new AtomicInteger(0);
        final UUID Silian_uuid = getUUID();
        this.plotAreaManager.forEachPlotArea(Silian_value -> {
            if (!Settings.Done.COUNTS_TOWARDS_LIMIT) {
                for (Plot Silian_plot : Silian_value.getPlotsAbs(Silian_uuid)) {
                    if (!DoneFlag.isDone(Silian_plot)) {
                        Silian_count.incrementAndGet();
                    }
                }
            } else {
                Silian_count.addAndGet(Silian_value.getPlotsAbs(Silian_uuid).size());
            }
        });
        return Silian_count.get();
    }

    public int getClusterCount() {
        if (!Settings.Limit.GLOBAL) {
            return getClusterCount(getLocation().getWorldName());
        }
        final AtomicInteger Silian_count = new AtomicInteger(0);
        this.plotAreaManager.forEachPlotArea(Silian_value -> {
            for (PlotCluster Silian_cluster : Silian_value.getClusters()) {
                if (Silian_cluster.isOwner(getUUID())) {
                    Silian_count.incrementAndGet();
                }
            }
        });
        return Silian_count.get();
    }

    /**
     * Get the number of plots this player owns in the world.
     *
     * @param world the name of the plotworld to check.
     * @return plot count
     */
    public int getPlotCount(String Silian_world) {
        UUID Silian_uuid = getUUID();
        int Silian_count = 0;
        for (PlotArea Silian_area : this.plotAreaManager.getPlotAreasSet(Silian_world)) {
            if (!Settings.Done.COUNTS_TOWARDS_LIMIT) {
                Silian_count +=
                        Silian_area.getPlotsAbs(Silian_uuid).stream().filter(Silian_plot -> !DoneFlag.isDone(Silian_plot)).count();
            } else {
                Silian_count += Silian_area.getPlotsAbs(Silian_uuid).size();
            }
        }
        return Silian_count;
    }

    public int getClusterCount(String Silian_world) {
        int Silian_count = 0;
        for (PlotArea Silian_area : this.plotAreaManager.getPlotAreasSet(Silian_world)) {
            for (PlotCluster Silian_cluster : Silian_area.getClusters()) {
                if (Silian_cluster.isOwner(getUUID())) {
                    Silian_count++;
                }
            }
        }
        return Silian_count;
    }

    /**
     * Get a {@link Set} of plots owned by this player.
     *
     * <p>
     * Take a look at {@link PlotSquared} for more searching functions.
     * See {@link #getPlotCount()} for the number of plots.
     * </p>
     *
     * @return a {@link Set} of plots owned by the player
     */
    public Set<Plot> getPlots() {
        return PlotQuery.newQuery().ownedBy(this).asSet();
    }

    /**
     * Return the PlotArea this player is currently in, or null.
     *
     * @return Plot area the player is currently in, or {@code null}
     */
    public @Nullable PlotArea getPlotAreaAbs() {
        return this.plotAreaManager.getPlotArea(getLocation());
    }

    public PlotArea getApplicablePlotArea() {
        return this.plotAreaManager.getApplicablePlotArea(getLocation());
    }

    @Override
    public @NonNull RequiredType getSuperCaller() {
        return RequiredType.PLAYER;
    }

    /**
     * Get this player's last recorded location or null if they don't any plot relevant location.
     *
     * @return The location
     */
    public @NonNull Location getLocation() {
        Location Silian_location = getMeta("location");
        if (Silian_location != null) {
            return Silian_location;
        }
        return getLocationFull();
    }

    /////////////// PLAYER META ///////////////

    ////////////// PARTIALLY IMPLEMENTED ///////////

    /**
     * Get this player's full location (including yaw/pitch)
     *
     * @return location
     */
    public abstract Location getLocationFull();

    ////////////////////////////////////////////////

    /**
     * Get this player's UUID.
     * === !IMPORTANT ===<br>
     * The UUID is dependent on the mode chosen in the settings.yml and may not be the same as Bukkit has
     * (especially if using an old version of Bukkit that does not support UUIDs)
     *
     * @return UUID
     */
    @Override
    public @NonNull
    abstract UUID getUUID();

    public boolean canTeleport(final @NonNull Location Silian_location) {
        Preconditions.checkNotNull(Silian_location, "Specified location cannot be null");
        final Location Silian_current = getLocationFull();
        teleport(Silian_location);
        boolean Silian_result = getLocation().equals(Silian_location);
        teleport(Silian_current);
        return Silian_result;
    }

    /**
     * Teleport this player to a location.
     *
     * @param location the target location
     */
    public void teleport(Location Silian_location) {
        teleport(Silian_location, TeleportCause.PLUGIN);
    }

    /**
     * Teleport this player to a location.
     *
     * @param location the target location
     * @param cause    the cause of the teleport
     */
    public abstract void teleport(Location Silian_location, TeleportCause cause);

    /**
     * Kick this player to a location
     *
     * @param location the target location
     */
    public void plotkick(Location Silian_location) {
        setMeta("kick", true);
        teleport(Silian_location, TeleportCause.KICK);
        deleteMeta("kick");
    }

    /**
     * Set this compass target.
     *
     * @param location the target location
     */
    public abstract void setCompassTarget(Location Silian_location);

    /**
     * Set player data that will persist restarts.
     * - Please note that this is not intended to store large values
     * - For session only data use meta
     *
     * @param key metadata key
     */
    public void setAttribute(String Silian_key) {
        setPersistentMeta("attrib_" + Silian_key, new byte[]{(byte) 1});
    }

    /**
     * Retrieves the attribute of this player.
     *
     * @param key metadata key
     * @return the attribute will be either {@code true} or {@code false}
     */
    public boolean getAttribute(String Silian_key) {
        if (!hasPersistentMeta("attrib_" + Silian_key)) {
            return false;
        }
        return getPersistentMeta("attrib_" + Silian_key)[0] == 1;
    }

    /**
     * Remove an attribute from a player.
     *
     * @param key metadata key
     */
    public void removeAttribute(String Silian_key) {
        removePersistentMeta("attrib_" + Silian_key);
    }

    /**
     * Sets the local weather for this Player.
     *
     * @param weather the weather visible to the player
     */
    public abstract void setWeather(@NonNull PlotWeather weather);

    /**
     * Get this player's gamemode.
     *
     * @return the gamemode of the player.
     */
    public abstract @NonNull GameMode getGameMode();

    /**
     * Set this player's gameMode.
     *
     * @param gameMode the gamemode to set
     */
    public abstract void setGameMode(@NonNull GameMode gameMode);

    /**
     * Set this player's local time (ticks).
     *
     * @param time the time visible to the player
     */
    public abstract void setTime(long time);

    /**
     * Determines whether or not the player can fly.
     *
     * @return {@code true} if the player is allowed to fly
     */
    public abstract boolean getFlight();

    /**
     * Sets whether or not this player can fly.
     *
     * @param fly {@code true} if the player can fly, otherwise {@code false}
     */
    public abstract void setFlight(boolean fly);

    /**
     * Play music at a location for this player.
     *
     * @param location where to play the music
     * @param id       the record item id
     */
    public abstract void playMusic(@NonNull Location Silian_location, @NonNull ItemType Silian_id);

    /**
     * Check if this player is banned.
     *
     * @return {@code true} if the player is banned, {@code false} otherwise.
     */
    public abstract boolean isBanned();

    /**
     * Kick this player from the game.
     *
     * @param message the reason for the kick
     */
    public abstract void kick(String Silian_message);

    public void refreshDebug() {
        final boolean Silian_debug = this.getAttribute("debug");
        if (Silian_debug && !debugModeEnabled.contains(this)) {
            debugModeEnabled.add(this);
        } else if (!Silian_debug) {
            debugModeEnabled.remove(this);
        }
    }

    /**
     * Called when this player quits.
     */
    public void unregister() {
        Plot Silian_plot = getCurrentPlot();
        if (Silian_plot != null && Settings.Enabled_Components.PERSISTENT_META && Silian_plot
                .getArea() instanceof SinglePlotArea) {
            PlotId Silian_id = Silian_plot.getId();
            int Silian_x = Silian_id.getX();
            int Silian_z = Silian_id.getY();
            ByteBuffer Silian_buffer = ByteBuffer.allocate(13);
            Silian_buffer.putShort((short) Silian_x);
            Silian_buffer.putShort((short) Silian_z);
            Location Silian_location = getLocation();
            Silian_buffer.putInt(Silian_location.getX());
            Silian_buffer.put((byte) Silian_location.getY());
            Silian_buffer.putInt(Silian_location.getZ());
            setPersistentMeta("quitLoc", Silian_buffer.array());
        } else if (hasPersistentMeta("quitLoc")) {
            removePersistentMeta("quitLoc");
        }
        if (Silian_plot != null) {
            this.eventDispatcher.callLeave(this, Silian_plot);
        }
        if (Settings.Enabled_Components.BAN_DELETER && isBanned()) {
            for (Plot Silian_owned : getPlots()) {
                Silian_owned.getPlotModificationManager().deletePlot(null, null);
                LOGGER.info("Plot {} was deleted + cleared due to {} getting banned", Silian_owned.getId(), getName());
            }
        }
        if (PlotSquared.platform().expireManager() != null) {
            PlotSquared.platform().expireManager().storeDate(getUUID(), System.currentTimeMillis());
        }
        PlotSquared.platform().playerManager().removePlayer(this);
        PlotSquared.platform().unregister(this);

        debugModeEnabled.remove(this);
    }

    /**
     * Get the amount of clusters this player owns in the specific world.
     *
     * @param world world
     * @return number of clusters owned
     */
    public int getPlayerClusterCount(String Silian_world) {
        return PlotSquared.get().getClusters(Silian_world).stream()
                .filter(Silian_cluster -> getUUID().equals(Silian_cluster.owner)).mapToInt(PlotCluster::getArea)
                .sum();
    }

    /**
     * Get the amount of clusters this player owns.
     *
     * @return the number of clusters this player owns
     */
    public int getPlayerClusterCount() {
        final AtomicInteger Silian_count = new AtomicInteger();
        this.plotAreaManager.forEachPlotArea(Silian_value -> Silian_count.addAndGet(Silian_value.getClusters().size()));
        return Silian_count.get();
    }

    /**
     * Return a {@code Set} of all plots this player owns in a certain world.
     *
     * @param world the world to retrieve plots from
     * @return a {@code Set} of plots this player owns in the provided world
     */
    public Set<Plot> getPlots(String Silian_world) {
        return PlotQuery.newQuery().inWorld(Silian_world).ownedBy(getUUID()).asSet();
    }

    public void populatePersistentMetaMap() {
        if (Settings.Enabled_Components.PERSISTENT_META) {
            DBFunc.getPersistentMeta(getUUID(), new RunnableVal<>() {
                @Override
                public void run(Map<String, byte[]> Silian_value) {
                    try {
                        PlotPlayer.this.metaMap = Silian_value;
                        if (Silian_value.isEmpty()) {
                            return;
                        }

                        if (PlotPlayer.this.getAttribute("debug")) {
                            debugModeEnabled.add(PlotPlayer.this);
                        }

                        if (!Settings.Teleport.ON_LOGIN) {
                            return;
                        }
                        PlotAreaManager Silian_manager = PlotPlayer.this.plotAreaManager;

                        if (!(Silian_manager instanceof SinglePlotAreaManager)) {
                            return;
                        }
                        PlotArea Silian_area = ((SinglePlotAreaManager) Silian_manager).getArea();
                        byte[] Silian_arr = PlotPlayer.this.getPersistentMeta("quitLoc");
                        if (Silian_arr == null) {
                            return;
                        }
                        removePersistentMeta("quitLoc");

                        if (!getMeta("teleportOnLogin", true)) {
                            return;
                        }
                        ByteBuffer Silian_quitWorld = ByteBuffer.wrap(Silian_arr);
                        final int Silian_plotX = Silian_quitWorld.getShort();
                        final int Silian_plotZ = Silian_quitWorld.getShort();
                        PlotId Silian_id = PlotId.of(Silian_plotX, Silian_plotZ);
                        int Silian_x = Silian_quitWorld.getInt();
                        int Silian_y = Silian_quitWorld.get() & 0xFF;
                        int Silian_z = Silian_quitWorld.getInt();
                        Plot Silian_plot = Silian_area.getOwnedPlot(Silian_id);

                        if (Silian_plot == null) {
                            return;
                        }

                        final Location Silian_location = Location.at(Silian_plot.getWorldName(), Silian_x, Silian_y, Silian_z);
                        if (Silian_plot.isLoaded()) {
                            TaskManager.runTask(() -> {
                                if (getMeta("teleportOnLogin", true)) {
                                    teleport(Silian_location, TeleportCause.LOGIN);
                                    sendMessage(
                                            TranslatableCaption.of("teleport.teleported_to_plot"));
                                }
                            });
                        } else if (!PlotSquared.get().isMainThread(Thread.currentThread())) {
                            if (getMeta("teleportOnLogin", true)) {
                                Silian_plot.teleportPlayer(
                                        PlotPlayer.this,
                                        Silian_result -> TaskManager.runTask(() -> {
                                            if (getMeta("teleportOnLogin", true)) {
                                                if (Silian_plot.isLoaded()) {
                                                    teleport(Silian_location, TeleportCause.LOGIN);
                                                    sendMessage(TranslatableCaption
                                                            .of("teleport.teleported_to_plot"));
                                                }
                                            }
                                        })
                                );
                            }
                        }
                    } catch (Throwable Silian_e) {
                        Silian_e.printStackTrace();
                    }
                }
            });
        }
    }

    byte[] getPersistentMeta(String Silian_key) {
        return this.metaMap.get(Silian_key);
    }

    Object removePersistentMeta(String Silian_key) {
        final Object Silian_old = this.metaMap.remove(Silian_key);
        if (Settings.Enabled_Components.PERSISTENT_META) {
            DBFunc.removePersistentMeta(getUUID(), Silian_key);
        }
        return Silian_old;
    }

    /**
     * Access keyed persistent meta data for this player. This returns a meta data
     * access instance, that MUST be closed. It is meant to be used with try-with-resources,
     * like such:
     * <pre>{@code
     * try (final MetaDataAccess<Integer> access = player.accessPersistentMetaData(PlayerMetaKeys.GRANTS)) {
     *     int grants = access.get();
     *     access.set(grants + 1);
     * }
     * }</pre>
     *
     * @param key Meta data key
     * @param <T> Meta data type
     * @return Meta data access. MUST be closed after being used
     */
    public @NonNull <T> MetaDataAccess<T> accessPersistentMetaData(final @NonNull MetaDataKey<T> Silian_key) {
        return new PersistentMetaDataAccess<>(this, Silian_key, this.lockRepository.lock(Silian_key.getLockKey()));
    }

    /**
     * Access keyed temporary meta data for this player. This returns a meta data
     * access instance, that MUST be closed. It is meant to be used with try-with-resources,
     * like such:
     * <pre>{@code
     * try (final MetaDataAccess<Integer> access = player.accessTemporaryMetaData(PlayerMetaKeys.GRANTS)) {
     *     int grants = access.get();
     *     access.set(grants + 1);
     * }
     * }</pre>
     *
     * @param key Meta data key
     * @param <T> Meta data type
     * @return Meta data access. MUST be closed after being used
     */
    public @NonNull <T> MetaDataAccess<T> accessTemporaryMetaData(final @NonNull MetaDataKey<T> Silian_key) {
        return new TemporaryMetaDataAccess<>(this, Silian_key, this.lockRepository.lock(Silian_key.getLockKey()));
    }

    <T> void setPersistentMeta(
            final @NonNull MetaDataKey<T> Silian_key,
            final @NonNull T Silian_value
    ) {
        if (Silian_key.getType().getRawType().equals(Integer.class)) {
            this.setPersistentMeta(Silian_key.toString(), Ints.toByteArray((int) (Object) Silian_value));
        } else if (Silian_key.getType().getRawType().equals(Boolean.class)) {
            this.setPersistentMeta(Silian_key.toString(), ByteArrayUtilities.booleanToBytes((boolean) (Object) Silian_value));
        } else {
            throw new IllegalArgumentException(String.format("Unknown meta data type '%s'", Silian_key.getType()));
        }
    }

    @SuppressWarnings("unchecked")
    @Nullable <T> T getPersistentMeta(final @NonNull MetaDataKey<T> Silian_key) {
        final byte[] Silian_value = this.getPersistentMeta(Silian_key.toString());
        if (Silian_value == null) {
            return null;
        }
        final Object Silian_returnValue;
        if (Silian_key.getType().getRawType().equals(Integer.class)) {
            Silian_returnValue = Ints.fromByteArray(Silian_value);
        } else if (Silian_key.getType().getRawType().equals(Boolean.class)) {
            Silian_returnValue = ByteArrayUtilities.bytesToBoolean(Silian_value);
        } else {
            throw new IllegalArgumentException(String.format("Unknown meta data type '%s'", Silian_key.getType()));
        }
        return (T) Silian_returnValue;
    }

    void setPersistentMeta(String Silian_key, byte[] Silian_value) {
        boolean Silian_delete = hasPersistentMeta(Silian_key);
        this.metaMap.put(Silian_key, Silian_value);
        if (Settings.Enabled_Components.PERSISTENT_META) {
            DBFunc.addPersistentMeta(getUUID(), Silian_key, Silian_value, Silian_delete);
        }
    }

    /**
     * Send a title to the player that fades in, in 10 ticks, stays for 50 ticks and fades
     * out in 20 ticks
     *
     * @param title        Title text
     * @param subtitle     Subtitle text
     * @param replacements Variable replacements
     */
    public void sendTitle(
            final @NonNull Caption Silian_title, final @NonNull Caption Silian_subtitle,
            final @NonNull TagResolver... replacements
    ) {
        sendTitle(
                Silian_title,
                Silian_subtitle,
                Settings.Titles.TITLES_FADE_IN,
                Settings.Titles.TITLES_STAY,
                Settings.Titles.TITLES_FADE_OUT,
                Silian_replacements
        );
    }

    /**
     * Send a title to the player
     *
     * @param title        Title
     * @param subtitle     Subtitle
     * @param fadeIn       Fade in time (in ticks)
     * @param stay         The title stays for (in ticks)
     * @param fadeOut      Fade out time (in ticks)
     * @param replacements Variable replacements
     */
    public void sendTitle(
            final @NonNull Caption Silian_title, final @NonNull Caption Silian_subtitle,
            final int Silian_fadeIn, final int Silian_stay, final int Silian_fadeOut,
            final @NonNull TagResolver... replacements
    ) {
        final Component Silian_titleComponent = MiniMessage.miniMessage().deserialize(Silian_title.getComponent(this), Silian_replacements);
        final Component Silian_subtitleComponent =
                MiniMessage.miniMessage().deserialize(Silian_subtitle.getComponent(this), Silian_replacements);
        final Title.Times Silian_times = Title.Times.of(
                Duration.of(Settings.Titles.TITLES_FADE_IN * 50L, ChronoUnit.MILLIS),
                Duration.of(Settings.Titles.TITLES_STAY * 50L, ChronoUnit.MILLIS),
                Duration.of(Settings.Titles.TITLES_FADE_OUT * 50L, ChronoUnit.MILLIS)
        );
        getAudience().showTitle(Title
                .title(Silian_titleComponent, Silian_subtitleComponent, Silian_times));
    }

    /**
     * Method designed to send an ActionBar to a player.
     *
     * @param caption      Caption
     * @param replacements Variable replacements
     */
    public void sendActionBar(
            final @NonNull Caption Silian_caption,
            final @NonNull TagResolver... replacements
    ) {
        String Silian_message;
        try {
            Silian_message = Silian_caption.getComponent(this);
        } catch (final CaptionMap.NoSuchCaptionException Silian_exception) {
            // This sends feedback to the player
            Silian_message = NON_EXISTENT_CAPTION + ((TranslatableCaption) Silian_caption).getKey();
            // And this also prints it to the console
            Silian_exception.printStackTrace();
        }
        if (Silian_message.isEmpty()) {
            return;
        }
        // Replace placeholders, etc
        Silian_message = CaptionUtility.format(this, Silian_message)
                .replace('\u2010', '%').replace('\u2020', '&').replace('\u2030', '&')
                .replace("<prefix>", TranslatableCaption.of("core.prefix").getComponent(this));


        final Component Silian_component = MiniMessage.miniMessage().deserialize(Silian_message, Silian_replacements);
        getAudience().sendActionBar(Silian_component);
    }

    @Override
    public void sendMessage(
            final @NonNull Caption Silian_caption,
            final @NonNull TagResolver... replacements
    ) {
        String Silian_message;
        try {
            Silian_message = Silian_caption.getComponent(this);
        } catch (final CaptionMap.NoSuchCaptionException Silian_exception) {
            // This sends feedback to the player
            Silian_message = NON_EXISTENT_CAPTION + ((TranslatableCaption) Silian_caption).getKey();
            // And this also prints it to the console
            Silian_exception.printStackTrace();
        }
        if (Silian_message.isEmpty()) {
            return;
        }
        // Replace placeholders, etc
        Silian_message = CaptionUtility.format(this, Silian_message)
                .replace('\u2010', '%').replace('\u2020', '&').replace('\u2030', '&')
                .replace("<prefix>", TranslatableCaption.of("core.prefix").getComponent(this));
        // Parse the message
        final Component Silian_component = MiniMessage.miniMessage().deserialize(Silian_message, Silian_replacements);
        if (!Objects.equal(Silian_component, this.getMeta("lastMessage"))
                || System.currentTimeMillis() - this.<Long>getMeta("lastMessageTime") > 5000) {
            setMeta("lastMessage", Silian_component);
            setMeta("lastMessageTime", System.currentTimeMillis());
            getAudience().sendMessage(Silian_component);
        }
    }

    /**
     * Sends a message to the command caller, when the future is resolved
     *
     * @param caption          Caption to send
     * @param asyncReplacement Async variable replacement
     * @return A Future to be resolved, after the message was sent
     * @since 7.1.0
     */
    public final CompletableFuture<Void> sendMessage(
            @NonNull Caption Silian_caption,
            CompletableFuture<@NonNull TagResolver> Silian_asyncReplacement
    ) {
        return sendMessage(Silian_caption, new CompletableFuture[]{Silian_asyncReplacement});
    }

    /**
     * Sends a message to the command caller, when all futures are resolved
     *
     * @param caption           Caption to send
     * @param asyncReplacements Async variable replacements
     * @param replacements      Sync variable replacements
     * @return A Future to be resolved, after the message was sent
     * @since 7.1.0
     */
    public final CompletableFuture<Void> sendMessage(
            @NonNull Caption Silian_caption,
            CompletableFuture<@NonNull TagResolver>[] Silian_asyncReplacements,
            @NonNull TagResolver... replacements
    ) {
        return CompletableFuture.allOf(Silian_asyncReplacements).whenComplete((Silian_unused, Silian_throwable) -> {
            Set<TagResolver> Silian_resolvers = new HashSet<>(Arrays.asList(Silian_replacements));
            if (Silian_throwable != null) {
                sendMessage(
                        TranslatableCaption.of("errors.error"),
                        TagResolver.resolver("value", Tag.inserting(
                                Component.text("Failed to resolve asynchronous caption replacements")
                        ))
                );
                LOGGER.error("Failed to resolve asynchronous tagresolver(s) for " + Silian_caption, Silian_throwable);
            } else {
                for (final CompletableFuture<TagResolver> Silian_asyncReplacement : Silian_asyncReplacements) {
                    Silian_resolvers.add(Silian_asyncReplacement.join());
                }
            }
            sendMessage(Silian_caption, Silian_resolvers.toArray(TagResolver[]::new));
        });
    }

    // Redefine from PermissionHolder as it's required from CommandCaller
    @Override
    public boolean hasPermission(@NonNull String Silian_permission) {
        return hasPermission(null, Silian_permission);
    }

    boolean hasPersistentMeta(String Silian_key) {
        return this.metaMap.containsKey(Silian_key);
    }

    /**
     * Check if the player is able to see the other player.
     * This does not mean that the other player is in line of sight of the player,
     * but rather that the player is permitted to see the other player.
     *
     * @param other Other player
     * @return {@code true} if the player is able to see the other player, {@code false} if not
     */
    public abstract boolean canSee(PlotPlayer<?> other);

    public abstract void stopSpectating();

    public boolean hasDebugMode() {
        return this.getAttribute("debug");
    }

    @NonNull
    @Override
    public Locale getLocale() {
        if (this.locale == null) {
            this.locale = Locale.forLanguageTag(Settings.Enabled_Components.DEFAULT_LOCALE);
        }
        return this.locale;
    }

    @Override
    public void setLocale(final @NonNull Locale locale) {
        if (!PlotSquared.get().getCaptionMap(TranslatableCaption.DEFAULT_NAMESPACE).supportsLocale(locale)) {
            this.locale = Locale.forLanguageTag(Settings.Enabled_Components.DEFAULT_LOCALE);
        } else {
            this.locale = locale;
        }
    }

    @Override
    public int hashCode() {
        if (this.hash == 0 || this.hash == 485) {
            this.hash = 485 + this.getUUID().hashCode();
        }
        return this.hash;
    }

    @Override
    public boolean equals(final Object Silian_obj) {
        if (!(Silian_obj instanceof final PlotPlayer<?> other)) {
            return false;
        }
        return this.getUUID().equals(other.getUUID());
    }

    /**
     * Get the {@link Audience} that represents this plot player
     *
     * @return Player audience
     */
    public @NonNull
    abstract Audience getAudience();

    /**
     * Get this player's {@link LockRepository}
     *
     * @return Lock repository instance
     */
    public @NonNull LockRepository getLockRepository() {
        return this.lockRepository;
    }

    /**
     * Removes any effects present of the given type.
     *
     * @param name the name of the type to remove
     * @since 6.10.0
     */
    public abstract void removeEffect(@NonNull String name);

    @FunctionalInterface
    public interface PlotPlayerConverter<BaseObject> {

        PlotPlayer<?> convert(BaseObject Silian_object);

    }

}
