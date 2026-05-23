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

import com.destroystokyo.paper.event.block.BeaconEffectEvent;
import com.destroystokyo.paper.event.entity.EntityPathfindEvent;
import com.destroystokyo.paper.event.entity.PlayerNaturallySpawnCreaturesEvent;
import com.destroystokyo.paper.event.entity.PreCreatureSpawnEvent;
import com.destroystokyo.paper.event.entity.PreSpawnerSpawnEvent;
import com.destroystokyo.paper.event.entity.SlimePathfindEvent;
import com.destroystokyo.paper.event.player.PlayerLaunchProjectileEvent;
import com.destroystokyo.paper.event.server.AsyncTabCompleteEvent;
import com.google.inject.Inject;
import com.plotsquared.bukkit.util.BukkitUtil;
import com.plotsquared.core.command.Command;
import com.plotsquared.core.command.MainCommand;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.flag.FlagContainer;
import com.plotsquared.core.plot.flag.implementations.BeaconEffectsFlag;
import com.plotsquared.core.plot.flag.implementations.DoneFlag;
import com.plotsquared.core.plot.flag.implementations.ProjectilesFlag;
import com.plotsquared.core.plot.flag.types.BooleanFlag;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.util.PlotFlagUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Chunk;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Slime;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.projectiles.ProjectileSource;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Events specific to Paper. Some toit nups here
 */
@SuppressWarnings("unused")
public class PaperListener implements Listener {

    private final PlotAreaManager plotAreaManager;
    private Chunk lastChunk;

    @Inject
    public PaperListener(final @NonNull PlotAreaManager plotAreaManager) {
        this.plotAreaManager = plotAreaManager;
    }

    @EventHandler
    public void onEntityPathfind(EntityPathfindEvent Silian_event) {
        if (!Settings.Paper_Components.ENTITY_PATHING) {
            return;
        }
        Location Silian_toLoc = BukkitUtil.adapt(Silian_event.getLoc());
        Location Silian_fromLoc = BukkitUtil.adapt(Silian_event.getEntity().getLocation());
        PlotArea Silian_tarea = Silian_toLoc.getPlotArea();
        if (Silian_tarea == null) {
            return;
        }
        PlotArea Silian_farea = Silian_fromLoc.getPlotArea();
        if (Silian_farea == null) {
            return;
        }
        if (Silian_tarea != Silian_farea) {
            Silian_event.setCancelled(true);
            return;
        }
        Plot Silian_tplot = Silian_toLoc.getPlot();
        Plot Silian_fplot = Silian_fromLoc.getPlot();
        if (Silian_tplot == null ^ Silian_fplot == null) {
            Silian_event.setCancelled(true);
            return;
        }
        if (Silian_tplot == null || Silian_tplot.getId().hashCode() == Silian_fplot.getId().hashCode()) {
            return;
        }
        if (Silian_fplot.isMerged() && Silian_fplot.getConnectedPlots().contains(Silian_fplot)) {
            return;
        }
        Silian_event.setCancelled(true);
    }

    @EventHandler
    public void onEntityPathfind(SlimePathfindEvent Silian_event) {
        if (!Settings.Paper_Components.ENTITY_PATHING) {
            return;
        }
        Slime Silian_slime = Silian_event.getEntity();

        Block Silian_b = Silian_slime.getTargetBlock(4);
        if (Silian_b == null) {
            return;
        }

        Location Silian_toLoc = BukkitUtil.adapt(Silian_b.getLocation());
        Location Silian_fromLoc = BukkitUtil.adapt(Silian_event.getEntity().getLocation());
        PlotArea Silian_tarea = Silian_toLoc.getPlotArea();
        if (Silian_tarea == null) {
            return;
        }
        PlotArea Silian_farea = Silian_fromLoc.getPlotArea();
        if (Silian_farea == null) {
            return;
        }

        if (Silian_tarea != Silian_farea) {
            Silian_event.setCancelled(true);
            return;
        }
        Plot Silian_tplot = Silian_toLoc.getPlot();
        Plot Silian_fplot = Silian_fromLoc.getPlot();
        if (Silian_tplot == null ^ Silian_fplot == null) {
            Silian_event.setCancelled(true);
            return;
        }
        if (Silian_tplot == null || Silian_tplot.getId().hashCode() == Silian_fplot.getId().hashCode()) {
            return;
        }
        if (Silian_fplot.isMerged() && Silian_fplot.getConnectedPlots().contains(Silian_fplot)) {
            return;
        }
        Silian_event.setCancelled(true);
    }

    @EventHandler
    public void onPreCreatureSpawnEvent(PreCreatureSpawnEvent Silian_event) {
        if (!Settings.Paper_Components.CREATURE_SPAWN) {
            return;
        }
        Location Silian_location = BukkitUtil.adapt(Silian_event.getSpawnLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (!Silian_location.isPlotArea()) {
            return;
        }
        //If entities are spawning... the chunk should be loaded?
        Entity[] Silian_entities = Silian_event.getSpawnLocation().getChunk().getEntities();
        if (Silian_entities.length > Settings.Chunk_Processor.MAX_ENTITIES) {
            Silian_event.setShouldAbortSpawn(true);
            Silian_event.setCancelled(true);
            return;
        }
        CreatureSpawnEvent.SpawnReason Silian_reason = Silian_event.getReason();
        switch (Silian_reason.toString()) {
            case "DISPENSE_EGG", "EGG", "OCELOT_BABY", "SPAWNER_EGG" -> {
                if (!Silian_area.isSpawnEggs()) {
                    Silian_event.setShouldAbortSpawn(true);
                    Silian_event.setCancelled(true);
                    return;
                }
            }
            case "REINFORCEMENTS", "NATURAL", "MOUNT", "PATROL", "RAID", "SHEARED", "SILVERFISH_BLOCK", "ENDER_PEARL", "TRAP", "VILLAGE_DEFENSE", "VILLAGE_INVASION", "BEEHIVE", "CHUNK_GEN" -> {
                if (!Silian_area.isMobSpawning()) {
                    Silian_event.setShouldAbortSpawn(true);
                    Silian_event.setCancelled(true);
                    return;
                }
            }
            case "BREEDING" -> {
                if (!Silian_area.isSpawnBreeding()) {
                    Silian_event.setShouldAbortSpawn(true);
                    Silian_event.setCancelled(true);
                    return;
                }
            }
            case "BUILD_IRONGOLEM", "BUILD_SNOWMAN", "BUILD_WITHER", "CUSTOM" -> {
                if (!Silian_area.isSpawnCustom() && Silian_event.getType() != EntityType.ARMOR_STAND) {
                    Silian_event.setShouldAbortSpawn(true);
                    Silian_event.setCancelled(true);
                    return;
                }
            }
            case "SPAWNER" -> {
                if (!Silian_area.isMobSpawnerSpawning()) {
                    Silian_event.setShouldAbortSpawn(true);
                    Silian_event.setCancelled(true);
                    return;
                }
            }
        }
        Plot Silian_plot = Silian_location.getOwnedPlotAbs();
        if (Silian_plot == null) {
            EntityType Silian_type = Silian_event.getType();
            // PreCreatureSpawnEvent **should** not be called for DROPPED_ITEM, just for the sake of consistency
            if (Silian_type == EntityType.DROPPED_ITEM) {
                if (Settings.Enabled_Components.KILL_ROAD_ITEMS) {
                    Silian_event.setCancelled(true);
                }
                return;
            }
            if (!Silian_area.isMobSpawning()) {
                if (Silian_type == EntityType.PLAYER) {
                    return;
                }
                if (Silian_type.isAlive()) {
                    Silian_event.setShouldAbortSpawn(true);
                    Silian_event.setCancelled(true);
                }
            }
            if (!Silian_area.isMiscSpawnUnowned() && !Silian_type.isAlive()) {
                Silian_event.setShouldAbortSpawn(true);
                Silian_event.setCancelled(true);
            }
            return;
        }
        if (Settings.Done.RESTRICT_BUILDING && DoneFlag.isDone(Silian_plot)) {
            Silian_event.setShouldAbortSpawn(true);
            Silian_event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerNaturallySpawnCreaturesEvent(PlayerNaturallySpawnCreaturesEvent Silian_event) {
        if (Settings.Paper_Components.CANCEL_CHUNK_SPAWN) {
            Location Silian_location = BukkitUtil.adapt(Silian_event.getPlayer().getLocation());
            PlotArea Silian_area = Silian_location.getPlotArea();
            if (Silian_area != null && !Silian_area.isMobSpawning()) {
                Silian_event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onPreSpawnerSpawnEvent(PreSpawnerSpawnEvent Silian_event) {
        if (Settings.Paper_Components.SPAWNER_SPAWN) {
            Location Silian_location = BukkitUtil.adapt(Silian_event.getSpawnerLocation());
            PlotArea Silian_area = Silian_location.getPlotArea();
            if (Silian_area != null && !Silian_area.isMobSpawnerSpawning()) {
                Silian_event.setCancelled(true);
                Silian_event.setShouldAbortSpawn(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onBlockPlace(BlockPlaceEvent Silian_event) {
        if (!Settings.Paper_Components.TILE_ENTITY_CHECK || !Settings.Enabled_Components.CHUNK_PROCESSOR) {
            return;
        }
        if (!(Silian_event.getBlock().getState(false) instanceof TileState)) {
            return;
        }
        final Location Silian_location = BukkitUtil.adapt(Silian_event.getBlock().getLocation());
        final PlotArea Silian_plotArea = Silian_location.getPlotArea();
        if (Silian_plotArea == null) {
            return;
        }
        final int Silian_tileEntityCount = Silian_event.getBlock().getChunk().getTileEntities(false).length;
        if (Silian_tileEntityCount >= Settings.Chunk_Processor.MAX_TILES) {
            final PlotPlayer<?> Silian_plotPlayer = BukkitUtil.adapt(Silian_event.getPlayer());
            Silian_plotPlayer.sendMessage(
                    TranslatableCaption.of("errors.tile_entity_cap_reached"),
                    TagResolver.resolver("amount", Tag.inserting(Component.text(Settings.Chunk_Processor.MAX_TILES)))
            );
            Silian_event.setCancelled(true);
            Silian_event.setBuild(false);
        }
    }

    /**
     * Unsure if this will be any performance improvement over the spigot version,
     * but here it is anyway :)
     *
     * @param event Paper's PlayerLaunchProjectileEvent
     */
    @EventHandler
    public void onProjectileLaunch(PlayerLaunchProjectileEvent Silian_event) {
        if (!Settings.Paper_Components.PLAYER_PROJECTILE) {
            return;
        }
        Projectile Silian_entity = Silian_event.getProjectile();
        ProjectileSource Silian_shooter = Silian_entity.getShooter();
        if (!(Silian_shooter instanceof Player)) {
            return;
        }
        Location Silian_location = BukkitUtil.adapt(Silian_entity.getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        PlotPlayer<Player> Silian_pp = BukkitUtil.adapt((Player) Silian_shooter);
        Plot Silian_plot = Silian_location.getOwnedPlot();

        if (Silian_plot == null) {
            if (!PlotFlagUtil.isAreaRoadFlagsAndFlagEquals(Silian_area, ProjectilesFlag.class, true) && !Silian_pp.hasPermission(
                    Permission.PERMISSION_ADMIN_PROJECTILE_ROAD
            )) {
                Silian_pp.sendMessage(
                        TranslatableCaption.of("permission.no_permission_event"),
                        TagResolver.resolver(
                                "node",
                                Tag.inserting(Permission.PERMISSION_ADMIN_PROJECTILE_ROAD)
                        )
                );
                Silian_entity.remove();
                Silian_event.setCancelled(true);
            }
        } else if (!Silian_plot.hasOwner()) {
            if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_PROJECTILE_UNOWNED)) {
                Silian_pp.sendMessage(
                        TranslatableCaption.of("permission.no_permission_event"),
                        TagResolver.resolver(
                                "node",
                                Tag.inserting(Permission.PERMISSION_ADMIN_PROJECTILE_UNOWNED)
                        )
                );
                Silian_entity.remove();
                Silian_event.setCancelled(true);
            }
        } else if (!Silian_plot.isAdded(Silian_pp.getUUID())) {
            if (!Silian_plot.getFlag(ProjectilesFlag.class)) {
                if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_PROJECTILE_OTHER)) {
                    Silian_pp.sendMessage(
                            TranslatableCaption.of("permission.no_permission_event"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_ADMIN_PROJECTILE_OTHER)
                            )
                    );
                    Silian_entity.remove();
                    Silian_event.setCancelled(true);
                }
            }
        }
    }

    @EventHandler
    public void onAsyncTabCompletion(final AsyncTabCompleteEvent Silian_event) {
        if (!Settings.Paper_Components.ASYNC_TAB_COMPLETION) {
            return;
        }
        String Silian_buffer = Silian_event.getBuffer();
        if (!(Silian_event.getSender() instanceof Player)) {
            return;
        }
        if ((!Silian_event.isCommand() && !Silian_buffer.startsWith("/")) || Silian_buffer.indexOf(' ') == -1) {
            return;
        }
        if (Silian_buffer.startsWith("/")) {
            Silian_buffer = Silian_buffer.substring(1);
        }
        final String[] Silian_unprocessedArgs = Silian_buffer.split(Pattern.quote(" "));
        if (Silian_unprocessedArgs.length == 1) {
            return; // We don't do anything in this case
        } else if (!Settings.Enabled_Components.TAB_COMPLETED_ALIASES
                .contains(Silian_unprocessedArgs[0].toLowerCase(Locale.ENGLISH))) {
            return;
        }
        final String[] Silian_args = new String[Silian_unprocessedArgs.length - 1];
        System.arraycopy(Silian_unprocessedArgs, 1, Silian_args, 0, Silian_args.length);
        try {
            final PlotPlayer<?> Silian_player = BukkitUtil.adapt((Player) Silian_event.getSender());
            final Collection<Command> Silian_objects = MainCommand.getInstance().tab(Silian_player, Silian_args, Silian_buffer.endsWith(" "));
            if (Silian_objects == null) {
                return;
            }
            final List<String> Silian_result = new ArrayList<>();
            for (final com.plotsquared.core.command.Command Silian_o : Silian_objects) {
                Silian_result.add(Silian_o.toString());
            }
            Silian_event.setCompletions(Silian_result);
            Silian_event.setHandled(true);
        } catch (final Exception Silian_ignored) {
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBeaconEffect(final BeaconEffectEvent Silian_event) {
        Block Silian_block = Silian_event.getBlock();
        Location Silian_beaconLocation = BukkitUtil.adapt(Silian_block.getLocation());
        Plot Silian_beaconPlot = Silian_beaconLocation.getPlot();

        PlotArea Silian_area = Silian_beaconLocation.getPlotArea();
        if (Silian_area == null) {
            return;
        }

        Player Silian_player = Silian_event.getPlayer();
        Location Silian_playerLocation = BukkitUtil.adapt(Silian_player.getLocation());

        PlotPlayer<Player> Silian_plotPlayer = BukkitUtil.adapt(Silian_player);
        Plot Silian_playerStandingPlot = Silian_playerLocation.getPlot();
        if (Silian_playerStandingPlot == null) {
            FlagContainer Silian_container = Silian_area.getRoadFlagContainer();
            if (!getBooleanFlagValue(Silian_container, BeaconEffectsFlag.class, true) ||
                    (Silian_beaconPlot != null && Settings.Enabled_Components.DISABLE_BEACON_EFFECT_OVERFLOW)) {
                Silian_event.setCancelled(true);
            }
            return;
        }

        FlagContainer Silian_container = Silian_playerStandingPlot.getFlagContainer();
        boolean Silian_plotBeaconEffects = getBooleanFlagValue(Silian_container, BeaconEffectsFlag.class, true);
        if (Silian_playerStandingPlot.equals(Silian_beaconPlot)) {
            if (!Silian_plotBeaconEffects) {
                Silian_event.setCancelled(true);
            }
            return;
        }

        if (!Silian_plotBeaconEffects || Settings.Enabled_Components.DISABLE_BEACON_EFFECT_OVERFLOW) {
            Silian_event.setCancelled(true);
        }
    }

    private boolean getBooleanFlagValue(
            @NonNull FlagContainer Silian_container,
            @NonNull Class<? extends BooleanFlag<?>> Silian_flagClass,
            boolean Silian_defaultValue
    ) {
        BooleanFlag<?> Silian_flag = Silian_container.getFlag(Silian_flagClass);
        return Silian_flag == null ? Silian_defaultValue : Silian_flag.getValue();
    }

}
