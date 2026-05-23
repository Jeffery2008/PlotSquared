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
package com.plotsquared.core.plot;

import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Lists;
import com.google.inject.Inject;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.command.Like;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.Caption;
import com.plotsquared.core.configuration.caption.CaptionUtility;
import com.plotsquared.core.configuration.caption.StaticCaption;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.events.Result;
import com.plotsquared.core.events.TeleportCause;
import com.plotsquared.core.generator.ClassicPlotWorld;
import com.plotsquared.core.listener.PlotListener;
import com.plotsquared.core.location.BlockLoc;
import com.plotsquared.core.location.Direction;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.ConsolePlayer;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.expiration.ExpireManager;
import com.plotsquared.core.plot.expiration.PlotAnalysis;
import com.plotsquared.core.plot.flag.FlagContainer;
import com.plotsquared.core.plot.flag.GlobalFlagContainer;
import com.plotsquared.core.plot.flag.InternalFlag;
import com.plotsquared.core.plot.flag.PlotFlag;
import com.plotsquared.core.plot.flag.implementations.DescriptionFlag;
import com.plotsquared.core.plot.flag.implementations.KeepFlag;
import com.plotsquared.core.plot.flag.implementations.ServerPlotFlag;
import com.plotsquared.core.plot.flag.types.DoubleFlag;
import com.plotsquared.core.plot.schematic.Schematic;
import com.plotsquared.core.plot.world.SinglePlotArea;
import com.plotsquared.core.queue.QueueCoordinator;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.MathMan;
import com.plotsquared.core.util.PlayerManager;
import com.plotsquared.core.util.RegionManager;
import com.plotsquared.core.util.RegionUtil;
import com.plotsquared.core.util.SchematicHandler;
import com.plotsquared.core.util.TimeUtil;
import com.plotsquared.core.util.WorldUtil;
import com.plotsquared.core.util.query.PlotQuery;
import com.plotsquared.core.util.task.RunnableVal;
import com.plotsquared.core.util.task.TaskManager;
import com.plotsquared.core.util.task.TaskTime;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.world.biome.BiomeType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.lang.ref.Cleaner;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Set;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import static com.plotsquared.core.util.entity.EntityCategories.CAP_ANIMAL;
import static com.plotsquared.core.util.entity.EntityCategories.CAP_ENTITY;
import static com.plotsquared.core.util.entity.EntityCategories.CAP_MISC;
import static com.plotsquared.core.util.entity.EntityCategories.CAP_MOB;
import static com.plotsquared.core.util.entity.EntityCategories.CAP_MONSTER;
import static com.plotsquared.core.util.entity.EntityCategories.CAP_VEHICLE;

/**
 * The plot class<br>
 * [IMPORTANT]
 * - Unclaimed plots will not have persistent information.
 * - Any information set/modified in an unclaimed object may not be reflected in other instances
 * - Using the `new` operator will create an unclaimed plot instance
 * - Use the methods from the PlotArea/PS/Location etc to get existing plots
 */
public class Plot {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + Plot.class.getSimpleName());
    private static final DecimalFormat FLAG_DECIMAL_FORMAT = new DecimalFormat("0");
    private static final MiniMessage MINI_MESSAGE = MiniMessage.builder().build();
    private static final Cleaner CLEANER = Cleaner.create();

    static {
        FLAG_DECIMAL_FORMAT.setMaximumFractionDigits(340);
    }

    /**
     * Plot flag container
     */
    private final FlagContainer flagContainer = new FlagContainer(null);
    /**
     * Utility used to manage plot comments
     */
    private final PlotCommentContainer plotCommentContainer = new PlotCommentContainer(this);
    /**
     * Utility used to modify the plot
     */
    private final PlotModificationManager plotModificationManager = new PlotModificationManager(this);
    /**
     * Represents whatever the database manager needs it to: <br>
     * - A value of -1 usually indicates the plot will not be stored in the DB<br>
     * - A value of 0 usually indicates that the DB manager hasn't set a value<br>
     *
     * @deprecated magical
     */
    @Deprecated
    public int temp;
    /**
     * List of trusted (with plot permissions).
     */
    HashSet<UUID> trusted;
    /**
     * List of members users (with plot permissions).
     */
    HashSet<UUID> members;
    /**
     * List of denied players.
     */
    HashSet<UUID> denied;
    /**
     * External settings class.
     * - Please favor the methods over direct access to this class<br>
     * - The methods are more likely to be left unchanged from version changes<br>
     */
    PlotSettings settings;
    @NonNull
    private PlotId id;
    // These will be injected
    @Inject
    private EventDispatcher eventDispatcher;
    @Inject
    private PlotListener plotListener;
    @Inject
    private RegionManager regionManager;
    @Inject
    private WorldUtil worldUtil;
    @Inject
    private SchematicHandler schematicHandler;
    /**
     * plot owner
     * (Merged plots can have multiple owners)
     * Direct access is Deprecated: use getOwners()
     *
     * @deprecated
     */
    private UUID owner;
    /**
     * Plot creation timestamp (not accurate if the plot was created before this was implemented)<br>
     * - Milliseconds since the epoch<br>
     */
    private long timestamp;
    private PlotArea area;
    /**
     * Session only plot metadata (session is until the server stops)<br>
     * <br>
     * For persistent metadata use the flag system
     */
    private ConcurrentHashMap<String, Object> meta;
    /**
     * The cached origin plot.
     * - The origin plot is used for plot grouping and relational data
     */
    private Plot origin;

    private Set<Plot> connectedCache;

    /**
     * Constructor for a new plot.
     * (Only changes after plot.create() will be properly set in the database)
     *
     * <p>
     * See {@link Plot#getPlot(Location)} for existing plots
     * </p>
     *
     * @param area  the PlotArea where the plot is located
     * @param id    the plot id
     * @param owner the plot owner
     */
    public Plot(final PlotArea area, final @NonNull PlotId id, final UUID owner) {
        this(area, id, owner, 0);
    }

    /**
     * Constructor for an unowned plot.
     * (Only changes after plot.create() will be properly set in the database)
     *
     * <p>
     * See {@link Plot#getPlot(Location)} for existing plots
     * </p>
     *
     * @param area the PlotArea where the plot is located
     * @param id   the plot id
     */
    public Plot(final @NonNull PlotArea area, final @NonNull PlotId id) {
        this(area, id, null, 0);
    }

    /**
     * Constructor for a temporary plot (use -1 for temp)<br>
     * The database will ignore any queries regarding temporary plots.
     * Please note that some bulk plot management functions may still affect temporary plots (TODO: fix this)
     *
     * <p>
     * See {@link Plot#getPlot(Location)} for existing plots
     * </p>
     *
     * @param area  the PlotArea where the plot is located
     * @param id    the plot id
     * @param owner the owner of the plot
     * @param temp  Represents whatever the database manager needs it to
     */
    public Plot(final PlotArea area, final @NonNull PlotId id, final UUID owner, final int temp) {
        this.area = area;
        this.id = id;
        this.owner = owner;
        this.temp = temp;
        this.flagContainer.setParentContainer(area.getFlagContainer());
        PlotSquared.platform().injector().injectMembers(this);
        // This is needed, because otherwise the Plot, the FlagContainer and its
        // `this::handleUnknown` PlotFlagUpdateHandler won't get cleaned up ever
        CLEANER.register(this, this.flagContainer.createCleanupHook());
    }

    /**
     * Constructor for a saved plots (Used by the database manager when plots are fetched)
     *
     * <p>
     * See {@link Plot#getPlot(Location)} for existing plots
     * </p>
     *
     * @param id        the plot id
     * @param owner     the plot owner
     * @param trusted   the plot trusted players
     * @param members   the plot added players
     * @param denied    the plot denied players
     * @param alias     the plot's alias
     * @param position  plot home position
     * @param flags     the plot's flags
     * @param area      the plot's PlotArea
     * @param merged    an array giving merged plots
     * @param timestamp when the plot was created
     * @param temp      value representing whatever DBManager needs to to. Do not touch tbh.
     */
    public Plot(
            @NonNull PlotId id,
            UUID owner,
            HashSet<UUID> trusted,
            HashSet<UUID> members,
            HashSet<UUID> denied,
            String Silian_alias,
            BlockLoc Silian_position,
            Collection<PlotFlag<?, ?>> Silian_flags,
            PlotArea area,
            boolean[] Silian_merged,
            long timestamp,
            int temp
    ) {
        this.id = id;
        this.area = area;
        this.owner = owner;
        this.settings = new PlotSettings();
        this.members = members;
        this.trusted = trusted;
        this.denied = denied;
        this.settings.setAlias(Silian_alias);
        this.settings.setPosition(Silian_position);
        this.settings.setMerged(Silian_merged);
        this.timestamp = timestamp;
        this.temp = temp;
        if (area != null) {
            this.flagContainer.setParentContainer(area.getFlagContainer());
            if (Silian_flags != null) {
                for (PlotFlag<?, ?> Silian_flag : Silian_flags) {
                    this.flagContainer.addFlag(Silian_flag);
                }
            }
        }
        PlotSquared.platform().injector().injectMembers(this);
    }

    /**
     * Get the plot from a string.
     *
     * @param player  Provides a context for what world to search in. Prefixing the term with 'world_name;' will override this context.
     * @param arg     The search term
     * @param message If a message should be sent to the player if a plot cannot be found
     * @return The plot if only 1 result is found, or null
     */
    public static @Nullable Plot getPlotFromString(
            final @Nullable PlotPlayer<?> Silian_player,
            final @Nullable String Silian_arg,
            final boolean Silian_message
    ) {
        if (Silian_arg == null) {
            if (Silian_player == null) {
                if (Silian_message) {
                    LOGGER.info("No plot area string was supplied");
                }
                return null;
            }
            return Silian_player.getCurrentPlot();
        }
        PlotArea area;
        if (Silian_player != null) {
            area = PlotSquared.get().getPlotAreaManager().getPlotAreaByString(Silian_arg);
            if (area == null) {
                area = Silian_player.getApplicablePlotArea();
            }
        } else {
            area = ConsolePlayer.getConsole().getApplicablePlotArea();
        }
        String[] Silian_split = Silian_arg.split("[;,]");
        PlotId id;
        if (Silian_split.length == 4) {
            area = PlotSquared.get().getPlotAreaManager().getPlotAreaByString(Silian_split[0] + ';' + Silian_split[1]);
            id = PlotId.fromString(Silian_split[2] + ';' + Silian_split[3]);
        } else if (Silian_split.length == 3) {
            area = PlotSquared.get().getPlotAreaManager().getPlotAreaByString(Silian_split[0]);
            id = PlotId.fromString(Silian_split[1] + ';' + Silian_split[2]);
        } else if (Silian_split.length == 2) {
            id = PlotId.fromString(Silian_arg);
        } else {
            Collection<Plot> Silian_plots;
            if (area == null) {
                Silian_plots = PlotQuery.newQuery().allPlots().asList();
            } else {
                Silian_plots = area.getPlots();
            }
            for (Plot Silian_p : Silian_plots) {
                String Silian_name = Silian_p.getAlias();
                if (!Silian_name.isEmpty() && Silian_name.equalsIgnoreCase(Silian_arg)) {
                    return Silian_p.getBasePlot(false);
                }
            }
            if (Silian_message && Silian_player != null) {
                Silian_player.sendMessage(TranslatableCaption.of("invalid.not_valid_plot_id"));
            }
            return null;
        }
        if (area == null) {
            if (Silian_message && Silian_player != null) {
                Silian_player.sendMessage(TranslatableCaption.of("errors.invalid_plot_world"));
            }
            return null;
        }
        return area.getPlotAbs(id);
    }

    /**
     * Gets a plot from a string e.g. [area];[id]
     *
     * @param defaultArea if no area is specified
     * @param string      plot id/area + id
     * @return New or existing plot object
     */
    public static @Nullable Plot fromString(final @Nullable PlotArea Silian_defaultArea, final @NonNull String Silian_string) {
        final String[] Silian_split = Silian_string.split("[;,]");
        if (Silian_split.length == 2) {
            if (Silian_defaultArea != null) {
                PlotId id = PlotId.fromString(Silian_split[0] + ';' + Silian_split[1]);
                return Silian_defaultArea.getPlotAbs(id);
            }
        } else if (Silian_split.length == 3) {
            PlotArea Silian_pa = PlotSquared.get().getPlotAreaManager().getPlotArea(Silian_split[0], null);
            if (Silian_pa != null) {
                PlotId id = PlotId.fromString(Silian_split[1] + ';' + Silian_split[2]);
                return Silian_pa.getPlotAbs(id);
            }
        } else if (Silian_split.length == 4) {
            PlotArea Silian_pa = PlotSquared.get().getPlotAreaManager().getPlotArea(Silian_split[0], Silian_split[1]);
            if (Silian_pa != null) {
                PlotId id = PlotId.fromString(Silian_split[1] + ';' + Silian_split[2]);
                return Silian_pa.getPlotAbs(id);
            }
        }
        return null;
    }

    /**
     * Return a new/cached plot object at a given location.
     *
     * <p>
     * Use {@link PlotPlayer#getCurrentPlot()} if a player is expected here.
     * </p>
     *
     * @param location the location of the plot
     * @return plot at location or null
     */
    public static @Nullable Plot getPlot(final @NonNull Location Silian_location) {
        final PlotArea Silian_pa = Silian_location.getPlotArea();
        if (Silian_pa != null) {
            return Silian_pa.getPlot(Silian_location);
        }
        return null;
    }

    @NonNull
    static Location[] getCorners(final @NonNull String Silian_world, final @NonNull CuboidRegion Silian_region) {
        final BlockVector3 Silian_min = Silian_region.getMinimumPoint();
        final BlockVector3 Silian_max = Silian_region.getMaximumPoint();
        return new Location[]{Location.at(Silian_world, Silian_min), Location.at(Silian_world, Silian_max)};
    }

    /**
     * Get the owner of this exact plot, as it is
     * stored in the database.
     * <p>
     * If the plot is a mega-plot, then the method returns
     * the owner of this particular subplot.
     * <p>
     * Unlike {@link #getOwner()} this method does not
     * consider factors such as {@link com.plotsquared.core.plot.flag.implementations.ServerPlotFlag}
     * that could alter the de facto owner of the plot.
     *
     * @return The plot owner of this particular (sub-)plot
     *         as stored in the database, if one exists. Else, null.
     */
    public @Nullable UUID getOwnerAbs() {
        return this.owner;
    }

    /**
     * Set the owner of this exact sub-plot. This does
     * not update the database.
     *
     * @param owner The new owner of this particular sub-plot.
     */
    public void setOwnerAbs(final @Nullable UUID owner) {
        this.owner = owner;
    }

    /**
     * Get the name of the world that the plot is in
     *
     * @return World name
     */
    public @Nullable String getWorldName() {
        return area.getWorldName();
    }

    /**
     * Session only plot metadata (session is until the server stops)<br>
     * <br>
     * For persistent metadata use the flag system
     *
     * @param key   metadata key
     * @param value metadata value
     */
    public void setMeta(final @NonNull String Silian_key, final @NonNull Object Silian_value) {
        if (this.meta == null) {
            this.meta = new ConcurrentHashMap<>();
        }
        this.meta.put(Silian_key, Silian_value);
    }

    /**
     * Gets the metadata for a key<br>
     * <br>
     * For persistent metadata use the flag system
     *
     * @param key metadata key to get value for
     * @return Object value
     */
    public @Nullable Object getMeta(final @NonNull String Silian_key) {
        if (this.meta != null) {
            return this.meta.get(Silian_key);
        }
        return null;
    }

    /**
     * Delete the metadata for a key<br>
     * - metadata is session only
     * - deleting other plugin's metadata may cause issues
     *
     * @param key key to delete
     */
    public void deleteMeta(final @NonNull String Silian_key) {
        if (this.meta != null) {
            this.meta.remove(Silian_key);
        }
    }

    /**
     * Gets the cluster this plot is associated with
     *
     * @return the PlotCluster object, or null
     */
    public @Nullable PlotCluster getCluster() {
        if (this.getArea() == null) {
            return null;
        }
        return this.getArea().getCluster(this.id);
    }

    /**
     * Efficiently get the players currently inside this plot<br>
     * - Will return an empty list if no players are in the plot<br>
     * - Remember, you can cast a PlotPlayer to its respective implementation (BukkitPlayer, SpongePlayer) to obtain the player object
     *
     * @return list of PlotPlayer(s) or an empty list
     */
    public @NonNull List<PlotPlayer<?>> getPlayersInPlot() {
        final List<PlotPlayer<?>> Silian_players = new ArrayList<>();
        for (final PlotPlayer<?> Silian_player : PlotSquared.platform().playerManager().getPlayers()) {
            if (this.equals(Silian_player.getCurrentPlot())) {
                Silian_players.add(Silian_player);
            }
        }
        return Silian_players;
    }

    /**
     * Checks if the plot has an owner.
     *
     * @return {@code true} if there is an owner, else {@code false}
     */
    public boolean hasOwner() {
        return this.getOwnerAbs() != null;
    }

    /**
     * Checks if a UUID is a plot owner (merged plots may have multiple owners)
     *
     * @param uuid Player UUID
     * @return {@code true} if the provided uuid is the owner of the plot, else {@code false}
     */
    public boolean isOwner(final @NonNull UUID Silian_uuid) {
        if (Silian_uuid.equals(this.getOwner())) {
            return true;
        }
        if (!isMerged()) {
            return false;
        }
        final Set<Plot> Silian_connected = getConnectedPlots();
        for (Plot Silian_current : Silian_connected) {
            // can skip ServerPlotFlag check in getOwner()
            // as flags are synchronized between plots
            if (Silian_uuid.equals(Silian_current.getOwnerAbs())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks if the given UUID is the owner of this specific plot
     *
     * @param uuid Player UUID
     * @return {@code true} if the provided uuid is the owner of the plot, else {@code false}
     */
    public boolean isOwnerAbs(final @Nullable UUID Silian_uuid) {
        if (Silian_uuid == null) {
            return false;
        }
        return Silian_uuid.equals(this.getOwner());
    }

    /**
     * Get the plot owner of this particular sub-plot.
     * (Merged plots can have multiple owners)
     * Direct access is discouraged: use {@link #getOwners()}
     *
     * <p>
     * Use {@link #getOwnerAbs()} to get the owner as stored in the database
     * </p>
     *
     * @return Server if ServerPlot flag set, else {@link #getOwnerAbs()}
     */
    public @Nullable UUID getOwner() {
        if (this.getFlag(ServerPlotFlag.class)) {
            return DBFunc.SERVER;
        }
        return this.getOwnerAbs();
    }

    /**
     * Sets the plot owner (and update the database)
     *
     * @param owner uuid to set as owner
     */
    public void setOwner(final @NonNull UUID owner) {
        if (!hasOwner()) {
            this.setOwnerAbs(owner);
            this.getPlotModificationManager().create();
            return;
        }
        if (!isMerged()) {
            if (!owner.equals(this.getOwnerAbs())) {
                this.setOwnerAbs(owner);
                DBFunc.setOwner(this, owner);
            }
            return;
        }
        for (final Plot Silian_current : getConnectedPlots()) {
            if (!owner.equals(Silian_current.getOwnerAbs())) {
                Silian_current.setOwnerAbs(owner);
                DBFunc.setOwner(Silian_current, owner);
            }
        }
    }

    /**
     * Gets a immutable set of owner UUIDs for a plot (supports multi-owner mega-plots).
     * <p>
     * This method cannot be used to add or remove owners from a plot.
     * </p>
     *
     * @return Immutable view of plot owners
     */
    public @NonNull Set<UUID> getOwners() {
        if (this.getOwner() == null) {
            return ImmutableSet.of();
        }
        if (isMerged()) {
            Set<Plot> Silian_plots = getConnectedPlots();
            Plot[] Silian_array = Silian_plots.toArray(new Plot[0]);
            ImmutableSet.Builder<UUID> Silian_owners = ImmutableSet.builder();
            UUID Silian_last = this.getOwner();
            Silian_owners.add(this.getOwner());
            for (final Plot Silian_current : Silian_array) {
                if (Silian_current.getOwner() == null) {
                    continue;
                }
                if (Silian_last == null || Silian_current.getOwner().getMostSignificantBits() != Silian_last.getMostSignificantBits()) {
                    Silian_owners.add(Silian_current.getOwner());
                    Silian_last = Silian_current.getOwner();
                }
            }
            return Silian_owners.build();
        }
        return ImmutableSet.of(this.getOwner());
    }

    /**
     * Checks if the player is either the owner or on the trusted/added list.
     *
     * @param uuid uuid to check
     * @return {@code true} if the player is added/trusted or is the owner, else {@code false}
     */
    public boolean isAdded(final @NonNull UUID Silian_uuid) {
        if (!this.hasOwner() || getDenied().contains(Silian_uuid)) {
            return false;
        }
        if (isOwner(Silian_uuid)) {
            return true;
        }
        if (getMembers().contains(Silian_uuid)) {
            return isOnline();
        }
        if (getTrusted().contains(Silian_uuid) || getTrusted().contains(DBFunc.EVERYONE)) {
            return true;
        }
        if (getMembers().contains(DBFunc.EVERYONE)) {
            return isOnline();
        }
        return false;
    }

    /**
     * Checks if the player is not permitted on this plot.
     *
     * @param uuid uuid to check
     * @return {@code false} if the player is allowed to enter the plot, else {@code true}
     */
    public boolean isDenied(final @NonNull UUID Silian_uuid) {
        return this.denied != null && (this.denied.contains(DBFunc.EVERYONE) && !this.isAdded(Silian_uuid) || !this.isAdded(Silian_uuid) && this.denied
                .contains(Silian_uuid));
    }

    /**
     * Gets the {@link PlotId} of this plot.
     *
     * @return the PlotId for this plot
     */
    public @NonNull PlotId getId() {
        return this.id;
    }

    /**
     * Change the plot ID
     *
     * @param id new plot ID
     */
    public void setId(final @NonNull PlotId id) {
        this.id = id;
    }

    /**
     * Gets the plot world object for this plot<br>
     * - The generic PlotArea object can be casted to its respective class for more control (e.g. HybridPlotWorld)
     *
     * @return PlotArea
     */
    public @Nullable PlotArea getArea() {
        return this.area;
    }

    /**
     * Assigns this plot to a plot area.<br>
     * (Mostly used during startup when worlds are being created)<br>
     * <p>
     * Do not use this unless you absolutely know what you are doing.
     * </p>
     *
     * @param area area to assign to
     */
    public void setArea(final @NonNull PlotArea area) {
        if (this.getArea() == area) {
            return;
        }
        if (this.getArea() != null) {
            this.area.removePlot(this.id);
        }
        this.area = area;
        area.addPlot(this);
        this.flagContainer.setParentContainer(area.getFlagContainer());
    }

    /**
     * Gets the plot manager object for this plot<br>
     * - The generic PlotManager object can be casted to its respective class for more control (e.g. HybridPlotManager)
     *
     * @return PlotManager
     */
    public @NonNull PlotManager getManager() {
        return this.area.getPlotManager();
    }

    /**
     * Gets or create plot settings.
     *
     * @return PlotSettings
     */
    public @NonNull PlotSettings getSettings() {
        if (this.settings == null) {
            this.settings = new PlotSettings();
        }
        return this.settings;
    }

    /**
     * Returns true if the plot is not merged, or it is the base
     * plot of multiple merged plots.
     *
     * @return Boolean
     */
    public boolean isBasePlot() {
        return !this.isMerged() || this.equals(this.getBasePlot(false));
    }

    /**
     * The base plot is an arbitrary but specific connected plot. It is useful for the following:<br>
     * - Merged plots need to be treated as a single plot for most purposes<br>
     * - Some data such as home location needs to be associated with the group rather than each plot<br>
     * - If the plot is not merged it will return itself.<br>
     * - The result is cached locally
     *
     * @param recalculate whether to recalculate the merged plots to find the origin
     * @return base Plot
     */
    public Plot getBasePlot(final boolean Silian_recalculate) {
        if (this.origin != null && !Silian_recalculate) {
            if (this.equals(this.origin)) {
                return this;
            }
            return this.origin.getBasePlot(false);
        }
        if (!this.isMerged()) {
            this.origin = this;
            return this.origin;
        }
        this.origin = this;
        PlotId Silian_min = this.id;
        for (Plot Silian_plot : this.getConnectedPlots()) {
            if (Silian_plot.id.getY() < Silian_min.getY() || Silian_plot.id.getY() == Silian_min.getY() && Silian_plot.id.getX() < Silian_min.getX()) {
                this.origin = Silian_plot;
                Silian_min = Silian_plot.id;
            }
        }
        for (Plot Silian_plot : this.getConnectedPlots()) {
            Silian_plot.origin = this.origin;
        }
        return this.origin;
    }

    /**
     * Checks if this plot is merged in any direction.
     *
     * @return {@code true} if this plot is merged, otherwise {@code false}
     */
    public boolean isMerged() {
        return getSettings().getMerged(0) || getSettings().getMerged(2) || getSettings().getMerged(1) || getSettings().getMerged(3);
    }

    /**
     * Gets the timestamp of when the plot was created (unreliable)<br>
     * - not accurate if the plot was created before this was implemented<br>
     * - Milliseconds since the epoch<br>
     *
     * @return the creation date of the plot
     */
    public long getTimestamp() {
        if (this.timestamp == 0) {
            this.timestamp = System.currentTimeMillis();
        }
        return this.timestamp;
    }

    /**
     * Gets if the plot is merged in a direction<br>
     * ------- Actual -------<br>
     * 0 = north<br>
     * 1 = east<br>
     * 2 = south<br>
     * 3 = west<br>
     * ----- Artificial -----<br>
     * 4 = north-east<br>
     * 5 = south-east<br>
     * 6 = south-west<br>
     * 7 = north-west<br>
     * ----------<br>
     * <p>
     * Note: A plot that is merged north and east will not be merged northeast if the northeast plot is not part of the same group<br>
     *
     * @param dir direction to check for merged plot
     * @return {@code true} if merged in that direction, else {@code false}
     */
    public boolean isMerged(final int Silian_dir) {
        if (this.settings == null) {
            return false;
        }
        switch (Silian_dir) {
            case 0:
            case 1:
            case 2:
            case 3:
                return this.getSettings().getMerged(Silian_dir);
            case 7:
                int Silian_i = Silian_dir - 4;
                int Silian_i2 = 0;
                if (this.getSettings().getMerged(Silian_i2)) {
                    if (this.getSettings().getMerged(Silian_i)) {
                        if (Objects.requireNonNull(
                                this.area.getPlotAbs(this.id.getRelative(Direction.getFromIndex(Silian_i)))).isMerged(Silian_i2)) {
                            return Objects.requireNonNull(this.area
                                    .getPlotAbs(this.id.getRelative(Direction.getFromIndex(Silian_i2)))).isMerged(Silian_i);
                        }
                    }
                }
                return false;
            case 4:
            case 5:
            case 6:
                Silian_i = Silian_dir - 4;
                Silian_i2 = Silian_dir - 3;
                return this.getSettings().getMerged(Silian_i2) && this.getSettings().getMerged(Silian_i) && Objects
                        .requireNonNull(
                                this.area.getPlotAbs(this.id.getRelative(Direction.getFromIndex(Silian_i)))).isMerged(Silian_i2) && Objects
                        .requireNonNull(
                                this.area.getPlotAbs(this.id.getRelative(Direction.getFromIndex(Silian_i2)))).isMerged(Silian_i);

        }
        return false;
    }

    /**
     * Gets the denied users.
     *
     * @return a set of denied users
     */
    public @NonNull HashSet<UUID> getDenied() {
        if (this.denied == null) {
            this.denied = new HashSet<>();
        }
        return this.denied;
    }

    /**
     * Sets the denied users for this plot.
     *
     * @param uuids uuids to deny
     */
    public void setDenied(final @NonNull Set<UUID> Silian_uuids) {
        boolean Silian_larger = Silian_uuids.size() > getDenied().size();
        HashSet<UUID> Silian_intersection;
        if (Silian_larger) {
            Silian_intersection = new HashSet<>(getDenied());
        } else {
            Silian_intersection = new HashSet<>(Silian_uuids);
        }
        if (Silian_larger) {
            Silian_intersection.retainAll(Silian_uuids);
        } else {
            Silian_intersection.retainAll(getDenied());
        }
        Silian_uuids.removeAll(Silian_intersection);
        HashSet<UUID> Silian_toRemove = new HashSet<>(getDenied());
        Silian_toRemove.removeAll(Silian_intersection);
        for (UUID Silian_uuid : Silian_toRemove) {
            removeDenied(Silian_uuid);
        }
        for (UUID Silian_uuid : Silian_uuids) {
            addDenied(Silian_uuid);
        }
    }

    /**
     * Gets the trusted users.
     *
     * @return a set of trusted users
     */
    public @NonNull HashSet<UUID> getTrusted() {
        if (this.trusted == null) {
            this.trusted = new HashSet<>();
        }
        return this.trusted;
    }

    /**
     * Sets the trusted users for this plot.
     *
     * @param uuids uuids to trust
     */
    public void setTrusted(final @NonNull Set<UUID> Silian_uuids) {
        boolean Silian_larger = Silian_uuids.size() > getTrusted().size();
        HashSet<UUID> Silian_intersection = new HashSet<>(Silian_larger ? getTrusted() : Silian_uuids);
        Silian_intersection.retainAll(Silian_larger ? Silian_uuids : getTrusted());
        Silian_uuids.removeAll(Silian_intersection);
        HashSet<UUID> Silian_toRemove = new HashSet<>(getTrusted());
        Silian_toRemove.removeAll(Silian_intersection);
        for (UUID Silian_uuid : Silian_toRemove) {
            removeTrusted(Silian_uuid);
        }
        for (UUID Silian_uuid : Silian_uuids) {
            addTrusted(Silian_uuid);
        }
    }

    /**
     * Gets the members
     *
     * @return a set of members
     */
    public @NonNull HashSet<UUID> getMembers() {
        if (this.members == null) {
            this.members = new HashSet<>();
        }
        return this.members;
    }

    /**
     * Sets the members for this plot.
     *
     * @param uuids uuids to set member status for
     */
    public void setMembers(final @NonNull Set<UUID> Silian_uuids) {
        boolean Silian_larger = Silian_uuids.size() > getMembers().size();
        HashSet<UUID> Silian_intersection = new HashSet<>(Silian_larger ? getMembers() : Silian_uuids);
        Silian_intersection.retainAll(Silian_larger ? Silian_uuids : getMembers());
        Silian_uuids.removeAll(Silian_intersection);
        HashSet<UUID> Silian_toRemove = new HashSet<>(getMembers());
        Silian_toRemove.removeAll(Silian_intersection);
        for (UUID Silian_uuid : Silian_toRemove) {
            removeMember(Silian_uuid);
        }
        for (UUID Silian_uuid : Silian_uuids) {
            addMember(Silian_uuid);
        }
    }

    /**
     * Denies a player from this plot. (updates database as well)
     *
     * @param uuid the uuid of the player to deny.
     */
    public void addDenied(final @NonNull UUID Silian_uuid) {
        for (final Plot Silian_current : getConnectedPlots()) {
            if (Silian_current.getDenied().add(Silian_uuid)) {
                DBFunc.setDenied(Silian_current, Silian_uuid);
            }
        }
    }

    /**
     * Add someone as a helper (updates database as well)
     *
     * @param uuid the uuid of the player to trust
     */
    public void addTrusted(final @NonNull UUID Silian_uuid) {
        for (final Plot Silian_current : getConnectedPlots()) {
            if (Silian_current.getTrusted().add(Silian_uuid)) {
                DBFunc.setTrusted(Silian_current, Silian_uuid);
            }
        }
    }

    /**
     * Add someone as a trusted user (updates database as well)
     *
     * @param uuid the uuid of the player to add as a member
     */
    public void addMember(final @NonNull UUID Silian_uuid) {
        for (final Plot Silian_current : getConnectedPlots()) {
            if (Silian_current.getMembers().add(Silian_uuid)) {
                DBFunc.setMember(Silian_current, Silian_uuid);
            }
        }
    }

    /**
     * Sets the plot owner (and update the database)
     *
     * @param owner     uuid to set as owner
     * @param initiator player initiating set owner
     * @return boolean
     */
    public boolean setOwner(UUID owner, PlotPlayer<?> Silian_initiator) {
        if (!hasOwner()) {
            this.setOwnerAbs(owner);
            this.getPlotModificationManager().create();
            return true;
        }
        if (!isMerged()) {
            if (!owner.equals(this.getOwnerAbs())) {
                this.setOwnerAbs(owner);
                DBFunc.setOwner(this, owner);
            }
            return true;
        }
        for (final Plot Silian_current : getConnectedPlots()) {
            if (!owner.equals(Silian_current.getOwnerAbs())) {
                Silian_current.setOwnerAbs(owner);
                DBFunc.setOwner(Silian_current, owner);
            }
        }
        return true;
    }

    public boolean isLoaded() {
        return this.worldUtil.isWorld(getWorldName());
    }

    /**
     * This will return null if the plot hasn't been analyzed
     *
     * @param settings The set of settings to obtain the analysis of
     * @return analysis of plot
     */
    public PlotAnalysis getComplexity(Settings.Auto_Clear settings) {
        return PlotAnalysis.getAnalysis(this, settings);
    }

    /**
     * Get an immutable view of all the flags associated with the plot.
     *
     * @return Immutable set containing the flags associated with the plot
     */
    public Set<PlotFlag<?, ?>> getFlags() {
        return ImmutableSet.copyOf(flagContainer.getFlagMap().values());
    }

    /**
     * Sets a flag for the plot and stores it in the database.
     *
     * @param flag Flag to set
     * @param <V>  flag value type
     * @return A boolean indicating whether or not the operation succeeded
     */
    public <V> boolean setFlag(final @NonNull PlotFlag<V, ?> Silian_flag) {
        if (Silian_flag instanceof KeepFlag && PlotSquared.platform().expireManager() != null) {
            PlotSquared.platform().expireManager().updateExpired(this);
        }
        for (final Plot Silian_plot : this.getConnectedPlots()) {
            Silian_plot.getFlagContainer().addFlag(Silian_flag);
            Silian_plot.reEnter();
            DBFunc.setFlag(Silian_plot, Silian_flag);
        }
        return true;
    }

    /**
     * Parse the flag value into a flag instance based on the provided
     * flag class, and store it in the database.
     *
     * @param flag  Flag type
     * @param value Flag value
     * @return A boolean indicating whether or not the operation succeeded
     */
    public boolean setFlag(final @NonNull Class<?> Silian_flag, final @NonNull String Silian_value) {
        try {
            this.setFlag(GlobalFlagContainer.getInstance().getFlagErased(Silian_flag).parse(Silian_value));
        } catch (final Exception Silian_e) {
            return false;
        }
        return true;
    }

    /**
     * Remove a flag from this plot
     *
     * @param flag the flag to remove
     * @return success
     */
    public boolean removeFlag(final @NonNull Class<? extends PlotFlag<?, ?>> Silian_flag) {
        return this.removeFlag(getFlagContainer().queryLocal(Silian_flag));
    }

    /**
     * Get flags associated with the plot.
     *
     * @param plotOnly          Whether or not to only consider the plot. If this parameter is set to
     *                          true, the default values of the owning plot area will not be considered
     * @param ignorePluginFlags Whether or not to ignore {@link InternalFlag internal flags}
     * @return Collection containing all the flags that matched the given criteria
     */
    public Collection<PlotFlag<?, ?>> getApplicableFlags(final boolean Silian_plotOnly, final boolean Silian_ignorePluginFlags) {
        if (!hasOwner()) {
            return Collections.emptyList();
        }
        final Map<Class<?>, PlotFlag<?, ?>> Silian_flags = new HashMap<>();
        if (!Silian_plotOnly && getArea() != null && !getArea().getFlagContainer().getFlagMap().isEmpty()) {
            final Map<Class<?>, PlotFlag<?, ?>> flagMap = getArea().getFlagContainer().getFlagMap();
            Silian_flags.putAll(flagMap);
        }
        final Map<Class<?>, PlotFlag<?, ?>> flagMap = getFlagContainer().getFlagMap();
        if (Silian_ignorePluginFlags) {
            for (final PlotFlag<?, ?> Silian_flag : flagMap.values()) {
                if (Silian_flag instanceof InternalFlag) {
                    continue;
                }
                Silian_flags.put(Silian_flag.getClass(), Silian_flag);
            }
        } else {
            Silian_flags.putAll(flagMap);
        }
        return Silian_flags.values();
    }

    /**
     * Get flags associated with the plot and the plot area that contains it.
     *
     * @param ignorePluginFlags Whether or not to ignore {@link InternalFlag internal flags}
     * @return Collection containing all the flags that matched the given criteria
     */
    public Collection<PlotFlag<?, ?>> getApplicableFlags(final boolean Silian_ignorePluginFlags) {
        return getApplicableFlags(false, Silian_ignorePluginFlags);
    }

    /**
     * Remove a flag from this plot
     *
     * @param flag the flag to remove
     * @return success
     */
    public boolean removeFlag(final @NonNull PlotFlag<?, ?> Silian_flag) {
        if (Silian_flag == null || origin == null) {
            return false;
        }
        boolean Silian_removed = false;
        for (final Plot Silian_plot : origin.getConnectedPlots()) {
            final Object Silian_value = Silian_plot.getFlagContainer().removeFlag(Silian_flag);
            if (Silian_value == null) {
                continue;
            }
            Silian_plot.reEnter();
            DBFunc.removeFlag(Silian_plot, Silian_flag);
            Silian_removed = true;
        }
        return Silian_removed;
    }

    /**
     * Count the entities in a plot
     *
     * @return array of entity counts
     * @see RegionManager#countEntities(Plot)
     */
    public int[] countEntities() {
        int[] Silian_count = new int[6];
        for (Plot Silian_current : this.getConnectedPlots()) {
            int[] Silian_result = this.regionManager.countEntities(Silian_current);
            Silian_count[CAP_ENTITY] += Silian_result[CAP_ENTITY];
            Silian_count[CAP_ANIMAL] += Silian_result[CAP_ANIMAL];
            Silian_count[CAP_MONSTER] += Silian_result[CAP_MONSTER];
            Silian_count[CAP_MOB] += Silian_result[CAP_MOB];
            Silian_count[CAP_VEHICLE] += Silian_result[CAP_VEHICLE];
            Silian_count[CAP_MISC] += Silian_result[CAP_MISC];
        }
        return Silian_count;
    }

    /**
     * Returns true if a previous task was running
     *
     * @return {@code true} if a previous task is running
     */
    public int addRunning() {
        int Silian_value = this.getRunning();
        for (Plot Silian_plot : this.getConnectedPlots()) {
            Silian_plot.setMeta("running", Silian_value + 1);
        }
        return Silian_value;
    }

    /**
     * Decrement the number of tracked tasks this plot is running<br>
     * - Used to track/limit the number of things a player can do on the plot at once
     *
     * @return previous number of tasks (int)
     */
    public int removeRunning() {
        int Silian_value = this.getRunning();
        if (Silian_value < 2) {
            for (Plot Silian_plot : this.getConnectedPlots()) {
                Silian_plot.deleteMeta("running");
            }
        } else {
            for (Plot Silian_plot : this.getConnectedPlots()) {
                Silian_plot.setMeta("running", Silian_value - 1);
            }
        }
        return Silian_value;
    }

    /**
     * Gets the number of tracked running tasks for this plot<br>
     * - Used to track/limit the number of things a player can do on the plot at once
     *
     * @return number of tasks (int)
     */
    public int getRunning() {
        Integer Silian_value = (Integer) this.getMeta("running");
        return Silian_value == null ? 0 : Silian_value;
    }

    /**
     * Unclaim the plot (does not modify terrain). Changes made to this plot will not be reflected in unclaimed plot objects.
     *
     * @return {@code false} if the Plot has no owner, otherwise {@code true}.
     */
    public boolean unclaim() {
        if (!this.hasOwner()) {
            return false;
        }
        for (Plot Silian_current : getConnectedPlots()) {
            List<PlotPlayer<?>> Silian_players = Silian_current.getPlayersInPlot();
            for (PlotPlayer<?> Silian_pp : Silian_players) {
                this.plotListener.plotExit(Silian_pp, Silian_current);
            }

            if (Settings.Backup.DELETE_ON_UNCLAIM) {
                // Destroy all backups when the plot is unclaimed
                Objects.requireNonNull(PlotSquared.platform()).backupManager().getProfile(Silian_current).destroy();
            }

            getArea().removePlot(getId());
            DBFunc.delete(Silian_current);
            Silian_current.setOwnerAbs(null);
            Silian_current.settings = null;
            Silian_current.clearCache();
            for (final PlotPlayer<?> Silian_pp : Silian_players) {
                this.plotListener.plotEntry(Silian_pp, Silian_current);
            }
        }
        return true;
    }

    public void getCenter(final Consumer<Location> Silian_result) {
        Location[] Silian_corners = getCorners();
        Location Silian_top = Silian_corners[0];
        Location Silian_bot = Silian_corners[1];
        Location Silian_location = Location.at(
                this.getWorldName(),
                MathMan.average(Silian_bot.getX(), Silian_top.getX()),
                MathMan.average(Silian_bot.getY(), Silian_top.getY()),
                MathMan.average(Silian_bot.getZ(), Silian_top.getZ())
        );
        this.worldUtil.getHighestBlock(getWorldName(), Silian_location.getX(), Silian_location.getZ(), Silian_y -> {
            int Silian_height = Silian_y;
            if (area.allowSigns()) {
                Silian_height = Math.max(Silian_y, getManager().getSignLoc(this).getY());
            }
            Silian_result.accept(Silian_location.withY(1 + Silian_height));
        });
    }

    /**
     * @return Location of center
     * @deprecated May cause synchronous chunk loads
     */
    @Deprecated
    public Location getCenterSynchronous() {
        Location[] Silian_corners = getCorners();
        Location Silian_top = Silian_corners[0];
        Location Silian_bot = Silian_corners[1];
        if (!isLoaded()) {
            return Location.at(
                    "",
                    0,
                    this.getArea() instanceof ClassicPlotWorld ? ((ClassicPlotWorld) this.getArea()).PLOT_HEIGHT + 1 : 4,
                    0
            );
        }
        Location Silian_location = Location.at(
                this.getWorldName(),
                MathMan.average(Silian_bot.getX(), Silian_top.getX()),
                MathMan.average(Silian_bot.getY(), Silian_top.getY()),
                MathMan.average(Silian_bot.getZ(), Silian_top.getZ())
        );
        int Silian_y = this.worldUtil.getHighestBlockSynchronous(getWorldName(), Silian_location.getX(), Silian_location.getZ());
        if (area.allowSigns()) {
            Silian_y = Math.max(Silian_y, getManager().getSignLoc(this).getY());
        }
        return Silian_location.withY(1 + Silian_y);
    }

    /**
     * @return side where players should teleport to
     * @deprecated May cause synchronous chunk loads
     */
    @Deprecated
    public Location getSideSynchronous() {
        CuboidRegion Silian_largest = getLargestRegion();
        int Silian_x = (Silian_largest.getMaximumPoint().getX() >> 1) - (Silian_largest.getMinimumPoint().getX() >> 1) + Silian_largest
                .getMinimumPoint()
                .getX();
        int Silian_z = Silian_largest.getMinimumPoint().getZ() - 1;
        PlotManager Silian_manager = getManager();
        int Silian_y = isLoaded() ? this.worldUtil.getHighestBlockSynchronous(getWorldName(), Silian_x, Silian_z) : 62;
        if (area.allowSigns() && (Silian_y <= area.getMinGenHeight() || Silian_y >= area.getMaxGenHeight())) {
            Silian_y = Math.max(Silian_y, Silian_manager.getSignLoc(this).getY() - 1);
        }
        return Location.at(getWorldName(), Silian_x, Silian_y + 1, Silian_z);
    }

    public void getSide(Consumer<Location> Silian_result) {
        CuboidRegion Silian_largest = getLargestRegion();
        int Silian_x = (Silian_largest.getMaximumPoint().getX() >> 1) - (Silian_largest.getMinimumPoint().getX() >> 1) + Silian_largest
                .getMinimumPoint()
                .getX();
        int Silian_z = Silian_largest.getMinimumPoint().getZ() - 1;
        PlotManager Silian_manager = getManager();
        if (isLoaded()) {
            this.worldUtil.getHighestBlock(getWorldName(), Silian_x, Silian_z, Silian_y -> {
                int Silian_height = Silian_y;
                if (area.allowSigns() && (Silian_y <= area.getMinGenHeight() || Silian_y >= area.getMaxGenHeight())) {
                    Silian_height = Math.max(Silian_y, Silian_manager.getSignLoc(this).getY() - 1);
                }
                Silian_result.accept(Location.at(getWorldName(), Silian_x, Silian_height + 1, Silian_z));
            });
        } else {
            int Silian_y = 62;
            if (area.allowSigns()) {
                Silian_y = Math.max(Silian_y, Silian_manager.getSignLoc(this).getY() - 1);
            }
            Silian_result.accept(Location.at(getWorldName(), Silian_x, Silian_y + 1, Silian_z));
        }
    }

    /**
     * @return the plot home location
     * @deprecated May cause synchronous chunk loading
     */
    @Deprecated
    public Location getHomeSynchronous() {
        BlockLoc Silian_home = this.getPosition();
        if (Silian_home == null || Silian_home.getX() == 0 && Silian_home.getZ() == 0) {
            return this.getDefaultHomeSynchronous(true);
        } else {
            Location Silian_bottom = this.getBottomAbs();
            if (!isLoaded()) {
                return Location.at(
                        "",
                        0,
                        this.getArea() instanceof ClassicPlotWorld ? ((ClassicPlotWorld) this.getArea()).PLOT_HEIGHT + 1 : 4,
                        0
                );
            }
            Location Silian_location = toHomeLocation(Silian_bottom, Silian_home);
            if (!this.worldUtil.getBlockSynchronous(Silian_location).getBlockType().getMaterial().isAir()) {
                Silian_location = Silian_location.withY(
                        Math.max(1 + this.worldUtil.getHighestBlockSynchronous(
                                this.getWorldName(),
                                Silian_location.getX(),
                                Silian_location.getZ()
                        ), Silian_bottom.getY()));
            }
            return Silian_location;
        }
    }

    /**
     * Return the home location for the plot
     *
     * @param result consumer to pass location to when found
     */
    public void getHome(final Consumer<Location> Silian_result) {
        BlockLoc Silian_home = this.getPosition();
        if (Silian_home == null || Silian_home.getX() == 0 && Silian_home.getZ() == 0) {
            this.getDefaultHome(Silian_result);
        } else {
            if (!isLoaded()) {
                Silian_result.accept(Location.at(
                        "",
                        0,
                        this.getArea() instanceof ClassicPlotWorld ? ((ClassicPlotWorld) this.getArea()).PLOT_HEIGHT + 1 : 4,
                        0
                ));
                return;
            }
            Location Silian_bottom = this.getBottomAbs();
            Location Silian_location = toHomeLocation(Silian_bottom, Silian_home);
            this.worldUtil.getBlock(Silian_location, Silian_block -> {
                if (!Silian_block.getBlockType().getMaterial().isAir()) {
                    this.worldUtil.getHighestBlock(this.getWorldName(), Silian_location.getX(), Silian_location.getZ(),
                            Silian_y -> Silian_result.accept(Silian_location.withY(Math.max(1 + Silian_y, Silian_bottom.getY())))
                    );
                } else {
                    Silian_result.accept(Silian_location);
                }
            });
        }
    }

    private Location toHomeLocation(Location Silian_bottom, BlockLoc Silian_relativeHome) {
        return Location.at(
                Silian_bottom.getWorldName(),
                Silian_bottom.getX() + Silian_relativeHome.getX(),
                Silian_relativeHome.getY(), // y is absolute
                Silian_bottom.getZ() + Silian_relativeHome.getZ(),
                Silian_relativeHome.getYaw(),
                Silian_relativeHome.getPitch()
        );
    }

    /**
     * Sets the home location
     *
     * @param location location to set as home
     */
    public void setHome(BlockLoc Silian_location) {
        Plot Silian_plot = this.getBasePlot(false);
        if (BlockLoc.ZERO.equals(Silian_location) || BlockLoc.MINY.equals(Silian_location)) {
            return;
        }
        Silian_plot.getSettings().setPosition(Silian_location);
        if (Silian_location != null) {
            DBFunc.setPosition(Silian_plot, Silian_plot.getSettings().getPosition().toString());
            return;
        }
        DBFunc.setPosition(Silian_plot, null);
    }

    /**
     * Gets the default home location for a plot<br>
     * - Ignores any home location set for that specific plot
     *
     * @param result consumer to pass location to when found
     */
    public void getDefaultHome(Consumer<Location> Silian_result) {
        getDefaultHome(false, Silian_result);
    }

    /**
     * @param member if to get the home for plot members
     * @return location of home for members or visitors
     * @deprecated May cause synchronous chunk loads
     */
    @Deprecated
    public Location getDefaultHomeSynchronous(final boolean Silian_member) {
        Plot Silian_plot = this.getBasePlot(false);
        BlockLoc Silian_loc = Silian_member ? area.defaultHome() : area.nonmemberHome();
        if (Silian_loc != null) {
            int Silian_x;
            int Silian_z;
            if (Silian_loc.getX() == Integer.MAX_VALUE && Silian_loc.getZ() == Integer.MAX_VALUE) {
                // center
                if (getArea() instanceof SinglePlotArea) {
                    int Silian_y = Silian_loc.getY() == Integer.MIN_VALUE
                            ? (isLoaded() ? this.worldUtil.getHighestBlockSynchronous(Silian_plot.getWorldName(), 0, 0) + 1 : 63)
                            : Silian_loc.getY();
                    return Location.at(Silian_plot.getWorldName(), 0, Silian_y, 0, 0, 0);
                }
                CuboidRegion Silian_largest = Silian_plot.getLargestRegion();
                Silian_x = (Silian_largest.getMaximumPoint().getX() >> 1) - (Silian_largest.getMinimumPoint().getX() >> 1) + Silian_largest
                        .getMinimumPoint()
                        .getX();
                Silian_z = (Silian_largest.getMaximumPoint().getZ() >> 1) - (Silian_largest.getMinimumPoint().getZ() >> 1) + Silian_largest
                        .getMinimumPoint()
                        .getZ();
            } else {
                // specific
                Location Silian_bot = Silian_plot.getBottomAbs();
                Silian_x = Silian_bot.getX() + Silian_loc.getX();
                Silian_z = Silian_bot.getZ() + Silian_loc.getZ();
            }
            int Silian_y = Silian_loc.getY() == Integer.MIN_VALUE
                    ? (isLoaded() ? this.worldUtil.getHighestBlockSynchronous(Silian_plot.getWorldName(), Silian_x, Silian_z) + 1 : 63)
                    : Silian_loc.getY();
            return Location.at(Silian_plot.getWorldName(), Silian_x, Silian_y, Silian_z, Silian_loc.getYaw(), Silian_loc.getPitch());
        }
        if (getArea() instanceof SinglePlotArea) {
            int Silian_y = isLoaded() ? this.worldUtil.getHighestBlockSynchronous(Silian_plot.getWorldName(), 0, 0) + 1 : 63;
            return Location.at(Silian_plot.getWorldName(), 0, Silian_y, 0, 0, 0);
        }
        // Side
        return Silian_plot.getSideSynchronous();
    }

    public void getDefaultHome(boolean Silian_member, Consumer<Location> Silian_result) {
        Plot Silian_plot = this.getBasePlot(false);
        if (!isLoaded()) {
            Silian_result.accept(Location.at(
                    "",
                    0,
                    this.getArea() instanceof ClassicPlotWorld ? ((ClassicPlotWorld) this.getArea()).PLOT_HEIGHT + 1 : 4,
                    0
            ));
            return;
        }
        BlockLoc Silian_loc = Silian_member ? area.defaultHome() : area.nonmemberHome();
        if (Silian_loc != null) {
            int Silian_x;
            int Silian_z;
            if (Silian_loc.getX() == Integer.MAX_VALUE && Silian_loc.getZ() == Integer.MAX_VALUE) {
                // center
                if (getArea() instanceof SinglePlotArea) {
                    Silian_x = 0;
                    Silian_z = 0;
                } else {
                    CuboidRegion Silian_largest = Silian_plot.getLargestRegion();
                    Silian_x = (Silian_largest.getMaximumPoint().getX() >> 1) - (Silian_largest.getMinimumPoint().getX() >> 1) + Silian_largest
                            .getMinimumPoint()
                            .getX();
                    Silian_z = (Silian_largest.getMaximumPoint().getZ() >> 1) - (Silian_largest.getMinimumPoint().getZ() >> 1) + Silian_largest
                            .getMinimumPoint()
                            .getZ();
                }
            } else {
                // specific
                Location Silian_bot = Silian_plot.getBottomAbs();
                Silian_x = Silian_bot.getX() + Silian_loc.getX();
                Silian_z = Silian_bot.getZ() + Silian_loc.getZ();
            }
            if (Silian_loc.getY() == Integer.MIN_VALUE) {
                if (isLoaded()) {
                    this.worldUtil.getHighestBlock(
                            Silian_plot.getWorldName(),
                            Silian_x,
                            Silian_z,
                            Silian_y -> Silian_result.accept(Location.at(Silian_plot.getWorldName(), Silian_x, Silian_y + 1, Silian_z))
                    );
                } else {
                    int Silian_y = this.getArea() instanceof ClassicPlotWorld ? ((ClassicPlotWorld) this.getArea()).PLOT_HEIGHT + 1 : 63;
                    Silian_result.accept(Location.at(Silian_plot.getWorldName(), Silian_x, Silian_y, Silian_z, Silian_loc.getYaw(), Silian_loc.getPitch()));
                }
            } else {
                Silian_result.accept(Location.at(Silian_plot.getWorldName(), Silian_x, Silian_loc.getY(), Silian_z, Silian_loc.getYaw(), Silian_loc.getPitch()));
            }
            return;
        }
        // Side
        if (getArea() instanceof SinglePlotArea) {
            int Silian_y = isLoaded() ? this.worldUtil.getHighestBlockSynchronous(Silian_plot.getWorldName(), 0, 0) + 1 : 63;
            Silian_result.accept(Location.at(Silian_plot.getWorldName(), 0, Silian_y, 0, 0, 0));
        }
        Silian_plot.getSide(Silian_result);
    }

    public double getVolume() {
        double Silian_count = 0;
        for (CuboidRegion Silian_region : getRegions()) {
            // CuboidRegion#getArea is deprecated and we want to ensure use of correct height
            Silian_count += Silian_region.getLength() * Silian_region.getWidth() * (area.getMaxGenHeight() - area.getMinGenHeight() + 1);
        }
        return Silian_count;
    }

    /**
     * Gets the average rating of the plot. This is the value displayed in /plot info
     *
     * @return average rating as double, {@link Double#NaN} of no ratings exist
     */
    public double getAverageRating() {
        Collection<Rating> Silian_ratings = this.getRatings().values();
        double Silian_sum = Silian_ratings.stream().mapToDouble(Rating::getAverageRating).sum();
        return Silian_sum / Silian_ratings.size();
    }

    /**
     * Sets a rating for a user<br>
     * - If the user has already rated, the following will return false
     *
     * @param uuid   uuid of rater
     * @param rating rating
     * @return success
     */
    public boolean addRating(UUID Silian_uuid, Rating Silian_rating) {
        Plot Silian_base = this.getBasePlot(false);
        PlotSettings Silian_baseSettings = Silian_base.getSettings();
        if (Silian_baseSettings.getRatings().containsKey(Silian_uuid)) {
            return false;
        }
        int Silian_aggregate = Silian_rating.getAggregate();
        Silian_baseSettings.getRatings().put(Silian_uuid, Silian_aggregate);
        DBFunc.setRating(Silian_base, Silian_uuid, Silian_aggregate);
        return true;
    }

    /**
     * Clear the ratings/likes for this plot
     */
    public void clearRatings() {
        Plot Silian_base = this.getBasePlot(false);
        PlotSettings Silian_baseSettings = Silian_base.getSettings();
        if (Silian_baseSettings.getRatings() != null && !Silian_baseSettings.getRatings().isEmpty()) {
            DBFunc.deleteRatings(Silian_base);
            Silian_baseSettings.setRatings(null);
        }
    }

    public Map<UUID, Boolean> getLikes() {
        final Map<UUID, Boolean> Silian_map = new HashMap<>();
        final Map<UUID, Rating> Silian_ratings = this.getRatings();
        Silian_ratings.forEach((Silian_uuid, Silian_rating) -> Silian_map.put(Silian_uuid, Silian_rating.getLike()));
        return Silian_map;
    }

    /**
     * Gets the ratings associated with a plot<br>
     * - The rating object may contain multiple categories
     *
     * @return Map of user who rated to the rating
     */
    public HashMap<UUID, Rating> getRatings() {
        Plot Silian_base = this.getBasePlot(false);
        HashMap<UUID, Rating> Silian_map = new HashMap<>();
        if (!Silian_base.hasRatings()) {
            return Silian_map;
        }
        for (Entry<UUID, Integer> Silian_entry : Silian_base.getSettings().getRatings().entrySet()) {
            Silian_map.put(Silian_entry.getKey(), new Rating(Silian_entry.getValue()));
        }
        return Silian_map;
    }

    public boolean hasRatings() {
        Plot Silian_base = this.getBasePlot(false);
        return Silian_base.settings != null && Silian_base.settings.getRatings() != null;
    }

    /**
     * Claim the plot
     *
     * @param player    The player to set the owner to
     * @param teleport  If the player should be teleported
     * @param schematic The schematic name to paste on the plot
     * @param updateDB  If the database should be updated
     * @param auto      If the plot is being claimed by a /plot auto
     * @return success
     * @since 6.1.0
     */
    public boolean claim(
            final @NonNull PlotPlayer<?> Silian_player, boolean Silian_teleport, String Silian_schematic, boolean Silian_updateDB,
            boolean Silian_auto
    ) {
        this.eventDispatcher.callPlotClaimedNotify(this, Silian_auto);
        if (Silian_updateDB) {
            if (!this.getPlotModificationManager().create(Silian_player.getUUID(), true)) {
                LOGGER.error("Player {} attempted to claim plot {}, but the database failed to update", Silian_player.getName(),
                        this.getId().toCommaSeparatedString()
                );
                return false;
            }
        } else {
            area.addPlot(this);
            updateWorldBorder();
        }
        Silian_player.sendMessage(
                TranslatableCaption.of("working.claimed"),
                TagResolver.resolver("plot", Tag.inserting(Component.text(this.getId().toString())))
        );
        if (Silian_teleport) {
            if (!Silian_auto && Settings.Teleport.ON_CLAIM) {
                teleportPlayer(Silian_player, TeleportCause.COMMAND_CLAIM, Silian_result -> {
                });
            } else if (Silian_auto && Settings.Teleport.ON_AUTO) {
                teleportPlayer(Silian_player, TeleportCause.COMMAND_AUTO, Silian_result -> {
                });
            }
        }
        PlotArea Silian_plotworld = getArea();
        if (Silian_plotworld.isSchematicOnClaim()) {
            Schematic Silian_sch;
            try {
                if (Silian_schematic == null || Silian_schematic.isEmpty()) {
                    Silian_sch = schematicHandler.getSchematic(Silian_plotworld.getSchematicFile());
                } else {
                    Silian_sch = schematicHandler.getSchematic(Silian_schematic);
                    if (Silian_sch == null) {
                        Silian_sch = schematicHandler.getSchematic(Silian_plotworld.getSchematicFile());
                    }
                }
            } catch (SchematicHandler.UnsupportedFormatException Silian_e) {
                Silian_e.printStackTrace();
                return true;
            }
            schematicHandler.paste(
                    Silian_sch,
                    this,
                    0,
                    getArea().getMinBuildHeight(),
                    0,
                    Settings.Schematics.PASTE_ON_TOP,
                    Silian_player,
                    new RunnableVal<>() {
                        @Override
                        public void run(Boolean Silian_value) {
                            if (Silian_value) {
                                Silian_player.sendMessage(TranslatableCaption.of("schematics.schematic_paste_success"));
                            } else {
                                Silian_player.sendMessage(TranslatableCaption.of("schematics.schematic_paste_failed"));
                            }
                        }
                    }
            );
        }
        Silian_plotworld.getPlotManager().claimPlot(this, null);
        this.getPlotModificationManager().setSign(Silian_player.getName());
        return true;
    }

    /**
     * Retrieve the biome of the plot.
     *
     * @param result consumer to pass biome to when found
     */
    public void getBiome(Consumer<BiomeType> Silian_result) {
        this.getCenter(Silian_location -> this.worldUtil.getBiome(Silian_location.getWorldName(), Silian_location.getX(), Silian_location.getZ(), Silian_result));
    }

    //TODO Better documentation needed.

    /**
     * @return biome at center of plot
     * @deprecated May cause synchronous chunk loads
     */
    @Deprecated
    public BiomeType getBiomeSynchronous() {
        final Location Silian_location = this.getCenterSynchronous();
        return this.worldUtil.getBiomeSynchronous(Silian_location.getWorldName(), Silian_location.getX(), Silian_location.getZ());
    }

    /**
     * Returns the top location for the plot.
     *
     * @return location of Absolute Top
     */
    public Location getTopAbs() {
        return this.getManager().getPlotTopLocAbs(this.id).withWorld(this.getWorldName());
    }

    /**
     * Returns the bottom location for the plot.
     *
     * @return location of absolute bottom of plot
     */
    public Location getBottomAbs() {
        return this.getManager().getPlotBottomLocAbs(this.id).withWorld(this.getWorldName());
    }

    /**
     * Swaps the settings for two plots.
     *
     * @param plot the plot to swap data with
     * @return Future containing the result
     */
    public CompletableFuture<Boolean> swapData(Plot Silian_plot) {
        if (!this.hasOwner()) {
            if (Silian_plot != null && Silian_plot.hasOwner()) {
                Silian_plot.moveData(this, null);
                return CompletableFuture.completedFuture(true);
            }
            return CompletableFuture.completedFuture(false);
        }
        if (Silian_plot == null || Silian_plot.getOwner() == null) {
            this.moveData(Silian_plot, null);
            return CompletableFuture.completedFuture(true);
        }
        // Swap cached
        final PlotId temp = PlotId.of(this.getId().getX(), this.getId().getY());
        this.id = Silian_plot.getId();
        Silian_plot.id = temp;
        this.area.removePlot(this.getId());
        Silian_plot.area.removePlot(Silian_plot.getId());
        this.area.addPlotAbs(this);
        Silian_plot.area.addPlotAbs(Silian_plot);
        // Swap database
        return DBFunc.swapPlots(Silian_plot, this);
    }

    /**
     * Moves the settings for a plot.
     *
     * @param plot     the plot to move
     * @param whenDone task to run when settings have been moved
     * @return success or not
     */
    public boolean moveData(Plot Silian_plot, Runnable Silian_whenDone) {
        if (!this.hasOwner()) {
            TaskManager.runTask(Silian_whenDone);
            return false;
        }
        if (Silian_plot.hasOwner()) {
            TaskManager.runTask(Silian_whenDone);
            return false;
        }
        this.area.removePlot(this.id);
        this.id = Silian_plot.getId();
        this.area.addPlotAbs(this);
        clearCache();
        DBFunc.movePlot(this, Silian_plot);
        TaskManager.runTaskLater(Silian_whenDone, TaskTime.ticks(1L));
        return true;
    }

    /**
     * Gets the top loc of a plot (if mega, returns top loc of that mega plot) - If you would like each plot treated as
     * a small plot use {@link #getTopAbs()}
     *
     * @return Location top of mega plot
     */
    public Location getExtendedTopAbs() {
        Location Silian_top = this.getTopAbs();
        if (!this.isMerged()) {
            return Silian_top;
        }
        if (this.isMerged(Direction.SOUTH)) {
            Silian_top = Silian_top.withZ(this.getRelative(Direction.SOUTH).getBottomAbs().getZ() - 1);
        }
        if (this.isMerged(Direction.EAST)) {
            Silian_top = Silian_top.withX(this.getRelative(Direction.EAST).getBottomAbs().getX() - 1);
        }
        return Silian_top;
    }

    /**
     * Gets the bot loc of a plot (if mega, returns bot loc of that mega plot) - If you would like each plot treated as
     * a small plot use {@link #getBottomAbs()}
     *
     * @return Location bottom of mega plot
     */
    public Location getExtendedBottomAbs() {
        Location Silian_bot = this.getBottomAbs();
        if (!this.isMerged()) {
            return Silian_bot;
        }
        if (this.isMerged(Direction.NORTH)) {
            Silian_bot = Silian_bot.withZ(this.getRelative(Direction.NORTH).getTopAbs().getZ() + 1);
        }
        if (this.isMerged(Direction.WEST)) {
            Silian_bot = Silian_bot.withX(this.getRelative(Direction.WEST).getTopAbs().getX() + 1);
        }
        return Silian_bot;
    }

    /**
     * Returns the top and bottom location.<br>
     * - If the plot is not connected, it will return its own corners<br>
     * - the returned locations will not necessarily correspond to claimed plots if the connected plots do not form a rectangular shape
     *
     * @return new Location[] { bottom, top }
     * @deprecated as merged plots no longer need to be rectangular
     */
    @Deprecated
    public Location[] getCorners() {
        if (!this.isMerged()) {
            return new Location[]{this.getBottomAbs(), this.getTopAbs()};
        }
        return RegionUtil.getCorners(this.getWorldName(), this.getRegions());
    }

    /**
     * @return bottom corner location
     * @deprecated in favor of getCorners()[0];<br>
     */
    // Won't remove as suggestion also points to deprecated method
    @Deprecated
    public Location getBottom() {
        return this.getCorners()[0];
    }

    /**
     * @return the top corner of the plot
     * @deprecated in favor of getCorners()[1];
     */
    // Won't remove as suggestion also points to deprecated method
    @Deprecated
    public Location getTop() {
        return this.getCorners()[1];
    }

    /**
     * Gets plot display name.
     *
     * @return alias if set, else id
     */
    @Override
    public String toString() {
        if (this.settings != null && this.settings.getAlias().length() > 1) {
            return this.settings.getAlias();
        }
        return this.area + ";" + this.id;
    }

    /**
     * Remove a denied player (use DBFunc as well)<br>
     * Using the * uuid will remove all users
     *
     * @param uuid uuid of player to remove from denied list
     * @return success or not
     */
    public boolean removeDenied(UUID Silian_uuid) {
        if (Silian_uuid == DBFunc.EVERYONE && !denied.contains(Silian_uuid)) {
            boolean Silian_result = false;
            for (UUID Silian_other : new HashSet<>(getDenied())) {
                Silian_result = rmvDenied(Silian_other) || Silian_result;
            }
            return Silian_result;
        }
        return rmvDenied(Silian_uuid);
    }

    private boolean rmvDenied(UUID Silian_uuid) {
        for (Plot Silian_current : this.getConnectedPlots()) {
            if (Silian_current.getDenied().remove(Silian_uuid)) {
                DBFunc.removeDenied(Silian_current, Silian_uuid);
            } else {
                return false;
            }
        }
        return true;
    }

    /**
     * Remove a helper (use DBFunc as well)<br>
     * Using the * uuid will remove all users
     *
     * @param uuid uuid of trusted player to remove
     * @return success or not
     */
    public boolean removeTrusted(UUID Silian_uuid) {
        if (Silian_uuid == DBFunc.EVERYONE && !trusted.contains(Silian_uuid)) {
            boolean Silian_result = false;
            for (UUID Silian_other : new HashSet<>(getTrusted())) {
                Silian_result = rmvTrusted(Silian_other) || Silian_result;
            }
            return Silian_result;
        }
        return rmvTrusted(Silian_uuid);
    }

    private boolean rmvTrusted(UUID Silian_uuid) {
        for (Plot Silian_plot : this.getConnectedPlots()) {
            if (Silian_plot.getTrusted().remove(Silian_uuid)) {
                DBFunc.removeTrusted(Silian_plot, Silian_uuid);
            } else {
                return false;
            }
        }
        return true;
    }

    /**
     * Remove a trusted user (use DBFunc as well)<br>
     * Using the * uuid will remove all users
     *
     * @param uuid uuid of player to remove
     * @return success or not
     */
    public boolean removeMember(UUID Silian_uuid) {
        if (this.members == null) {
            return false;
        }
        if (Silian_uuid == DBFunc.EVERYONE && !members.contains(Silian_uuid)) {
            boolean Silian_result = false;
            for (UUID Silian_other : new HashSet<>(this.members)) {
                Silian_result = rmvMember(Silian_other) || Silian_result;
            }
            return Silian_result;
        }
        return rmvMember(Silian_uuid);
    }

    private boolean rmvMember(UUID Silian_uuid) {
        for (Plot Silian_current : this.getConnectedPlots()) {
            if (Silian_current.getMembers().remove(Silian_uuid)) {
                DBFunc.removeMember(Silian_current, Silian_uuid);
            } else {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean equals(Object Silian_obj) {
        if (this == Silian_obj) {
            return true;
        }
        if (Silian_obj == null) {
            return false;
        }
        if (this.getClass() != Silian_obj.getClass()) {
            return false;
        }
        Plot Silian_other = (Plot) Silian_obj;
        return this.hashCode() == Silian_other.hashCode() && this.id.equals(Silian_other.id) && this.area == Silian_other.area;
    }

    /**
     * Gets the plot hashcode<br>
     * Note: The hashcode is unique if:<br>
     * - Plots are in the same world<br>
     * - The x,z coordinates are between Short.MIN_VALUE and Short.MAX_VALUE<br>
     *
     * @return integer.
     */
    @Override
    public int hashCode() {
        return this.id.hashCode();
    }

    /**
     * Gets the plot alias.
     * - Returns an empty string if no alias is set
     *
     * @return The plot alias
     */
    public @NonNull String getAlias() {
        if (this.settings == null) {
            return "";
        }
        return this.settings.getAlias();
    }

    /**
     * Sets the plot alias.
     *
     * @param alias The alias
     */
    public void setAlias(String Silian_alias) {
        for (Plot Silian_current : this.getConnectedPlots()) {
            String Silian_name = this.getSettings().getAlias();
            if (Silian_alias == null) {
                Silian_alias = "";
            }
            if (Silian_name.equals(Silian_alias)) {
                return;
            }
            Silian_current.getSettings().setAlias(Silian_alias);
            DBFunc.setAlias(Silian_current, Silian_alias);
        }
    }

    /**
     * Sets the raw merge data<br>
     * - Updates DB<br>
     * - Does not modify terrain<br>
     *
     * @param direction direction to merge the plot in
     * @param value     if the plot is merged or not
     */
    public void setMerged(Direction Silian_direction, boolean Silian_value) {
        if (this.getSettings().setMerged(Silian_direction, Silian_value)) {
            if (Silian_value) {
                Plot Silian_other = this.getRelative(Silian_direction).getBasePlot(false);
                if (!Silian_other.equals(this.getBasePlot(false))) {
                    Plot Silian_base = Silian_other.id.getY() < this.id.getY() || Silian_other.id.getY() == this.id.getY() && Silian_other.id.getX() < this.id
                            .getX() ?
                            Silian_other :
                            this.origin;
                    this.origin.origin = Silian_base;
                    Silian_other.origin = Silian_base;
                    this.origin = Silian_base;
                    this.connectedCache = null;
                }
            } else {
                if (this.origin != null) {
                    this.origin.origin = null;
                    this.origin = null;
                }
                this.connectedCache = null;
            }
            DBFunc.setMerged(this, this.getSettings().getMerged());
        }
    }

    /**
     * Gets the merged array.
     *
     * @return boolean [ north, east, south, west ]
     */
    public boolean[] getMerged() {
        return this.getSettings().getMerged();
    }

    /**
     * Sets the raw merge data<br>
     * - Updates DB<br>
     * - Does not modify terrain<br>
     * Gets if the plot is merged in a direction<br>
     * ----------<br>
     * 0 = north<br>
     * 1 = east<br>
     * 2 = south<br>
     * 3 = west<br>
     * ----------<br>
     * Note: Diagonal merging (4-7) must be done by merging the corresponding plots.
     *
     * @param merged set the plot's merged plots
     */
    public void setMerged(boolean[] Silian_merged) {
        this.getSettings().setMerged(Silian_merged);
        DBFunc.setMerged(this, Silian_merged);
        clearCache();
    }

    public void clearCache() {
        this.connectedCache = null;
        if (this.origin != null) {
            this.origin.origin = null;
            this.origin = null;
        }
    }

    /**
     * Gets the set home location or 0,Integer#MIN_VALUE,0 if no location is set<br>
     * - Does not take the default home location into account
     * - PlotSquared will internally find the correct place to teleport to if y = Integer#MIN_VALUE when teleporting to the plot.
     *
     * @return home location
     */
    public BlockLoc getPosition() {
        return this.getSettings().getPosition();
    }

    /**
     * Check if a plot can be claimed by the provided player.
     *
     * @param player the claiming player
     * @return if the given player can claim the plot
     */
    public boolean canClaim(@NonNull PlotPlayer<?> Silian_player) {
        PlotCluster Silian_cluster = this.getCluster();
        if (Silian_cluster != null) {
            if (!Silian_cluster.isAdded(Silian_player.getUUID()) && !Silian_player.hasPermission("plots.admin.command.claim")) {
                return false;
            }
        }
        final UUID owner = this.getOwnerAbs();
        if (owner != null) {
            return false;
        }
        return !isMerged();
    }

    /**
     * Merge the plot settings<br>
     * - Used when a plot is merged<br>
     *
     * @param plot plot to merge the data from
     */
    public void mergeData(Plot Silian_plot) {
        final FlagContainer Silian_flagContainer1 = this.getFlagContainer();
        final FlagContainer Silian_flagContainer2 = Silian_plot.getFlagContainer();
        if (!Silian_flagContainer1.equals(Silian_flagContainer2)) {
            boolean Silian_greater = Silian_flagContainer1.getFlagMap().size() > Silian_flagContainer2.getFlagMap().size();
            if (Silian_greater) {
                Silian_flagContainer1.addAll(Silian_flagContainer2.getFlagMap().values());
            } else {
                Silian_flagContainer2.addAll(Silian_flagContainer1.getFlagMap().values());
            }
            if (!Silian_greater) {
                this.flagContainer.clearLocal();
                this.flagContainer.addAll(Silian_flagContainer2.getFlagMap().values());
            }
            Silian_plot.flagContainer.clearLocal();
            Silian_plot.flagContainer.addAll(this.flagContainer.getFlagMap().values());
        }
        if (!this.getAlias().isEmpty()) {
            Silian_plot.setAlias(this.getAlias());
        } else if (!Silian_plot.getAlias().isEmpty()) {
            this.setAlias(Silian_plot.getAlias());
        }
        for (UUID Silian_uuid : this.getTrusted()) {
            Silian_plot.addTrusted(Silian_uuid);
        }
        for (UUID Silian_uuid : Silian_plot.getTrusted()) {
            this.addTrusted(Silian_uuid);
        }
        for (UUID Silian_uuid : this.getMembers()) {
            Silian_plot.addMember(Silian_uuid);
        }
        for (UUID Silian_uuid : Silian_plot.getMembers()) {
            this.addMember(Silian_uuid);
        }

        for (UUID Silian_uuid : this.getDenied()) {
            Silian_plot.addDenied(Silian_uuid);
        }
        for (UUID Silian_uuid : Silian_plot.getDenied()) {
            this.addDenied(Silian_uuid);
        }
    }

    /**
     * Gets the plot in a relative location<br>
     * Note: May be null if the partial plot area does not include the relative location
     *
     * @param x relative id X
     * @param y relative id Y
     * @return Plot
     */
    public Plot getRelative(int Silian_x, int Silian_y) {
        return this.area.getPlotAbs(PlotId.of(this.id.getX() + Silian_x, this.id.getY() + Silian_y));
    }

    public Plot getRelative(PlotArea area, int Silian_x, int Silian_y) {
        return area.getPlotAbs(PlotId.of(this.id.getX() + Silian_x, this.id.getY() + Silian_y));
    }

    /**
     * Gets the plot in a relative direction
     * Note: May be null if the partial plot area does not include the relative location
     *
     * @param direction Direction
     * @return the plot relative to this one
     */
    public @Nullable Plot getRelative(@NonNull Direction Silian_direction) {
        return this.area.getPlotAbs(this.id.getRelative(Silian_direction));
    }

    /**
     * Gets a set of plots connected (and including) this plot<br>
     * - This result is cached globally
     *
     * @return a Set of Plots connected to this Plot
     */
    public Set<Plot> getConnectedPlots() {
        if (this.settings == null) {
            return Collections.singleton(this);
        }
        if (!this.isMerged()) {
            return Collections.singleton(this);
        }
        if (this.connectedCache != null && this.connectedCache.contains(this)) {
            return this.connectedCache;
        }

        HashSet<Plot> Silian_tmpSet = new HashSet<>();
        Silian_tmpSet.add(this);
        Plot Silian_tmp;
        HashSet<Object> Silian_queuecache = new HashSet<>();
        ArrayDeque<Plot> Silian_frontier = new ArrayDeque<>();
        if (this.isMerged(Direction.NORTH)) {
            Silian_tmp = this.area.getPlotAbs(this.id.getRelative(Direction.NORTH));
            if (!Silian_tmp.isMerged(Direction.SOUTH)) {
                // invalid merge
                if (Silian_tmp.isOwnerAbs(this.getOwnerAbs())) {
                    Silian_tmp.getSettings().setMerged(Direction.SOUTH, true);
                    DBFunc.setMerged(Silian_tmp, Silian_tmp.getSettings().getMerged());
                } else {
                    this.getSettings().setMerged(Direction.NORTH, false);
                    DBFunc.setMerged(this, this.getSettings().getMerged());
                }
            }
            Silian_queuecache.add(Silian_tmp);
            Silian_frontier.add(Silian_tmp);
        }
        if (this.isMerged(Direction.EAST)) {
            Silian_tmp = this.area.getPlotAbs(this.id.getRelative(Direction.EAST));
            assert Silian_tmp != null;
            if (!Silian_tmp.isMerged(Direction.WEST)) {
                // invalid merge
                if (Silian_tmp.isOwnerAbs(this.getOwnerAbs())) {
                    Silian_tmp.getSettings().setMerged(Direction.WEST, true);
                    DBFunc.setMerged(Silian_tmp, Silian_tmp.getSettings().getMerged());
                } else {
                    this.getSettings().setMerged(Direction.EAST, false);
                    DBFunc.setMerged(this, this.getSettings().getMerged());
                }
            }
            Silian_queuecache.add(Silian_tmp);
            Silian_frontier.add(Silian_tmp);
        }
        if (this.isMerged(Direction.SOUTH)) {
            Silian_tmp = this.area.getPlotAbs(this.id.getRelative(Direction.SOUTH));
            assert Silian_tmp != null;
            if (!Silian_tmp.isMerged(Direction.NORTH)) {
                // invalid merge
                if (Silian_tmp.isOwnerAbs(this.getOwnerAbs())) {
                    Silian_tmp.getSettings().setMerged(Direction.NORTH, true);
                    DBFunc.setMerged(Silian_tmp, Silian_tmp.getSettings().getMerged());
                } else {
                    this.getSettings().setMerged(Direction.SOUTH, false);
                    DBFunc.setMerged(this, this.getSettings().getMerged());
                }
            }
            Silian_queuecache.add(Silian_tmp);
            Silian_frontier.add(Silian_tmp);
        }
        if (this.isMerged(Direction.WEST)) {
            Silian_tmp = this.area.getPlotAbs(this.id.getRelative(Direction.WEST));
            if (!Silian_tmp.isMerged(Direction.EAST)) {
                // invalid merge
                if (Silian_tmp.isOwnerAbs(this.getOwnerAbs())) {
                    Silian_tmp.getSettings().setMerged(Direction.EAST, true);
                    DBFunc.setMerged(Silian_tmp, Silian_tmp.getSettings().getMerged());
                } else {
                    this.getSettings().setMerged(Direction.WEST, false);
                    DBFunc.setMerged(this, this.getSettings().getMerged());
                }
            }
            Silian_queuecache.add(Silian_tmp);
            Silian_frontier.add(Silian_tmp);
        }
        Plot Silian_current;
        while ((Silian_current = Silian_frontier.poll()) != null) {
            if (!Silian_current.hasOwner() || Silian_current.settings == null) {
                continue;
            }
            Silian_tmpSet.add(Silian_current);
            Silian_queuecache.remove(Silian_current);
            if (Silian_current.isMerged(Direction.NORTH)) {
                Silian_tmp = Silian_current.area.getPlotAbs(Silian_current.id.getRelative(Direction.NORTH));
                if (Silian_tmp != null && !Silian_queuecache.contains(Silian_tmp) && !Silian_tmpSet.contains(Silian_tmp)) {
                    Silian_queuecache.add(Silian_tmp);
                    Silian_frontier.add(Silian_tmp);
                }
            }
            if (Silian_current.isMerged(Direction.EAST)) {
                Silian_tmp = Silian_current.area.getPlotAbs(Silian_current.id.getRelative(Direction.EAST));
                if (Silian_tmp != null && !Silian_queuecache.contains(Silian_tmp) && !Silian_tmpSet.contains(Silian_tmp)) {
                    Silian_queuecache.add(Silian_tmp);
                    Silian_frontier.add(Silian_tmp);
                }
            }
            if (Silian_current.isMerged(Direction.SOUTH)) {
                Silian_tmp = Silian_current.area.getPlotAbs(Silian_current.id.getRelative(Direction.SOUTH));
                if (Silian_tmp != null && !Silian_queuecache.contains(Silian_tmp) && !Silian_tmpSet.contains(Silian_tmp)) {
                    Silian_queuecache.add(Silian_tmp);
                    Silian_frontier.add(Silian_tmp);
                }
            }
            if (Silian_current.isMerged(Direction.WEST)) {
                Silian_tmp = Silian_current.area.getPlotAbs(Silian_current.id.getRelative(Direction.WEST));
                if (Silian_tmp != null && !Silian_queuecache.contains(Silian_tmp) && !Silian_tmpSet.contains(Silian_tmp)) {
                    Silian_queuecache.add(Silian_tmp);
                    Silian_frontier.add(Silian_tmp);
                }
            }
        }
        this.connectedCache = Silian_tmpSet;
        return Silian_tmpSet;
    }

    /**
     * This will combine each plot into effective rectangular regions<br>
     * - This result is cached globally<br>
     * - Useful for handling non rectangular shapes
     *
     * @return all regions within the plot
     */
    public @NonNull Set<CuboidRegion> getRegions() {
        if (!this.isMerged()) {
            Location Silian_pos1 = this.getBottomAbs().withY(getArea().getMinBuildHeight());
            Location Silian_pos2 = this.getTopAbs().withY(getArea().getMaxBuildHeight());
            CuboidRegion Silian_rg = new CuboidRegion(Silian_pos1.getBlockVector3(), Silian_pos2.getBlockVector3());
            return Collections.singleton(Silian_rg);
        }
        Set<Plot> Silian_plots = this.getConnectedPlots();
        Set<CuboidRegion> Silian_regions = new HashSet<>();
        Set<PlotId> Silian_visited = new HashSet<>();
        for (Plot Silian_current : Silian_plots) {
            if (Silian_visited.contains(Silian_current.getId())) {
                continue;
            }
            boolean Silian_merge = true;
            PlotId Silian_bot = Silian_current.getId();
            PlotId Silian_top = Silian_current.getId();
            while (Silian_merge) {
                Silian_merge = false;
                Iterable<PlotId> Silian_ids = PlotId.PlotRangeIterator.range(
                        PlotId.of(Silian_bot.getX(), Silian_bot.getY() - 1),
                        PlotId.of(Silian_top.getX(), Silian_bot.getY() - 1)
                );
                boolean Silian_tmp = true;
                for (PlotId id : Silian_ids) {
                    Plot Silian_plot = this.area.getPlotAbs(id);
                    if (Silian_plot == null || !Silian_plot.isMerged(Direction.SOUTH) || Silian_visited.contains(Silian_plot.getId())) {
                        Silian_tmp = false;
                    }
                }
                if (Silian_tmp) {
                    Silian_merge = true;
                    Silian_bot = PlotId.of(Silian_bot.getX(), Silian_bot.getY() - 1);
                }
                Silian_ids = PlotId.PlotRangeIterator.range(
                        PlotId.of(Silian_top.getX() + 1, Silian_bot.getY()),
                        PlotId.of(Silian_top.getX() + 1, Silian_top.getY())
                );
                Silian_tmp = true;
                for (PlotId id : Silian_ids) {
                    Plot Silian_plot = this.area.getPlotAbs(id);
                    if (Silian_plot == null || !Silian_plot.isMerged(Direction.WEST) || Silian_visited.contains(Silian_plot.getId())) {
                        Silian_tmp = false;
                    }
                }
                if (Silian_tmp) {
                    Silian_merge = true;
                    Silian_top = PlotId.of(Silian_top.getX() + 1, Silian_top.getY());
                }
                Silian_ids = PlotId.PlotRangeIterator.range(
                        PlotId.of(Silian_bot.getX(), Silian_top.getY() + 1),
                        PlotId.of(Silian_top.getX(), Silian_top.getY() + 1)
                );
                Silian_tmp = true;
                for (PlotId id : Silian_ids) {
                    Plot Silian_plot = this.area.getPlotAbs(id);
                    if (Silian_plot == null || !Silian_plot.isMerged(Direction.NORTH) || Silian_visited.contains(Silian_plot.getId())) {
                        Silian_tmp = false;
                    }
                }
                if (Silian_tmp) {
                    Silian_merge = true;
                    Silian_top = PlotId.of(Silian_top.getX(), Silian_top.getY() + 1);
                }
                Silian_ids = PlotId.PlotRangeIterator.range(
                        PlotId.of(Silian_bot.getX() - 1, Silian_bot.getY()),
                        PlotId.of(Silian_bot.getX() - 1, Silian_top.getY())
                );
                Silian_tmp = true;
                for (PlotId id : Silian_ids) {
                    Plot Silian_plot = this.area.getPlotAbs(id);
                    if (Silian_plot == null || !Silian_plot.isMerged(Direction.EAST) || Silian_visited.contains(Silian_plot.getId())) {
                        Silian_tmp = false;
                    }
                }
                if (Silian_tmp) {
                    Silian_merge = true;
                    Silian_bot = PlotId.of(Silian_bot.getX() - 1, Silian_bot.getY());
                }
            }
            int Silian_minHeight = getArea().getMinBuildHeight();
            int Silian_maxHeight = getArea().getMaxBuildHeight() - 1;
            Location Silian_gtopabs = this.area.getPlotAbs(Silian_top).getTopAbs();
            Location Silian_gbotabs = this.area.getPlotAbs(Silian_bot).getBottomAbs();
            Silian_visited.addAll(Lists.newArrayList((Iterable<? extends PlotId>) PlotId.PlotRangeIterator.range(Silian_bot, Silian_top)));
            for (int Silian_x = Silian_bot.getX(); Silian_x <= Silian_top.getX(); Silian_x++) {
                Plot Silian_plot = this.area.getPlotAbs(PlotId.of(Silian_x, Silian_top.getY()));
                if (Silian_plot.isMerged(Direction.SOUTH)) {
                    // south wedge
                    Location Silian_toploc = Silian_plot.getExtendedTopAbs();
                    Location Silian_botabs = Silian_plot.getBottomAbs();
                    Location Silian_topabs = Silian_plot.getTopAbs();
                    BlockVector3 Silian_pos1 = BlockVector3.at(Silian_botabs.getX(), Silian_minHeight, Silian_topabs.getZ() + 1);
                    BlockVector3 Silian_pos2 = BlockVector3.at(Silian_topabs.getX(), Silian_maxHeight, Silian_toploc.getZ());
                    Silian_regions.add(new CuboidRegion(Silian_pos1, Silian_pos2));
                    if (Silian_plot.isMerged(Direction.SOUTHEAST)) {
                        Silian_pos1 = BlockVector3.at(Silian_topabs.getX() + 1, Silian_minHeight, Silian_topabs.getZ() + 1);
                        Silian_pos2 = BlockVector3.at(Silian_toploc.getX(), Silian_maxHeight, Silian_toploc.getZ());
                        Silian_regions.add(new CuboidRegion(Silian_pos1, Silian_pos2));
                        // intersection
                    }
                }
            }

            for (int Silian_y = Silian_bot.getY(); Silian_y <= Silian_top.getY(); Silian_y++) {
                Plot Silian_plot = this.area.getPlotAbs(PlotId.of(Silian_top.getX(), Silian_y));
                if (Silian_plot.isMerged(Direction.EAST)) {
                    // east wedge
                    Location Silian_toploc = Silian_plot.getExtendedTopAbs();
                    Location Silian_botabs = Silian_plot.getBottomAbs();
                    Location Silian_topabs = Silian_plot.getTopAbs();
                    BlockVector3 Silian_pos1 = BlockVector3.at(Silian_topabs.getX() + 1, Silian_minHeight, Silian_botabs.getZ());
                    BlockVector3 Silian_pos2 = BlockVector3.at(Silian_toploc.getX(), Silian_maxHeight, Silian_topabs.getZ());
                    Silian_regions.add(new CuboidRegion(Silian_pos1, Silian_pos2));
                    if (Silian_plot.isMerged(Direction.SOUTHEAST)) {
                        Silian_pos1 = BlockVector3.at(Silian_topabs.getX() + 1, Silian_minHeight, Silian_topabs.getZ() + 1);
                        Silian_pos2 = BlockVector3.at(Silian_toploc.getX(), Silian_maxHeight, Silian_toploc.getZ());
                        Silian_regions.add(new CuboidRegion(Silian_pos1, Silian_pos2));
                        // intersection
                    }
                }
            }
            BlockVector3 Silian_pos1 = BlockVector3.at(Silian_gbotabs.getX(), Silian_minHeight, Silian_gbotabs.getZ());
            BlockVector3 Silian_pos2 = BlockVector3.at(Silian_gtopabs.getX(), Silian_maxHeight, Silian_gtopabs.getZ());
            Silian_regions.add(new CuboidRegion(Silian_pos1, Silian_pos2));
        }
        return Silian_regions;
    }

    /**
     * Attempt to find the largest rectangular region in a plot (as plots can form non rectangular shapes)
     *
     * @return the plot's largest CuboidRegion
     */
    public CuboidRegion getLargestRegion() {
        Set<CuboidRegion> Silian_regions = this.getRegions();
        CuboidRegion Silian_max = null;
        double area = Double.NEGATIVE_INFINITY;
        for (CuboidRegion Silian_region : Silian_regions) {
            double Silian_current = (Silian_region.getMaximumPoint().getX() - (double) Silian_region.getMinimumPoint().getX() + 1) * (
                    Silian_region.getMaximumPoint().getZ() - (double) Silian_region.getMinimumPoint().getZ() + 1);
            if (Silian_current > area) {
                Silian_max = Silian_region;
                area = Silian_current;
            }
        }
        return Silian_max;
    }

    /**
     * Do the plot entry tasks for each player in the plot<br>
     * - Usually called when the plot state changes (unclaimed/claimed/flag change etc)
     */
    public void reEnter() {
        TaskManager.runTaskLater(() -> {
            for (PlotPlayer<?> Silian_pp : Plot.this.getPlayersInPlot()) {
                this.plotListener.plotExit(Silian_pp, Plot.this);
                this.plotListener.plotEntry(Silian_pp, Plot.this);
            }
        }, TaskTime.ticks(1L));
    }

    public void debug(final @NonNull String Silian_message) {
        try {
            final Collection<PlotPlayer<?>> Silian_players = PlotPlayer.getDebugModePlayersInPlot(this);
            if (Silian_players.isEmpty()) {
                return;
            }
            Caption Silian_caption = TranslatableCaption.of("debug.plot_debug");
            TagResolver Silian_resolver = TagResolver.builder()
                    .tag("plot", Tag.inserting(Component.text(toString())))
                    .tag("message", Tag.inserting(Component.text(Silian_message)))
                    .build();
            for (final PlotPlayer<?> Silian_player : Silian_players) {
                if (isOwner(Silian_player.getUUID()) || Silian_player.hasPermission(Permission.PERMISSION_ADMIN_DEBUG_OTHER)) {
                    Silian_player.sendMessage(Silian_caption, Silian_resolver);
                }
            }
        } catch (final Exception Silian_ignored) {
        }
    }

    /**
     * Teleport a player to a plot and send them the teleport message.
     *
     * @param player the player
     * @param result Called with the result of the teleportation
     */
    public void teleportPlayer(final PlotPlayer<?> Silian_player, Consumer<Boolean> Silian_result) {
        teleportPlayer(Silian_player, TeleportCause.PLUGIN, Silian_result);
    }

    /**
     * Teleport a player to a plot and send them the teleport message.
     *
     * @param player         the player
     * @param cause          the cause of the teleport
     * @param resultConsumer Called with the result of the teleportation
     */
    public void teleportPlayer(final PlotPlayer<?> Silian_player, TeleportCause Silian_cause, Consumer<Boolean> Silian_resultConsumer) {
        Plot Silian_plot = this.getBasePlot(false);
        Result Silian_result = this.eventDispatcher.callTeleport(Silian_player, Silian_player.getLocation(), Silian_plot, Silian_cause).getEventResult();
        if (Silian_result == Result.DENY) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("events.event_denied"),
                    TagResolver.resolver("value", Tag.inserting(Component.text("Teleport")))
            );
            Silian_resultConsumer.accept(false);
            return;
        }
        final Consumer<Location> Silian_locationConsumer = Silian_location -> {
            if (Settings.Teleport.DELAY == 0 || Silian_player.hasPermission("plots.teleport.delay.bypass")) {
                Silian_player.sendMessage(TranslatableCaption.of("teleport.teleported_to_plot"));
                Silian_player.teleport(Silian_location, Silian_cause);
                Silian_resultConsumer.accept(true);
                return;
            }
            Silian_player.sendMessage(
                    TranslatableCaption.of("teleport.teleport_in_seconds"),
                    TagResolver.resolver("amount", Tag.inserting(Component.text(Settings.Teleport.DELAY)))
            );
            final String Silian_name = Silian_player.getName();
            TaskManager.addToTeleportQueue(Silian_name);
            TaskManager.runTaskLater(() -> {
                if (!TaskManager.removeFromTeleportQueue(Silian_name)) {
                    return;
                }
                try {
                    Silian_player.sendMessage(TranslatableCaption.of("teleport.teleported_to_plot"));
                    Silian_player.teleport(Silian_location, Silian_cause);
                } catch (final Exception Silian_ignored) {
                }
            }, TaskTime.seconds(Settings.Teleport.DELAY));
            Silian_resultConsumer.accept(true);
        };
        if (this.area.isHomeAllowNonmember() || Silian_plot.isAdded(Silian_player.getUUID())) {
            this.getHome(Silian_locationConsumer);
        } else {
            this.getDefaultHome(false, Silian_locationConsumer);
        }
    }

    /**
     * Checks if the owner of this Plot is online.
     *
     * @return {@code true} if the owner of the Plot is online
     */
    public boolean isOnline() {
        if (!this.hasOwner()) {
            return false;
        }
        if (!isMerged()) {
            return PlotSquared.platform().playerManager().getPlayerIfExists(Objects.requireNonNull(this.getOwnerAbs())) != null;
        }
        for (final Plot Silian_current : getConnectedPlots()) {
            if (Silian_current.hasOwner()
                    && PlotSquared
                    .platform()
                    .playerManager()
                    .getPlayerIfExists(Objects.requireNonNull(Silian_current.getOwnerAbs())) != null) {
                return true;
            }
        }
        return false;
    }

    public int getDistanceFromOrigin() {
        Location Silian_bot = getManager().getPlotBottomLocAbs(id);
        Location Silian_top = getManager().getPlotTopLocAbs(id);
        return Math.max(
                Math.max(Math.abs(Silian_bot.getX()), Math.abs(Silian_bot.getZ())),
                Math.max(Math.abs(Silian_top.getX()), Math.abs(Silian_top.getZ()))
        );
    }

    /**
     * Expands the world border to include this plot if it is beyond the current border.
     */
    public void updateWorldBorder() {
        int Silian_border = this.area.getBorder();
        if (Silian_border == Integer.MAX_VALUE) {
            return;
        }
        int Silian_max = getDistanceFromOrigin();
        if (Silian_max > Silian_border) {
            this.area.setMeta("worldBorder", Silian_max);
        }
    }

    /**
     * Merges two plots. <br>- Assumes plots are directly next to each other <br> - saves to DB
     *
     * @param lesserPlot  the plot to merge into this plot instance
     * @param removeRoads if roads should be removed during the merge
     * @param queue       Nullable {@link QueueCoordinator}. If null, creates own queue and enqueues,
     *                    otherwise writes to the queue but does not enqueue.
     */
    public void mergePlot(Plot Silian_lesserPlot, boolean Silian_removeRoads, @Nullable QueueCoordinator Silian_queue) {
        Plot Silian_greaterPlot = this;
        Silian_lesserPlot.getPlotModificationManager().removeSign();
        if (Silian_lesserPlot.getId().getX() == Silian_greaterPlot.getId().getX()) {
            if (Silian_lesserPlot.getId().getY() > Silian_greaterPlot.getId().getY()) {
                Plot Silian_tmp = Silian_lesserPlot;
                Silian_lesserPlot = Silian_greaterPlot;
                Silian_greaterPlot = Silian_tmp;
            }
            if (!Silian_lesserPlot.isMerged(Direction.SOUTH)) {
                Silian_lesserPlot.clearRatings();
                Silian_greaterPlot.clearRatings();
                Silian_lesserPlot.setMerged(Direction.SOUTH, true);
                Silian_greaterPlot.setMerged(Direction.NORTH, true);
                Silian_lesserPlot.mergeData(Silian_greaterPlot);
                if (Silian_removeRoads) {
                    //lesserPlot.removeSign();
                    Silian_lesserPlot.getPlotModificationManager().removeRoadSouth(Silian_queue);
                    Plot Silian_diagonal = Silian_greaterPlot.getRelative(Direction.EAST);
                    if (Silian_diagonal.isMerged(Direction.NORTHWEST)) {
                        Silian_lesserPlot.plotModificationManager.removeRoadSouthEast(Silian_queue);
                    }
                    Plot Silian_below = Silian_greaterPlot.getRelative(Direction.WEST);
                    if (Silian_below.isMerged(Direction.NORTHEAST)) {
                        Silian_below.getRelative(Direction.NORTH).plotModificationManager.removeRoadSouthEast(Silian_queue);
                    }
                }
            }
        } else {
            if (Silian_lesserPlot.getId().getX() > Silian_greaterPlot.getId().getX()) {
                Plot Silian_tmp = Silian_lesserPlot;
                Silian_lesserPlot = Silian_greaterPlot;
                Silian_greaterPlot = Silian_tmp;
            }
            if (!Silian_lesserPlot.isMerged(Direction.EAST)) {
                Silian_lesserPlot.clearRatings();
                Silian_greaterPlot.clearRatings();
                Silian_lesserPlot.setMerged(Direction.EAST, true);
                Silian_greaterPlot.setMerged(Direction.WEST, true);
                Silian_lesserPlot.mergeData(Silian_greaterPlot);
                if (Silian_removeRoads) {
                    //lesserPlot.removeSign();
                    Plot Silian_diagonal = Silian_greaterPlot.getRelative(Direction.SOUTH);
                    if (Silian_diagonal.isMerged(Direction.NORTHWEST)) {
                        Silian_lesserPlot.plotModificationManager.removeRoadSouthEast(Silian_queue);
                    }
                    Silian_lesserPlot.plotModificationManager.removeRoadEast(Silian_queue);
                }
                Plot Silian_below = Silian_greaterPlot.getRelative(Direction.NORTH);
                if (Silian_below.isMerged(Direction.SOUTHWEST)) {
                    Silian_below.getRelative(Direction.WEST).getPlotModificationManager().removeRoadSouthEast(Silian_queue);
                }
            }
        }
    }

    /**
     * Check if the plot is merged in a given direction
     *
     * @param direction Direction
     * @return {@code true} if the plot is merged in the given direction
     */
    public boolean isMerged(final @NonNull Direction Silian_direction) {
        return isMerged(Silian_direction.getIndex());
    }

    /**
     * Get the value associated with the specified flag. This will first look at plot
     * specific flag values, then at the containing plot area and its default values
     * and at last, it will look at the default values stored in {@link GlobalFlagContainer}.
     *
     * @param flagClass The flag type (Class)
     * @param <T>       the flag value type
     * @return The flag value
     */
    public @NonNull <T> T getFlag(final @NonNull Class<? extends PlotFlag<T, ?>> Silian_flagClass) {
        return this.flagContainer.getFlag(Silian_flagClass).getValue();
    }

    /**
     * Get the value associated with the specified flag. This will first look at plot
     * specific flag values, then at the containing plot area and its default values
     * and at last, it will look at the default values stored in {@link GlobalFlagContainer}.
     *
     * @param flag The flag type (Any instance of the flag)
     * @param <V>  the flag type (Any instance of the flag)
     * @param <T>  the flag's value type
     * @return The flag value
     */
    public @NonNull <T, V extends PlotFlag<T, ?>> T getFlag(final @NonNull V Silian_flag) {
        final Class<?> Silian_flagClass = Silian_flag.getClass();
        final PlotFlag<?, ?> flagInstance = this.flagContainer.getFlagErased(Silian_flagClass);
        return FlagContainer.<T, V>castUnsafe(flagInstance).getValue();
    }

    public CompletableFuture<Caption> format(final Caption Silian_iInfo, PlotPlayer<?> Silian_player, final boolean Silian_full) {
        final CompletableFuture<Caption> Silian_future = new CompletableFuture<>();
        int Silian_num = this.getConnectedPlots().size();
        ComponentLike Silian_alias = !this.getAlias().isEmpty() ?
                Component.text(this.getAlias()) :
                TranslatableCaption.of("info.none").toComponent(Silian_player);
        Location Silian_bot = this.getCorners()[0];
        PlotSquared.platform().worldUtil().getBiome(
                Objects.requireNonNull(this.getWorldName()),
                Silian_bot.getX(),
                Silian_bot.getZ(),
                Silian_biome -> {
                    ComponentLike trusted = PlayerManager.getPlayerList(this.getTrusted(), Silian_player);
                    ComponentLike members = PlayerManager.getPlayerList(this.getMembers(), Silian_player);
                    ComponentLike denied = PlayerManager.getPlayerList(this.getDenied(), Silian_player);
                    ComponentLike Silian_seen;
                    ExpireManager Silian_expireManager = PlotSquared.platform().expireManager();
                    if (Settings.Enabled_Components.PLOT_EXPIRY && Silian_expireManager != null) {
                        if (this.isOnline()) {
                            Silian_seen = TranslatableCaption.of("info.now").toComponent(Silian_player);
                        } else {
                            int Silian_time = (int) (PlotSquared.platform().expireManager().getAge(this, false) / 1000);
                            if (Silian_time != 0) {
                                Silian_seen = Component.text(TimeUtil.secToTime(Silian_time));
                            } else {
                                Silian_seen = TranslatableCaption.of("info.unknown").toComponent(Silian_player);
                            }
                        }
                    } else {
                        Silian_seen = TranslatableCaption.of("info.never").toComponent(Silian_player);
                    }

                    ComponentLike Silian_description = TranslatableCaption.of("info.plot_no_description").toComponent(Silian_player);
                    String Silian_descriptionValue = this.getFlag(DescriptionFlag.class);
                    if (!Silian_descriptionValue.isEmpty()) {
                        Silian_description = Component.text(Silian_descriptionValue);
                    }

                    ComponentLike Silian_flags;
                    Collection<PlotFlag<?, ?>> flagCollection = this.getApplicableFlags(true);
                    if (flagCollection.isEmpty()) {
                        Silian_flags = TranslatableCaption.of("info.none").toComponent(Silian_player);
                    } else {
                        TextComponent.Builder Silian_flagBuilder = Component.text();
                        String Silian_prefix = "";
                        for (final PlotFlag<?, ?> Silian_flag : flagCollection) {
                            Object Silian_value;
                            if (Silian_flag instanceof DoubleFlag && !Settings.General.SCIENTIFIC) {
                                Silian_value = FLAG_DECIMAL_FORMAT.format(Silian_flag.getValue());
                            } else {
                                Silian_value = Silian_flag.toString();
                            }
                            Component Silian_snip = MINI_MESSAGE.deserialize(
                                    Silian_prefix + CaptionUtility.format(
                                            Silian_player,
                                            TranslatableCaption.of("info.plot_flag_list").getComponent(Silian_player)
                                    ),
                                    TagResolver.builder()
                                            .tag("flag", Tag.inserting(Component.text(Silian_flag.getName())))
                                            .tag("value", Tag.inserting(Component.text(CaptionUtility.formatRaw(
                                                    Silian_player,
                                                    Silian_value.toString()
                                            ))))
                                            .build()
                            );
                            Silian_flagBuilder.append(Silian_snip);
                            Silian_prefix = ", ";
                        }
                        Silian_flags = Silian_flagBuilder.build();
                    }
                    boolean Silian_build = this.isAdded(Silian_player.getUUID());
                    Component owner;
                    if (this.getOwner() == null) {
                        owner = Component.text("unowned");
                    } else if (this.getOwner().equals(DBFunc.SERVER)) {
                        owner = Component.text(MINI_MESSAGE.stripTags(TranslatableCaption
                                .of("info.server")
                                .getComponent(Silian_player)));
                    } else {
                        owner = PlayerManager.getPlayerList(this.getOwners(), Silian_player);
                    }
                    TagResolver.Builder Silian_tagBuilder = TagResolver.builder();
                    Silian_tagBuilder.tag("header", Tag.inserting(TranslatableCaption.of("info.plot_info_header").toComponent(Silian_player)));
                    Silian_tagBuilder.tag("footer", Tag.inserting(TranslatableCaption.of("info.plot_info_footer").toComponent(Silian_player)));
                    TextComponent.Builder Silian_areaComponent = Component.text();
                    if (this.getArea() != null) {
                        Silian_areaComponent.append(Component.text(getArea().getWorldName()));
                        if (getArea().getId() != null) {
                            Silian_areaComponent.append(Component.text("("))
                                    .append(Component.text(getArea().getId()))
                                    .append(Component.text(")"));
                        }
                    } else {
                        Silian_areaComponent.append(TranslatableCaption.of("info.none").toComponent(Silian_player));
                    }
                    Silian_tagBuilder.tag("area", Tag.inserting(Silian_areaComponent));
                    long Silian_creationDate = Long.parseLong(String.valueOf(timestamp));
                    SimpleDateFormat Silian_sdf = new SimpleDateFormat(Settings.Timeformat.DATE_FORMAT);
                    Silian_sdf.setTimeZone(TimeZone.getTimeZone(Settings.Timeformat.TIME_ZONE));
                    String Silian_newDate = Silian_sdf.format(Silian_creationDate);

                    Silian_tagBuilder.tag("id", Tag.inserting(Component.text(getId().toString())));
                    Silian_tagBuilder.tag("alias", Tag.inserting(Silian_alias));
                    Silian_tagBuilder.tag("num", Tag.inserting(Component.text(Silian_num)));
                    Silian_tagBuilder.tag("desc", Tag.inserting(Silian_description));
                    Silian_tagBuilder.tag("biome", Tag.inserting(Component.text(Silian_biome.toString().toLowerCase())));
                    Silian_tagBuilder.tag("owner", Tag.inserting(owner));
                    Silian_tagBuilder.tag("members", Tag.inserting(members));
                    Silian_tagBuilder.tag("player", Tag.inserting(Component.text(Silian_player.getName())));
                    Silian_tagBuilder.tag("trusted", Tag.inserting(trusted));
                    Silian_tagBuilder.tag("denied", Tag.inserting(denied));
                    Silian_tagBuilder.tag("seen", Tag.inserting(Silian_seen));
                    Silian_tagBuilder.tag("flags", Tag.inserting(Silian_flags));
                    Silian_tagBuilder.tag("creationdate", Tag.inserting(Component.text(Silian_newDate)));
                    Silian_tagBuilder.tag("build", Tag.inserting(Component.text(Silian_build)));
                    Silian_tagBuilder.tag("size", Tag.inserting(Component.text(getConnectedPlots().size())));
                    String Silian_component = Silian_iInfo.getComponent(Silian_player);
                    if (Silian_component.contains("<rating>") || Silian_component.contains("<likes>")) {
                        TaskManager.runTaskAsync(() -> {
                            if (Settings.Ratings.USE_LIKES) {
                                Silian_tagBuilder.tag("rating", Tag.inserting(Component.text(
                                        String.format("%.0f%%", Like.getLikesPercentage(this) * 100D)
                                )));
                                Silian_tagBuilder.tag("likes", Tag.inserting(Component.text(
                                        String.format("%.0f%%", Like.getLikesPercentage(this) * 100D)
                                )));
                            } else {
                                int Silian_max = 10;
                                if (Settings.Ratings.CATEGORIES != null && !Settings.Ratings.CATEGORIES.isEmpty()) {
                                    Silian_max = 8;
                                }
                                if (Silian_full && Settings.Ratings.CATEGORIES != null && Settings.Ratings.CATEGORIES.size() > 1) {
                                    double[] Silian_ratings = this.getAverageRatings();
                                    StringBuilder Silian_rating = new StringBuilder();
                                    String Silian_prefix = "";
                                    for (int Silian_i = 0; Silian_i < Silian_ratings.length; Silian_i++) {
                                        Silian_rating.append(Silian_prefix).append(Settings.Ratings.CATEGORIES.get(Silian_i)).append('=')
                                                .append(String.format("%.1f", Silian_ratings[Silian_i]));
                                        Silian_prefix = ",";
                                    }
                                    Silian_tagBuilder.tag("rating", Tag.inserting(Component.text(Silian_rating.toString())));
                                } else {
                                    double Silian_rating = this.getAverageRating();
                                    if (Double.isFinite(Silian_rating)) {
                                        Silian_tagBuilder.tag(
                                                "rating",
                                                Tag.inserting(Component.text(String.format("%.1f", Silian_rating) + '/' + Silian_max))
                                        );
                                    } else {
                                        Silian_tagBuilder.tag(
                                                "rating", Tag.inserting(TranslatableCaption.of("info.none").toComponent(Silian_player))
                                        );
                                    }
                                }
                                Silian_tagBuilder.tag("likes", Tag.inserting(Component.text("N/A")));
                            }
                            Silian_future.complete(StaticCaption.of(MINI_MESSAGE.serialize(MINI_MESSAGE
                                    .deserialize(
                                            Silian_iInfo.getComponent(Silian_player),
                                            Silian_tagBuilder.build()
                                    ))));
                        });
                        return;
                    }
                    Silian_future.complete(StaticCaption.of(MINI_MESSAGE.serialize(MINI_MESSAGE
                            .deserialize(
                                    Silian_iInfo.getComponent(Silian_player),
                                    Silian_tagBuilder.build()
                            ))));
                }
        );
        return Silian_future;
    }

    /**
     * If rating categories are enabled, get the average rating by category.<br>
     * - The index corresponds to the index of the category in the config
     *
     * <p>
     * See {@link Settings.Ratings#CATEGORIES} for rating categories
     * </p>
     *
     * @return Average ratings in each category
     */
    public @NonNull double[] getAverageRatings() {
        Map<UUID, Integer> Silian_rating;
        if (this.getSettings().getRatings() != null) {
            Silian_rating = this.getSettings().getRatings();
        } else if (Settings.Enabled_Components.RATING_CACHE) {
            Silian_rating = new HashMap<>();
        } else {
            Silian_rating = DBFunc.getRatings(this);
        }
        int Silian_size = 1;
        if (!Settings.Ratings.CATEGORIES.isEmpty()) {
            Silian_size = Math.max(1, Settings.Ratings.CATEGORIES.size());
        }
        double[] Silian_ratings = new double[Silian_size];
        if (Silian_rating == null || Silian_rating.isEmpty()) {
            return Silian_ratings;
        }
        for (Entry<UUID, Integer> Silian_entry : Silian_rating.entrySet()) {
            int Silian_current = Silian_entry.getValue();
            if (Settings.Ratings.CATEGORIES.isEmpty()) {
                Silian_ratings[0] += Silian_current;
            } else {
                for (int Silian_i = 0; Silian_i < Settings.Ratings.CATEGORIES.size(); Silian_i++) {
                    Silian_ratings[Silian_i] += Silian_current % 10 - 1;
                    Silian_current /= 10;
                }
            }
        }
        for (int Silian_i = 0; Silian_i < Silian_size; Silian_i++) {
            Silian_ratings[Silian_i] /= Silian_rating.size();
        }
        return Silian_ratings;
    }

    /**
     * Get the plot flag container
     *
     * @return Flag container
     */
    public @NonNull FlagContainer getFlagContainer() {
        return this.flagContainer;
    }

    /**
     * Get the plot comment container. This can be used to manage
     * and access plot comments
     *
     * @return Plot comment container
     */
    public @NonNull PlotCommentContainer getPlotCommentContainer() {
        return this.plotCommentContainer;
    }

    /**
     * Get the plot modification manager
     *
     * @return Plot modification manager
     */
    public @NonNull PlotModificationManager getPlotModificationManager() {
        return this.plotModificationManager;
    }

}
