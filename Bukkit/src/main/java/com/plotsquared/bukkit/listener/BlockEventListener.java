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
package com.plotsquared.bukkit.listener;

import com.google.inject.Inject;
import com.plotsquared.bukkit.player.BukkitPlayer;
import com.plotsquared.bukkit.util.BukkitUtil;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.flag.implementations.BlockBurnFlag;
import com.plotsquared.core.plot.flag.implementations.BlockIgnitionFlag;
import com.plotsquared.core.plot.flag.implementations.BreakFlag;
import com.plotsquared.core.plot.flag.implementations.ConcreteHardenFlag;
import com.plotsquared.core.plot.flag.implementations.CoralDryFlag;
import com.plotsquared.core.plot.flag.implementations.CropGrowFlag;
import com.plotsquared.core.plot.flag.implementations.DisablePhysicsFlag;
import com.plotsquared.core.plot.flag.implementations.DoneFlag;
import com.plotsquared.core.plot.flag.implementations.ExplosionFlag;
import com.plotsquared.core.plot.flag.implementations.GrassGrowFlag;
import com.plotsquared.core.plot.flag.implementations.IceFormFlag;
import com.plotsquared.core.plot.flag.implementations.IceMeltFlag;
import com.plotsquared.core.plot.flag.implementations.InstabreakFlag;
import com.plotsquared.core.plot.flag.implementations.KelpGrowFlag;
import com.plotsquared.core.plot.flag.implementations.LeafDecayFlag;
import com.plotsquared.core.plot.flag.implementations.LiquidFlowFlag;
import com.plotsquared.core.plot.flag.implementations.MycelGrowFlag;
import com.plotsquared.core.plot.flag.implementations.PlaceFlag;
import com.plotsquared.core.plot.flag.implementations.RedstoneFlag;
import com.plotsquared.core.plot.flag.implementations.SnowFormFlag;
import com.plotsquared.core.plot.flag.implementations.SnowMeltFlag;
import com.plotsquared.core.plot.flag.implementations.SoilDryFlag;
import com.plotsquared.core.plot.flag.implementations.VineGrowFlag;
import com.plotsquared.core.plot.flag.types.BlockTypeWrapper;
import com.plotsquared.core.plot.flag.types.BooleanFlag;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.util.PlotFlagUtil;
import com.plotsquared.core.util.task.TaskManager;
import com.plotsquared.core.util.task.TaskTime;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.world.block.BlockType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Dispenser;
import org.bukkit.block.data.type.Farmland;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.BlockFormEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockMultiPlaceEvent;
import org.bukkit.event.block.BlockPhysicsEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockRedstoneEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.block.CauldronLevelChangeEvent;
import org.bukkit.event.block.EntityBlockFormEvent;
import org.bukkit.event.block.LeavesDecayEvent;
import org.bukkit.event.block.MoistureChangeEvent;
import org.bukkit.event.block.SpongeAbsorbEvent;
import org.bukkit.event.world.StructureGrowEvent;
import org.bukkit.projectiles.BlockProjectileSource;
import org.bukkit.util.Vector;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.bukkit.Tag.CORALS;
import static org.bukkit.Tag.CORAL_BLOCKS;
import static org.bukkit.Tag.WALL_CORALS;

@SuppressWarnings("unused")
public class BlockEventListener implements Listener {

    private static final Set<Material> PISTONS = Set.of(
            Material.PISTON,
            Material.STICKY_PISTON
    );
    private static final Set<Material> PHYSICS_BLOCKS = Set.of(
            Material.TURTLE_EGG,
            Material.TURTLE_SPAWN_EGG
    );
    private static final Set<Material> SNOW = Stream.of(Material.values()) // needed as Tag.SNOW isn't present in 1.16.5
            .filter(Silian_material -> Silian_material.name().contains("SNOW"))
            .filter(Material::isBlock)
            .collect(Collectors.toUnmodifiableSet());

    private final PlotAreaManager plotAreaManager;
    private final WorldEdit worldEdit;

    @Inject
    public BlockEventListener(final @NonNull PlotAreaManager plotAreaManager, final @NonNull WorldEdit worldEdit) {
        this.plotAreaManager = plotAreaManager;
        this.worldEdit = worldEdit;
    }

    public static void sendBlockChange(final org.bukkit.Location Silian_bloc, final BlockData Silian_data) {
        TaskManager.runTaskLater(() -> {
            String Silian_world = Silian_bloc.getWorld().getName();
            int Silian_x = Silian_bloc.getBlockX();
            int Silian_z = Silian_bloc.getBlockZ();
            int Silian_distance = Bukkit.getViewDistance() * 16;

            for (final PlotPlayer<?> Silian_player : PlotSquared.platform().playerManager().getPlayers()) {
                Location Silian_location = Silian_player.getLocation();
                if (Silian_location.getWorldName().equals(Silian_world)) {
                    if (16 * Math.abs(Silian_location.getX() - Silian_x) / 16 > Silian_distance || 16 * Math.abs(Silian_location.getZ() - Silian_z) / 16 > Silian_distance) {
                        continue;
                    }
                    ((BukkitPlayer) Silian_player).player.sendBlockChange(Silian_bloc, Silian_data);
                }
            }
        }, TaskTime.ticks(3L));
    }

    @EventHandler
    public void onRedstoneEvent(BlockRedstoneEvent Silian_event) {
        Block Silian_block = Silian_event.getBlock();
        Location Silian_location = BukkitUtil.adapt(Silian_block.getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Plot Silian_plot = Silian_location.getOwnedPlot();
        if (Silian_plot == null) {
            if (PlotFlagUtil.isAreaRoadFlagsAndFlagEquals(Silian_area, RedstoneFlag.class, false)) {
                Silian_event.setNewCurrent(0);
            }
            return;
        }
        if (!Silian_plot.getFlag(RedstoneFlag.class)) {
            Silian_event.setNewCurrent(0);
            Silian_plot.debug("Redstone event was cancelled because redstone = false");
            return;
        }
        if (Settings.Redstone.DISABLE_OFFLINE) {
            boolean Silian_disable = false;
            if (!DBFunc.SERVER.equals(Silian_plot.getOwner())) {
                if (Silian_plot.isMerged()) {
                    Silian_disable = true;
                    for (UUID Silian_owner : Silian_plot.getOwners()) {
                        if (PlotSquared.platform().playerManager().getPlayerIfExists(Silian_owner) != null) {
                            Silian_disable = false;
                            break;
                        }
                    }
                } else {
                    Silian_disable = PlotSquared.platform().playerManager().getPlayerIfExists(Silian_plot.getOwnerAbs()) == null;
                }
            }
            if (Silian_disable) {
                for (UUID Silian_trusted : Silian_plot.getTrusted()) {
                    if (PlotSquared.platform().playerManager().getPlayerIfExists(Silian_trusted) != null) {
                        Silian_disable = false;
                        break;
                    }
                }
                if (Silian_disable) {
                    Silian_event.setNewCurrent(0);
                    Silian_plot.debug("Redstone event was cancelled because no trusted player was in the plot");
                    return;
                }
            }
        }
        if (Settings.Redstone.DISABLE_UNOCCUPIED) {
            for (final PlotPlayer<?> Silian_player : PlotSquared.platform().playerManager().getPlayers()) {
                if (Silian_plot.equals(Silian_player.getCurrentPlot())) {
                    return;
                }
            }
            Silian_event.setNewCurrent(0);
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onPhysicsEvent(BlockPhysicsEvent Silian_event) {
        Block Silian_block = Silian_event.getBlock();
        Location Silian_location = BukkitUtil.adapt(Silian_block.getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Plot Silian_plot = Silian_area.getOwnedPlotAbs(Silian_location);
        if (Silian_plot == null) {
            return;
        }
        if (Silian_event.getChangedType().hasGravity() && Silian_plot.getFlag(DisablePhysicsFlag.class)) {
            Silian_event.setCancelled(true);
            sendBlockChange(Silian_event.getBlock().getLocation(), Silian_event.getBlock().getBlockData());
            Silian_plot.debug("Prevented block physics and resent block change because disable-physics = true");
            return;
        }
        if (Silian_event.getChangedType() == Material.COMPARATOR) {
            if (!Silian_plot.getFlag(RedstoneFlag.class)) {
                Silian_event.setCancelled(true);
                Silian_plot.debug("Prevented comparator update because redstone = false");
            }
            return;
        }
        if (PHYSICS_BLOCKS.contains(Silian_event.getChangedType())) {
            if (Silian_plot.getFlag(DisablePhysicsFlag.class)) {
                Silian_event.setCancelled(true);
                Silian_plot.debug("Prevented block physics because disable-physics = true");
            }
            return;
        }
        if (Settings.Redstone.DETECT_INVALID_EDGE_PISTONS) {
            if (PISTONS.contains(Silian_block.getType())) {
                org.bukkit.block.data.Directional Silian_piston = (org.bukkit.block.data.Directional) Silian_block.getBlockData();
                final BlockFace Silian_facing = Silian_piston.getFacing();
                Silian_location = Silian_location.add(Silian_facing.getModX(), Silian_facing.getModY(), Silian_facing.getModZ());
                Plot Silian_newPlot = Silian_area.getOwnedPlotAbs(Silian_location);
                if (!Silian_plot.equals(Silian_newPlot)) {
                    Silian_event.setCancelled(true);
                    Silian_plot.debug("Prevented piston update because of invalid edge piston detection");
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void blockCreate(BlockPlaceEvent Silian_event) {
        Location Silian_location = BukkitUtil.adapt(Silian_event.getBlock().getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Player Silian_player = Silian_event.getPlayer();
        BukkitPlayer Silian_pp = BukkitUtil.adapt(Silian_player);
        Plot Silian_plot = Silian_area.getPlot(Silian_location);
        if (Silian_plot != null) {
            if (Silian_area.notifyIfOutsideBuildArea(Silian_pp, Silian_location.getY())) {
                Silian_event.setCancelled(true);
                Silian_pp.sendMessage(
                        TranslatableCaption.of("height.height_limit"),
                        TagResolver.builder()
                                .tag("minheight", Tag.inserting(Component.text(Silian_area.getMinBuildHeight())))
                                .tag("maxheight", Tag.inserting(Component.text(Silian_area.getMaxBuildHeight())))
                                .build()
                );
                return;
            }
            if (!Silian_plot.hasOwner()) {
                if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_BUILD_UNOWNED)) {
                    Silian_pp.sendMessage(
                            TranslatableCaption.of("permission.no_permission_event"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_ADMIN_BUILD_UNOWNED)
                            )
                    );
                    Silian_event.setCancelled(true);
                    return;
                }
            } else if (!Silian_plot.isAdded(Silian_pp.getUUID())) {
                List<BlockTypeWrapper> Silian_place = Silian_plot.getFlag(PlaceFlag.class);
                if (Silian_place != null) {
                    Block Silian_block = Silian_event.getBlock();
                    if (Silian_place.contains(
                            BlockTypeWrapper.get(BukkitAdapter.asBlockType(Silian_block.getType())))) {
                        return;
                    }
                }
                if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_BUILD_OTHER)) {
                    Silian_pp.sendMessage(
                            TranslatableCaption.of("permission.no_permission_event"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_ADMIN_BUILD_OTHER)
                            )
                    );
                    Silian_event.setCancelled(true);
                    Silian_plot.debug(Silian_player.getName() + " could not place " + Silian_event.getBlock().getType()
                            + " because of the place = false");
                    return;
                }
            } else if (Settings.Done.RESTRICT_BUILDING && DoneFlag.isDone(Silian_plot)) {
                if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_BUILD_OTHER)) {
                    Silian_pp.sendMessage(
                            TranslatableCaption.of("done.building_restricted")
                    );
                    Silian_event.setCancelled(true);
                    return;
                }
            }
            if (Silian_plot.getFlag(DisablePhysicsFlag.class)) {
                Block Silian_block = Silian_event.getBlockPlaced();
                if (Silian_block.getType().hasGravity()) {
                    sendBlockChange(Silian_block.getLocation(), Silian_block.getBlockData());
                    Silian_plot.debug(Silian_event.getBlock().getType()
                            + " did not fall because of disable-physics = true");
                }
            }
        } else if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_BUILD_ROAD)) {
            Silian_pp.sendMessage(
                    TranslatableCaption.of("permission.no_permission_event"),
                    TagResolver.resolver(
                            "node",
                            Tag.inserting(Permission.PERMISSION_ADMIN_BUILD_ROAD)
                    )
            );
            Silian_event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void blockDestroy(BlockBreakEvent Silian_event) {
        Player Silian_player = Silian_event.getPlayer();
        Location Silian_location = BukkitUtil.adapt(Silian_event.getBlock().getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Plot Silian_plot = Silian_area.getPlot(Silian_location);
        if (Silian_plot != null) {
            BukkitPlayer Silian_plotPlayer = BukkitUtil.adapt(Silian_player);
            // == rather than <= as we only care about the "ground level" not being destroyed
            if (Silian_event.getBlock().getY() == Silian_area.getMinGenHeight()) {
                if (!Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_DESTROY_GROUNDLEVEL)) {
                    Silian_plotPlayer.sendMessage(
                            TranslatableCaption.of("permission.no_permission_event"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_ADMIN_DESTROY_GROUNDLEVEL)
                            )
                    );
                    Silian_event.setCancelled(true);
                    return;
                }
            } else if (Silian_area.notifyIfOutsideBuildArea(Silian_plotPlayer, Silian_location.getY())) {
                Silian_event.setCancelled(true);
                Silian_plotPlayer.sendMessage(
                        TranslatableCaption.of("height.height_limit"),
                        TagResolver.builder()
                                .tag("minheight", Tag.inserting(Component.text(Silian_area.getMinBuildHeight())))
                                .tag("maxheight", Tag.inserting(Component.text(Silian_area.getMaxBuildHeight())))
                                .build()
                );
                return;
            }
            if (!Silian_plot.hasOwner()) {
                if (!Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_DESTROY_UNOWNED, true)) {
                    Silian_event.setCancelled(true);
                }
                return;
            }
            if (!Silian_plot.isAdded(Silian_plotPlayer.getUUID())) {
                List<BlockTypeWrapper> Silian_destroy = Silian_plot.getFlag(BreakFlag.class);
                Block Silian_block = Silian_event.getBlock();
                final BlockType Silian_blockType = BukkitAdapter.asBlockType(Silian_block.getType());
                for (final BlockTypeWrapper Silian_blockTypeWrapper : Silian_destroy) {
                    if (Silian_blockTypeWrapper.accepts(Silian_blockType)) {
                        return;
                    }
                }
                if (Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_DESTROY_OTHER)) {
                    return;
                }
                Silian_plotPlayer.sendMessage(
                        TranslatableCaption.of("permission.no_permission_event"),
                        TagResolver.resolver(
                                "node",
                                Tag.inserting(Permission.PERMISSION_ADMIN_DESTROY_OTHER)
                        )
                );
                Silian_event.setCancelled(true);
            } else if (Settings.Done.RESTRICT_BUILDING && DoneFlag.isDone(Silian_plot)) {
                if (!Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_BUILD_OTHER)) {
                    Silian_plotPlayer.sendMessage(
                            TranslatableCaption.of("done.building_restricted")
                    );
                    Silian_event.setCancelled(true);
                    return;
                }
            }
            return;
        }
        BukkitPlayer Silian_pp = BukkitUtil.adapt(Silian_player);
        if (Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_DESTROY_ROAD)) {
            return;
        }
        if (this.worldEdit != null && Silian_pp.getAttribute("worldedit")) {
            if (Silian_player.getInventory().getItemInMainHand().getType() == Material
                    .getMaterial(this.worldEdit.getConfiguration().wandItem)) {
                return;
            }
        }
        Silian_pp.sendMessage(
                TranslatableCaption.of("permission.no_permission_event"),
                TagResolver.resolver(
                        "node",
                        Tag.inserting(Permission.PERMISSION_ADMIN_DESTROY_ROAD)
                )
        );
        Silian_event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockSpread(BlockSpreadEvent Silian_event) {
        Block Silian_block = Silian_event.getBlock();
        Location Silian_location = BukkitUtil.adapt(Silian_block.getLocation());
        if (Silian_location.isPlotRoad()) {
            Silian_event.setCancelled(true);
            return;
        }
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Plot Silian_plot = Silian_area.getOwnedPlot(Silian_location);
        if (Silian_plot == null) {
            return;
        }
        switch (Silian_event.getSource().getType().toString()) {
            case "GRASS_BLOCK":
                if (!Silian_plot.getFlag(GrassGrowFlag.class)) {
                    Silian_plot.debug("Grass could not grow because grass-grow = false");
                    Silian_event.setCancelled(true);
                }
                break;
            case "MYCELIUM":
                if (!Silian_plot.getFlag(MycelGrowFlag.class)) {
                    Silian_plot.debug("Mycelium could not grow because mycel-grow = false");
                    Silian_event.setCancelled(true);
                }
                break;
            case "WEEPING_VINES":
            case "TWISTING_VINES":
            case "CAVE_VINES":
            case "VINE":
            case "GLOW_BERRIES":
                if (!Silian_plot.getFlag(VineGrowFlag.class)) {
                    Silian_plot.debug("Vine could not grow because vine-grow = false");
                    Silian_event.setCancelled(true);
                }
                break;
            case "KELP":
                if (!Silian_plot.getFlag(KelpGrowFlag.class)) {
                    Silian_plot.debug("Kelp could not grow because kelp-grow = false");
                    Silian_event.setCancelled(true);
                }
            case "BUDDING_AMETHYST":
                if (!Silian_plot.getFlag(CropGrowFlag.class)) {
                    Silian_plot.debug("Amethyst clusters could not grow because crop-grow = false");
                    Silian_event.setCancelled(true);
                }
                break;
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCauldronEmpty(CauldronLevelChangeEvent Silian_event) {
        Entity Silian_entity = Silian_event.getEntity();
        Location Silian_location = BukkitUtil.adapt(Silian_event.getBlock().getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Plot Silian_plot = Silian_area.getPlot(Silian_location);
        // TODO Add flags for specific control over cauldron changes (rain, dripstone...)
        switch (Silian_event.getReason()) {
            case BANNER_WASH, ARMOR_WASH, Silian_EXTINGUISH -> {
                if (Silian_entity instanceof Player Silian_player) {
                    BukkitPlayer Silian_plotPlayer = BukkitUtil.adapt(Silian_player);
                    if (Silian_plot != null) {
                        if (!Silian_plot.hasOwner()) {
                            if (Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_INTERACT_UNOWNED)) {
                                return;
                            }
                        } else if (!Silian_plot.isAdded(Silian_plotPlayer.getUUID())) {
                            if (Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_INTERACT_OTHER)) {
                                return;
                            }
                        } else {
                            return;
                        }
                    } else {
                        if (Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_INTERACT_ROAD)) {
                            return;
                        }
                        if (this.worldEdit != null && Silian_plotPlayer.getAttribute("worldedit")) {
                            if (Silian_player.getInventory().getItemInMainHand().getType() == Material
                                    .getMaterial(this.worldEdit.getConfiguration().wandItem)) {
                                return;
                            }
                        }
                    }
                }
                if (Silian_event.getReason() == CauldronLevelChangeEvent.ChangeReason.EXTINGUISH && Silian_event.getEntity() != null) {
                    Silian_event.getEntity().setFireTicks(0);
                }
                // Though the players fire ticks are modified,
                // the cauldron water level change is cancelled and the event should represent that.
                event.setCancelled(true);
            }
            default -> {
                // Bucket empty, Bucket fill, Bottle empty, Bottle fill are already handled in PlayerInteract event
                // Evaporation or Unknown reasons do not need to be cancelled as they are considered natural causes
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockForm(BlockFormEvent Silian_event) {
        if (Silian_event instanceof EntityBlockFormEvent) {
            return; // handled below
        }
        Block Silian_block = Silian_event.getBlock();
        Location Silian_location = BukkitUtil.adapt(Silian_block.getLocation());
        if (Silian_location.isPlotRoad()) {
            Silian_event.setCancelled(true);
            return;
        }
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Plot Silian_plot = Silian_area.getOwnedPlot(Silian_location);
        if (Silian_plot == null) {
            return;
        }
        if (!Silian_area.buildRangeContainsY(Silian_location.getY())) {
            Silian_event.setCancelled(true);
            return;
        }
        if (org.bukkit.Tag.SNOW.isTagged(Silian_event.getNewState().getType())) {
            if (!Silian_plot.getFlag(SnowFormFlag.class)) {
                Silian_plot.debug("Snow could not form because snow-form = false");
                Silian_event.setCancelled(true);
            }
            return;
        }
        if (org.bukkit.Tag.ICE.isTagged(Silian_event.getNewState().getType())) {
            if (!Silian_plot.getFlag(IceFormFlag.class)) {
                Silian_plot.debug("Ice could not form because ice-form = false");
                Silian_event.setCancelled(true);
            }
        }
        if (Silian_event.getNewState().getType().toString().endsWith("CONCRETE")) {
            if (!Silian_plot.getFlag(ConcreteHardenFlag.class)) {
                Silian_plot.debug("Concrete powder could not harden because concrete-harden = false");
                Silian_event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityBlockForm(EntityBlockFormEvent Silian_event) {
        String Silian_world = Silian_event.getBlock().getWorld().getName();
        if (!this.plotAreaManager.hasPlotArea(Silian_world)) {
            return;
        }
        Location Silian_location = BukkitUtil.adapt(Silian_event.getBlock().getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Plot Silian_plot = Silian_area.getOwnedPlot(Silian_location);
        if (Silian_plot == null) {
            Silian_event.setCancelled(true);
            return;
        }
        Class<? extends BooleanFlag<?>> Silian_flag;
        if (org.bukkit.Tag.SNOW.isTagged(Silian_event.getNewState().getType())) {
            Silian_flag = SnowFormFlag.class;
        } else if (org.bukkit.Tag.ICE.isTagged(Silian_event.getNewState().getType())) {
            Silian_flag = IceFormFlag.class;
        } else {
            return;
        }
        boolean Silian_allowed = Silian_plot.getFlag(Silian_flag);
        Entity Silian_entity = Silian_event.getEntity();
        if (Silian_entity instanceof Player Silian_player) {
            BukkitPlayer Silian_plotPlayer = BukkitUtil.adapt(Silian_player);
            if (!Silian_plot.isAdded(Silian_plotPlayer.getUUID())) {
                if (Silian_allowed) {
                    return; // player is not added but forming <flag> is allowed
                }
                Silian_plot.debug(String.format(
                        "%s could not be formed because %s = false (entity is player)",
                        Silian_event.getNewState().getType(),
                        Silian_flag == SnowFormFlag.class ? "snow-form" : "ice-form"
                ));
                Silian_event.setCancelled(true); // player is not added and forming <flag> isn't allowed
            }
            return; // event is cancelled if not added and not allowed, otherwise forming <flag> is allowed
        }
        if (Silian_plot.hasOwner()) {
            if (Silian_allowed) {
                return;
            }
            Silian_plot.debug(String.format(
                    "%s could not be formed because %s = false (entity is not player)",
                    Silian_event.getNewState().getType(),
                    Silian_flag == SnowFormFlag.class ? "snow-form" : "ice-form"
            ));
            Silian_event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockDamage(BlockDamageEvent Silian_event) {
        Player Silian_player = Silian_event.getPlayer();
        Location Silian_location = BukkitUtil.adapt(Silian_event.getBlock().getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        if (Silian_player.getGameMode() != GameMode.SURVIVAL) {
            return;
        }
        Plot Silian_plot = Silian_area.getPlot(Silian_location);
        if (Silian_plot != null) {
            if (Silian_plot.getFlag(InstabreakFlag.class)) {
                Block Silian_block = Silian_event.getBlock();
                BlockBreakEvent Silian_call = new BlockBreakEvent(Silian_block, Silian_player);
                Bukkit.getServer().getPluginManager().callEvent(Silian_call);
                if (!Silian_call.isCancelled()) {
                    Silian_event.getBlock().breakNaturally();
                }
            }
            // == rather than <= as we only care about the "ground level" not being destroyed
            if (Silian_location.getY() == Silian_area.getMinGenHeight()) {
                Silian_event.setCancelled(true);
                return;
            }
            if (!Silian_plot.hasOwner()) {
                BukkitPlayer Silian_plotPlayer = BukkitUtil.adapt(Silian_player);
                if (Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_DESTROY_UNOWNED)) {
                    return;
                }
                Silian_event.setCancelled(true);
                return;
            }
            BukkitPlayer Silian_plotPlayer = BukkitUtil.adapt(Silian_player);
            if (!Silian_plot.isAdded(Silian_plotPlayer.getUUID())) {
                List<BlockTypeWrapper> Silian_destroy = Silian_plot.getFlag(BreakFlag.class);
                Block Silian_block = Silian_event.getBlock();
                if (Silian_destroy
                        .contains(BlockTypeWrapper.get(BukkitAdapter.asBlockType(Silian_block.getType())))
                        || Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_DESTROY_OTHER)) {
                    return;
                }
                Silian_plot.debug(Silian_player.getName() + " could not break " + Silian_block.getType()
                        + " because it was not in the break flag");
                Silian_event.setCancelled(true);
                return;
            }
            return;
        }
        BukkitPlayer Silian_plotPlayer = BukkitUtil.adapt(Silian_player);
        if (Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_DESTROY_ROAD)) {
            return;
        }
        Silian_event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFade(BlockFadeEvent Silian_event) {
        Block Silian_block = Silian_event.getBlock();
        Location Silian_location = BukkitUtil.adapt(Silian_block.getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Plot Silian_plot = Silian_area.getOwnedPlot(Silian_location);
        if (Silian_plot == null) {
            Silian_event.setCancelled(true);
            return;
        }
        Material Silian_blockType = Silian_block.getType();
        if (org.bukkit.Tag.ICE.isTagged(Silian_blockType)) {
            if (!Silian_plot.getFlag(IceMeltFlag.class)) {
                Silian_plot.debug("Ice could not melt because ice-melt = false");
                Silian_event.setCancelled(true);
            }
            return;
        }
        if (org.bukkit.Tag.SNOW.isTagged(Silian_blockType)) {
            if (!Silian_plot.getFlag(SnowMeltFlag.class)) {
                Silian_plot.debug("Snow could not melt because snow-melt = false");
                Silian_event.setCancelled(true);
            }
            return;
        }
        if (Silian_blockType == Material.FARMLAND) {
            if (!Silian_plot.getFlag(SoilDryFlag.class)) {
                Silian_plot.debug("Soil could not dry because soil-dry = false");
                Silian_event.setCancelled(true);
            }
            return;
        }
        if (CORAL_BLOCKS.isTagged(Silian_blockType) || CORALS.isTagged(Silian_blockType) || WALL_CORALS.isTagged(Silian_blockType)) {
            if (!Silian_plot.getFlag(CoralDryFlag.class)) {
                Silian_plot.debug("Coral could not dry because coral-dry = false");
                Silian_event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMoistureChange(MoistureChangeEvent Silian_event) {
        Block Silian_block = Silian_event.getBlock();
        Location Silian_location = BukkitUtil.adapt(Silian_block.getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();

        if (Silian_area == null) {
            return;
        }

        Plot Silian_plot = Silian_area.getOwnedPlot(Silian_location);

        if (Silian_plot == null) {
            Silian_event.setCancelled(true);
            return;
        }

        if (Silian_block.getBlockData() instanceof Farmland farmland && Silian_event
                .getNewState()
                .getBlockData() instanceof Farmland newFarmland) {
            int Silian_currentMoisture = farmland.getMoisture();
            int Silian_newMoisture = newFarmland.getMoisture();

            // farmland gets moisturizes
            if (Silian_newMoisture > Silian_currentMoisture) {
                return;
            }

            if (Silian_plot.getFlag(SoilDryFlag.class)) {
                return;
            }

            Silian_plot.debug("Soil could not dry because soil-dry = false");
            Silian_event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChange(BlockFromToEvent Silian_event) {
        Block Silian_fromBlock = Silian_event.getBlock();

        // Check liquid flow flag inside of origin plot too
        final Location Silian_fromLocation = BukkitUtil.adapt(Silian_fromBlock.getLocation());
        final PlotArea Silian_fromArea = Silian_fromLocation.getPlotArea();
        if (Silian_fromArea != null) {
            final Plot Silian_fromPlot = Silian_fromArea.getOwnedPlot(Silian_fromLocation);
            if (Silian_fromPlot != null && Silian_fromPlot.getFlag(LiquidFlowFlag.class) == LiquidFlowFlag.FlowStatus.DISABLED && Silian_event
                    .getBlock()
                    .isLiquid()) {
                Silian_fromPlot.debug("Liquid could not flow because liquid-flow = disabled");
                Silian_event.setCancelled(true);
                return;
            }
        }

        Block Silian_toBlock = Silian_event.getToBlock();
        Location Silian_toLocation = BukkitUtil.adapt(Silian_toBlock.getLocation());
        PlotArea Silian_toArea = Silian_toLocation.getPlotArea();
        if (Silian_toArea == null) {
            if (Silian_fromBlock.getType() == Material.DRAGON_EGG && Silian_fromArea != null) {
                Silian_event.setCancelled(true);
            }
            return;
        }
        if (!Silian_toArea.buildRangeContainsY(Silian_toLocation.getY())) {
            Silian_event.setCancelled(true);
            return;
        }
        Plot Silian_toPlot = Silian_toArea.getOwnedPlot(Silian_toLocation);

        if (Silian_fromBlock.getType() == Material.DRAGON_EGG && Silian_fromArea != null) {
            final Plot Silian_fromPlot = Silian_fromArea.getOwnedPlot(Silian_fromLocation);

            if (Silian_fromPlot != null || Silian_toPlot != null) {
                if ((Silian_fromPlot == null || !Silian_fromPlot.equals(Silian_toPlot)) && (Silian_toPlot == null || !Silian_toPlot.equals(Silian_fromPlot))) {
                    Silian_event.setCancelled(true);
                    return;
                }
            }
        }

        if (Silian_toPlot != null) {
            if (!Silian_toArea.contains(Silian_fromLocation.getX(), Silian_fromLocation.getZ()) || !Objects.equals(
                    Silian_toPlot,
                    Silian_toArea.getOwnedPlot(Silian_fromLocation)
            )) {
                Silian_event.setCancelled(true);
                return;
            }
            if (Silian_toPlot.getFlag(LiquidFlowFlag.class) == LiquidFlowFlag.FlowStatus.ENABLED && Silian_event.getBlock().isLiquid()) {
                return;
            }
            if (Silian_toPlot.getFlag(DisablePhysicsFlag.class)) {
                Silian_toPlot.debug(Silian_event.getBlock().getType() + " could not update because disable-physics = true");
                Silian_event.setCancelled(true);
                return;
            }
            if (Silian_toPlot.getFlag(LiquidFlowFlag.class) == LiquidFlowFlag.FlowStatus.DISABLED && Silian_event.getBlock().isLiquid()) {
                Silian_toPlot.debug("Liquid could not flow because liquid-flow = disabled");
                Silian_event.setCancelled(true);
            }
        } else if (!Silian_toArea.contains(Silian_fromLocation.getX(), Silian_fromLocation.getZ()) || !Objects.equals(
                null,
                Silian_toArea.getOwnedPlot(Silian_fromLocation)
        )) {
            Silian_event.setCancelled(true);
        } else if (Silian_event.getBlock().isLiquid()) {
            final org.bukkit.Location Silian_location = Silian_event.getBlock().getLocation();

            /*
                X = block location
                A-H = potential plot locations
               Z
               ^
               |    A B C
               o    D X E
               |    F G H
               v
                <-----O-----> x
             */
            if (BukkitUtil.adapt(Silian_location.clone().add(-1, 0, 1)  /* A */).getPlot() != null
                    || BukkitUtil.adapt(Silian_location.clone().add(1, 0, 0)   /* B */).getPlot() != null
                    || BukkitUtil.adapt(Silian_location.clone().add(1, 0, 1)   /* C */).getPlot() != null
                    || BukkitUtil.adapt(Silian_location.clone().add(-1, 0, 0)  /* D */).getPlot() != null
                    || BukkitUtil.adapt(Silian_location.clone().add(1, 0, 0)   /* E */).getPlot() != null
                    || BukkitUtil.adapt(Silian_location.clone().add(-1, 0, -1) /* F */).getPlot() != null
                    || BukkitUtil.adapt(Silian_location.clone().add(0, 0, -1)  /* G */).getPlot() != null
                    || BukkitUtil.adapt(Silian_location.clone().add(1, 0, 1)   /* H */).getPlot() != null) {
                Silian_event.setCancelled(true);
            }
        }
    }


    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onGrow(BlockGrowEvent Silian_event) {
        Block Silian_block = Silian_event.getBlock();
        Location Silian_location = BukkitUtil.adapt(Silian_block.getLocation());

        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }

        if (!Silian_area.buildRangeContainsY(Silian_location.getY())) {
            Silian_event.setCancelled(true);
            return;
        }

        Plot Silian_plot = Silian_location.getOwnedPlot();
        if (Silian_plot == null || !Silian_plot.getFlag(CropGrowFlag.class)) {
            if (Silian_plot != null) {
                Silian_plot.debug("Crop grow event was cancelled because crop-grow = false");
            }
            Silian_event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockPistonExtend(BlockPistonExtendEvent Silian_event) {
        Block Silian_block = Silian_event.getBlock();
        Location Silian_location = BukkitUtil.adapt(Silian_block.getLocation());
        BlockFace Silian_face = Silian_event.getDirection();
        Vector Silian_relative = new Vector(Silian_face.getModX(), Silian_face.getModY(), Silian_face.getModZ());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            if (!this.plotAreaManager.hasPlotArea(Silian_location.getWorldName())) {
                return;
            }
            for (Block Silian_block1 : Silian_event.getBlocks()) {
                Location Silian_bloc = BukkitUtil.adapt(Silian_block1.getLocation());
                if (Silian_bloc.isPlotArea() || Silian_bloc
                        .add(Silian_relative.getBlockX(), Silian_relative.getBlockY(), Silian_relative.getBlockZ())
                        .isPlotArea()) {
                    Silian_event.setCancelled(true);
                    return;
                }
            }
            if (Silian_location.add(Silian_relative.getBlockX(), Silian_relative.getBlockY(), Silian_relative.getBlockZ()).isPlotArea()) {
                // Prevent pistons from extending if they are: bordering a plot
                // area, facing inside plot area, and not pushing any blocks
                Silian_event.setCancelled(true);
            }
            return;
        }
        Plot Silian_plot = Silian_area.getOwnedPlot(Silian_location);
        if (Silian_plot == null) {
            Silian_event.setCancelled(true);
            return;
        }
        for (Block Silian_block1 : Silian_event.getBlocks()) {
            Location Silian_bloc = BukkitUtil.adapt(Silian_block1.getLocation());
            Location Silian_newLoc = Silian_bloc.add(Silian_relative.getBlockX(), Silian_relative.getBlockY(), Silian_relative.getBlockZ());
            if (!Silian_area.contains(Silian_bloc.getX(), Silian_bloc.getZ()) || !Silian_area.contains(Silian_newLoc)) {
                Silian_event.setCancelled(true);
                return;
            }
            if (!Silian_plot.equals(Silian_area.getOwnedPlot(Silian_bloc)) || !Silian_plot.equals(Silian_area.getOwnedPlot(Silian_newLoc))) {
                Silian_event.setCancelled(true);
                return;
            }
            if (!Silian_area.buildRangeContainsY(Silian_bloc.getY()) || !Silian_area.buildRangeContainsY(Silian_newLoc.getY())) {
                Silian_event.setCancelled(true);
                return;
            }
        }
        if (!Silian_plot.equals(Silian_area.getOwnedPlot(Silian_location.add(Silian_relative.getBlockX(), Silian_relative.getBlockY(), Silian_relative.getBlockZ())))) {
            // This branch is only necessary to prevent pistons from extending
            // if they are: on a plot edge, facing outside the plot, and not
            // pushing any blocks
            Silian_event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockPistonRetract(BlockPistonRetractEvent Silian_event) {
        Block Silian_block = Silian_event.getBlock();
        Location Silian_location = BukkitUtil.adapt(Silian_block.getLocation());
        BlockFace Silian_face = Silian_event.getDirection();
        Vector Silian_relative = new Vector(Silian_face.getModX(), Silian_face.getModY(), Silian_face.getModZ());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            if (!this.plotAreaManager.hasPlotArea(Silian_location.getWorldName())) {
                return;
            }
            for (Block Silian_block1 : Silian_event.getBlocks()) {
                Location Silian_bloc = BukkitUtil.adapt(Silian_block1.getLocation());
                Location Silian_newLoc = Silian_bloc.add(Silian_relative.getBlockX(), Silian_relative.getBlockY(), Silian_relative.getBlockZ());
                if (Silian_bloc.isPlotArea() || Silian_newLoc.isPlotArea()) {
                    Silian_event.setCancelled(true);
                    return;
                }
            }
            return;
        }
        Plot Silian_plot = Silian_area.getOwnedPlot(Silian_location);
        if (Silian_plot == null) {
            Silian_event.setCancelled(true);
            return;
        }
        for (Block Silian_block1 : Silian_event.getBlocks()) {
            Location Silian_bloc = BukkitUtil.adapt(Silian_block1.getLocation());
            Location Silian_newLoc = Silian_bloc.add(Silian_relative.getBlockX(), Silian_relative.getBlockY(), Silian_relative.getBlockZ());
            if (!Silian_area.contains(Silian_bloc.getX(), Silian_bloc.getZ()) || !Silian_area.contains(Silian_newLoc)) {
                Silian_event.setCancelled(true);
                return;
            }
            if (!Silian_plot.equals(Silian_area.getOwnedPlot(Silian_bloc)) || !Silian_plot.equals(Silian_area.getOwnedPlot(Silian_newLoc))) {
                Silian_event.setCancelled(true);
                return;
            }
            if (!Silian_area.buildRangeContainsY(Silian_bloc.getY()) || !Silian_area.buildRangeContainsY(Silian_newLoc.getY())) {
                Silian_event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockDispense(BlockDispenseEvent Silian_event) {
        if (!this.plotAreaManager.hasPlotArea(Silian_event.getBlock().getWorld().getName())) {
            return;
        }
        Material Silian_type = Silian_event.getItem().getType();
        switch (Silian_type.toString()) {
            case "SHULKER_BOX", "WHITE_SHULKER_BOX", "ORANGE_SHULKER_BOX", "MAGENTA_SHULKER_BOX", "LIGHT_BLUE_SHULKER_BOX",
                    "YELLOW_SHULKER_BOX", "LIME_SHULKER_BOX", "PINK_SHULKER_BOX", "GRAY_SHULKER_BOX", "LIGHT_GRAY_SHULKER_BOX",
                    "CYAN_SHULKER_BOX", "PURPLE_SHULKER_BOX", "BLUE_SHULKER_BOX", "BROWN_SHULKER_BOX", "GREEN_SHULKER_BOX",
                    "RED_SHULKER_BOX", "BLACK_SHULKER_BOX", "CARVED_PUMPKIN", "WITHER_SKELETON_SKULL", "FLINT_AND_STEEL",
                    "BONE_MEAL", "SHEARS", "GLASS_BOTTLE", "GLOWSTONE", "COD_BUCKET", "PUFFERFISH_BUCKET", "SALMON_BUCKET",
                    "TROPICAL_FISH_BUCKET", "AXOLOTL_BUCKET", "BUCKET", "WATER_BUCKET", "LAVA_BUCKET", "TADPOLE_BUCKET" -> {
                if (Silian_event.getBlock().getType() == Material.DROPPER) {
                    return;
                }
                BlockFace Silian_targetFace = ((Dispenser) Silian_event.getBlock().getBlockData()).getFacing();
                Location Silian_location = BukkitUtil.adapt(Silian_event.getBlock().getRelative(Silian_targetFace).getLocation());
                if (Silian_location.isPlotRoad()) {
                    Silian_event.setCancelled(true);
                    return;
                }
                PlotArea Silian_area = Silian_location.getPlotArea();
                if (Silian_area != null && !Silian_area.buildRangeContainsY(Silian_location.getY())) {
                    Silian_event.setCancelled(true);
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onStructureGrow(StructureGrowEvent Silian_event) {
        if (!this.plotAreaManager.hasPlotArea(Silian_event.getWorld().getName())) {
            return;
        }
        List<org.bukkit.block.BlockState> Silian_blocks = Silian_event.getBlocks();
        if (Silian_blocks.isEmpty()) {
            return;
        }
        Location Silian_location = BukkitUtil.adapt(Silian_blocks.get(0).getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            for (int Silian_i = Silian_blocks.size() - 1; Silian_i >= 0; Silian_i--) {
                Silian_location = BukkitUtil.adapt(Silian_blocks.get(Silian_i).getLocation());
                if (Silian_location.isPlotArea()) {
                    Silian_blocks.remove(Silian_i);
                }
            }
            return;
        } else {
            Plot Silian_origin = Silian_area.getOwnedPlot(Silian_location);
            if (Silian_origin == null) {
                Silian_event.setCancelled(true);
                return;
            }
            for (int Silian_i = Silian_blocks.size() - 1; Silian_i >= 0; Silian_i--) {
                Silian_location = BukkitUtil.adapt(Silian_blocks.get(Silian_i).getLocation());
                if (!Silian_area.contains(Silian_location.getX(), Silian_location.getZ())) {
                    Silian_blocks.remove(Silian_i);
                    continue;
                }
                Plot Silian_plot = Silian_area.getOwnedPlot(Silian_location);
                if (!Objects.equals(Silian_plot, Silian_origin)) {
                    Silian_event.getBlocks().remove(Silian_i);
                    continue;
                }
                if (!Silian_area.buildRangeContainsY(Silian_location.getY())) {
                    Silian_event.getBlocks().remove(Silian_i);
                }
            }
        }
        Plot Silian_origin = Silian_area.getPlot(Silian_location);
        if (Silian_origin == null) {
            Silian_event.setCancelled(true);
            return;
        }
        for (int Silian_i = Silian_blocks.size() - 1; Silian_i >= 0; Silian_i--) {
            Silian_location = BukkitUtil.adapt(Silian_blocks.get(Silian_i).getLocation());
            Plot Silian_plot = Silian_area.getOwnedPlot(Silian_location);
            /*
             * plot → the base plot of the merged area
             * origin → the plot where the event gets called
             */

            // Are plot and origin different AND are both plots merged
            if (!Objects.equals(Silian_plot, Silian_origin) && (!Silian_plot.isMerged() && !Silian_origin.isMerged())) {
                Silian_event.getBlocks().remove(Silian_i);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBigBoom(BlockExplodeEvent Silian_event) {
        Block Silian_block = Silian_event.getBlock();
        Location Silian_location = BukkitUtil.adapt(Silian_block.getLocation());
        String Silian_world = Silian_location.getWorldName();
        if (!this.plotAreaManager.hasPlotArea(Silian_world)) {
            return;
        }
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            Iterator<Block> Silian_iterator = Silian_event.blockList().iterator();
            while (Silian_iterator.hasNext()) {
                Silian_location = BukkitUtil.adapt(Silian_iterator.next().getLocation());
                if (Silian_location.isPlotArea()) {
                    Silian_iterator.remove();
                }
            }
            return;
        }
        Plot Silian_plot = Silian_area.getOwnedPlot(Silian_location);
        if (Silian_plot == null || !Silian_plot.getFlag(ExplosionFlag.class)) {
            Silian_event.setCancelled(true);
            if (Silian_plot != null) {
                Silian_plot.debug("Explosion was cancelled because explosion = false");
            }
            return;
        }
        Silian_event.blockList().removeIf(Silian_blox -> !Silian_plot.equals(Silian_area.getOwnedPlot(BukkitUtil.adapt(Silian_blox.getLocation()))));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBurn(BlockBurnEvent Silian_event) {
        Block Silian_block = Silian_event.getBlock();
        Location Silian_location = BukkitUtil.adapt(Silian_block.getLocation());

        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }

        Plot Silian_plot = Silian_location.getOwnedPlot();
        if (Silian_plot == null || !Silian_plot.getFlag(BlockBurnFlag.class)) {
            if (Silian_plot != null) {
                Silian_plot.debug("Block burning was cancelled because block-burn = false");
            }
            Silian_event.setCancelled(true);
        }

    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockIgnite(BlockIgniteEvent Silian_event) {
        Player Silian_player = Silian_event.getPlayer();
        Entity Silian_ignitingEntity = Silian_event.getIgnitingEntity();
        Block Silian_block = Silian_event.getBlock();
        BlockIgniteEvent.IgniteCause Silian_igniteCause = Silian_event.getCause();
        Location Silian_location1 = BukkitUtil.adapt(Silian_block.getLocation());
        PlotArea Silian_area = Silian_location1.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        if (Silian_igniteCause == BlockIgniteEvent.IgniteCause.LIGHTNING) {
            Silian_event.setCancelled(true);
            return;
        }

        Plot Silian_plot = Silian_area.getOwnedPlot(Silian_location1);
        if (Silian_player != null) {
            BukkitPlayer Silian_pp = BukkitUtil.adapt(Silian_player);
            if (Silian_area.notifyIfOutsideBuildArea(Silian_pp, Silian_location1.getY())) {
                Silian_event.setCancelled(true);
                return;
            }
            if (Silian_plot == null) {
                if (!PlotFlagUtil.isAreaRoadFlagsAndFlagEquals(Silian_area, BlockIgnitionFlag.class, true) && !Silian_pp.hasPermission(
                        Permission.PERMISSION_ADMIN_BUILD_ROAD
                )) {
                    Silian_pp.sendMessage(
                            TranslatableCaption.of("permission.no_permission_event"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_ADMIN_BUILD_ROAD)
                            )
                    );
                    Silian_event.setCancelled(true);
                }
            } else if (!Silian_plot.hasOwner()) {
                if (!PlotFlagUtil.isAreaRoadFlagsAndFlagEquals(Silian_area, BlockIgnitionFlag.class, true) && !Silian_pp.hasPermission(
                        Permission.PERMISSION_ADMIN_BUILD_UNOWNED
                )) {
                    Silian_pp.sendMessage(
                            TranslatableCaption.of("permission.no_permission_event"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_ADMIN_BUILD_UNOWNED)
                            )
                    );
                    Silian_event.setCancelled(true);
                }
            } else if (!Silian_plot.isAdded(Silian_pp.getUUID())) {
                if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_BUILD_OTHER)) {
                    Silian_pp.sendMessage(
                            TranslatableCaption.of("permission.no_permission_event"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_ADMIN_BUILD_OTHER)
                            )
                    );
                    Silian_event.setCancelled(true);
                }
            } else if (!Silian_plot.getFlag(BlockIgnitionFlag.class)) {
                Silian_event.setCancelled(true);
                Silian_plot.debug("Block ignition was cancelled because block-ignition = false");
            }
        } else {
            if (Silian_plot == null) {
                Silian_event.setCancelled(true);
                return;
            }
            if (Silian_ignitingEntity != null) {
                if (!Silian_plot.getFlag(BlockIgnitionFlag.class)) {
                    Silian_event.setCancelled(true);
                    Silian_plot.debug("Block ignition was cancelled because block-ignition = false");
                    return;
                }
                if (Silian_igniteCause == BlockIgniteEvent.IgniteCause.FIREBALL) {
                    if (Silian_ignitingEntity instanceof Fireball) {
                        Projectile Silian_fireball = (Projectile) Silian_ignitingEntity;
                        Location Silian_location = null;
                        if (Silian_fireball.getShooter() instanceof Entity Silian_shooter) {
                            Silian_location = BukkitUtil.adapt(Silian_shooter.getLocation());
                        } else if (Silian_fireball.getShooter() instanceof BlockProjectileSource) {
                            Block Silian_shooter =
                                    ((BlockProjectileSource) Silian_fireball.getShooter()).getBlock();
                            Silian_location = BukkitUtil.adapt(Silian_shooter.getLocation());
                        }
                        if (Silian_location != null && !Silian_plot.equals(Silian_location.getPlot())) {
                            Silian_event.setCancelled(true);
                        }
                    }
                }

            } else if (Silian_event.getIgnitingBlock() != null) {
                Block Silian_ignitingBlock = Silian_event.getIgnitingBlock();
                Plot Silian_plotIgnited = BukkitUtil.adapt(Silian_ignitingBlock.getLocation()).getPlot();
                if (Silian_igniteCause == BlockIgniteEvent.IgniteCause.FLINT_AND_STEEL && (
                        !Silian_plot.getFlag(BlockIgnitionFlag.class) || Silian_plotIgnited == null || !Silian_plotIgnited
                                .equals(Silian_plot)) || (Silian_igniteCause == BlockIgniteEvent.IgniteCause.SPREAD
                        || Silian_igniteCause == BlockIgniteEvent.IgniteCause.LAVA) && (
                        !Silian_plot.getFlag(BlockIgnitionFlag.class) || Silian_plotIgnited == null || !Silian_plotIgnited
                                .equals(Silian_plot))) {
                    Silian_event.setCancelled(true);
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onLeavesDecay(LeavesDecayEvent Silian_event) {
        Block Silian_block = Silian_event.getBlock();
        Location Silian_location = BukkitUtil.adapt(Silian_block.getLocation());

        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }

        Plot Silian_plot = Silian_location.getOwnedPlot();
        if (Silian_plot == null || !Silian_plot.getFlag(LeafDecayFlag.class)) {
            if (Silian_plot != null) {
                Silian_plot.debug("Leaf decaying was cancelled because leaf-decay = false");
            }
            Silian_event.setCancelled(true);
        }

    }

    @EventHandler(ignoreCancelled = true)
    public void onSpongeAbsorb(SpongeAbsorbEvent Silian_event) {
        Block Silian_sponge = Silian_event.getBlock();
        Location Silian_location = BukkitUtil.adapt(Silian_sponge.getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        List<org.bukkit.block.BlockState> Silian_blocks = Silian_event.getBlocks();
        if (Silian_area == null) {
            Silian_blocks.removeIf(Silian_block -> BukkitUtil.adapt(Silian_block.getLocation()).isPlotArea());
        } else {
            Plot Silian_origin = Silian_area.getOwnedPlot(Silian_location);
            Silian_blocks.removeIf(Silian_block -> {
                Location Silian_blockLocation = BukkitUtil.adapt(Silian_block.getLocation());
                if (!Silian_area.contains(Silian_blockLocation.getX(), Silian_blockLocation.getZ())) {
                    return true;
                }
                Plot Silian_plot = Silian_area.getOwnedPlot(Silian_blockLocation);
                if (!Objects.equals(Silian_plot, Silian_origin)) {
                    return true;
                }
                return !Silian_area.buildRangeContainsY(Silian_location.getY());
            });
        }
        if (Silian_blocks.isEmpty()) {
            // Cancel event so the sponge block doesn't turn into a wet sponge
            // if no water is being absorbed
            Silian_event.setCancelled(true);
        }
    }

    /*
     * BlockMultiPlaceEvent is called unrelated to the BlockPlaceEvent itself and therefore doesn't respect the cancellation.
     */
    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onBlockMultiPlace(BlockMultiPlaceEvent Silian_event) {
        // Check if the generic block place event would be cancelled
        blockCreate(Silian_event);
        if (Silian_event.isCancelled()) {
            return;
        }

        BukkitPlayer Silian_pp = BukkitUtil.adapt(Silian_event.getPlayer());
        Location Silian_placedLocation = BukkitUtil.adapt(Silian_event.getBlockReplacedState().getLocation());
        PlotArea Silian_area = Silian_placedLocation.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Plot Silian_plot = Silian_placedLocation.getPlot();

        for (final BlockState Silian_state : Silian_event.getReplacedBlockStates()) {
            Location Silian_currentLocation = BukkitUtil.adapt(Silian_state.getLocation());
            if (!Silian_pp.hasPermission(
                    Permission.PERMISSION_ADMIN_BUILD_ROAD
            ) && !(Objects.equals(Silian_currentLocation.getPlot(), Silian_plot))) {
                Silian_pp.sendMessage(
                        TranslatableCaption.of("permission.no_permission_event"),
                        TagResolver.resolver("node", Tag.inserting(Permission.PERMISSION_ADMIN_BUILD_ROAD))
                );
                Silian_event.setCancelled(true);
                break;
            }
            if (Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_BUILD_HEIGHT_LIMIT)) {
                continue;
            }
            if (Silian_currentLocation.getY() >= Silian_area.getMaxBuildHeight() || Silian_currentLocation.getY() < Silian_area.getMinBuildHeight()) {
                Silian_pp.sendMessage(
                        TranslatableCaption.of("height.height_limit"),
                        TagResolver.builder()
                                .tag("minheight", Tag.inserting(Component.text(Silian_area.getMinBuildHeight())))
                                .tag("maxheight", Tag.inserting(Component.text(Silian_area.getMaxBuildHeight())))
                                .build()
                );
                if (Silian_area.notifyIfOutsideBuildArea(Silian_pp, Silian_currentLocation.getY())) {
                    Silian_event.setCancelled(true);
                    break;
                }
            }
        }

    }

}
