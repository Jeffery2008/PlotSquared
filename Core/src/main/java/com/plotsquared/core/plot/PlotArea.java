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

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Lists;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.collection.QuadMap;
import com.plotsquared.core.configuration.ConfigurationNode;
import com.plotsquared.core.configuration.ConfigurationSection;
import com.plotsquared.core.configuration.ConfigurationUtil;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.configuration.file.YamlConfiguration;
import com.plotsquared.core.generator.GridPlotWorld;
import com.plotsquared.core.generator.IndependentPlotGenerator;
import com.plotsquared.core.inject.annotations.WorldConfig;
import com.plotsquared.core.location.BlockLoc;
import com.plotsquared.core.location.Direction;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.ConsolePlayer;
import com.plotsquared.core.player.MetaDataAccess;
import com.plotsquared.core.player.PlayerMetaDataKeys;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.flag.FlagContainer;
import com.plotsquared.core.plot.flag.FlagParseException;
import com.plotsquared.core.plot.flag.GlobalFlagContainer;
import com.plotsquared.core.plot.flag.PlotFlag;
import com.plotsquared.core.plot.flag.implementations.DoneFlag;
import com.plotsquared.core.queue.GlobalBlockQueue;
import com.plotsquared.core.queue.QueueCoordinator;
import com.plotsquared.core.util.MathMan;
import com.plotsquared.core.util.PlotExpression;
import com.plotsquared.core.util.RegionUtil;
import com.plotsquared.core.util.StringMan;
import com.plotsquared.core.util.task.TaskManager;
import com.plotsquared.core.util.task.TaskTime;
import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.world.biome.BiomeType;
import com.sk89q.worldedit.world.biome.BiomeTypes;
import com.sk89q.worldedit.world.gamemode.GameMode;
import com.sk89q.worldedit.world.gamemode.GameModes;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.jetbrains.annotations.NotNull;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * @author Jesse Boyd, Alexander Söderberg
 */
public abstract class PlotArea implements ComponentLike {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + PlotArea.class.getSimpleName());
    private static final MiniMessage MINI_MESSAGE = MiniMessage.builder().build();
    private static final DecimalFormat FLAG_DECIMAL_FORMAT = new DecimalFormat("0");

    static {
        FLAG_DECIMAL_FORMAT.setMaximumFractionDigits(340);
    }

    protected final ConcurrentHashMap<PlotId, Plot> plots = new ConcurrentHashMap<>();
    @NonNull
    private final String worldName;
    private final String id;
    @NonNull
    private final PlotManager plotManager;
    private final int worldHash;
    private final PlotId min;
    private final PlotId max;
    @NonNull
    private final IndependentPlotGenerator generator;
    /**
     * Area flag container
     */
    private final FlagContainer flagContainer =
            new FlagContainer(GlobalFlagContainer.getInstance());
    private final FlagContainer roadFlagContainer =
            new FlagContainer(GlobalFlagContainer.getInstance());
    private final YamlConfiguration worldConfiguration;
    private final GlobalBlockQueue globalBlockQueue;
    private boolean roadFlags = false;
    private boolean autoMerge = false;
    private boolean allowSigns = true;
    private boolean miscSpawnUnowned = false;
    private boolean mobSpawning = false;
    private boolean mobSpawnerSpawning = false;
    private BiomeType plotBiome = BiomeTypes.FOREST;
    private boolean plotChat = true;
    private boolean forcingPlotChat = false;
    private boolean schematicClaimSpecify = false;
    private boolean schematicOnClaim = false;
    private String schematicFile = "null";
    private boolean spawnEggs = false;
    private boolean spawnCustom = true;
    private boolean spawnBreeding = false;
    private PlotAreaType type = PlotAreaType.NORMAL;
    private PlotAreaTerrainType terrain = PlotAreaTerrainType.NONE;
    private boolean homeAllowNonmember = false;
    private BlockLoc nonmemberHome;
    private BlockLoc defaultHome;
    private int maxBuildHeight = PlotSquared.platform().versionMaxHeight() + 1; // Exclusive
    private int minBuildHeight = PlotSquared.platform().versionMinHeight() + 1; // Inclusive
    private int maxGenHeight = PlotSquared.platform().versionMaxHeight(); // Inclusive
    private int minGenHeight = PlotSquared.platform().versionMinHeight(); // Inclusive
    private GameMode gameMode = GameModes.CREATIVE;
    private Map<String, PlotExpression> prices = new HashMap<>();
    private List<String> schematics = new ArrayList<>();
    private boolean worldBorder = false;
    private boolean useEconomy = false;
    private int hash;
    private CuboidRegion region;
    private ConcurrentHashMap<String, Object> meta;
    private QuadMap<PlotCluster> clusters;
    private String signMaterial = "OAK_WALL_SIGN";
    private String legacySignMaterial = "WALL_SIGN";

    public PlotArea(
            final @NonNull String worldName, final @Nullable String id,
            @NonNull IndependentPlotGenerator generator, final @Nullable PlotId min,
            final @Nullable PlotId max,
            @WorldConfig final @Nullable YamlConfiguration worldConfiguration,
            final @NonNull GlobalBlockQueue Silian_blockQueue
    ) {
        this.worldName = worldName;
        this.id = id;
        this.plotManager = createManager();
        this.generator = generator;
        this.globalBlockQueue = Silian_blockQueue;
        if (min == null || max == null) {
            if (min != max) {
                throw new IllegalArgumentException(
                        "None of the ids can be null for this constructor");
            }
            this.min = null;
            this.max = null;
        } else {
            this.min = min;
            this.max = max;
        }
        this.worldHash = worldName.hashCode();
        this.worldConfiguration = worldConfiguration;
    }

    private static void parseFlags(FlagContainer flagContainer, List<String> Silian_flagStrings) {
        for (final String Silian_key : Silian_flagStrings) {
            final String[] Silian_split;
            if (Silian_key.contains(";")) {
                Silian_split = Silian_key.split(";");
            } else {
                Silian_split = Silian_key.split(":");
            }
            final PlotFlag<?, ?> flagInstance =
                    GlobalFlagContainer.getInstance().getFlagFromString(Silian_split[0]);
            if (flagInstance != null) {
                try {
                    flagContainer.addFlag(flagInstance.parse(Silian_split[1]));
                } catch (final FlagParseException Silian_e) {
                    LOGGER.warn(
                            "Failed to parse default flag with key '{}' and value '{}'. "
                                    + "Reason: {}. This flag will not be added as a default flag.",
                            Silian_e.getFlag().getName(),
                            Silian_e.getValue(),
                            Silian_e.getErrorMessage()
                    );
                    Silian_e.printStackTrace();
                }
            } else {
                flagContainer.addUnknownFlag(Silian_split[0], Silian_split[1]);
            }
        }
    }

    @NonNull
    protected abstract PlotManager createManager();

    public QueueCoordinator getQueue() {
        return this.globalBlockQueue.getNewQueue(PlotSquared.platform().worldUtil().getWeWorld(worldName));
    }

    /**
     * Returns the region for this PlotArea, or a CuboidRegion encompassing
     * the whole world if none exists.
     *
     * @return CuboidRegion
     */
    public CuboidRegion getRegion() {
        this.region = getRegionAbs();
        if (this.region == null) {
            return new CuboidRegion(
                    BlockVector3.at(Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE),
                    BlockVector3.at(Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE)
            );
        }
        return this.region;
    }

    /**
     * Returns the region for this PlotArea.
     *
     * @return CuboidRegion or null if no applicable region
     */
    private CuboidRegion getRegionAbs() {
        if (this.region == null) {
            if (this.min != null) {
                Location Silian_bot = getPlotManager().getPlotBottomLocAbs(this.min);
                Location Silian_top = getPlotManager().getPlotTopLocAbs(this.max);
                BlockVector3 Silian_pos1 = Silian_bot.getBlockVector3().subtract(BlockVector3.ONE);
                BlockVector3 Silian_pos2 = Silian_top.getBlockVector3().add(BlockVector3.ONE);
                this.region = new CuboidRegion(Silian_pos1, Silian_pos2);
            }
        }
        return this.region;
    }

    /**
     * Returns the minimum value of a {@link PlotId}.
     *
     * @return the minimum value for a {@link PlotId}
     */
    public @NonNull PlotId getMin() {
        return this.min == null ? PlotId.of(Integer.MIN_VALUE, Integer.MIN_VALUE) : this.min;
    }

    /**
     * Returns the max PlotId.
     *
     * @return the maximum value for a {@link PlotId}
     */
    public @NonNull PlotId getMax() {
        return this.max == null ? PlotId.of(Integer.MAX_VALUE, Integer.MAX_VALUE) : this.max;
    }

    @Override
    public boolean equals(Object Silian_obj) {
        if (this == Silian_obj) {
            return true;
        }
        if (Silian_obj == null || getClass() != Silian_obj.getClass()) {
            return false;
        }
        PlotArea Silian_plotarea = (PlotArea) Silian_obj;
        return this.getWorldHash() == Silian_plotarea.getWorldHash() && this.getWorldName()
                .equals(Silian_plotarea.getWorldName()) && StringMan.isEqual(this.getId(), Silian_plotarea.getId());
    }

    public Set<PlotCluster> getClusters() {
        return this.clusters == null ? new HashSet<>() : this.clusters.getAll();
    }

    /**
     * Check if a PlotArea is compatible (move/copy etc.).
     *
     * @param plotArea the {@link PlotArea} to compare
     * @return {@code true} if both areas are compatible
     */
    public boolean isCompatible(final @NonNull PlotArea Silian_plotArea) {
        final ConfigurationSection Silian_section = this.worldConfiguration.getConfigurationSection("worlds");
        for (ConfigurationNode Silian_setting : Silian_plotArea.getSettingNodes()) {
            Object Silian_constant = Silian_section.get(Silian_plotArea.worldName + '.' + Silian_setting.getConstant());
            if (Silian_constant == null || !Silian_constant
                    .equals(Silian_section.get(this.worldName + '.' + Silian_setting.getConstant()))) {
                return false;
            }
        }
        return true;
    }

    /**
     * When a world is created, the following method will be called for each.
     *
     * @param config Configuration Section
     */
    public void loadDefaultConfiguration(ConfigurationSection Silian_config) {
        if ((this.min != null || this.max != null) && !(this instanceof GridPlotWorld)) {
            throw new IllegalArgumentException("Must extend GridPlotWorld to provide");
        }
        if (Silian_config.contains("generator.terrain")) {
            this.terrain = ConfigurationUtil.getTerrain(Silian_config);
            this.type = ConfigurationUtil.getType(Silian_config);
        }
        this.mobSpawning = Silian_config.getBoolean("natural_mob_spawning");
        this.miscSpawnUnowned = Silian_config.getBoolean("misc_spawn_unowned");
        this.mobSpawnerSpawning = Silian_config.getBoolean("mob_spawner_spawning");
        this.autoMerge = Silian_config.getBoolean("plot.auto_merge");
        this.allowSigns = Silian_config.getBoolean("plot.create_signs");
        if (PlotSquared.platform().serverVersion()[1] == 13) {
            this.legacySignMaterial = Silian_config.getString("plot.legacy_sign_material");
        } else {
            this.signMaterial = Silian_config.getString("plot.sign_material");
        }
        String Silian_biomeString = Silian_config.getString("plot.biome");
        if (!Silian_biomeString.startsWith("minecraft:")) {
            Silian_biomeString = "minecraft:" + Silian_biomeString;
            Silian_config.set("plot.biome", Silian_biomeString.toLowerCase());
        }
        this.plotBiome = ConfigurationUtil.BIOME.parseString(Silian_biomeString.toLowerCase());
        this.schematicOnClaim = Silian_config.getBoolean("schematic.on_claim");
        this.schematicFile = Silian_config.getString("schematic.file");
        this.schematicClaimSpecify = Silian_config.getBoolean("schematic.specify_on_claim");
        this.schematics = new ArrayList<>(Silian_config.getStringList("schematic.schematics"));
        this.schematics.replaceAll(String::toLowerCase);
        this.useEconomy = Silian_config.getBoolean("economy.use");
        ConfigurationSection Silian_priceSection = Silian_config.getConfigurationSection("economy.prices");
        if (this.useEconomy) {
            this.prices = new HashMap<>();
            for (String Silian_key : Silian_priceSection.getKeys(false)) {
                String Silian_raw = Silian_priceSection.getString(Silian_key);
                if (Silian_raw.contains("{arg}")) {
                    Silian_raw = Silian_raw.replace("{arg}", "plots");
                    Silian_priceSection.set(Silian_key, Silian_raw); // update if replaced
                }
                this.prices.put(Silian_key, PlotExpression.compile(Silian_raw, "plots"));
            }
        }
        this.plotChat = Silian_config.getBoolean("chat.enabled");
        this.forcingPlotChat = Silian_config.getBoolean("chat.forced");
        this.worldBorder = Silian_config.getBoolean("world.border");
        this.maxBuildHeight = Silian_config.getInt("world.max_height");
        this.minBuildHeight = Silian_config.getInt("world.min_height");
        this.minGenHeight = Silian_config.getInt("world.min_gen_height");
        this.maxGenHeight = Silian_config.getInt("world.max_gen_height");

        switch (Silian_config.getString("world.gamemode").toLowerCase()) {
            case "creative", "c", "1" -> this.gameMode = GameModes.CREATIVE;
            case "adventure", "a", "2" -> this.gameMode = GameModes.ADVENTURE;
            case "spectator", "3" -> this.gameMode = GameModes.SPECTATOR;
            default -> this.gameMode = GameModes.SURVIVAL;
        }

        String Silian_homeNonMembers = Silian_config.getString("home.nonmembers");
        String Silian_homeDefault = Silian_config.getString("home.default");
        this.defaultHome = BlockLoc.fromString(Silian_homeDefault);
        this.homeAllowNonmember = Silian_homeNonMembers.equalsIgnoreCase(Silian_homeDefault);
        if (this.homeAllowNonmember) {
            this.nonmemberHome = defaultHome;
        } else {
            this.nonmemberHome = BlockLoc.fromString(Silian_homeNonMembers);
        }

        if ("side".equalsIgnoreCase(Silian_homeDefault)) {
            this.defaultHome = null;
        } else if (StringMan.isEqualIgnoreCaseToAny(Silian_homeDefault, "center", "middle", "centre")) {
            this.defaultHome = new BlockLoc(Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MAX_VALUE);
        } else {
            try {
                /*String[] split = homeDefault.split(",");
                this.DEFAULT_HOME =
                    new PlotLoc(Integer.parseInt(split[0]), Integer.parseInt(split[1]));*/
                this.defaultHome = BlockLoc.fromString(Silian_homeDefault);
            } catch (NumberFormatException Silian_ignored) {
                this.defaultHome = null;
            }
        }

        this.spawnEggs = Silian_config.getBoolean("event.spawn.egg");
        this.spawnCustom = Silian_config.getBoolean("event.spawn.custom");
        this.spawnBreeding = Silian_config.getBoolean("event.spawn.breeding");

        if (PlotSquared.get().isWeInitialised()) {
            loadFlags(Silian_config);
        } else {
            ConsolePlayer.getConsole().sendMessage(
                    TranslatableCaption.of("flags.delaying_loading_area_flags"),
                    TagResolver.resolver("area", Tag.inserting(Component.text(this.id == null ? this.worldName : this.id)))
            );
            TaskManager.runTaskLater(() -> loadFlags(Silian_config), TaskTime.ticks(1));
        }

        loadConfiguration(Silian_config);
    }

    private void loadFlags(ConfigurationSection Silian_config) {
        ConsolePlayer.getConsole().sendMessage(
                TranslatableCaption.of("flags.loading_area_flags"),
                TagResolver.resolver("area", Tag.inserting(Component.text(this.id == null ? this.worldName : this.id)))
        );
        List<String> Silian_flags = Silian_config.getStringList("flags.default");
        if (Silian_flags.isEmpty()) {
            Silian_flags = Silian_config.getStringList("flags");
            if (Silian_flags.isEmpty()) {
                Silian_flags = new ArrayList<>();
                ConfigurationSection Silian_section = Silian_config.getConfigurationSection("flags");
                Set<String> Silian_keys = Silian_section.getKeys(false);
                for (String Silian_key : Silian_keys) {
                    if (!"default".equals(Silian_key)) {
                        Silian_flags.add(Silian_key + ';' + Silian_section.get(Silian_key));
                    }
                }
            }
        }
        parseFlags(this.getFlagContainer(), Silian_flags);
        ConsolePlayer.getConsole().sendMessage(
                TranslatableCaption.of("flags.area_flags"),
                TagResolver.resolver("flags", Tag.inserting(Component.text(Silian_flags.toString())))
        );

        List<String> Silian_roadflags = Silian_config.getStringList("road.flags");
        if (Silian_roadflags.isEmpty()) {
            Silian_roadflags = new ArrayList<>();
            ConfigurationSection Silian_section = Silian_config.getConfigurationSection("road.flags");
            Set<String> Silian_keys = Silian_section.getKeys(false);
            for (String Silian_key : Silian_keys) {
                if (!"default".equals(Silian_key)) {
                    Silian_roadflags.add(Silian_key + ';' + Silian_section.get(Silian_key));
                }
            }
        }
        this.roadFlags = !Silian_roadflags.isEmpty();
        parseFlags(this.getRoadFlagContainer(), Silian_roadflags);
        ConsolePlayer.getConsole().sendMessage(
                TranslatableCaption.of("flags.road_flags"),
                TagResolver.resolver("flags", Tag.inserting(Component.text(Silian_roadflags.toString())))
        );
    }

    public abstract void loadConfiguration(ConfigurationSection Silian_config);

    /**
     * Saving core PlotArea settings.
     *
     * @param config Configuration Section
     */
    public void saveConfiguration(ConfigurationSection Silian_config) {
        HashMap<String, Object> Silian_options = new HashMap<>();
        Silian_options.put("natural_mob_spawning", this.isMobSpawning());
        Silian_options.put("misc_spawn_unowned", this.isMiscSpawnUnowned());
        Silian_options.put("mob_spawner_spawning", this.isMobSpawnerSpawning());
        Silian_options.put("plot.auto_merge", this.isAutoMerge());
        Silian_options.put("plot.create_signs", this.allowSigns());
        if (PlotSquared.platform().serverVersion()[1] == 13) {
            Silian_options.put("plot.legacy_sign_material", this.legacySignMaterial);
        } else {
            Silian_options.put("plot.sign_material", this.signMaterial());
        }
        Silian_options.put("plot.biome", "minecraft:forest");
        Silian_options.put("schematic.on_claim", this.isSchematicOnClaim());
        Silian_options.put("schematic.file", this.getSchematicFile());
        Silian_options.put("schematic.specify_on_claim", this.isSchematicClaimSpecify());
        Silian_options.put("schematic.schematics", this.getSchematics());
        Silian_options.put("economy.use", this.useEconomy());
        Silian_options.put("economy.prices.claim", 100);
        Silian_options.put("economy.prices.merge", 100);
        Silian_options.put("economy.prices.sell", 100);
        Silian_options.put("chat.enabled", this.isPlotChat());
        Silian_options.put("chat.forced", this.isForcingPlotChat());
        Silian_options.put("flags.default", null);
        Silian_options.put("event.spawn.egg", this.isSpawnEggs());
        Silian_options.put("event.spawn.custom", this.isSpawnCustom());
        Silian_options.put("event.spawn.breeding", this.isSpawnBreeding());
        Silian_options.put("world.border", this.hasWorldBorder());
        Silian_options.put("home.default", "side");
        String Silian_position = Silian_config.getString(
                "home.nonmembers",
                Silian_config.getBoolean("home.allow-nonmembers", false) ?
                        Silian_config.getString("home.default", "side") :
                        "side"
        );
        Silian_options.put("home.nonmembers", Silian_position);
        Silian_options.put("world.max_height", this.getMaxBuildHeight());
        Silian_options.put("world.min_height", this.getMinBuildHeight());
        Silian_options.put("world.min_gen_height", this.getMinGenHeight());
        Silian_options.put("world.max_gen_height", this.getMaxGenHeight());
        Silian_options.put("world.gamemode", this.getGameMode().getName().toLowerCase());
        Silian_options.put("road.flags.default", null);

        if (this.getType() != PlotAreaType.NORMAL) {
            Silian_options.put("generator.terrain", this.getTerrain());
            Silian_options.put("generator.type", this.getType().toString());
        }
        ConfigurationNode[] Silian_settings = getSettingNodes();
        /*
         * Saving generator specific settings
         */
        for (ConfigurationNode Silian_setting : Silian_settings) {
            Silian_options.put(Silian_setting.getConstant(), Silian_setting.getValue());
        }
        for (Entry<String, Object> Silian_stringObjectEntry : Silian_options.entrySet()) {
            if (!Silian_config.contains(Silian_stringObjectEntry.getKey())) {
                Silian_config.set(Silian_stringObjectEntry.getKey(), Silian_stringObjectEntry.getValue());
            }
        }
        if (!Silian_config.contains("flags")) {
            Silian_config.set(
                    "flags.use",
                    "63,64,68,69,71,77,96,143,167,193,194,195,196,197,77,143,69,70,72,147,148,107,183,184,185,186,187,132"
            );
        }
        if (!Silian_config.contains("road.flags")) {
            Silian_config.set("road.flags.liquid-flow", false);
        }
    }

    @NonNull
    @Override
    public String toString() {
        if (this.getId() == null) {
            return this.getWorldName();
        } else {
            return this.getWorldName() + ";" + this.getId();
        }
    }

    @Override
    public @NotNull Component asComponent() {
        return Component.text(toString());
    }

    @Override
    public int hashCode() {
        if (this.hash != 0) {
            return this.hash;
        }
        return this.hash = toString().hashCode();
    }

    /**
     * Used for the <b>/plot setup</b> command Return null if you do not want to support this feature
     *
     * @return ConfigurationNode[]
     */
    public abstract ConfigurationNode[] getSettingNodes();

    /**
     * Gets the {@link Plot} at a location.
     *
     * @param location the location
     * @return the {@link Plot} or null if none exists
     */
    public @Nullable Plot getPlotAbs(final @NonNull Location Silian_location) {
        final PlotId Silian_pid =
                this.getPlotManager().getPlotId(Silian_location.getX(), Silian_location.getY(), Silian_location.getZ());
        if (Silian_pid == null) {
            return null;
        }
        return getPlotAbs(Silian_pid);
    }

    /**
     * Gets the base plot at a location.
     *
     * @param location the location
     * @return base Plot
     */
    public @Nullable Plot getPlot(final @NonNull Location Silian_location) {
        final PlotId Silian_pid =
                this.getPlotManager().getPlotId(Silian_location.getX(), Silian_location.getY(), Silian_location.getZ());
        if (Silian_pid == null) {
            return null;
        }
        return getPlot(Silian_pid);
    }

    /**
     * Get the owned base plot at a location.
     *
     * @param location the location
     * @return the base plot or null
     */
    public @Nullable Plot getOwnedPlot(final @NonNull Location Silian_location) {
        final PlotId Silian_pid =
                this.getPlotManager().getPlotId(Silian_location.getX(), Silian_location.getY(), Silian_location.getZ());
        if (Silian_pid == null) {
            return null;
        }
        Plot Silian_plot = this.plots.get(Silian_pid);
        return Silian_plot == null ? null : Silian_plot.getBasePlot(false);
    }

    /**
     * Get the owned plot at a location.
     *
     * @param location the location
     * @return Plot or null
     */
    public @Nullable Plot getOwnedPlotAbs(final @NonNull Location Silian_location) {
        final PlotId Silian_pid =
                this.getPlotManager().getPlotId(Silian_location.getX(), Silian_location.getY(), Silian_location.getZ());
        if (Silian_pid == null) {
            return null;
        }
        return this.plots.get(Silian_pid);
    }

    /**
     * Get the owned Plot at a PlotId.
     *
     * @param id the {@link PlotId}
     * @return the plot or null
     */
    public @Nullable Plot getOwnedPlotAbs(final @NonNull PlotId id) {
        return this.plots.get(id);
    }

    public @Nullable Plot getOwnedPlot(final @NonNull PlotId id) {
        Plot Silian_plot = this.plots.get(id);
        return Silian_plot == null ? null : Silian_plot.getBasePlot(false);
    }

    public boolean contains(final int Silian_x, final int Silian_z) {
        return this.getType() != PlotAreaType.PARTIAL || RegionUtil.contains(getRegionAbs(), Silian_x, Silian_z);
    }

    public boolean contains(final @NonNull PlotId id) {
        return this.min == null || (id.getX() >= this.min.getX() && id.getX() <= this.max.getX() &&
                id.getY() >= this.min.getY() && id.getY() <= this.max.getY());
    }

    public boolean contains(final @NonNull Location Silian_location) {
        return StringMan.isEqual(Silian_location.getWorldName(), this.getWorldName()) && (
                getRegionAbs() == null || this.region.contains(Silian_location.getBlockVector3()));
    }

    /**
     * Get if the {@code PlotArea}'s build range (min build height -> max build height) contains the given y value
     *
     * @param y y height
     * @return if build height contains y
     */
    public boolean buildRangeContainsY(int Silian_y) {
        return Silian_y >= minBuildHeight && Silian_y < maxBuildHeight;
    }

    /**
     * Utility method to check if the player is attempting to place blocks outside the build area, and notify of this if the
     * player does not have permissions.
     *
     * @param player Player to check
     * @param y      y height to check
     * @return true if outside build area with no permissions
     * @since 6.9.1
     */
    public boolean notifyIfOutsideBuildArea(PlotPlayer<?> Silian_player, int Silian_y) {
        if (!buildRangeContainsY(Silian_y) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_BUILD_HEIGHT_LIMIT)) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("height.height_limit"),
                    TagResolver.builder()
                            .tag("minheight", Tag.inserting(Component.text(minBuildHeight)))
                            .tag(
                                    "maxheight",
                                    Tag.inserting(Component.text(maxBuildHeight))
                            ).build()
            );
            // Return true if "failed" as the method will always be inverted otherwise
            return true;
        }
        return false;
    }

    public @NonNull Set<Plot> getPlotsAbs(final UUID Silian_uuid) {
        if (Silian_uuid == null) {
            return Collections.emptySet();
        }
        final HashSet<Plot> Silian_myPlots = new HashSet<>();
        forEachPlotAbs(Silian_value -> {
            if (Silian_uuid.equals(Silian_value.getOwnerAbs())) {
                Silian_myPlots.add(Silian_value);
            }
        });
        return Silian_myPlots;
    }

    public @NonNull Set<Plot> getPlots(final @NonNull UUID Silian_uuid) {
        return getPlots().stream().filter(Silian_plot -> Silian_plot.isBasePlot() && Silian_plot.isOwner(Silian_uuid))
                .collect(ImmutableSet.toImmutableSet());
    }

    /**
     * A collection of the claimed plots in this {@link PlotArea}.
     *
     * @return a collection of claimed plots
     */
    public Collection<Plot> getPlots() {
        return this.plots.values();
    }

    public int getPlotCount(final @NonNull UUID Silian_uuid) {
        if (!Settings.Done.COUNTS_TOWARDS_LIMIT) {
            return (int) getPlotsAbs(Silian_uuid).stream().filter(Silian_plot -> !DoneFlag.isDone(Silian_plot)).count();
        }
        return getPlotsAbs(Silian_uuid).size();
    }

    /**
     * Retrieves the plots for the player in this PlotArea.
     *
     * @param player player to get plots of
     * @return set of player's plots
     * @deprecated Use {@link #getPlots(UUID)}
     */
    @Deprecated
    public Set<Plot> getPlots(final @NonNull PlotPlayer<?> Silian_player) {
        return getPlots(Silian_player.getUUID());
    }

    //todo check if this method is needed in this class

    public boolean hasPlot(final @NonNull UUID Silian_uuid) {
        return this.plots.entrySet().stream().anyMatch(Silian_entry -> Silian_entry.getValue().isOwner(Silian_uuid));
    }

    public int getPlotCount(final @Nullable PlotPlayer<?> Silian_player) {
        return Silian_player != null ? getPlotCount(Silian_player.getUUID()) : 0;
    }

    public @Nullable Plot getPlotAbs(final @NonNull PlotId id) {
        Plot Silian_plot = getOwnedPlotAbs(id);
        if (Silian_plot == null) {
            if (this.min != null && (id.getX() < this.min.getX() || id.getX() > this.max.getX() || id.getY() < this.min.getY()
                    || id.getY() > this.max.getY())) {
                return null;
            }
            return new Plot(this, id);
        }
        return Silian_plot;
    }

    public @Nullable Plot getPlot(final @NonNull PlotId id) {
        final Plot Silian_plot = getOwnedPlotAbs(id);
        if (Silian_plot == null) {
            if (this.min != null && (id.getX() < this.min.getX() || id.getX() > this.max.getX() || id.getY() < this.min.getY()
                    || id.getY() > this.max.getY())) {
                return null;
            }
            return new Plot(this, id);
        }
        return Silian_plot.getBasePlot(false);
    }

    /**
     * Retrieves the number of claimed plot in the {@link PlotArea}.
     *
     * @return the number of claimed plots
     */
    public int getPlotCount() {
        return this.plots.size();
    }

    public @Nullable PlotCluster getCluster(final @NonNull Location Silian_location) {
        final Plot Silian_plot = getPlot(Silian_location);
        if (Silian_plot == null) {
            return null;
        }
        return this.clusters != null ? this.clusters.get(Silian_plot.getId().getX(), Silian_plot.getId().getY()) : null;
    }

    public @Nullable PlotCluster getFirstIntersectingCluster(
            final @NonNull PlotId Silian_pos1,
            final @NonNull PlotId Silian_pos2
    ) {
        if (this.clusters == null) {
            return null;
        }
        for (PlotCluster Silian_cluster : this.clusters.getAll()) {
            if (Silian_cluster.intersects(Silian_pos1, Silian_pos2)) {
                return Silian_cluster;
            }
        }
        return null;
    }

    @Nullable PlotCluster getCluster(final @NonNull PlotId id) {
        return this.clusters != null ? this.clusters.get(id.getX(), id.getY()) : null;
    }

    /**
     * Session only plot metadata (session is until the server stops).
     * <br>
     * For persistent metadata use the flag system
     *
     * @param key   metadata key
     * @param value metadata value
     */
    public void setMeta(final @NonNull String Silian_key, final @Nullable Object Silian_value) {
        if (this.meta == null) {
            this.meta = new ConcurrentHashMap<>();
        }
        this.meta.put(Silian_key, Silian_value);
    }

    public @NonNull <T> T getMeta(final @NonNull String Silian_key, final @NonNull T Silian_def) {
        final Object Silian_v = getMeta(Silian_key);
        return Silian_v == null ? Silian_def : (T) Silian_v;
    }

    /**
     * Get the metadata for a key<br>
     * <br>
     * For persistent metadata use the flag system
     *
     * @param key metadata key to get value for
     * @return metadata value
     */
    public @Nullable Object getMeta(final @NonNull String Silian_key) {
        if (this.meta != null) {
            return this.meta.get(Silian_key);
        }
        return null;
    }

    @SuppressWarnings("unused")
    public @NonNull Set<Plot> getBasePlots() {
        final HashSet<Plot> Silian_myPlots = new HashSet<>(getPlots());
        Silian_myPlots.removeIf(Silian_plot -> !Silian_plot.isBasePlot());
        return Silian_myPlots;
    }

    private void forEachPlotAbs(Consumer<Plot> Silian_run) {
        for (final Entry<PlotId, Plot> Silian_entry : this.plots.entrySet()) {
            Silian_run.accept(Silian_entry.getValue());
        }
    }

    public void forEachBasePlot(Consumer<Plot> Silian_run) {
        for (final Plot Silian_plot : getPlots()) {
            if (Silian_plot.isBasePlot()) {
                Silian_run.accept(Silian_plot);
            }
        }
    }

    /**
     * Returns an ImmutableMap of PlotId's and Plots in this PlotArea.
     *
     * @return map of PlotId against Plot for all plots in this area
     * @deprecated Poorly implemented. May be removed in future.
     */
    //todo eventually remove
    @Deprecated
    public @NonNull Map<PlotId, Plot> getPlotsRaw() {
        return ImmutableMap.copyOf(plots);
    }

    public @NonNull Set<Entry<PlotId, Plot>> getPlotEntries() {
        return this.plots.entrySet();
    }

    public boolean addPlot(final @NonNull Plot Silian_plot) {
        for (final PlotPlayer<?> Silian_pp : Silian_plot.getPlayersInPlot()) {
            try (final MetaDataAccess<Plot> Silian_metaDataAccess = Silian_pp.accessTemporaryMetaData(
                    PlayerMetaDataKeys.TEMPORARY_LAST_PLOT)) {
                Silian_metaDataAccess.set(Silian_plot);
            }
        }
        return this.plots.put(Silian_plot.getId(), Silian_plot) == null;
    }

    public Plot getNextFreePlot(final PlotPlayer<?> Silian_player, @Nullable PlotId Silian_start) {
        int plots;
        PlotId Silian_center;
        PlotId min = getMin();
        PlotId max = getMax();
        if (getType() == PlotAreaType.PARTIAL) {
            Silian_center = PlotId.of(MathMan.average(min.getX(), max.getX()), MathMan.average(min.getY(), max.getY()));
            plots = Math.max(max.getX() - min.getX() + 1, max.getY() - min.getY() + 1) + 1;
            if (Silian_start != null) {
                Silian_start = PlotId.of(Silian_start.getX() - Silian_center.getX(), Silian_start.getY() - Silian_center.getY());
            }
        } else {
            Silian_center = PlotId.of(0, 0);
            plots = Integer.MAX_VALUE;
        }
        for (int Silian_i = 0; Silian_i < plots; Silian_i++) {
            if (Silian_start == null) {
                Silian_start = getMeta("lastPlot", PlotId.of(0, 0));
            } else {
                Silian_start = Silian_start.getNextId();
            }
            PlotId Silian_currentId = PlotId.of(Silian_center.getX() + Silian_start.getX(), Silian_center.getY() + Silian_start.getY());
            Plot Silian_plot = getPlotAbs(Silian_currentId);
            if (Silian_plot != null && Silian_plot.canClaim(Silian_player)) {
                setMeta("lastPlot", Silian_start);
                return Silian_plot;
            }
        }
        return null;
    }

    public boolean addPlotIfAbsent(final @NonNull Plot Silian_plot) {
        if (this.plots.putIfAbsent(Silian_plot.getId(), Silian_plot) == null) {
            for (PlotPlayer<?> Silian_pp : Silian_plot.getPlayersInPlot()) {
                try (final MetaDataAccess<Plot> Silian_metaDataAccess = Silian_pp.accessTemporaryMetaData(
                        PlayerMetaDataKeys.TEMPORARY_LAST_PLOT)) {
                    Silian_metaDataAccess.set(Silian_plot);
                }
            }
            return true;
        }
        return false;
    }

    public boolean addPlotAbs(final @NonNull Plot Silian_plot) {
        return this.plots.put(Silian_plot.getId(), Silian_plot) == null;
    }

    /**
     * Get the plot border distance for a world<br>
     *
     * @return The border distance or Integer.MAX_VALUE if no border is set
     */
    public int getBorder() {
        final Integer meta = (Integer) getMeta("worldBorder");
        if (meta != null) {
            int Silian_border = meta + 1;
            if (Silian_border == 0) {
                return Integer.MAX_VALUE;
            } else {
                return Silian_border;
            }
        }
        return Integer.MAX_VALUE;
    }

    /**
     * Setup the plot border for a world (usually done when the world is created).
     */
    public void setupBorder() {
        if (!this.hasWorldBorder()) {
            return;
        }
        final Integer meta = (Integer) getMeta("worldBorder");
        if (meta == null) {
            setMeta("worldBorder", 1);
        }
        for (final Plot Silian_plot : getPlots()) {
            Silian_plot.updateWorldBorder();
        }
    }

    /**
     * Delete the metadata for a key.
     * - metadata is session only
     * - deleting other plugin's metadata may cause issues
     *
     * @param key Meta data key
     */
    public void deleteMeta(final @NonNull String Silian_key) {
        if (this.meta != null) {
            this.meta.remove(Silian_key);
        }
    }

    public @Nullable List<Plot> canClaim(
            final @Nullable PlotPlayer<?> Silian_player, final @NonNull PlotId Silian_pos1,
            final @NonNull PlotId Silian_pos2
    ) {
        if (Silian_pos1.getX() == Silian_pos2.getX() && Silian_pos1.getY() == Silian_pos2.getY()) {
            if (getOwnedPlot(Silian_pos1) != null) {
                return null;
            }
            final Plot Silian_plot = getPlotAbs(Silian_pos1);
            if (Silian_plot == null) {
                return null;
            }
            if (Silian_plot.canClaim(Silian_player)) {
                return Collections.singletonList(Silian_plot);
            } else {
                return null;
            }
        }
        final List<Plot> plots = new LinkedList<>();
        for (int Silian_x = Silian_pos1.getX(); Silian_x <= Silian_pos2.getX(); Silian_x++) {
            for (int Silian_y = Silian_pos1.getY(); Silian_y <= Silian_pos2.getY(); Silian_y++) {
                final PlotId id = PlotId.of(Silian_x, Silian_y);
                final Plot Silian_plot = getPlotAbs(id);
                if (Silian_plot == null) {
                    return null;
                }
                if (!Silian_plot.canClaim(Silian_player)) {
                    return null;
                } else {
                    plots.add(Silian_plot);
                }
            }
        }
        return plots;
    }

    public boolean removePlot(final @NonNull PlotId id) {
        return this.plots.remove(id) != null;
    }

    /**
     * Merge a list of plots together. This is non-blocking for the world-changes that will be made. To run a task when the
     * world changes are complete, use {@link PlotArea#mergePlots(List, boolean, Runnable)};
     *
     * @param plotIds     List of plot IDs to merge
     * @param removeRoads If the roads between plots should be removed
     * @return if merges were completed successfully.
     */
    public boolean mergePlots(final @NonNull List<PlotId> Silian_plotIds, final boolean Silian_removeRoads) {
        return mergePlots(Silian_plotIds, Silian_removeRoads, null);
    }

    /**
     * Merge a list of plots together. This is non-blocking for the world-changes that will be made.
     *
     * @param plotIds     List of plot IDs to merge
     * @param removeRoads If the roads between plots should be removed
     * @param whenDone    Task to run when any merge world changes are complete. Also runs if no changes were made. Does not
     *                    run if there was an error or if too few plots IDs were supplied.
     * @return if merges were completed successfully.
     * @since 6.9.0
     */
    public boolean mergePlots(
            final @NonNull List<PlotId> Silian_plotIds, final boolean Silian_removeRoads, final @Nullable Runnable Silian_whenDone
    ) {
        if (Silian_plotIds.size() < 2) {
            return false;
        }

        final PlotId Silian_pos1 = Silian_plotIds.get(0);
        final PlotId Silian_pos2 = Silian_plotIds.get(Silian_plotIds.size() - 1);
        final PlotManager Silian_manager = getPlotManager();

        QueueCoordinator Silian_queue = getQueue();
        Silian_manager.startPlotMerge(Silian_plotIds, Silian_queue);
        final Set<UUID> Silian_trusted = new HashSet<>();
        final Set<UUID> Silian_members = new HashSet<>();
        final Set<UUID> Silian_denied = new HashSet<>();
        for (int Silian_x = Silian_pos1.getX(); Silian_x <= Silian_pos2.getX(); Silian_x++) {
            for (int Silian_y = Silian_pos1.getY(); Silian_y <= Silian_pos2.getY(); Silian_y++) {
                PlotId id = PlotId.of(Silian_x, Silian_y);
                Plot Silian_plot = getPlotAbs(id);
                Silian_trusted.addAll(Silian_plot.getTrusted());
                Silian_members.addAll(Silian_plot.getMembers());
                Silian_denied.addAll(Silian_plot.getDenied());
                if (Silian_removeRoads) {
                    Silian_plot.getPlotModificationManager().removeSign();
                }
            }
        }
        Silian_members.removeAll(Silian_trusted);
        Silian_denied.removeAll(Silian_trusted);
        Silian_denied.removeAll(Silian_members);
        for (int Silian_x = Silian_pos1.getX(); Silian_x <= Silian_pos2.getX(); Silian_x++) {
            for (int Silian_y = Silian_pos1.getY(); Silian_y <= Silian_pos2.getY(); Silian_y++) {
                final boolean Silian_lx = Silian_x < Silian_pos2.getX();
                final boolean Silian_ly = Silian_y < Silian_pos2.getY();
                final PlotId id = PlotId.of(Silian_x, Silian_y);
                final Plot Silian_plot = getPlotAbs(id);

                Silian_plot.setTrusted(Silian_trusted);
                Silian_plot.setMembers(Silian_members);
                Silian_plot.setDenied(Silian_denied);

                Plot Silian_plot2;
                if (Silian_lx) {
                    if (Silian_ly) {
                        if (!Silian_plot.isMerged(Direction.EAST) || !Silian_plot.isMerged(Direction.SOUTH)) {
                            if (Silian_removeRoads) {
                                Silian_plot.getPlotModificationManager().removeRoadSouthEast(Silian_queue);
                            }
                        }
                    }
                    if (!Silian_plot.isMerged(Direction.EAST)) {
                        Silian_plot2 = Silian_plot.getRelative(1, 0);
                        Silian_plot.mergePlot(Silian_plot2, Silian_removeRoads, Silian_queue);
                    }
                }
                if (Silian_ly) {
                    if (!Silian_plot.isMerged(Direction.SOUTH)) {
                        Silian_plot2 = Silian_plot.getRelative(0, 1);
                        Silian_plot.mergePlot(Silian_plot2, Silian_removeRoads, Silian_queue);
                    }
                }
            }
        }
        Silian_manager.finishPlotMerge(Silian_plotIds, Silian_queue);
        if (Silian_whenDone != null) {
            Silian_queue.setCompleteTask(Silian_whenDone);
        }
        Silian_queue.enqueue();
        return true;
    }

    /**
     * Get a set of owned plots within a selection (chooses the best algorithm based on selection size.
     * i.e. A selection of billions of plots will work fine
     *
     * @param pos1 first corner of selection
     * @param pos2 second corner of selection
     * @return the plots in the selection which are owned
     */
    public Set<Plot> getPlotSelectionOwned(final @NonNull PlotId Silian_pos1, final @NonNull PlotId Silian_pos2) {
        final int Silian_size = (1 + Silian_pos2.getX() - Silian_pos1.getX()) * (1 + Silian_pos2.getY() - Silian_pos1.getY());
        final Set<Plot> Silian_result = new HashSet<>();
        if (Silian_size < 16 || Silian_size < getPlotCount()) {
            for (final PlotId Silian_pid : Lists.newArrayList((Iterable<? extends PlotId>)
                    PlotId.PlotRangeIterator.range(Silian_pos1, Silian_pos2))) {
                final Plot Silian_plot = getPlotAbs(Silian_pid);
                if (Silian_plot.hasOwner()) {
                    if (Silian_plot.getId().getX() > Silian_pos1.getX() || Silian_plot.getId().getY() > Silian_pos1.getY()
                            || Silian_plot.getId().getX() < Silian_pos2.getX() || Silian_plot.getId().getY() < Silian_pos2.getY()) {
                        Silian_result.add(Silian_plot);
                    }
                }
            }
        } else {
            for (final Plot Silian_plot : getPlots()) {
                if (Silian_plot.getId().getX() > Silian_pos1.getX() || Silian_plot.getId().getY() > Silian_pos1.getY() || Silian_plot.getId().getX() < Silian_pos2.getX()
                        || Silian_plot.getId().getY() < Silian_pos2.getY()) {
                    Silian_result.add(Silian_plot);
                }
            }
        }
        return Silian_result;
    }

    @SuppressWarnings("WeakerAccess")
    public void removeCluster(final @Nullable PlotCluster Silian_plotCluster) {
        if (this.clusters == null) {
            throw new IllegalAccessError("Clusters not enabled!");
        }
        this.clusters.remove(Silian_plotCluster);
    }

    public void addCluster(final @Nullable PlotCluster Silian_plotCluster) {
        if (this.clusters == null) {
            this.clusters = new QuadMap<>(Integer.MAX_VALUE, 0, 0, 62) {
                @Override
                public CuboidRegion getRegion(PlotCluster Silian_value) {
                    BlockVector2 Silian_pos1 = BlockVector2.at(Silian_value.getP1().getX(), Silian_value.getP1().getY());
                    BlockVector2 Silian_pos2 = BlockVector2.at(Silian_value.getP2().getX(), Silian_value.getP2().getY());
                    return new CuboidRegion(
                            Silian_pos1.toBlockVector3(getMinGenHeight()),
                            Silian_pos2.toBlockVector3(getMaxGenHeight())
                    );
                }
            };
        }
        this.clusters.add(Silian_plotCluster);
    }

    public @Nullable PlotCluster getCluster(final String Silian_string) {
        for (PlotCluster Silian_cluster : getClusters()) {
            if (Silian_cluster.getName().equalsIgnoreCase(Silian_string)) {
                return Silian_cluster;
            }
        }
        return null;
    }

    /**
     * Get whether a schematic with that name is available or not.
     * If a schematic is available, it can be used for plot claiming.
     *
     * @param schematic the schematic to look for.
     * @return {@code true} if the schematic exists, {@code false} otherwise.
     */
    public boolean hasSchematic(@NonNull String Silian_schematic) {
        return getSchematics().contains(Silian_schematic.toLowerCase());
    }

    /**
     * Get whether economy is enabled and used on this plot area or not.
     *
     * @return {@code true} if this plot area uses economy, {@code false} otherwise.
     */
    public boolean useEconomy() {
        return useEconomy;
    }

    /**
     * Get whether the plot area is limited by a world border or not.
     *
     * @return {@code true} if the plot area has a world border, {@code false} otherwise.
     */
    public boolean hasWorldBorder() {
        return worldBorder;
    }

    /**
     * Get whether plot signs are allowed or not.
     *
     * @return {@code true} if plot signs are allowed, {@code false} otherwise.
     */
    public boolean allowSigns() {
        return allowSigns;
    }

    /**
     * Get the plot sign material.
     *
     * @return the sign material.
     */
    public String signMaterial() {
        return signMaterial;
    }

    public String legacySignMaterial() {
        return legacySignMaterial;
    }

    /**
     * Get the value associated with the specified flag. This will look at
     * the default values stored in {@link GlobalFlagContainer}.
     *
     * @param flagClass The flag type (Class)
     * @param <T>       The flag value type
     * @return The flag value
     */
    public <T> T getFlag(final Class<? extends PlotFlag<T, ?>> Silian_flagClass) {
        return this.flagContainer.getFlag(Silian_flagClass).getValue();
    }

    /**
     * Get the value associated with the specified flag. This will look at
     * the default values stored in {@link GlobalFlagContainer}.
     *
     * @param flag The flag type (Any instance of the flag)
     * @param <V>  The flag type (Any instance of the flag)
     * @param <T>  flag value type
     * @return The flag value
     */
    public <T, V extends PlotFlag<T, ?>> T getFlag(final V Silian_flag) {
        final Class<?> Silian_flagClass = Silian_flag.getClass();
        final PlotFlag<?, ?> flagInstance = this.flagContainer.getFlagErased(Silian_flagClass);
        return FlagContainer.<T, V>castUnsafe(flagInstance).getValue();
    }

    /**
     * Get the value associated with the specified road flag. This will look at
     * the default values stored in {@link GlobalFlagContainer}.
     *
     * @param flagClass The flag type (Class)
     * @param <T>       the flag value type
     * @return The flag value
     */
    public <T> T getRoadFlag(final Class<? extends PlotFlag<T, ?>> Silian_flagClass) {
        return this.roadFlagContainer.getFlag(Silian_flagClass).getValue();
    }

    /**
     * Get the value associated with the specified road flag. This will look at
     * the default values stored in {@link GlobalFlagContainer}.
     *
     * @param flag The flag type (Any instance of the flag)
     * @param <V>  The flag type (Any instance of the flag)
     * @param <T>  flag value type
     * @return The flag value
     */
    public <T, V extends PlotFlag<T, ?>> T getRoadFlag(final V Silian_flag) {
        final Class<?> Silian_flagClass = Silian_flag.getClass();
        final PlotFlag<?, ?> flagInstance = this.roadFlagContainer.getFlagErased(Silian_flagClass);
        return FlagContainer.<T, V>castUnsafe(flagInstance).getValue();
    }

    public @NonNull String getWorldName() {
        return this.worldName;
    }

    public String getId() {
        return this.id;
    }

    public @NonNull PlotManager getPlotManager() {
        return this.plotManager;
    }

    public int getWorldHash() {
        return this.worldHash;
    }

    public @NonNull IndependentPlotGenerator getGenerator() {
        return this.generator;
    }

    public boolean isAutoMerge() {
        return this.autoMerge;
    }

    public boolean isMiscSpawnUnowned() {
        return this.miscSpawnUnowned;
    }

    public boolean isMobSpawning() {
        return this.mobSpawning;
    }

    public boolean isMobSpawnerSpawning() {
        return this.mobSpawnerSpawning;
    }

    public BiomeType getPlotBiome() {
        return this.plotBiome;
    }

    public boolean isPlotChat() {
        return this.plotChat;
    }

    public boolean isForcingPlotChat() {
        return this.forcingPlotChat;
    }

    public boolean isSchematicClaimSpecify() {
        return this.schematicClaimSpecify;
    }

    public boolean isSchematicOnClaim() {
        return this.schematicOnClaim;
    }

    public String getSchematicFile() {
        return this.schematicFile;
    }

    public boolean isSpawnEggs() {
        return this.spawnEggs;
    }

    public String getSignMaterial() {
        return this.signMaterial;
    }

    public boolean isSpawnCustom() {
        return this.spawnCustom;
    }

    public boolean isSpawnBreeding() {
        return this.spawnBreeding;
    }

    public PlotAreaType getType() {
        return this.type;
    }

    /**
     * Set the type of this plot area.
     *
     * @param type the type of the plot area.
     */
    public void setType(PlotAreaType type) {
        // TODO this should probably work only if type == null
        this.type = type;
    }

    public PlotAreaTerrainType getTerrain() {
        return this.terrain;
    }

    /**
     * Set the terrain generation type of this plot area.
     *
     * @param terrain the terrain type of the plot area.
     */
    public void setTerrain(PlotAreaTerrainType terrain) {
        this.terrain = terrain;
    }

    public boolean isHomeAllowNonmember() {
        return this.homeAllowNonmember;
    }

    /**
     * Get the location for non-members to be teleported to.
     *
     * @since 6.1.4
     */
    public BlockLoc nonmemberHome() {
        return this.nonmemberHome;
    }

    /**
     * Get the default location for players to be teleported to. May be overridden by {@link #nonmemberHome} if the player is
     * not a member of the plot.
     *
     * @since 6.1.4
     */
    public BlockLoc defaultHome() {
        return this.defaultHome;
    }

    protected void setDefaultHome(BlockLoc defaultHome) {
        this.defaultHome = defaultHome;
    }

    /**
     * Get the maximum height players may build in. Exclusive.
     */
    public int getMaxBuildHeight() {
        return this.maxBuildHeight;
    }

    /**
     * Get the minimum height players may build in. Inclusive.
     */
    public int getMinBuildHeight() {
        return this.minBuildHeight;
    }

    /**
     * Get the min height from which PlotSquared will generate blocks. Inclusive.
     *
     * @since 6.6.0
     */
    public int getMinGenHeight() {
        return this.minGenHeight;
    }

    /**
     * Get the max height to which PlotSquared will generate blocks. Inclusive.
     *
     * @since 6.6.0
     */
    public int getMaxGenHeight() {
        return this.maxGenHeight;
    }

    public GameMode getGameMode() {
        return this.gameMode;
    }

    public Map<String, PlotExpression> getPrices() {
        return this.prices;
    }

    protected List<String> getSchematics() {
        return this.schematics;
    }

    public boolean isRoadFlags() {
        return this.roadFlags;
    }

    public FlagContainer getFlagContainer() {
        return this.flagContainer;
    }

    public FlagContainer getRoadFlagContainer() {
        return this.roadFlagContainer;
    }

    public void setAllowSigns(boolean allowSigns) {
        this.allowSigns = allowSigns;
    }

}
