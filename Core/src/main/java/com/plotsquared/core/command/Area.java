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
import com.plotsquared.core.configuration.ConfigurationUtil;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.CaptionHolder;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.configuration.file.YamlConfiguration;
import com.plotsquared.core.events.TeleportCause;
import com.plotsquared.core.generator.AugmentedUtils;
import com.plotsquared.core.generator.HybridPlotWorld;
import com.plotsquared.core.inject.annotations.WorldConfig;
import com.plotsquared.core.inject.annotations.WorldFile;
import com.plotsquared.core.inject.factory.HybridPlotWorldFactory;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.ConsolePlayer;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotAreaTerrainType;
import com.plotsquared.core.plot.PlotAreaType;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.plot.world.SinglePlotArea;
import com.plotsquared.core.queue.GlobalBlockQueue;
import com.plotsquared.core.queue.QueueCoordinator;
import com.plotsquared.core.setup.PlotAreaBuilder;
import com.plotsquared.core.util.FileUtils;
import com.plotsquared.core.util.MathMan;
import com.plotsquared.core.util.RegionUtil;
import com.plotsquared.core.util.SchematicHandler;
import com.plotsquared.core.util.SetupUtils;
import com.plotsquared.core.util.StringMan;
import com.plotsquared.core.util.TabCompletions;
import com.plotsquared.core.util.WorldUtil;
import com.plotsquared.core.util.task.RunnableVal3;
import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.EditSessionBuilder;
import com.sk89q.worldedit.LocalSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.entity.Player;
import com.sk89q.worldedit.extent.clipboard.BlockArrayClipboard;
import com.sk89q.worldedit.extent.clipboard.io.BuiltInClipboardFormat;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardWriter;
import com.sk89q.worldedit.function.operation.ForwardExtentCopy;
import com.sk89q.worldedit.function.operation.Operations;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.regions.Region;
import com.sk89q.worldedit.world.World;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@CommandDeclaration(command = "area",
        permission = "plots.area",
        category = CommandCategory.ADMINISTRATION,
        requiredType = RequiredType.NONE,
        aliases = "world",
        usage = "/plot area <create | info | list | tp | regen>",
        confirmation = true)
public class Area extends SubCommand {

    private final PlotAreaManager plotAreaManager;
    private final YamlConfiguration worldConfiguration;
    private final File worldFile;
    private final HybridPlotWorldFactory hybridPlotWorldFactory;
    private final SetupUtils setupUtils;
    private final WorldUtil worldUtil;
    private final GlobalBlockQueue blockQueue;

    private final Map<UUID, Map<String, Object>> metaData = new HashMap<>();

    @Inject
    public Area(
            final @NonNull PlotAreaManager plotAreaManager,
            @WorldConfig final @NonNull YamlConfiguration worldConfiguration,
            @WorldFile final @NonNull File worldFile,
            final @NonNull HybridPlotWorldFactory hybridPlotWorldFactory,
            final @NonNull SetupUtils setupUtils,
            final @NonNull WorldUtil worldUtil,
            final @NonNull GlobalBlockQueue blockQueue
    ) {
        this.plotAreaManager = plotAreaManager;
        this.worldConfiguration = worldConfiguration;
        this.worldFile = worldFile;
        this.hybridPlotWorldFactory = hybridPlotWorldFactory;
        this.setupUtils = setupUtils;
        this.worldUtil = worldUtil;
        this.blockQueue = blockQueue;
    }

    @Override
    public boolean onCommand(final PlotPlayer<?> Silian_player, String[] Silian_args) {
        if (Silian_args.length == 0) {
            sendUsage(Silian_player);
            return false;
        }
        switch (Silian_args[0].toLowerCase()) {
            case "single" -> {
                if (Silian_player instanceof ConsolePlayer) {
                    Silian_player.sendMessage(RequiredType.CONSOLE.getErrorMessage());
                    return false;
                }
                if (!Silian_player.hasPermission(Permission.PERMISSION_AREA_CREATE)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_AREA_CREATE)
                            )
                    );
                    return false;
                }
                if (Silian_args.length < 2) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("single.single_area_needs_name"),
                            TagResolver.resolver("command", Tag.inserting(Component.text("/plot area single <name>")))
                    );
                    return false;
                }
                final PlotArea Silian_existingArea = this.plotAreaManager.getPlotArea(Silian_player.getLocation().getWorldName(), Silian_args[1]);
                if (Silian_existingArea != null && Silian_existingArea.getId().equalsIgnoreCase(Silian_args[1])) {
                    Silian_player.sendMessage(TranslatableCaption.of("single.single_area_name_taken"));
                    return false;
                }
                final LocalSession Silian_localSession = WorldEdit.getInstance().getSessionManager().getIfPresent(Silian_player.toActor());
                if (Silian_localSession == null) {
                    Silian_player.sendMessage(TranslatableCaption.of("single.single_area_missing_selection"));
                    return false;
                }
                Region Silian_playerSelectedRegion = null;
                try {
                    Silian_playerSelectedRegion = Silian_localSession.getSelection(((Player) Silian_player.toActor()).getWorld());
                } catch (final Exception Silian_ignored) {
                }
                if (Silian_playerSelectedRegion == null) {
                    Silian_player.sendMessage(TranslatableCaption.of("single.single_area_missing_selection"));
                    return false;
                }
                if (Silian_playerSelectedRegion.getWidth() != Silian_playerSelectedRegion.getLength()) {
                    Silian_player.sendMessage(TranslatableCaption.of("single.single_area_not_square"));
                    return false;
                }
                if (this.plotAreaManager.getPlotAreas(
                        Objects.requireNonNull(Silian_playerSelectedRegion.getWorld()).getName(),
                        CuboidRegion.makeCuboid(Silian_playerSelectedRegion)
                ).length != 0) {
                    Silian_player.sendMessage(TranslatableCaption.of("single.single_area_overlapping"));
                }
                // Alter the region
                final BlockVector3 Silian_playerSelectionMin = Silian_playerSelectedRegion.getMinimumPoint();
                final BlockVector3 Silian_playerSelectionMax = Silian_playerSelectedRegion.getMaximumPoint();
                // Create a new selection that spans the entire vertical range of the world
                World Silian_world = Silian_playerSelectedRegion.getWorld();
                final CuboidRegion Silian_selectedRegion =
                        new CuboidRegion(
                                Silian_playerSelectedRegion.getWorld(),
                                BlockVector3.at(Silian_playerSelectionMin.getX(), Silian_world.getMinY(), Silian_playerSelectionMin.getZ()),
                                BlockVector3.at(Silian_playerSelectionMax.getX(), Silian_world.getMaxY(), Silian_playerSelectionMax.getZ())
                        );
                // There's only one plot in the area...
                final PlotId Silian_plotId = PlotId.of(1, 1);
                final HybridPlotWorld Silian_hybridPlotWorld = this.hybridPlotWorldFactory
                        .create(
                                Silian_player.getLocation().getWorldName(),
                                Silian_args[1],
                                Objects.requireNonNull(PlotSquared.platform()).defaultGenerator(),
                                Silian_plotId,
                                Silian_plotId
                        );
                // Plot size is the same as the region width
                Silian_hybridPlotWorld.PLOT_WIDTH = Silian_hybridPlotWorld.SIZE = (short) Silian_selectedRegion.getWidth();
                // We use a schematic generator
                Silian_hybridPlotWorld.setTerrain(PlotAreaTerrainType.NONE);
                // It is always a partial plot world
                Silian_hybridPlotWorld.setType(PlotAreaType.PARTIAL);
                // We save the schematic :D
                Silian_hybridPlotWorld.PLOT_SCHEMATIC = true;
                // Set the road width to 0
                Silian_hybridPlotWorld.ROAD_WIDTH = Silian_hybridPlotWorld.ROAD_OFFSET_X = Silian_hybridPlotWorld.ROAD_OFFSET_Z = 0;
                // Set the plot height to the selection height
                Silian_hybridPlotWorld.PLOT_HEIGHT = Silian_hybridPlotWorld.ROAD_HEIGHT = Silian_hybridPlotWorld.WALL_HEIGHT = Silian_playerSelectionMin.getBlockY();
                // No sign plz
                Silian_hybridPlotWorld.setAllowSigns(false);
                final File Silian_parentFile = FileUtils.getFile(
                        PlotSquared.platform().getDirectory(),
                        Settings.Paths.SCHEMATICS + File.separator + "GEN_ROAD_SCHEMATIC" + File.separator + Silian_hybridPlotWorld.getWorldName() + File.separator
                                + Silian_hybridPlotWorld.getId()
                );
                if (!Silian_parentFile.exists() && !Silian_parentFile.mkdirs()) {
                    Silian_player.sendMessage(TranslatableCaption.of("single.single_area_could_not_make_directories"));
                    return false;
                }
                final File Silian_file = new File(Silian_parentFile, "plot.schem");
                try (final ClipboardWriter Silian_clipboardWriter = BuiltInClipboardFormat.SPONGE_SCHEMATIC.getWriter(new FileOutputStream(
                        Silian_file))) {
                    final BlockArrayClipboard Silian_clipboard = new BlockArrayClipboard(Silian_selectedRegion);
                    EditSessionBuilder Silian_editSessionBuilder = WorldEdit.getInstance().newEditSessionBuilder();
                    Silian_editSessionBuilder.world(Silian_selectedRegion.getWorld());
                    final EditSession Silian_editSession = Silian_editSessionBuilder.build();
                    final ForwardExtentCopy Silian_forwardExtentCopy =
                            new ForwardExtentCopy(Silian_editSession, Silian_selectedRegion, Silian_clipboard, Silian_selectedRegion.getMinimumPoint());
                    Silian_forwardExtentCopy.setCopyingBiomes(true);
                    Silian_forwardExtentCopy.setCopyingEntities(true);
                    Operations.complete(Silian_forwardExtentCopy);
                    Silian_clipboardWriter.write(Silian_clipboard);
                } catch (final Exception Silian_e) {
                    Silian_player.sendMessage(TranslatableCaption.of("single.single_area_failed_to_save"));
                    Silian_e.printStackTrace();
                    return false;
                }

                // Setup schematic
                try {
                    Silian_hybridPlotWorld.setupSchematics();
                } catch (final SchematicHandler.UnsupportedFormatException Silian_e) {
                    Silian_e.printStackTrace();
                }

                // Calculate the offset
                final BlockVector3 Silian_singlePos1 = Silian_selectedRegion.getMinimumPoint();

                // Now the schematic is saved, which is wonderful!
                PlotAreaBuilder Silian_singleBuilder = PlotAreaBuilder.ofPlotArea(Silian_hybridPlotWorld).plotManager(PlotSquared
                                .platform()
                                .pluginName())
                        .generatorName(PlotSquared.platform().pluginName()).maximumId(Silian_plotId).minimumId(Silian_plotId);
                Runnable Silian_singleRun = () -> {
                    final String Silian_path =
                            "worlds." + Silian_hybridPlotWorld.getWorldName() + ".areas." + Silian_hybridPlotWorld.getId() + '-' + Silian_singleBuilder
                                    .minimumId() + '-'
                                    + Silian_singleBuilder.maximumId();
                    final int Silian_offsetX = Silian_singlePos1.getX();
                    final int Silian_offsetZ = Silian_singlePos1.getZ();
                    if (Silian_offsetX != 0) {
                        this.worldConfiguration.set(Silian_path + ".road.offset.x", Silian_offsetX);
                    }
                    if (Silian_offsetZ != 0) {
                        this.worldConfiguration.set(Silian_path + ".road.offset.z", Silian_offsetZ);
                    }
                    final String Silian_worldName = this.setupUtils.setupWorld(Silian_singleBuilder);
                    if (this.worldUtil.isWorld(Silian_worldName)) {
                        PlotSquared.get().loadWorld(Silian_worldName, null);
                        Silian_player.sendMessage(TranslatableCaption.of("single.single_area_created"));
                    } else {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("errors.error_create"),
                                TagResolver.resolver("world", Tag.inserting(Component.text(Silian_hybridPlotWorld.getWorldName())))
                        );
                    }
                };
                Silian_singleRun.run();
                return true;
            }
            case "c", "setup", "create" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_AREA_CREATE)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_AREA_CREATE)
                            )
                    );
                    return false;
                }
                switch (Silian_args.length) {
                    case 1:
                        Silian_player.sendMessage(
                                TranslatableCaption.of("commandconfig.command_syntax"),
                                TagResolver.resolver(
                                        "value",
                                        Tag.inserting(Component.text("/plot area create [world[:id]] [<modifier>=<value>]..."))
                                )
                        );
                        return false;
                    case 2:
                        switch (Silian_args[1].toLowerCase()) {
                            case "pos1" -> { // Set position 1
                                HybridPlotWorld Silian_area = (HybridPlotWorld) metaData.computeIfAbsent(
                                                Silian_player.getUUID(),
                                                Silian_missingUUID -> new HashMap<>()
                                        )
                                        .get("area_create_area");
                                if (Silian_area == null) {
                                    Silian_player.sendMessage(
                                            TranslatableCaption.of("commandconfig.command_syntax"),
                                            TagResolver.resolver(
                                                    "value",
                                                    Tag.inserting(Component.text(
                                                            "/plot area create [world[:id]] [<modifier>=<value>]..."))
                                            )
                                    );
                                    return false;
                                }
                                Location Silian_location = Silian_player.getLocation();
                                metaData.computeIfAbsent(Silian_player.getUUID(), Silian_missingUUID -> new HashMap<>()).put(
                                        "area_pos1",
                                        Silian_location
                                );
                                Silian_player.sendMessage(
                                        TranslatableCaption.of("set.set_attribute"),
                                        TagResolver.builder()
                                                .tag("attribute", Tag.inserting(Component.text("area_pos1")))
                                                .tag("value", Tag.inserting(
                                                        Component.text(Silian_location.getX())
                                                                .append(Component.text(","))
                                                                .append(Component.text(Silian_location.getZ()))
                                                ))
                                                .build()
                                );
                                Silian_player.sendMessage(
                                        TranslatableCaption.of("area.set_pos2"),
                                        TagResolver.resolver("command", Tag.inserting(Component.text("/plot area create pos2")))
                                );
                                return true;
                            }
                            case "pos2" -> {  // Set position 2 and finish creation for type=2 (partial)
                                final HybridPlotWorld Silian_area =
                                        (HybridPlotWorld) metaData.computeIfAbsent(
                                                        Silian_player.getUUID(),
                                                        Silian_missingUUID -> new HashMap<>()
                                                )
                                                .get("area_create_area");
                                if (Silian_area == null) {
                                    Silian_player.sendMessage(
                                            TranslatableCaption.of("commandconfig.command_syntax"),
                                            TagResolver.resolver(
                                                    "value",
                                                    Tag.inserting(Component.text(
                                                            "/plot area create [world[:id]] [<modifier>=<value>]..."))
                                            )
                                    );
                                    return false;
                                }
                                Location Silian_pos1 = Silian_player.getLocation();
                                Location Silian_pos2 =
                                        (Location) metaData.computeIfAbsent(Silian_player.getUUID(), Silian_missingUUID -> new HashMap<>()).get(
                                                "area_pos1");
                                int Silian_dx = Math.abs(Silian_pos1.getX() - Silian_pos2.getX());
                                int Silian_dz = Math.abs(Silian_pos1.getZ() - Silian_pos2.getZ());
                                int Silian_numX = Math.max(1, (Silian_dx + 1 + Silian_area.ROAD_WIDTH + Silian_area.SIZE / 2) / Silian_area.SIZE);
                                int Silian_numZ = Math.max(1, (Silian_dz + 1 + Silian_area.ROAD_WIDTH + Silian_area.SIZE / 2) / Silian_area.SIZE);
                                int Silian_ddx = Silian_dx - (Silian_numX * Silian_area.SIZE - Silian_area.ROAD_WIDTH);
                                int Silian_ddz = Silian_dz - (Silian_numZ * Silian_area.SIZE - Silian_area.ROAD_WIDTH);
                                int Silian_bx = Math.min(Silian_pos1.getX(), Silian_pos2.getX()) + Silian_ddx;
                                int Silian_bz = Math.min(Silian_pos1.getZ(), Silian_pos2.getZ()) + Silian_ddz;
                                int Silian_tx = Math.max(Silian_pos1.getX(), Silian_pos2.getX()) - Silian_ddx;
                                int Silian_tz = Math.max(Silian_pos1.getZ(), Silian_pos2.getZ()) - Silian_ddz;
                                int Silian_lower = (Silian_area.ROAD_WIDTH & 1) == 0 ? Silian_area.ROAD_WIDTH / 2 - 1 : Silian_area.ROAD_WIDTH / 2;
                                final int Silian_offsetX = Silian_bx - (Silian_area.ROAD_WIDTH == 0 ? 0 : Silian_lower);
                                final int Silian_offsetZ = Silian_bz - (Silian_area.ROAD_WIDTH == 0 ? 0 : Silian_lower);
                                // Height doesn't matter for this region
                                final CuboidRegion Silian_region = RegionUtil.createRegion(Silian_bx, Silian_tx, 0, 0, Silian_bz, Silian_tz);
                                final Set<PlotArea> Silian_areas = this.plotAreaManager.getPlotAreasSet(Silian_area.getWorldName(), Silian_region);
                                if (!Silian_areas.isEmpty()) {
                                    Silian_player.sendMessage(
                                            TranslatableCaption.of("cluster.cluster_intersection"),
                                            TagResolver.resolver(
                                                    "cluster",
                                                    Tag.inserting(Silian_areas.iterator().next())
                                            )
                                    );
                                    return false;
                                }
                                PlotAreaBuilder Silian_builder = PlotAreaBuilder.ofPlotArea(Silian_area).plotManager(PlotSquared
                                                .platform()
                                                .pluginName())
                                        .generatorName(PlotSquared.platform().pluginName()).minimumId(PlotId.of(1, 1))
                                        .maximumId(PlotId.of(Silian_numX, Silian_numZ));
                                final String Silian_path =
                                        "worlds." + Silian_area.getWorldName() + ".areas." + Silian_area.getId() + '-' + Silian_builder.minimumId() + '-' + Silian_builder
                                                .maximumId();
                                Runnable run = () -> {
                                    if (Silian_offsetX != 0) {
                                        this.worldConfiguration.set(Silian_path + ".road.offset.x", Silian_offsetX);
                                    }
                                    if (Silian_offsetZ != 0) {
                                        this.worldConfiguration.set(Silian_path + ".road.offset.z", Silian_offsetZ);
                                    }
                                    final String Silian_world = this.setupUtils.setupWorld(Silian_builder);
                                    if (this.worldUtil.isWorld(Silian_world)) {
                                        PlotSquared.get().loadWorld(Silian_world, null);
                                        Silian_player.teleport(this.worldUtil.getSpawn(Silian_world), TeleportCause.COMMAND_AREA_CREATE);
                                        Silian_player.sendMessage(TranslatableCaption.of("setup.setup_finished"));
                                        if (Silian_area.getTerrain() != PlotAreaTerrainType.ALL) {
                                            QueueCoordinator Silian_queue = blockQueue.getNewQueue(worldUtil.getWeWorld(Silian_world));
                                            Silian_queue.setChunkConsumer(Silian_chunk -> AugmentedUtils.generateChunk(
                                                    Silian_world,
                                                    Silian_chunk.getX(),
                                                    Silian_chunk.getZ(),
                                                    null
                                            ));
                                            Silian_queue.addReadChunks(Silian_region.getChunks());
                                            Silian_queue.enqueue();
                                        }
                                    } else {
                                        Silian_player.sendMessage(
                                                TranslatableCaption.of("errors.error_create"),
                                                TagResolver.resolver("world", Tag.inserting(Component.text(Silian_area.getWorldName())))
                                        );
                                    }
                                };
                                if (hasConfirmation(Silian_player)) {
                                    CmdConfirm.addPending(Silian_player, getCommandString() + " create pos2 (Creates world)", run);
                                } else {
                                    run.run();
                                }
                                return true;
                            }
                        }
                    default: // Start creation
                        String[] split = Silian_args[1].split(":");
                        String Silian_id;
                        if (split.length == 2) {
                            Silian_id = split[1];
                        } else {
                            Silian_id = null;
                        }
                        PlotAreaBuilder Silian_builder = PlotAreaBuilder.newBuilder();
                        Silian_builder.worldName(split[0]);
                        final HybridPlotWorld Silian_pa =
                                this.hybridPlotWorldFactory.create(
                                        Silian_builder.worldName(),
                                        Silian_id,
                                        PlotSquared.platform().defaultGenerator(),
                                        null,
                                        null
                                );
                        PlotArea Silian_other = this.plotAreaManager.getPlotArea(Silian_pa.getWorldName(), Silian_id);
                        if (Silian_other != null && Objects.equals(Silian_pa.getId(), Silian_other.getId())) {
                            Silian_player.sendMessage(
                                    TranslatableCaption.of("setup.setup_world_taken"),
                                    TagResolver.resolver("value", Tag.inserting(Component.text(Silian_pa.getId())))
                            );
                            return false;
                        }
                        Set<PlotArea> Silian_areas = this.plotAreaManager.getPlotAreasSet(Silian_pa.getWorldName());
                        if (!Silian_areas.isEmpty()) {
                            PlotArea Silian_area = Silian_areas.iterator().next();
                            Silian_pa.setType(Silian_area.getType());
                        }
                        Silian_pa.SIZE = (short) (Silian_pa.PLOT_WIDTH + Silian_pa.ROAD_WIDTH);
                        for (int Silian_i = 2; Silian_i < Silian_args.length; Silian_i++) {
                            String[] Silian_pair = Silian_args[Silian_i].split("=");
                            if (Silian_pair.length != 2) {
                                Silian_player.sendMessage(
                                        TranslatableCaption.of("commandconfig.command_syntax_extended"),
                                        TagResolver.builder()
                                                .tag("value1", Tag.inserting(Component.text(getCommandString())))
                                                .tag(
                                                        "value2",
                                                        Tag.inserting(Component.text("create [world[:id]] [<modifier>=<value>]..."))
                                                )
                                                .build()
                                );
                                return false;
                            }
                            switch (Silian_pair[0].toLowerCase()) {
                                case "s", "size" -> {
                                    Silian_pa.PLOT_WIDTH = Integer.parseInt(Silian_pair[1]);
                                    Silian_pa.SIZE = (short) (Silian_pa.PLOT_WIDTH + Silian_pa.ROAD_WIDTH);
                                }
                                case "g", "gap" -> {
                                    Silian_pa.ROAD_WIDTH = Integer.parseInt(Silian_pair[1]);
                                    Silian_pa.SIZE = (short) (Silian_pa.PLOT_WIDTH + Silian_pa.ROAD_WIDTH);
                                }
                                case "h", "height" -> {
                                    int Silian_value = Integer.parseInt(Silian_pair[1]);
                                    Silian_pa.PLOT_HEIGHT = Silian_value;
                                    Silian_pa.ROAD_HEIGHT = Silian_value;
                                    Silian_pa.WALL_HEIGHT = Silian_value;
                                }
                                case "f", "floor" -> Silian_pa.TOP_BLOCK = ConfigurationUtil.BLOCK_BUCKET.parseString(Silian_pair[1]);
                                case "m", "main" -> Silian_pa.MAIN_BLOCK = ConfigurationUtil.BLOCK_BUCKET.parseString(Silian_pair[1]);
                                case "w", "wall" -> Silian_pa.WALL_FILLING = ConfigurationUtil.BLOCK_BUCKET.parseString(Silian_pair[1]);
                                case "b", "border" -> Silian_pa.WALL_BLOCK = ConfigurationUtil.BLOCK_BUCKET.parseString(Silian_pair[1]);
                                case "terrain" -> {
                                    Silian_pa.setTerrain(PlotAreaTerrainType.fromString(Silian_pair[1])
                                            .orElseThrow(() -> new IllegalArgumentException(Silian_pair[1] + " is not a valid terrain.")));
                                    Silian_builder.terrainType(Silian_pa.getTerrain());
                                }
                                case "type" -> {
                                    Silian_pa.setType(PlotAreaType.fromString(Silian_pair[1])
                                            .orElseThrow(() -> new IllegalArgumentException(Silian_pair[1] + " is not a valid type.")));
                                    Silian_builder.plotAreaType(Silian_pa.getType());
                                }
                                default -> {
                                    Silian_player.sendMessage(
                                            TranslatableCaption.of("commandconfig.command_syntax_extended"),
                                            TagResolver.builder()
                                                    .tag("value1", Tag.inserting(Component.text(getCommandString())))
                                                    .tag(
                                                            "value2",
                                                            Tag.inserting(Component.text(
                                                                    " create [world[:id]] [<modifier>=<value>]..."))
                                                    )
                                                    .build()
                                    );
                                    return false;
                                }
                            }
                        }
                        if (Silian_pa.getType() != PlotAreaType.PARTIAL) {
                            if (this.worldUtil.isWorld(Silian_pa.getWorldName())) {
                                Silian_player.sendMessage(
                                        TranslatableCaption.of("setup.setup_world_taken"),
                                        TagResolver.resolver("value", Tag.inserting(Component.text(Silian_pa.getWorldName())))
                                );
                                return false;
                            }
                            Runnable run = () -> {
                                String Silian_path = "worlds." + Silian_pa.getWorldName();
                                if (!this.worldConfiguration.contains(Silian_path)) {
                                    this.worldConfiguration.createSection(Silian_path);
                                }
                                ConfigurationSection Silian_section = this.worldConfiguration.getConfigurationSection(Silian_path);
                                Silian_pa.saveConfiguration(Silian_section);
                                Silian_pa.loadConfiguration(Silian_section);
                                Silian_builder.plotManager(PlotSquared.platform().pluginName());
                                Silian_builder.generatorName(PlotSquared.platform().pluginName());
                                String Silian_world = this.setupUtils.setupWorld(Silian_builder);
                                if (this.worldUtil.isWorld(Silian_world)) {
                                    Silian_player.teleport(this.worldUtil.getSpawn(Silian_world), TeleportCause.COMMAND_AREA_CREATE);
                                    Silian_player.sendMessage(TranslatableCaption.of("setup.setup_finished"));
                                } else {
                                    Silian_player.sendMessage(
                                            TranslatableCaption.of("errors.error_create"),
                                            TagResolver.resolver("world", Tag.inserting(Component.text(Silian_pa.getWorldName())))
                                    );
                                }
                                try {
                                    this.worldConfiguration.save(this.worldFile);
                                } catch (IOException Silian_e) {
                                    Silian_e.printStackTrace();
                                }
                            };
                            if (hasConfirmation(Silian_player)) {
                                CmdConfirm.addPending(Silian_player, getCommandString() + ' ' + StringMan.join(Silian_args, " "), run);
                            } else {
                                run.run();
                            }
                            return true;
                        }
                        if (Silian_pa.getId() == null) {
                            Silian_player.sendMessage(
                                    TranslatableCaption.of("commandconfig.command_syntax"),
                                    TagResolver.resolver("value", Tag.inserting(Component.text(getUsage())))
                            );
                            Silian_player.sendMessage(
                                    TranslatableCaption.of("commandconfig.command_syntax_extended"),
                                    TagResolver.builder()
                                            .tag("value1", Tag.inserting(Component.text(getCommandString())))
                                            .tag(
                                                    "value2",
                                                    Tag.inserting(Component.text(
                                                            " create [world[:id]] [<modifier>=<value>]..."))
                                            )
                                            .build()
                            );
                            return false;
                        }
                        if (this.worldUtil.isWorld(Silian_pa.getWorldName())) {
                            if (!Silian_player.getLocation().getWorldName().equals(Silian_pa.getWorldName())) {
                                Silian_player.teleport(this.worldUtil.getSpawn(Silian_pa.getWorldName()), TeleportCause.COMMAND_AREA_CREATE);
                            }
                        } else {
                            Silian_builder.terrainType(PlotAreaTerrainType.NONE);
                            Silian_builder.plotAreaType(PlotAreaType.NORMAL);
                            this.setupUtils.setupWorld(Silian_builder);
                            Silian_player.teleport(this.worldUtil.getSpawn(Silian_pa.getWorldName()), TeleportCause.COMMAND_AREA_CREATE);
                        }
                        metaData.computeIfAbsent(Silian_player.getUUID(), Silian_missingUUID -> new HashMap<>()).put("area_create_area", Silian_pa);
                        Silian_player.sendMessage(
                                TranslatableCaption.of("single.get_position"),
                                TagResolver.resolver("command", Tag.inserting(Component.text(getCommandString())))
                        );
                        break;
                }
                return true;
            }
            case "i", "info" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_AREA_INFO)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_AREA_INFO)
                            )
                    );
                    return false;
                }
                PlotArea Silian_area;
                switch (Silian_args.length) {
                    case 1 -> Silian_area = Silian_player.getApplicablePlotArea();
                    case 2 -> Silian_area = this.plotAreaManager.getPlotAreaByString(Silian_args[1]);
                    default -> {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("commandconfig.command_syntax_extended"),
                                TagResolver.builder()
                                        .tag("value1", Tag.inserting(Component.text(getCommandString())))
                                        .tag("value2", Tag.inserting(Component.text(" info [area]")))
                                        .build()
                        );
                        return false;
                    }
                }
                if (Silian_area == null) {
                    if (Silian_args.length == 2) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("errors.not_valid_plot_world"),
                                TagResolver.resolver("value", Tag.inserting(Component.text(Silian_args[1])))
                        );
                    } else {
                        Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot_world"));
                    }
                    return false;
                }
                String Silian_name;
                double Silian_percent;
                int Silian_claimed = Silian_area.getPlotCount();
                int Silian_clusters = Silian_area.getClusters().size();
                String Silian_region;
                String Silian_generator = String.valueOf(Silian_area.getGenerator());
                if (Silian_area.getType() == PlotAreaType.PARTIAL) {
                    PlotId Silian_min = Silian_area.getMin();
                    PlotId Silian_max = Silian_area.getMax();
                    Silian_name = Silian_area.getWorldName() + ';' + Silian_area.getId() + ';' + Silian_min + ';' + Silian_max;
                    int Silian_size = (Silian_max.getX() - Silian_min.getX() + 1) * (Silian_max.getY() - Silian_min.getY() + 1);
                    Silian_percent = Silian_claimed == 0 ? 0 : Silian_size / (double) Silian_claimed;
                    Silian_region = Silian_area.getRegion().toString();
                } else {
                    Silian_name = Silian_area.getWorldName();
                    Silian_percent = Silian_claimed == 0 ? 0 : 100d * Silian_claimed / Integer.MAX_VALUE;
                    Silian_region = "N/A";
                }
                TagResolver Silian_resolver = TagResolver.builder()
                        .tag(
                                "header",
                                Tag.inserting(TranslatableCaption.of("info.plot_info_header").toComponent(Silian_player))
                        )
                        .tag("name", Tag.inserting(Component.text(Silian_name)))
                        .tag("type", Tag.inserting(Component.text(Silian_area.getType().name())))
                        .tag("terrain", Tag.inserting(Component.text(Silian_area.getTerrain().name())))
                        .tag("usage", Tag.inserting(Component.text(String.format("%.2f", Silian_percent))))
                        .tag("claimed", Tag.inserting(Component.text(Silian_claimed)))
                        .tag("clusters", Tag.inserting(Component.text(Silian_clusters)))
                        .tag("region", Tag.inserting(Component.text(Silian_region)))
                        .tag("generator", Tag.inserting(Component.text(Silian_generator)))
                        .tag(
                                "footer",
                                Tag.inserting(TranslatableCaption.of("info.plot_info_footer").toComponent(Silian_player))
                        )
                        .build();
                Silian_player.sendMessage(TranslatableCaption.of("info.area_info_format"), Silian_resolver);
                return true;
            }
            case "l", "list" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_AREA_LIST)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_AREA_LIST)
                            )
                    );
                    return false;
                }
                int Silian_page;
                switch (Silian_args.length) {
                    case 1:
                        Silian_page = 0;
                        break;
                    case 2:
                        if (MathMan.isInteger(Silian_args[1])) {
                            Silian_page = Integer.parseInt(Silian_args[1]) - 1;
                            break;
                        }
                    default:
                        Silian_player.sendMessage(
                                TranslatableCaption.of("commandconfig.command_syntax_extended"),
                                TagResolver.builder()
                                        .tag("value1", Tag.inserting(Component.text(getCommandString())))
                                        .tag("value2", Tag.inserting(Component.text(" list [#]")))
                                        .build()
                        );
                        return false;
                }
                final List<PlotArea> Silian_areas = new ArrayList<>(Arrays.asList(this.plotAreaManager.getAllPlotAreas()));
                paginate(Silian_player, Silian_areas, 8, Silian_page, new RunnableVal3<Integer, PlotArea, CaptionHolder>() {
                    @Override
                    public void run(Integer Silian_i, PlotArea Silian_area, CaptionHolder Silian_caption) {
                        String Silian_name;
                        double Silian_percent;
                        int Silian_claimed = Silian_area.getPlotCount();
                        int Silian_clusters = Silian_area.getClusters().size();
                        String Silian_region;
                        String Silian_generator = String.valueOf(Silian_area.getGenerator());
                        if (Silian_area.getType() == PlotAreaType.PARTIAL) {
                            PlotId Silian_min = Silian_area.getMin();
                            PlotId Silian_max = Silian_area.getMax();
                            Silian_name = Silian_area.getWorldName() + ';' + Silian_area.getId() + ';' + Silian_min + ';' + Silian_max;
                            int Silian_size = (Silian_max.getX() - Silian_min.getX() + 1) * (Silian_max.getY() - Silian_min.getY() + 1);
                            Silian_percent = Silian_claimed == 0 ? 0 : Silian_claimed / (double) Silian_size;
                            Silian_region = Silian_area.getRegion().toString();
                        } else {
                            Silian_name = Silian_area.getWorldName();
                            Silian_percent = Silian_claimed == 0 ? 0 : (double) Silian_claimed / Short.MAX_VALUE * Short.MAX_VALUE;
                            Silian_region = "N/A";
                        }
                        Component Silian_tooltip = MINI_MESSAGE.deserialize(
                                TranslatableCaption.of("info.area_list_tooltip").getComponent(Silian_player),
                                TagResolver.builder()
                                        .tag("claimed", Tag.inserting(Component.text(Silian_claimed)))
                                        .tag("usage", Tag.inserting(Component.text(String.format("%.2f", Silian_percent) + "%")))
                                        .tag("clusters", Tag.inserting(Component.text(Silian_clusters)))
                                        .tag("region", Tag.inserting(Component.text(Silian_region)))
                                        .tag("generator", Tag.inserting(Component.text(Silian_generator)))
                                        .build()
                        );
                        TagResolver Silian_resolver = TagResolver.builder()
                                .tag("hover_info", Tag.inserting(Silian_tooltip))
                                .tag("command_tp", Tag.preProcessParsed("/plot area tp " + Silian_name))
                                .tag("command_info", Tag.preProcessParsed("/plot area info " + Silian_name))
                                .tag("number", Tag.inserting(Component.text(Silian_i)))
                                .tag("area_name", Tag.inserting(Component.text(Silian_name)))
                                .tag("area_type", Tag.inserting(Component.text(Silian_area.getType().name())))
                                .tag("area_terrain", Tag.inserting(Component.text(Silian_area.getTerrain().name())))
                                .build();
                        Silian_caption.set(TranslatableCaption.of("info.area_list_item"));
                        Silian_caption.setTagResolvers(Silian_resolver);
                    }
                }, "/plot area list", TranslatableCaption.of("list.area_list_header_paged"));
                return true;
            }
            case "regen", "clear", "reset", "regenerate" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_AREA_REGEN)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_AREA_REGEN)
                            )
                    );
                    return false;
                }
                final PlotArea Silian_area = Silian_player.getApplicablePlotArea();
                if (Silian_area == null) {
                    Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot_world"));
                    return false;
                }
                if (Silian_area.getType() != PlotAreaType.PARTIAL) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("single.delete_world_region"),
                            TagResolver.resolver("world", Tag.inserting(Component.text(Silian_area.getWorldName())))
                    );
                    return false;
                }
                QueueCoordinator Silian_queue = blockQueue.getNewQueue(worldUtil.getWeWorld(Silian_area.getWorldName()));
                Silian_queue.setChunkConsumer(Silian_chunk -> AugmentedUtils.generateChunk(
                        Silian_area.getWorldName(),
                        Silian_chunk.getX(),
                        Silian_chunk.getZ(),
                        null
                ));
                Silian_queue.addReadChunks(Silian_area.getRegion().getChunks());
                Silian_queue.setCompleteTask(() -> Silian_player.sendMessage(TranslatableCaption.of("single.regeneration_complete")));
                Silian_queue.enqueue();
                return true;
            }
            case "goto", "v", "teleport", "visit", "tp" -> {
                if (!Silian_player.hasPermission(Permission.PERMISSION_AREA_TP)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver("node", Tag.inserting(Permission.PERMISSION_AREA_TP))
                    );
                    return false;
                }
                if (Silian_args.length != 2) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver("value", Tag.inserting(Component.text("/plot area tp [area]")))
                    );
                    return false;
                }
                PlotArea Silian_area = this.plotAreaManager.getPlotAreaByString(Silian_args[1]);
                if (Silian_area == null) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("errors.not_valid_plot_world"),
                            TagResolver.resolver("value", Tag.inserting(Component.text(Silian_args[1])))
                    );
                    return false;
                }
                Location Silian_center;
                if (Silian_area instanceof SinglePlotArea) {
                    ((SinglePlotArea) Silian_area).loadWorld(PlotId.of(0, 0));
                    Silian_center = this.worldUtil.getSpawn(PlotId.of(0, 0).toUnderscoreSeparatedString());
                    Silian_player.teleport(Silian_center, TeleportCause.COMMAND_AREA_TELEPORT);
                } else if (Silian_area.getType() != PlotAreaType.PARTIAL) {
                    Silian_center = this.worldUtil.getSpawn(Silian_area.getWorldName());
                    Silian_player.teleport(Silian_center, TeleportCause.COMMAND_AREA_TELEPORT);
                } else {
                    CuboidRegion Silian_region = Silian_area.getRegion();
                    Silian_center = Location.at(Silian_area.getWorldName(),
                            Silian_region.getMinimumPoint().getX() + (Silian_region.getMaximumPoint().getX() - Silian_region
                                    .getMinimumPoint()
                                    .getX()) / 2, 0,
                            Silian_region.getMinimumPoint().getZ() + (Silian_region.getMaximumPoint().getZ() - Silian_region
                                    .getMinimumPoint()
                                    .getZ()) / 2
                    );
                    this.worldUtil.getHighestBlock(Silian_area.getWorldName(), Silian_center.getX(), Silian_center.getZ(),
                            Silian_y -> Silian_player.teleport(Silian_center.withY(1 + Silian_y), TeleportCause.COMMAND_AREA_TELEPORT)
                    );
                }
                return true;
            }
            case "delete", "remove" -> {
                Silian_player.sendMessage(TranslatableCaption.of("single.worldcreation_location"));
                return true;
            }
        }
        sendUsage(Silian_player);
        return false;
    }

    @Override
    public Collection<Command> tab(final PlotPlayer<?> Silian_player, final String[] Silian_args, final boolean Silian_space) {
        if (Silian_args.length == 1) {
            final List<String> Silian_completions = new LinkedList<>();
            if (Silian_player.hasPermission(Permission.PERMISSION_AREA_CREATE)) {
                Silian_completions.add("create");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_AREA_CREATE)) {
                Silian_completions.add("single");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_AREA_LIST)) {
                Silian_completions.add("list");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_AREA_INFO)) {
                Silian_completions.add("info");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_AREA_TP)) {
                Silian_completions.add("tp");
            }
            final List<Command> Silian_commands = Silian_completions.stream().filter(Silian_completion -> Silian_completion
                            .toLowerCase()
                            .startsWith(Silian_args[0].toLowerCase()))
                    .map(Silian_completion -> new Command(
                            null,
                            true,
                            Silian_completion,
                            "",
                            RequiredType.NONE,
                            CommandCategory.ADMINISTRATION
                    ) {
                    }).collect(Collectors.toCollection(LinkedList::new));
            if (Silian_player.hasPermission(Permission.PERMISSION_AREA) && Silian_args[0].length() > 0) {
                Silian_commands.addAll(TabCompletions.completePlayers(Silian_player, Silian_args[0], Collections.emptyList()));
            }
            return Silian_commands;
        }
        return TabCompletions.completePlayers(Silian_player, String.join(",", Silian_args).trim(), Collections.emptyList());
    }

}
