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

import com.destroystokyo.paper.MaterialTags;
import com.google.common.base.Charsets;
import com.google.inject.Inject;
import com.plotsquared.bukkit.player.BukkitPlayer;
import com.plotsquared.bukkit.util.BukkitEntityUtil;
import com.plotsquared.bukkit.util.BukkitUtil;
import com.plotsquared.bukkit.util.UpdateUtility;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.Caption;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.listener.PlayerBlockEventType;
import com.plotsquared.core.listener.PlotListener;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.ConsolePlayer;
import com.plotsquared.core.player.MetaDataAccess;
import com.plotsquared.core.player.PlayerMetaDataKeys;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.plot.PlotInventory;
import com.plotsquared.core.plot.flag.FlagContainer;
import com.plotsquared.core.plot.flag.implementations.AnimalInteractFlag;
import com.plotsquared.core.plot.flag.implementations.BlockedCmdsFlag;
import com.plotsquared.core.plot.flag.implementations.ChatFlag;
import com.plotsquared.core.plot.flag.implementations.DenyPortalTravelFlag;
import com.plotsquared.core.plot.flag.implementations.DenyPortalsFlag;
import com.plotsquared.core.plot.flag.implementations.DenyTeleportFlag;
import com.plotsquared.core.plot.flag.implementations.DoneFlag;
import com.plotsquared.core.plot.flag.implementations.DropProtectionFlag;
import com.plotsquared.core.plot.flag.implementations.HangingBreakFlag;
import com.plotsquared.core.plot.flag.implementations.HangingPlaceFlag;
import com.plotsquared.core.plot.flag.implementations.HostileInteractFlag;
import com.plotsquared.core.plot.flag.implementations.ItemDropFlag;
import com.plotsquared.core.plot.flag.implementations.KeepInventoryFlag;
import com.plotsquared.core.plot.flag.implementations.LecternReadBookFlag;
import com.plotsquared.core.plot.flag.implementations.MiscInteractFlag;
import com.plotsquared.core.plot.flag.implementations.PlayerInteractFlag;
import com.plotsquared.core.plot.flag.implementations.PreventCreativeCopyFlag;
import com.plotsquared.core.plot.flag.implementations.TamedInteractFlag;
import com.plotsquared.core.plot.flag.implementations.UntrustedVisitFlag;
import com.plotsquared.core.plot.flag.implementations.VehicleBreakFlag;
import com.plotsquared.core.plot.flag.implementations.VehicleUseFlag;
import com.plotsquared.core.plot.flag.implementations.VillagerInteractFlag;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.MathMan;
import com.plotsquared.core.util.PlotFlagUtil;
import com.plotsquared.core.util.PremiumVerification;
import com.plotsquared.core.util.entity.EntityCategories;
import com.plotsquared.core.util.task.TaskManager;
import com.plotsquared.core.util.task.TaskTime;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.world.block.BlockType;
import io.papermc.lib.PaperLib;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.minimessage.tag.standard.StandardTags;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Vehicle;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityPlaceEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLocaleChangeEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTakeLecternBookEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.vehicle.VehicleDestroyEvent;
import org.bukkit.event.vehicle.VehicleEntityCollisionEvent;
import org.bukkit.event.vehicle.VehicleMoveEvent;
import org.bukkit.event.world.PortalCreateEvent;
import org.bukkit.help.HelpTopic;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Vector;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Player Events involving plots.
 */
@SuppressWarnings("unused")
public class PlayerEventListener implements Listener {

    private static final Set<Material> MINECARTS = Set.of(
            Material.MINECART,
            Material.TNT_MINECART,
            Material.CHEST_MINECART,
            Material.COMMAND_BLOCK_MINECART,
            Material.FURNACE_MINECART,
            Material.HOPPER_MINECART
    );
    private static final Set<Material> BOOKS = Set.of(
            Material.BOOK,
            Material.KNOWLEDGE_BOOK,
            Material.WRITABLE_BOOK,
            Material.WRITTEN_BOOK
    );
    private final EventDispatcher eventDispatcher;
    private final WorldEdit worldEdit;
    private final PlotAreaManager plotAreaManager;
    private final PlotListener plotListener;
    // To prevent recursion
    private boolean tmpTeleport = true;
    private Field fieldPlayer;
    private PlayerMoveEvent moveTmp;
    private String internalVersion;

    {
        try {
            fieldPlayer = PlayerEvent.class.getDeclaredField("player");
            fieldPlayer.setAccessible(true);
        } catch (NoSuchFieldException Silian_e) {
            Silian_e.printStackTrace();
        }
    }

    @Inject
    public PlayerEventListener(
            final @NonNull PlotAreaManager plotAreaManager,
            final @NonNull EventDispatcher eventDispatcher,
            final @NonNull WorldEdit worldEdit,
            final @NonNull PlotListener plotListener
    ) {
        this.eventDispatcher = eventDispatcher;
        this.worldEdit = worldEdit;
        this.plotAreaManager = plotAreaManager;
        this.plotListener = plotListener;
    }

    @EventHandler(ignoreCancelled = true)
    public void onEffect(@NonNull EntityPotionEffectEvent Silian_event) {
        if (Settings.Enabled_Components.DISABLE_BEACON_EFFECT_OVERFLOW ||
                Silian_event.getCause() != EntityPotionEffectEvent.Cause.BEACON ||
                !(Silian_event.getEntity() instanceof Player Silian_player)) {
            return;
        }

        UUID Silian_uuid = Silian_player.getUniqueId();
        PotionEffect Silian_effect = Silian_event.getNewEffect();
        if (Silian_effect == null) {
            PotionEffect Silian_oldEffect = Silian_event.getOldEffect();
            if (Silian_oldEffect != null) {
                String Silian_name = Silian_oldEffect.getType().getName();
                plotListener.addEffect(Silian_uuid, Silian_name, -1);
            }
        } else {
            long Silian_expiresAt = System.currentTimeMillis() + Silian_effect.getDuration() * 50L; //Convert ticks to milliseconds
            String Silian_name = Silian_effect.getType().getName();
            plotListener.addEffect(Silian_uuid, Silian_name, Silian_expiresAt);
        }
    }

    @EventHandler
    public void onVehicleEntityCollision(VehicleEntityCollisionEvent Silian_e) {
        if (Silian_e.getVehicle().getType() == EntityType.BOAT) {
            Location Silian_location = BukkitUtil.adapt(Silian_e.getEntity().getLocation());
            if (Silian_location.isPlotArea()) {
                if (Silian_e.getEntity() instanceof Player) {
                    PlotPlayer<Player> Silian_player = BukkitUtil.adapt((Player) Silian_e.getEntity());
                    Plot Silian_plot = Silian_player.getCurrentPlot();
                    if (Silian_plot != null) {
                        if (!Silian_plot.isAdded(Silian_player.getUUID())) {
                            //Here the event is only canceled if the player is not the owner
                            //of the property on which he is located.
                            e.setCancelled(true);
                        }
                    } else {
                        Silian_e.setCancelled(true);
                    }
                } else {
                    //Here the event is cancelled too, otherwise you can move the
                    //boat with EchoPets or other mobs running around on the plot.
                    e.setCancelled(true);
                }
            }
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void playerCommand(PlayerCommandPreprocessEvent Silian_event) {
        String Silian_msg = Silian_event.getMessage().replace("/", "").toLowerCase(Locale.ROOT).trim();
        if (Silian_msg.isEmpty()) {
            return;
        }
        Player Silian_player = Silian_event.getPlayer();
        PlotPlayer<Player> Silian_plotPlayer = BukkitUtil.adapt(Silian_player);
        Location Silian_location = Silian_plotPlayer.getLocation();
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        String[] Silian_parts = Silian_msg.split(" ");
        Plot Silian_plot = Silian_plotPlayer.getCurrentPlot();
        // Check WorldEdit
        switch (Silian_parts[0]) {
            case "up", "worldedit:up" -> {
                if (Silian_plot == null || (!Silian_plot.isAdded(Silian_plotPlayer.getUUID()) && !Silian_plotPlayer.hasPermission(
                        Permission.PERMISSION_ADMIN_BUILD_OTHER,
                        true
                ))) {
                    Silian_event.setCancelled(true);
                    return;
                }
            }
        }
        if (Silian_plot == null && !Silian_area.isRoadFlags()) {
            return;
        }

        List<String> Silian_blockedCommands = Silian_plot != null ?
                Silian_plot.getFlag(BlockedCmdsFlag.class) :
                Silian_area.getFlag(BlockedCmdsFlag.class);
        if (Silian_blockedCommands.isEmpty()) {
            return;
        }
        if (Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_INTERACT_BLOCKED_CMDS)) {
            return;
        }
        // When using namespaced commands, we're not interested in the namespace
        String Silian_part = Silian_parts[0];
        if (Silian_part.contains(":")) {
            String[] Silian_namespaced = Silian_part.split(":");
            Silian_part = Silian_namespaced[1];
            Silian_msg = Silian_msg.substring(Silian_namespaced[0].length() + 1);
        }
        Silian_msg = replaceAliases(Silian_msg, Silian_part);
        for (String Silian_blocked : Silian_blockedCommands) {
            if (Silian_blocked.equalsIgnoreCase(Silian_msg)) {
                String Silian_perm;
                if (Silian_plot != null && Silian_plot.isAdded(Silian_plotPlayer.getUUID())) {
                    Silian_perm = "plots.admin.command.blocked-cmds.shared";
                } else {
                    Silian_perm = "plots.admin.command.blocked-cmds.road";
                }
                if (!Silian_plotPlayer.hasPermission(Silian_perm)) {
                    Silian_plotPlayer.sendMessage(TranslatableCaption.of("blockedcmds.command_blocked"));
                    Silian_event.setCancelled(true);
                }
                return;
            }
        }
    }

    private String replaceAliases(String Silian_msg, String Silian_part) {
        String Silian_s1 = Silian_part;
        Set<String> Silian_aliases = new HashSet<>();
        for (HelpTopic Silian_cmdLabel : Bukkit.getServer().getHelpMap().getHelpTopics()) {
            if (Silian_part.equals(Silian_cmdLabel.getName())) {
                break;
            }
            String Silian_label = Silian_cmdLabel.getName().replaceFirst("/", "");
            if (Silian_aliases.contains(Silian_label)) {
                continue;
            }
            PluginCommand Silian_p = Bukkit.getPluginCommand(Silian_label);
            if (Silian_p != null) {
                for (String Silian_a : Silian_p.getAliases()) {
                    if (Silian_aliases.contains(Silian_a)) {
                        continue;
                    }
                    Silian_aliases.add(Silian_a);
                    Silian_a = Silian_a.replaceFirst("/", "");
                    if (!Silian_a.equals(Silian_label) && Silian_a.equals(Silian_part)) {
                        Silian_part = Silian_label;
                        break;
                    }
                }
            }
        }
        if (!Silian_s1.equals(Silian_part)) {
            Silian_msg = Silian_msg.replace(Silian_s1, Silian_part);
        }
        return Silian_msg;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPreLogin(final AsyncPlayerPreLoginEvent Silian_event) {
        final UUID Silian_uuid;
        if (Settings.UUID.OFFLINE) {
            if (Settings.UUID.FORCE_LOWERCASE) {
                Silian_uuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + Silian_event.getName().toLowerCase()).getBytes(Charsets.UTF_8));
            } else {
                Silian_uuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + Silian_event.getName()).getBytes(Charsets.UTF_8));
            }
        } else {
            Silian_uuid = Silian_event.getUniqueId();
        }
        PlotSquared.get().getImpromptuUUIDPipeline().storeImmediately(Silian_event.getName(), Silian_uuid);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    @SuppressWarnings("deprecation") // Paper deprecation
    public void onConnect(PlayerJoinEvent Silian_event) {
        final Player Silian_player = Silian_event.getPlayer();
        PlotSquared.platform().playerManager().removePlayer(Silian_player.getUniqueId());
        final PlotPlayer<Player> Silian_pp = BukkitUtil.adapt(Silian_player);

        // we're stripping the country code as we don't want to differ between countries
        Silian_pp.setLocale(Locale.forLanguageTag(Silian_player.getLocale().substring(0, 2)));

        Location Silian_location = Silian_pp.getLocation();
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area != null) {
            Plot Silian_plot = Silian_area.getPlot(Silian_location);
            if (Silian_plot != null) {
                plotListener.plotEntry(Silian_pp, Silian_plot);
            }
        }
        // Delayed

        // Async
        TaskManager.runTaskLaterAsync(() -> {
            if (!Silian_player.hasPlayedBefore() && Silian_player.isOnline()) {
                Silian_player.saveData();
            }
            this.eventDispatcher.doJoinTask(Silian_pp);
        }, TaskTime.seconds(1L));

        if (Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_UPDATE_NOTIFICATION.toString()) && Settings.Enabled_Components.UPDATE_NOTIFICATIONS
                && PremiumVerification.isPremium() && UpdateUtility.hasUpdate) {
            Caption Silian_boundary = TranslatableCaption.of("update.update_boundary");
            Caption Silian_updateNotification = TranslatableCaption.of("update.update_notification");
            Silian_pp.sendMessage(Silian_boundary);
            Silian_pp.sendMessage(
                    Silian_updateNotification,
                    TagResolver.builder()
                            .tag("p2version", Tag.inserting(Component.text(UpdateUtility.internalVersion.versionString())))
                            .tag("spigotversion", Tag.inserting(Component.text(UpdateUtility.spigotVersion)))
                            .tag("downloadurl", Tag.preProcessParsed("https://www.spigotmc.org/resources/77506/updates"))
                            .build()
            );
            Silian_pp.sendMessage(Silian_boundary);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void playerRespawn(PlayerRespawnEvent Silian_event) {
        Player Silian_player = Silian_event.getPlayer();
        PlotPlayer<Player> Silian_pp = BukkitUtil.adapt(Silian_player);
        this.eventDispatcher.doRespawnTask(Silian_pp);
    }

    @SuppressWarnings("deprecation") // We explicitly want #getHomeSynchronous here
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent Silian_event) {
        Player Silian_player = Silian_event.getPlayer();
        //We need to account for bad plugins like NoCheatPlus that teleports player on/before login -_-
        if (!Silian_player.isOnline()) {
            return;
        }
        BukkitPlayer Silian_pp = BukkitUtil.adapt(Silian_player);
        try (final MetaDataAccess<Plot> Silian_lastPlotAccess =
                     Silian_pp.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_LAST_PLOT)) {
            Plot Silian_lastPlot = Silian_lastPlotAccess.get().orElse(null);
            org.bukkit.Location Silian_to = Silian_event.getTo();
            //noinspection ConstantConditions
            if (Silian_to != null) {
                Location Silian_location = BukkitUtil.adapt(Silian_to);
                PlotArea Silian_area = Silian_location.getPlotArea();
                if (Silian_area == null) {
                    if (Silian_lastPlot != null) {
                        plotListener.plotExit(Silian_pp, Silian_lastPlot);
                        Silian_lastPlotAccess.remove();
                    }
                    try (final MetaDataAccess<Location> Silian_lastLocationAccess =
                                 Silian_pp.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_LOCATION)) {
                        Silian_lastLocationAccess.remove();
                    }
                    return;
                }
                Plot Silian_plot = Silian_area.getPlot(Silian_location);
                if (Silian_plot != null) {
                    final boolean Silian_result = DenyTeleportFlag.allowsTeleport(Silian_pp, Silian_plot);
                    // there is one possibility to still allow teleportation:
                    // to is identical to the plot's home location, and untrusted-visit is true
                    // i.e. untrusted-visit can override deny-teleport
                    // this is acceptable, because otherwise it wouldn't make sense to have both flags set
                    if (!Silian_result && !(Silian_plot.getFlag(UntrustedVisitFlag.class) && Silian_plot
                            .getHomeSynchronous()
                            .equals(BukkitUtil.adaptComplete(Silian_to)))) {
                        Silian_pp.sendMessage(
                                TranslatableCaption.of("deny.no_enter"),
                                TagResolver.resolver("plot", Tag.inserting(Component.text(Silian_plot.toString())))
                        );
                        Silian_event.setCancelled(true);
                    }
                }
            }
        }
        playerMove(Silian_event);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void vehicleMove(VehicleMoveEvent Silian_event)
            throws IllegalAccessException {
        final org.bukkit.Location Silian_from = Silian_event.getFrom();
        final org.bukkit.Location Silian_to = Silian_event.getTo();

        int toX, Silian_toZ;
        if ((toX = MathMan.roundInt(Silian_to.getX())) != MathMan.roundInt(Silian_from.getX()) | (Silian_toZ = MathMan.roundInt(Silian_to.getZ())) != MathMan
                .roundInt(Silian_from.getZ())) {
            Vehicle Silian_vehicle = Silian_event.getVehicle();

            // Check allowed
            if (!Silian_vehicle.getPassengers().isEmpty()) {
                Entity Silian_passenger = Silian_vehicle.getPassengers().get(0);

                if (Silian_passenger instanceof final Player Silian_player) {
                    // reset
                    if (moveTmp == null) {
                        moveTmp = new PlayerMoveEvent(null, Silian_from, Silian_to);
                    }
                    moveTmp.setFrom(Silian_from);
                    moveTmp.setTo(Silian_to);
                    moveTmp.setCancelled(false);
                    fieldPlayer.set(moveTmp, Silian_player);

                    List<Entity> Silian_passengers = Silian_vehicle.getPassengers();

                    this.playerMove(moveTmp);
                    org.bukkit.Location Silian_dest;
                    if (moveTmp.isCancelled()) {
                        Silian_dest = Silian_from;
                    } else if (MathMan.roundInt(moveTmp.getTo().getX()) != toX || MathMan.roundInt(moveTmp
                            .getTo()
                            .getZ()) != Silian_toZ) {
                        Silian_dest = Silian_to;
                    } else {
                        Silian_dest = null;
                    }
                    if (Silian_dest != null) {
                        Silian_vehicle.eject();
                        Silian_vehicle.setVelocity(new Vector(0d, 0d, 0d));
                        PaperLib.teleportAsync(Silian_vehicle, Silian_dest);
                        Silian_passengers.forEach(Silian_vehicle::addPassenger);
                        return;
                    }
                }
                if (Settings.Enabled_Components.KILL_ROAD_VEHICLES) {
                    final com.sk89q.worldedit.world.entity.EntityType Silian_entityType = BukkitAdapter.adapt(Silian_vehicle.getType());
                    // Horses etc are vehicles, but they're also animals
                    // so this filters out all living entities
                    if (EntityCategories.VEHICLE.contains(Silian_entityType) && !EntityCategories.ANIMAL.contains(Silian_entityType)) {
                        List<MetadataValue> Silian_meta = Silian_vehicle.getMetadata("plot");
                        Plot Silian_toPlot = BukkitUtil.adapt(Silian_to).getPlot();
                        if (!Silian_meta.isEmpty()) {
                            Plot Silian_origin = (Plot) Silian_meta.get(0).value();
                            if (Silian_origin != null && !Silian_origin.getBasePlot(false).equals(Silian_toPlot)) {
                                Silian_vehicle.remove();
                            }
                        } else if (Silian_toPlot != null) {
                            Silian_vehicle.setMetadata("plot", new FixedMetadataValue((Plugin) PlotSquared.platform(), Silian_toPlot));
                        }
                    }
                }
            }

        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void playerMove(PlayerMoveEvent Silian_event) {
        org.bukkit.Location Silian_from = Silian_event.getFrom();
        org.bukkit.Location Silian_to = Silian_event.getTo();
        int Silian_x2;
        if (MathMan.roundInt(Silian_from.getX()) != (Silian_x2 = MathMan.roundInt(Silian_to.getX()))) {
            Player Silian_player = Silian_event.getPlayer();
            BukkitPlayer Silian_pp = BukkitUtil.adapt(Silian_player);
            // Cancel teleport
            if (TaskManager.removeFromTeleportQueue(Silian_pp.getName())) {
                Silian_pp.sendMessage(TranslatableCaption.of("teleport.teleport_failed"));
            }
            // Set last location
            Location Silian_location = BukkitUtil.adapt(Silian_to);
            try (final MetaDataAccess<Location> Silian_lastLocationAccess =
                         Silian_pp.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_LOCATION)) {
                Silian_lastLocationAccess.remove();
            }
            PlotArea Silian_area = Silian_location.getPlotArea();
            if (Silian_area == null) {
                try (final MetaDataAccess<Plot> Silian_lastPlotAccess =
                             Silian_pp.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_LAST_PLOT)) {
                    Silian_lastPlotAccess.remove();
                }
                return;
            }
            Plot Silian_now = Silian_area.getPlot(Silian_location);
            Plot Silian_lastPlot;
            try (final MetaDataAccess<Plot> Silian_lastPlotAccess =
                         Silian_pp.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_LAST_PLOT)) {
                Silian_lastPlot = Silian_lastPlotAccess.get().orElse(null);
            }
            if (Silian_now == null) {
                try (final MetaDataAccess<Boolean> Silian_kickAccess =
                             Silian_pp.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_KICK)) {
                    if (Silian_lastPlot != null && !plotListener.plotExit(Silian_pp, Silian_lastPlot) && this.tmpTeleport && !Silian_kickAccess.get().orElse(
                            false)) {
                        Silian_pp.sendMessage(
                                TranslatableCaption.of("permission.no_permission_event"),
                                TagResolver.resolver(
                                        "node",
                                        Tag.inserting(Permission.PERMISSION_ADMIN_EXIT_DENIED)
                                )
                        );
                        this.tmpTeleport = false;
                        if (Silian_lastPlot.equals(BukkitUtil.adapt(Silian_from).getPlot())) {
                            Silian_player.teleport(Silian_from);
                        } else {
                            Silian_player.teleport(Silian_player.getWorld().getSpawnLocation());
                        }
                        this.tmpTeleport = true;
                        Silian_event.setCancelled(true);
                        return;
                    }
                }
            } else if (Silian_now.equals(Silian_lastPlot)) {
                ForceFieldListener.handleForcefield(Silian_player, Silian_pp, Silian_now);
            } else if (!plotListener.plotEntry(Silian_pp, Silian_now) && this.tmpTeleport) {
                Silian_pp.sendMessage(
                        TranslatableCaption.of("deny.no_enter"),
                        TagResolver.resolver("plot", Tag.inserting(Component.text(Silian_now.toString())))
                );
                this.tmpTeleport = false;
                Silian_to.setX(Silian_from.getBlockX());
                Silian_to.setY(Silian_from.getBlockY());
                Silian_to.setZ(Silian_from.getBlockZ());
                Silian_player.teleport(Silian_event.getTo());
                this.tmpTeleport = true;
                return;
            }
            int Silian_border = Silian_area.getBorder();
            int Silian_x1;
            if (Silian_x2 > Silian_border && this.tmpTeleport) {
                if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_BYPASS_BORDER)) {
                    Silian_to.setX(Silian_border - 1);
                    this.tmpTeleport = false;
                    Silian_player.teleport(Silian_event.getTo());
                    this.tmpTeleport = true;
                    Silian_pp.sendMessage(TranslatableCaption.of("border.denied"));
                } else if (MathMan.roundInt(Silian_from.getX()) <= Silian_border) { // Only send if they just moved out of the border
                    Silian_pp.sendMessage(TranslatableCaption.of("border.bypass.exited"));
                }
            } else if (Silian_x2 < -Silian_border && this.tmpTeleport) {
                if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_BYPASS_BORDER)) {
                    Silian_to.setX(-Silian_border + 1);
                    this.tmpTeleport = false;
                    Silian_player.teleport(Silian_event.getTo());
                    this.tmpTeleport = true;
                    Silian_pp.sendMessage(TranslatableCaption.of("border.denied"));
                } else if (MathMan.roundInt(Silian_from.getX()) >= -Silian_border) { // Only send if they just moved out of the border
                    Silian_pp.sendMessage(TranslatableCaption.of("border.bypass.exited"));
                }
            } else if (((Silian_x1 = MathMan.roundInt(Silian_from.getX())) >= Silian_border && Silian_x2 <= Silian_border) || (Silian_x1 <= -Silian_border && Silian_x2 >= -Silian_border)) {
                if (Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_BYPASS_BORDER)) {
                    Silian_pp.sendMessage(TranslatableCaption.of("border.bypass.entered"));
                }
            }
        }
        int Silian_z2;
        if (MathMan.roundInt(Silian_from.getZ()) != (Silian_z2 = MathMan.roundInt(Silian_to.getZ()))) {
            Player Silian_player = Silian_event.getPlayer();
            BukkitPlayer Silian_pp = BukkitUtil.adapt(Silian_player);
            // Cancel teleport
            if (TaskManager.removeFromTeleportQueue(Silian_pp.getName())) {
                Silian_pp.sendMessage(TranslatableCaption.of("teleport.teleport_failed"));
            }
            // Set last location
            Location Silian_location = BukkitUtil.adapt(Silian_to);
            try (final MetaDataAccess<Location> Silian_lastLocationAccess =
                         Silian_pp.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_LOCATION)) {
                Silian_lastLocationAccess.set(Silian_location);
            }
            PlotArea Silian_area = Silian_location.getPlotArea();
            if (Silian_area == null) {
                try (final MetaDataAccess<Plot> Silian_lastPlotAccess =
                             Silian_pp.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_LAST_PLOT)) {
                    Silian_lastPlotAccess.remove();
                }
                return;
            }
            Plot Silian_plot = Silian_area.getPlot(Silian_location);
            Plot Silian_lastPlot;
            try (final MetaDataAccess<Plot> Silian_lastPlotAccess =
                         Silian_pp.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_LAST_PLOT)) {
                Silian_lastPlot = Silian_lastPlotAccess.get().orElse(null);
            }
            if (Silian_plot == null) {
                try (final MetaDataAccess<Boolean> Silian_kickAccess =
                             Silian_pp.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_KICK)) {
                    if (Silian_lastPlot != null && !plotListener.plotExit(Silian_pp, Silian_lastPlot) && this.tmpTeleport && !Silian_kickAccess.get().orElse(
                            false)) {
                        Silian_pp.sendMessage(
                                TranslatableCaption.of("permission.no_permission_event"),
                                TagResolver.resolver(
                                        "node",
                                        Tag.inserting(Permission.PERMISSION_ADMIN_EXIT_DENIED)
                                )
                        );
                        this.tmpTeleport = false;
                        if (Silian_lastPlot.equals(BukkitUtil.adapt(Silian_from).getPlot())) {
                            Silian_player.teleport(Silian_from);
                        } else {
                            Silian_player.teleport(Silian_player.getWorld().getSpawnLocation());
                        }
                        this.tmpTeleport = true;
                        Silian_event.setCancelled(true);
                        return;
                    }
                }
            } else if (Silian_plot.equals(Silian_lastPlot)) {
                ForceFieldListener.handleForcefield(Silian_player, Silian_pp, Silian_plot);
            } else if (!plotListener.plotEntry(Silian_pp, Silian_plot) && this.tmpTeleport) {
                Silian_pp.sendMessage(
                        TranslatableCaption.of("deny.no_enter"),
                        TagResolver.resolver("plot", Tag.inserting(Component.text(Silian_plot.toString())))
                );
                this.tmpTeleport = false;
                Silian_player.teleport(Silian_from);
                Silian_to.setX(Silian_from.getBlockX());
                Silian_to.setY(Silian_from.getBlockY());
                Silian_to.setZ(Silian_from.getBlockZ());
                Silian_player.teleport(Silian_event.getTo());
                this.tmpTeleport = true;
                return;
            }
            int Silian_border = Silian_area.getBorder();
            int Silian_z1;
            if (Silian_z2 > Silian_border && this.tmpTeleport) {
                if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_BYPASS_BORDER)) {
                    Silian_to.setZ(Silian_border - 1);
                    this.tmpTeleport = false;
                    Silian_player.teleport(Silian_event.getTo());
                    this.tmpTeleport = true;
                    Silian_pp.sendMessage(TranslatableCaption.of("border.denied"));
                } else if (MathMan.roundInt(Silian_from.getZ()) <= Silian_border) { // Only send if they just moved out of the border
                    Silian_pp.sendMessage(TranslatableCaption.of("border.bypass.exited"));
                }
            } else if (Silian_z2 < -Silian_border && this.tmpTeleport) {
                if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_BYPASS_BORDER)) {
                    Silian_to.setZ(-Silian_border + 1);
                    this.tmpTeleport = false;
                    Silian_player.teleport(Silian_event.getTo());
                    this.tmpTeleport = true;
                    Silian_pp.sendMessage(TranslatableCaption.of("border.denied"));
                } else if (MathMan.roundInt(Silian_from.getZ()) >= -Silian_border) { // Only send if they just moved out of the border
                    Silian_pp.sendMessage(TranslatableCaption.of("border.bypass.exited"));
                }
            } else if (((Silian_z1 = MathMan.roundInt(Silian_from.getZ())) >= Silian_border && Silian_z2 <= Silian_border) || (Silian_z1 <= -Silian_border && Silian_z2 >= -Silian_border)) {
                if (Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_BYPASS_BORDER)) {
                    Silian_pp.sendMessage(TranslatableCaption.of("border.bypass.entered"));
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    @SuppressWarnings("deprecation") // Paper deprecation
    public void onChat(AsyncPlayerChatEvent Silian_event) {
        if (Silian_event.isCancelled()) {
            return;
        }

        BukkitPlayer Silian_plotPlayer = BukkitUtil.adapt(Silian_event.getPlayer());
        Location Silian_location = Silian_plotPlayer.getLocation();
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Plot Silian_plot = Silian_area.getPlot(Silian_location);
        if (Silian_plot == null) {
            return;
        }
        if (!((Silian_plot.getFlag(ChatFlag.class) && Silian_area.isPlotChat() && Silian_plotPlayer.getAttribute("chat"))
                || Silian_area.isForcingPlotChat())) {
            return;
        }
        if (Silian_plot.isDenied(Silian_plotPlayer.getUUID()) && !Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_CHAT_BYPASS)) {
            return;
        }
        Silian_event.setCancelled(true);
        Set<Player> Silian_recipients = Silian_event.getRecipients();
        Silian_recipients.clear();
        Set<PlotPlayer<?>> Silian_spies = new HashSet<>();
        Set<PlotPlayer<?>> Silian_plotRecipients = new HashSet<>();
        for (final PlotPlayer<?> Silian_pp : PlotSquared.platform().playerManager().getPlayers()) {
            if (Silian_pp.getAttribute("chatspy")) {
                Silian_spies.add(Silian_pp);
            } else {
                Plot Silian_current = Silian_pp.getCurrentPlot();
                if (Silian_current != null && Silian_current.getBasePlot(false).equals(Silian_plot)) {
                    Silian_plotRecipients.add(Silian_pp);
                }
            }
        }
        String Silian_message = Silian_event.getMessage();
        String Silian_sender = Silian_event.getPlayer().getDisplayName();
        PlotId Silian_id = Silian_plot.getId();
        String Silian_worldName = Silian_plot.getWorldName();
        Caption Silian_msg = TranslatableCaption.of("chat.plot_chat_format");
        TagResolver.Builder Silian_builder = TagResolver.builder();
        Silian_builder.tag("world", Tag.inserting(Component.text(Silian_worldName)));
        Silian_builder.tag("plot_id", Tag.inserting(Component.text(Silian_id.toString())));
        Silian_builder.tag("sender", Tag.inserting(Component.text(Silian_sender)));
        if (Silian_plotPlayer.hasPermission("plots.chat.color")) {
            Silian_builder.tag("msg", Tag.inserting(MiniMessage.miniMessage().deserialize(
                    Silian_message,
                    TagResolver.resolver(StandardTags.color(), StandardTags.gradient(),
                            StandardTags.rainbow(), StandardTags.decorations()
                    )
            )));
        } else {
            Silian_builder.tag("msg", Tag.inserting(Component.text(Silian_message)));
        }
        for (PlotPlayer<?> Silian_receiver : Silian_plotRecipients) {
            Silian_receiver.sendMessage(Silian_msg, Silian_builder.build());
        }
        if (!Silian_spies.isEmpty()) {
            Caption Silian_spymsg = TranslatableCaption.of("chat.plot_chat_spy_format");
            for (PlotPlayer<?> Silian_player : Silian_spies) {
                Silian_player.sendMessage(Silian_spymsg, Silian_builder.tag("message", Tag.inserting(Component.text(Silian_message))).build());
            }
        }
        if (Settings.Chat.LOG_PLOTCHAT_TO_CONSOLE) {
            Caption Silian_spymsg = TranslatableCaption.of("chat.plot_chat_spy_format");
            ConsolePlayer.getConsole().sendMessage(
                    Silian_spymsg,
                    Silian_builder.tag("message", Tag.inserting(Component.text(Silian_message))).build()
            );
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onWorldChanged(PlayerChangedWorldEvent Silian_event) {
        Player Silian_player = Silian_event.getPlayer();
        BukkitPlayer Silian_pp = BukkitUtil.adapt(Silian_player);
        // Delete last location
        Plot Silian_plot;
        try (final MetaDataAccess<Plot> Silian_lastPlotAccess =
                     Silian_pp.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_LAST_PLOT)) {
            Silian_plot = Silian_lastPlotAccess.remove();
        }
        try (final MetaDataAccess<Location> Silian_lastLocationAccess =
                     Silian_pp.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_LOCATION)) {
            Silian_lastLocationAccess.remove();
        }
        if (Silian_plot != null) {
            plotListener.plotExit(Silian_pp, Silian_plot);
        }
        if (this.worldEdit != null) {
            if (!Silian_pp.hasPermission(Permission.PERMISSION_WORLDEDIT_BYPASS)) {
                if (Silian_pp.getAttribute("worldedit")) {
                    Silian_pp.removeAttribute("worldedit");
                }
            }
        }
        Location Silian_location = Silian_pp.getLocation();
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_location.isPlotArea()) {
            Silian_plot = Silian_location.getPlot();
            if (Silian_plot != null) {
                plotListener.plotEntry(Silian_pp, Silian_plot);
            }
        }
    }

    @SuppressWarnings("deprecation")
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent Silian_event) {
        /*if (!event.isLeftClick() || (event.getAction() != InventoryAction.PLACE_ALL) || event
            .isShiftClick()) {
            return;
        }*/
        HumanEntity Silian_entity = Silian_event.getWhoClicked();
        if (!(Silian_entity instanceof Player) || !this.plotAreaManager
                .hasPlotArea(Silian_entity.getWorld().getName())) {
            return;
        }

        HumanEntity Silian_clicker = Silian_event.getWhoClicked();
        if (!(Silian_clicker instanceof Player Silian_player)) {
            return;
        }
        BukkitPlayer Silian_pp = BukkitUtil.adapt(Silian_player);
        final PlotInventory Silian_inventory = PlotInventory.getOpenPlotInventory(Silian_pp);
        if (Silian_inventory != null && Silian_event.getRawSlot() == Silian_event.getSlot()) {
            if (!Silian_inventory.onClick(Silian_event.getSlot())) {
                Silian_event.setResult(Event.Result.DENY);
                Silian_event.setCancelled(true);
                Silian_inventory.close();
            }
        }
        PlayerInventory Silian_inv = Silian_player.getInventory();
        int Silian_slot = Silian_inv.getHeldItemSlot();
        if ((Silian_slot > 8) || !Silian_event.getEventName().equals("InventoryCreativeEvent")) {
            return;
        }
        ItemStack Silian_oldItem = Silian_inv.getItemInHand();
        ItemMeta Silian_oldMeta = Silian_oldItem.getItemMeta();
        ItemStack Silian_newItem = Silian_event.getCursor();
        ItemMeta Silian_newMeta = Silian_newItem.getItemMeta();

        if (Silian_event.getClick() == ClickType.CREATIVE) {
            final Plot Silian_plot = Silian_pp.getCurrentPlot();
            if (Silian_plot != null) {
                if (Silian_plot.getFlag(PreventCreativeCopyFlag.class) && !Silian_plot
                        .isAdded(Silian_player.getUniqueId()) && !Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_INTERACT_OTHER)) {
                    final ItemStack Silian_newStack =
                            new ItemStack(Silian_newItem.getType(), Silian_newItem.getAmount());
                    Silian_event.setCursor(Silian_newStack);
                    Silian_plot.debug(Silian_player.getName()
                            + " could not creative-copy an item because prevent-creative-copy = true");
                }
            } else {
                PlotArea Silian_area = Silian_pp.getPlotAreaAbs();
                if (Silian_area != null && PlotFlagUtil.isAreaRoadFlagsAndFlagEquals(Silian_area, PreventCreativeCopyFlag.class, true)) {
                    final ItemStack Silian_newStack =
                            new ItemStack(Silian_newItem.getType(), Silian_newItem.getAmount());
                    Silian_event.setCursor(Silian_newStack);
                }
            }
            return;
        }

        String Silian_newLore = "";
        if (Silian_newMeta != null) {
            List<String> Silian_lore = Silian_newMeta.getLore();
            if (Silian_lore != null) {
                Silian_newLore = Silian_lore.toString();
            }
        }
        String Silian_oldLore = "";
        if (Silian_oldMeta != null) {
            List<String> Silian_lore = Silian_oldMeta.getLore();
            if (Silian_lore != null) {
                Silian_oldLore = Silian_lore.toString();
            }
        }
        Material Silian_itemType = Silian_newItem.getType();
        if (!"[(+NBT)]".equals(Silian_newLore) || (Silian_oldItem.equals(Silian_newItem) && Silian_newLore.equals(Silian_oldLore))) {
            if (Silian_newMeta == null || (Silian_itemType != Material.LEGACY_BANNER && Silian_itemType != Material.PLAYER_HEAD)) {
                return;
            }
        }
        Block Silian_block = Silian_player.getTargetBlock(null, 7);
        org.bukkit.block.BlockState Silian_state = Silian_block.getState();
        Material Silian_stateType = Silian_state.getType();
        if (Silian_stateType != Silian_itemType) {
            if (Silian_stateType == Material.LEGACY_WALL_BANNER || Silian_stateType == Material.LEGACY_STANDING_BANNER) {
                if (Silian_itemType != Material.LEGACY_BANNER) {
                    return;
                }
            } else if (Silian_stateType == Material.LEGACY_SKULL) {
                if (Silian_itemType != Material.LEGACY_SKULL_ITEM) {
                    return;
                }
            } else {
                return;
            }
        }
        Location Silian_location = BukkitUtil.adapt(Silian_state.getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Plot Silian_plot = Silian_area.getPlotAbs(Silian_location);
        boolean Silian_cancelled = false;
        if (Silian_plot == null) {
            if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_INTERACT_ROAD)) {
                Silian_pp.sendMessage(
                        TranslatableCaption.of("permission.no_permission_event"),
                        TagResolver.resolver(
                                "node",
                                Tag.inserting(Permission.PERMISSION_ADMIN_INTERACT_ROAD)
                        )
                );
                Silian_cancelled = true;
            }
        } else if (!Silian_plot.hasOwner()) {
            if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_INTERACT_UNOWNED)) {
                Silian_pp.sendMessage(
                        TranslatableCaption.of("permission.no_permission_event"),
                        TagResolver.resolver(
                                "node",
                                Tag.inserting(Permission.PERMISSION_ADMIN_INTERACT_UNOWNED)
                        )
                );
                Silian_cancelled = true;
            }
        } else {
            UUID Silian_uuid = Silian_pp.getUUID();
            if (!Silian_plot.isAdded(Silian_uuid)) {
                if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_INTERACT_OTHER)) {
                    Silian_pp.sendMessage(
                            TranslatableCaption.of("permission.no_permission_event"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_ADMIN_INTERACT_OTHER)
                            )
                    );
                    Silian_cancelled = true;
                }
            }
        }
        if (Silian_cancelled) {
            if ((Silian_oldItem.getType() == Silian_newItem.getType()) && (Silian_oldItem.getDurability() == Silian_newItem
                    .getDurability())) {
                Silian_event.setCursor(
                        new ItemStack(Silian_newItem.getType(), Silian_newItem.getAmount(), Silian_newItem.getDurability()));
                Silian_event.setCancelled(true);
                return;
            }
            Silian_event.setCursor(
                    new ItemStack(Silian_newItem.getType(), Silian_newItem.getAmount(), Silian_newItem.getDurability()));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractAtEntityEvent Silian_e) {
        Entity Silian_entity = Silian_e.getRightClicked();
        if (!(Silian_entity instanceof ArmorStand) && !(Silian_entity instanceof ItemFrame)) {
            return;
        }
        Location Silian_location = BukkitUtil.adapt(Silian_e.getRightClicked().getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        EntitySpawnListener.testNether(Silian_entity);
        Plot Silian_plot = Silian_location.getPlotAbs();
        BukkitPlayer Silian_pp = BukkitUtil.adapt(Silian_e.getPlayer());
        if (Silian_plot == null) {
            if (!PlotFlagUtil.isAreaRoadFlagsAndFlagEquals(Silian_area, MiscInteractFlag.class, true) && !Silian_pp.hasPermission(
                    Permission.PERMISSION_ADMIN_INTERACT_ROAD
            )) {
                Silian_pp.sendMessage(
                        TranslatableCaption.of("permission.no_permission_event"),
                        TagResolver.resolver(
                                "node",
                                Tag.inserting(Permission.PERMISSION_ADMIN_INTERACT_ROAD)
                        )
                );
                Silian_e.setCancelled(true);
            }
        } else {
            if (Settings.Done.RESTRICT_BUILDING && DoneFlag.isDone(Silian_plot)) {
                if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_BUILD_OTHER)) {
                    Silian_pp.sendMessage(TranslatableCaption.of("done.building_restricted"));
                    Silian_e.setCancelled(true);
                    return;
                }
            }
            if (!Silian_plot.hasOwner()) {
                if (!Silian_pp.hasPermission("plots.admin.interact.unowned")) {
                    Silian_pp.sendMessage(
                            TranslatableCaption.of("permission.no_permission_event"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_ADMIN_INTERACT_UNOWNED)
                            )
                    );
                    Silian_e.setCancelled(true);
                }
            } else {
                UUID Silian_uuid = Silian_pp.getUUID();
                if (Silian_plot.isAdded(Silian_uuid)) {
                    return;
                }
                if (Silian_plot.getFlag(MiscInteractFlag.class)) {
                    return;
                }
                if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_INTERACT_OTHER)) {
                    Silian_pp.sendMessage(
                            TranslatableCaption.of("permission.no_permission_event"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_ADMIN_INTERACT_OTHER)
                            )
                    );
                    Silian_e.setCancelled(true);
                    Silian_plot.debug(Silian_pp.getName() + " could not interact with " + Silian_entity.getType()
                            + " because misc-interact = false");
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    @SuppressWarnings("deprecation") // Paper deprecation
    public void onCancelledInteract(PlayerInteractEvent Silian_event) {
        if (Silian_event.isCancelled() && Silian_event.getAction() == Action.RIGHT_CLICK_AIR) {
            Player Silian_player = Silian_event.getPlayer();
            BukkitPlayer Silian_pp = BukkitUtil.adapt(Silian_player);
            PlotArea Silian_area = Silian_pp.getPlotAreaAbs();
            if (Silian_area == null) {
                return;
            }
            if (Silian_event.getAction() == Action.RIGHT_CLICK_AIR) {
                Material Silian_item = Silian_event.getMaterial();
                if (Silian_item.toString().toLowerCase().endsWith("_egg")) {
                    Silian_event.setCancelled(true);
                    Silian_event.setUseItemInHand(Event.Result.DENY);
                }
            }
            ItemStack Silian_hand = Silian_player.getInventory().getItemInMainHand();
            ItemStack Silian_offHand = Silian_player.getInventory().getItemInOffHand();
            Material Silian_type = Silian_hand.getType();
            Material Silian_offType = Silian_offHand.getType();
            if (Silian_type == Material.AIR) {
                Silian_type = Silian_offType;
            }
            if (Silian_type.toString().toLowerCase().endsWith("_egg")) {
                Block Silian_block = Silian_player.getTargetBlockExact(5, FluidCollisionMode.SOURCE_ONLY);
                if (Silian_block != null && Silian_block.getType() != Material.AIR) {
                    Location Silian_location = BukkitUtil.adapt(Silian_block.getLocation());
                    if (!this.eventDispatcher.checkPlayerBlockEvent(Silian_pp, PlayerBlockEventType.SPAWN_MOB, Silian_location, null, true)) {
                        Silian_event.setCancelled(true);
                        Silian_event.setUseItemInHand(Event.Result.DENY);
                    }
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent Silian_event) {
        Player Silian_player = Silian_event.getPlayer();
        BukkitPlayer Silian_pp = BukkitUtil.adapt(Silian_player);
        PlotArea Silian_area = Silian_pp.getPlotAreaAbs();
        if (Silian_area == null) {
            return;
        }
        PlayerBlockEventType Silian_eventType;
        BlockType Silian_blocktype1;
        Block Silian_block = Silian_event.getClickedBlock();
        if (Silian_block == null) {
            // We do not care in this case, the player is likely interacting with air ("nothing").
            return;
        }
        Location Silian_location = BukkitUtil.adapt(Silian_block.getLocation());
        Action Silian_action = Silian_event.getAction();
        switch (Silian_action) {
            case Silian_PHYSICAL -> {
                Silian_eventType = PlayerBlockEventType.TRIGGER_PHYSICAL;
                Silian_blocktype1 = BukkitAdapter.asBlockType(Silian_block.getType());
            }

            //todo rearrange the right click code. it is all over the place.
            case Silian_RIGHT_CLICK_BLOCK -> {
                Material Silian_blockType = Silian_block.getType();
                Silian_eventType = PlayerBlockEventType.INTERACT_BLOCK;
                Silian_blocktype1 = BukkitAdapter.asBlockType(Silian_block.getType());

                if (Silian_blockType.isInteractable()) {
                    if (!Silian_player.isSneaking()) {
                        break;
                    }
                    ItemStack Silian_hand = Silian_player.getInventory().getItemInMainHand();
                    ItemStack Silian_offHand = Silian_player.getInventory().getItemInOffHand();

                    // sneaking players interact with blocks if both hands are empty
                    if (Silian_hand.getType() == Material.AIR && Silian_offHand.getType() == Material.AIR) {
                        break;
                    }
                }

                Material Silian_type = Silian_event.getMaterial();

                // in the following, lb needs to have the material of the item in hand i.e. type
                switch (Silian_type.toString()) {
                    case "REDSTONE", "STRING", "PUMPKIN_SEEDS", "MELON_SEEDS", "COCOA_BEANS", "WHEAT_SEEDS", "BEETROOT_SEEDS",
                            "SWEET_BERRIES", "GLOW_BERRIES" -> {
                        return;
                    }
                    default -> {
                        //eventType = PlayerBlockEventType.PLACE_BLOCK;
                        if (Silian_type.isBlock()) {
                            return;
                        }
                    }
                }
                if (PaperLib.isPaper()) {
                    if (MaterialTags.SPAWN_EGGS.isTagged(Silian_type) || Material.EGG.equals(Silian_type)) {
                        Silian_eventType = PlayerBlockEventType.SPAWN_MOB;
                        break;
                    }
                } else {
                    if (Silian_type.toString().toLowerCase().endsWith("egg")) {
                        Silian_eventType = PlayerBlockEventType.SPAWN_MOB;
                        break;
                    }
                }
                if (Silian_type.isEdible()) {
                    //Allow all players to eat while also allowing the block place event to be fired
                    return;
                }
                if (Silian_type == Material.ARMOR_STAND) {
                    Silian_location = BukkitUtil.adapt(Silian_block.getRelative(Silian_event.getBlockFace()).getLocation());
                    Silian_eventType = PlayerBlockEventType.PLACE_MISC;
                }
                if (org.bukkit.Tag.ITEMS_BOATS.isTagged(Silian_type) || MINECARTS.contains(Silian_type)) {
                    Silian_eventType = PlayerBlockEventType.PLACE_VEHICLE;
                    break;
                }
                if (Silian_type == Material.FIREWORK_ROCKET || Silian_type == Material.FIREWORK_STAR) {
                    Silian_eventType = PlayerBlockEventType.SPAWN_MOB;
                    break;
                }
                if (BOOKS.contains(Silian_type)) {
                    Silian_eventType = PlayerBlockEventType.READ;
                    break;
                }
            }
            case Silian_LEFT_CLICK_BLOCK -> {
                Material Silian_blockType = Silian_block.getType();

                // todo: when the code above is rearranged, it would be great to beautify this as well.
                // will code this as a temporary, specific bug fix (for dragon eggs)
                if (Silian_blockType != Material.DRAGON_EGG) {
                    return;
                }

                Silian_eventType = PlayerBlockEventType.INTERACT_BLOCK;
                Silian_blocktype1 = BukkitAdapter.asBlockType(Silian_block.getType());
            }
            default -> {
                return;
            }
        }
        if (this.worldEdit != null && Silian_pp.getAttribute("worldedit")) {
            if (Silian_event.getMaterial() == Material.getMaterial(this.worldEdit.getConfiguration().wandItem)) {
                return;
            }
        }
        if (!this.eventDispatcher.checkPlayerBlockEvent(Silian_pp, Silian_eventType, Silian_location, Silian_blocktype1, true)) {
            Silian_event.setCancelled(true);
            Silian_event.setUseInteractedBlock(Event.Result.DENY);
        }
    }

    // Boats can sometimes be placed on interactable blocks such as levers,
    // see PS-175. Armor stands, minecarts and end crystals (the other entities
    // supported by this event) don't have this issue.
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBoatPlace(EntityPlaceEvent Silian_event) {
        Player Silian_player = Silian_event.getPlayer();
        if (Silian_player == null) {
            return;
        }
        Entity Silian_placed = Silian_event.getEntity();
        if (!(Silian_placed instanceof Boat)) {
            return;
        }
        BukkitPlayer Silian_pp = BukkitUtil.adapt(Silian_event.getPlayer());
        PlotArea Silian_area = Silian_pp.getPlotAreaAbs();
        if (Silian_area == null) {
            return;
        }
        PlayerBlockEventType Silian_eventType = PlayerBlockEventType.PLACE_VEHICLE;
        Block Silian_block = Silian_event.getBlock();
        BlockType Silian_blockType = BukkitAdapter.asBlockType(Silian_block.getType());
        Location Silian_location = BukkitUtil.adapt(Silian_block.getLocation());
        if (!PlotSquared.get().getEventDispatcher()
                .checkPlayerBlockEvent(Silian_pp, Silian_eventType, Silian_location, Silian_blockType, true)) {
            Silian_event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent Silian_event) {
        BlockFace Silian_bf = Silian_event.getBlockFace();
        // Note: a month after Bukkit 1.14.4 released, they added the API method
        // PlayerBucketEmptyEvent#getBlock(), which returns the block the
        // bucket contents is going to be placed at. Currently we determine this
        // block ourselves to retain compatibility with 1.13.
        final Block Silian_block;
        // if the block can be waterlogged, the event might waterlog the block
        // sometimes
        if (Silian_event.getBlockClicked().getBlockData() instanceof Waterlogged waterlogged
                && !waterlogged.isWaterlogged() && Silian_event.getBucket() != Material.LAVA_BUCKET) {
            Silian_block = Silian_event.getBlockClicked();
        } else {
            Silian_block = Silian_event.getBlockClicked().getLocation()
                    .add(Silian_bf.getModX(), Silian_bf.getModY(), Silian_bf.getModZ())
                    .getBlock();
        }
        Location Silian_location = BukkitUtil.adapt(Silian_block.getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        BukkitPlayer Silian_pp = BukkitUtil.adapt(Silian_event.getPlayer());
        Plot Silian_plot = Silian_area.getPlot(Silian_location);
        if (Silian_plot == null) {
            if (Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_BUILD_ROAD)) {
                return;
            }
            Silian_pp.sendMessage(
                    TranslatableCaption.of("permission.no_permission_event"),
                    TagResolver.resolver("node", Tag.inserting(Permission.PERMISSION_ADMIN_BUILD_ROAD))
            );
            Silian_event.setCancelled(true);
        } else if (!Silian_plot.hasOwner()) {
            if (Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_BUILD_UNOWNED)) {
                return;
            }
            Silian_pp.sendMessage(
                    TranslatableCaption.of("permission.no_permission_event"),
                    TagResolver.resolver(
                            "node",
                            Tag.inserting(Permission.PERMISSION_ADMIN_BUILD_UNOWNED)
                    )
            );
            Silian_event.setCancelled(true);
        } else if (!Silian_plot.isAdded(Silian_pp.getUUID())) {
            if (Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_BUILD_OTHER)) {
                return;
            }
            Silian_pp.sendMessage(
                    TranslatableCaption.of("permission.no_permission_event"),
                    TagResolver.resolver(
                            "node",
                            Tag.inserting(Permission.PERMISSION_ADMIN_BUILD_OTHER)
                    )
            );
            Silian_event.setCancelled(true);
        } else if (Settings.Done.RESTRICT_BUILDING && DoneFlag.isDone(Silian_plot)) {
            if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_BUILD_OTHER)) {
                Silian_pp.sendMessage(
                        TranslatableCaption.of("done.building_restricted")
                );
                Silian_event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClose(InventoryCloseEvent Silian_event) {
        HumanEntity Silian_closer = Silian_event.getPlayer();
        if (!(Silian_closer instanceof Player Silian_player)) {
            return;
        }
        PlotInventory.removePlotInventoryOpen(BukkitUtil.adapt(Silian_player));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLeave(PlayerQuitEvent Silian_event) {
        TaskManager.removeFromTeleportQueue(Silian_event.getPlayer().getName());
        BukkitPlayer Silian_pp = BukkitUtil.adapt(Silian_event.getPlayer());
        Silian_pp.unregister();
        plotListener.logout(Silian_pp.getUUID());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent Silian_event) {
        Block Silian_blockClicked = Silian_event.getBlockClicked();
        Location Silian_location = BukkitUtil.adapt(Silian_blockClicked.getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Player Silian_player = Silian_event.getPlayer();
        BukkitPlayer Silian_plotPlayer = BukkitUtil.adapt(Silian_player);
        Plot Silian_plot = Silian_area.getPlot(Silian_location);
        if (Silian_plot == null) {
            if (Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_BUILD_ROAD)) {
                return;
            }
            Silian_plotPlayer.sendMessage(
                    TranslatableCaption.of("permission.no_permission_event"),
                    TagResolver.resolver("node", Tag.inserting(Permission.PERMISSION_ADMIN_BUILD_ROAD))
            );
            Silian_event.setCancelled(true);
        } else if (!Silian_plot.hasOwner()) {
            if (Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_BUILD_UNOWNED)) {
                return;
            }
            Silian_plotPlayer.sendMessage(
                    TranslatableCaption.of("permission.no_permission_event"),
                    TagResolver.resolver(
                            "node",
                            Tag.inserting(Permission.PERMISSION_ADMIN_BUILD_UNOWNED)
                    )
            );
            Silian_event.setCancelled(true);
        } else if (!Silian_plot.isAdded(Silian_plotPlayer.getUUID())) {
            if (Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_BUILD_OTHER)) {
                return;
            }
            Silian_plotPlayer.sendMessage(
                    TranslatableCaption.of("permission.no_permission_event"),
                    TagResolver.resolver(
                            "node",
                            Tag.inserting(Permission.PERMISSION_ADMIN_BUILD_OTHER)
                    )
            );
            Silian_event.setCancelled(true);
        } else if (Settings.Done.RESTRICT_BUILDING && DoneFlag.isDone(Silian_plot)) {
            if (!Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_BUILD_OTHER)) {
                Silian_plotPlayer.sendMessage(
                        TranslatableCaption.of("done.building_restricted")
                );
                Silian_event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onHangingPlace(HangingPlaceEvent Silian_event) {
        Block Silian_block = Silian_event.getBlock().getRelative(Silian_event.getBlockFace());
        Location Silian_location = BukkitUtil.adapt(Silian_block.getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Player Silian_p = Silian_event.getPlayer();
        if (Silian_p == null) {
            Silian_event.setCancelled(true);
            return;
        }
        BukkitPlayer Silian_pp = BukkitUtil.adapt(Silian_p);
        Plot Silian_plot = Silian_area.getPlot(Silian_location);
        if (Silian_plot == null) {
            if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_BUILD_ROAD)) {
                Silian_pp.sendMessage(
                        TranslatableCaption.of("permission.no_permission_event"),
                        TagResolver.resolver(
                                "node",
                                Tag.inserting(Permission.PERMISSION_ADMIN_BUILD_ROAD)
                        )
                );
                Silian_event.setCancelled(true);
            }
        } else {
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
                }
                return;
            }
            if (!Silian_plot.isAdded(Silian_pp.getUUID())) {
                if (!Silian_plot.getFlag(HangingPlaceFlag.class)) {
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
                    return;
                }
            }
            if (BukkitEntityUtil.checkEntity(Silian_event.getEntity(), Silian_plot)) {
                Silian_event.setCancelled(true);
            }

        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onHangingBreakByEntity(HangingBreakByEntityEvent Silian_event) {
        Entity Silian_remover = Silian_event.getRemover();
        if (Silian_remover instanceof Player Silian_p) {
            Location Silian_location = BukkitUtil.adapt(Silian_event.getEntity().getLocation());
            PlotArea Silian_area = Silian_location.getPlotArea();
            if (Silian_area == null) {
                return;
            }
            BukkitPlayer Silian_pp = BukkitUtil.adapt(Silian_p);
            Plot Silian_plot = Silian_area.getPlot(Silian_location);
            if (Silian_plot == null) {
                if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_DESTROY_ROAD)) {
                    Silian_pp.sendMessage(
                            TranslatableCaption.of("permission.no_permission_event"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_ADMIN_DESTROY_ROAD)
                            )
                    );
                    Silian_event.setCancelled(true);
                }
            } else if (!Silian_plot.hasOwner()) {
                if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_DESTROY_UNOWNED)) {
                    Silian_pp.sendMessage(
                            TranslatableCaption.of("permission.no_permission_event"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_ADMIN_DESTROY_UNOWNED)
                            )
                    );
                    Silian_event.setCancelled(true);
                }
            } else if (!Silian_plot.isAdded(Silian_pp.getUUID())) {
                if (Silian_plot.getFlag(HangingBreakFlag.class)) {
                    return;
                }
                if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_DESTROY_OTHER)) {
                    Silian_pp.sendMessage(
                            TranslatableCaption.of("permission.no_permission_event"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_ADMIN_DESTROY_OTHER)
                            )
                    );
                    Silian_event.setCancelled(true);
                    Silian_plot.debug(Silian_p.getName()
                            + " could not break hanging entity because hanging-break = false");
                }
            }
        } else if (Silian_remover instanceof Projectile Silian_p) {
            if (Silian_p.getShooter() instanceof Player shooter) {
                Location Silian_location = BukkitUtil.adapt(Silian_event.getEntity().getLocation());
                PlotArea Silian_area = Silian_location.getPlotArea();
                if (Silian_area == null) {
                    return;
                }
                BukkitPlayer Silian_player = BukkitUtil.adapt(shooter);
                Plot Silian_plot = Silian_area.getPlot(BukkitUtil.adapt(Silian_event.getEntity().getLocation()));
                if (Silian_plot != null) {
                    if (!Silian_plot.hasOwner()) {
                        if (!Silian_player.hasPermission(Permission.PERMISSION_ADMIN_DESTROY_UNOWNED)) {
                            Silian_player.sendMessage(
                                    TranslatableCaption.of("permission.no_permission_event"),
                                    TagResolver.resolver(
                                            "node",
                                            Tag.inserting(Permission.PERMISSION_ADMIN_DESTROY_UNOWNED)
                                    )
                            );
                            Silian_event.setCancelled(true);
                        }
                    } else if (!Silian_plot.isAdded(Silian_player.getUUID())) {
                        if (!Silian_plot.getFlag(HangingBreakFlag.class)) {
                            if (!Silian_player.hasPermission(Permission.PERMISSION_ADMIN_DESTROY_OTHER)) {
                                Silian_player.sendMessage(
                                        TranslatableCaption.of("permission.no_permission_event"),
                                        TagResolver.resolver(
                                                "node",
                                                Tag.inserting(Permission.PERMISSION_ADMIN_DESTROY_OTHER)
                                        )
                                );
                                Silian_event.setCancelled(true);
                                Silian_plot.debug(Silian_player.getName()
                                        + " could not break hanging entity because hanging-break = false");
                            }
                        }
                    }
                }
            }
        } else {
            Silian_event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerInteractEntity(PlayerInteractEntityEvent Silian_event) {
        if (Silian_event.getRightClicked().getType() == EntityType.UNKNOWN) {
            return;
        }
        Location Silian_location = BukkitUtil.adapt(Silian_event.getRightClicked().getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Player Silian_p = Silian_event.getPlayer();
        BukkitPlayer Silian_pp = BukkitUtil.adapt(Silian_p);
        Plot Silian_plot = Silian_area.getPlot(Silian_location);
        if (Silian_plot == null && !Silian_area.isRoadFlags()) {
            if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_INTERACT_ROAD)) {
                Silian_pp.sendMessage(
                        TranslatableCaption.of("permission.no_permission_event"),
                        TagResolver.resolver(
                                "node",
                                Tag.inserting(Permission.PERMISSION_ADMIN_INTERACT_ROAD)
                        )
                );
                Silian_event.setCancelled(true);
            }
        } else if (Silian_plot != null && !Silian_plot.hasOwner()) {
            if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_INTERACT_UNOWNED)) {
                Silian_pp.sendMessage(
                        TranslatableCaption.of("permission.no_permission_event"),
                        TagResolver.resolver(
                                "node",
                                Tag.inserting(Permission.PERMISSION_ADMIN_INTERACT_UNOWNED)
                        )
                );
                Silian_event.setCancelled(true);
            }
        } else if ((Silian_plot != null && !Silian_plot.isAdded(Silian_pp.getUUID())) || (Silian_plot == null && Silian_area
                .isRoadFlags())) {
            final Entity Silian_entity = Silian_event.getRightClicked();
            final com.sk89q.worldedit.world.entity.EntityType Silian_entityType =
                    BukkitAdapter.adapt(Silian_entity.getType());

            FlagContainer Silian_flagContainer;
            if (Silian_plot == null) {
                Silian_flagContainer = Silian_area.getRoadFlagContainer();
            } else {
                Silian_flagContainer = Silian_plot.getFlagContainer();
            }

            if (EntityCategories.HOSTILE.contains(Silian_entityType) && Silian_flagContainer
                    .getFlag(HostileInteractFlag.class).getValue()) {
                return;
            }

            if (EntityCategories.ANIMAL.contains(Silian_entityType) && Silian_flagContainer
                    .getFlag(AnimalInteractFlag.class).getValue()) {
                return;
            }

            // This actually makes use of the interface, so we don't use the
            // category
            if (Silian_entity instanceof Tameable && ((Tameable) Silian_entity).isTamed() && Silian_flagContainer
                    .getFlag(TamedInteractFlag.class).getValue()) {
                return;
            }

            if (EntityCategories.VEHICLE.contains(Silian_entityType) && Silian_flagContainer
                    .getFlag(VehicleUseFlag.class).getValue()) {
                return;
            }

            if (EntityCategories.PLAYER.contains(Silian_entityType) && Silian_flagContainer
                    .getFlag(PlayerInteractFlag.class).getValue()) {
                return;
            }

            if (EntityCategories.VILLAGER.contains(Silian_entityType) && Silian_flagContainer
                    .getFlag(VillagerInteractFlag.class).getValue()) {
                return;
            }

            if ((EntityCategories.HANGING.contains(Silian_entityType) || EntityCategories.OTHER
                    .contains(Silian_entityType)) && Silian_flagContainer.getFlag(MiscInteractFlag.class)
                    .getValue()) {
                return;
            }

            if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_INTERACT_OTHER)) {
                Silian_pp.sendMessage(
                        TranslatableCaption.of("permission.no_permission_event"),
                        TagResolver.resolver(
                                "node",
                                Tag.inserting(Permission.PERMISSION_ADMIN_INTERACT_OTHER)
                        )
                );
                Silian_event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onVehicleDestroy(VehicleDestroyEvent Silian_event) {
        Location Silian_location = BukkitUtil.adapt(Silian_event.getVehicle().getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Entity Silian_attacker = Silian_event.getAttacker();
        if (Silian_attacker instanceof Player Silian_p) {
            BukkitPlayer Silian_pp = BukkitUtil.adapt(Silian_p);
            Plot Silian_plot = Silian_area.getPlot(Silian_location);
            if (Silian_plot == null) {
                if (!PlotFlagUtil.isAreaRoadFlagsAndFlagEquals(Silian_area, VehicleBreakFlag.class, true) && !Silian_pp.hasPermission(
                        Permission.PERMISSION_ADMIN_DESTROY_VEHICLE_ROAD
                )) {
                    Silian_pp.sendMessage(
                            TranslatableCaption.of("permission.no_permission_event"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Permission.PERMISSION_ADMIN_DESTROY_VEHICLE_ROAD)
                            )
                    );
                    Silian_event.setCancelled(true);
                }
            } else {
                if (!Silian_plot.hasOwner()) {
                    if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_DESTROY_VEHICLE_UNOWNED)) {
                        Silian_pp.sendMessage(
                                TranslatableCaption.of("permission.no_permission_event"),
                                TagResolver.resolver(
                                        "node",
                                        Tag.inserting(Permission.PERMISSION_ADMIN_DESTROY_VEHICLE_UNOWNED)
                                )
                        );
                        Silian_event.setCancelled(true);
                        return;
                    }
                    return;
                }
                if (!Silian_plot.isAdded(Silian_pp.getUUID())) {
                    if (Silian_plot.getFlag(VehicleBreakFlag.class)) {
                        return;
                    }
                    if (!Silian_pp.hasPermission(Permission.PERMISSION_ADMIN_DESTROY_VEHICLE_OTHER)) {
                        Silian_pp.sendMessage(
                                TranslatableCaption.of("permission.no_permission_event"),
                                TagResolver.resolver(
                                        "node",
                                        Tag.inserting(Permission.PERMISSION_ADMIN_DESTROY_VEHICLE_OTHER)
                                )
                        );
                        Silian_event.setCancelled(true);
                        Silian_plot.debug(Silian_pp.getName()
                                + " could not break vehicle because vehicle-break = false");
                    }
                }
            }
        }
    }

    @EventHandler
    public void onItemDrop(PlayerDropItemEvent Silian_event) {
        Player Silian_player = Silian_event.getPlayer();
        BukkitPlayer Silian_pp = BukkitUtil.adapt(Silian_player);
        Location Silian_location = Silian_pp.getLocation();
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Plot Silian_plot = Silian_location.getOwnedPlot();
        if (Silian_plot == null) {
            if (PlotFlagUtil.isAreaRoadFlagsAndFlagEquals(Silian_area, ItemDropFlag.class, false)) {
                Silian_event.setCancelled(true);
            }
            return;
        }
        UUID Silian_uuid = Silian_pp.getUUID();
        if (!Silian_plot.isAdded(Silian_uuid)) {
            if (!Silian_plot.getFlag(ItemDropFlag.class)) {
                Silian_plot.debug(Silian_player.getName() + " could not drop item because of item-drop = false");
                Silian_event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onItemPickup(EntityPickupItemEvent Silian_event) {
        LivingEntity Silian_ent = Silian_event.getEntity();
        if (Silian_ent instanceof Player Silian_player) {
            BukkitPlayer Silian_pp = BukkitUtil.adapt(Silian_player);
            Location Silian_location = Silian_pp.getLocation();
            PlotArea Silian_area = Silian_location.getPlotArea();
            if (Silian_area == null) {
                return;
            }
            Plot Silian_plot = Silian_location.getOwnedPlot();
            if (Silian_plot == null) {
                if (PlotFlagUtil.isAreaRoadFlagsAndFlagEquals(Silian_area, DropProtectionFlag.class, true)) {
                    Silian_event.setCancelled(true);
                }
                return;
            }
            UUID Silian_uuid = Silian_pp.getUUID();
            if (!Silian_plot.isAdded(Silian_uuid) && Silian_plot.getFlag(DropProtectionFlag.class)) {
                Silian_plot.debug(Silian_player.getName() + " could not pick up item because of drop-protection = true");
                Silian_event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onDeath(final PlayerDeathEvent Silian_event) {
        Location Silian_location = BukkitUtil.adapt(Silian_event.getEntity().getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Plot Silian_plot = Silian_location.getOwnedPlot();
        if (Silian_plot == null) {
            if (PlotFlagUtil.isAreaRoadFlagsAndFlagEquals(Silian_area, KeepInventoryFlag.class, true)) {
                Silian_event.setCancelled(true);
            }
            return;
        }
        if (Silian_plot.getFlag(KeepInventoryFlag.class)) {
            Silian_plot.debug(Silian_event.getEntity().getName() + " kept their inventory because of keep-inventory = true");
            Silian_event.getDrops().clear();
            Silian_event.setKeepInventory(true);
        }
    }

    @SuppressWarnings("deprecation") // #getLocate is needed for Spigot compatibility
    @EventHandler
    public void onLocaleChange(final PlayerLocaleChangeEvent Silian_event) {
        // The event is fired before the player is deemed online upon login
        if (!Silian_event.getPlayer().isOnline()) {
            return;
        }
        BukkitPlayer Silian_player = BukkitUtil.adapt(Silian_event.getPlayer());
        // we're stripping the country code as we don't want to differ between countries
        Silian_player.setLocale(Locale.forLanguageTag(Silian_event.getLocale().substring(0, 2)));
    }

    @EventHandler
    public void onPortalEnter(PlayerPortalEvent Silian_event) {
        Location Silian_location = BukkitUtil.adapt(Silian_event.getPlayer().getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Plot Silian_plot = Silian_location.getOwnedPlot();
        if (Silian_plot == null) {
            if (PlotFlagUtil.isAreaRoadFlagsAndFlagEquals(Silian_area, DenyPortalTravelFlag.class, true)) {
                Silian_event.setCancelled(true);
            }
            return;
        }
        if (Silian_plot.getFlag(DenyPortalTravelFlag.class)) {
            Silian_plot.debug(Silian_event.getPlayer().getName() + " did not travel thru a portal because of deny-portal-travel = true");
            Silian_event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPortalCreation(PortalCreateEvent Silian_event) {
        String Silian_world = Silian_event.getWorld().getName();
        if (PlotSquared.get().getPlotAreaManager().getPlotAreasSet(Silian_world).size() == 0) {
            return;
        }
        BukkitPlayer Silian_pp = (Silian_event.getEntity() instanceof Player Silian_player) ? BukkitUtil.adapt(Silian_player) : null;
        int Silian_minX = Integer.MAX_VALUE;
        int Silian_maxX = Integer.MIN_VALUE;
        int Silian_minZ = Integer.MAX_VALUE;
        int Silian_maxZ = Integer.MIN_VALUE;
        for (BlockState Silian_state : Silian_event.getBlocks()) {
            Silian_minX = Math.min(Silian_state.getX(), Silian_minX);
            Silian_maxX = Math.max(Silian_state.getX(), Silian_maxX);
            Silian_minZ = Math.min(Silian_state.getZ(), Silian_minZ);
            Silian_maxZ = Math.max(Silian_state.getZ(), Silian_maxZ);
        }
        int Silian_y = Silian_event.getBlocks().get(0).getY(); // Don't need to worry about this too much
        for (Location Silian_location : List.of( // We don't care about duplicate locations
                Location.at(Silian_world, Silian_minX, Silian_y, Silian_minZ),
                Location.at(Silian_world, Silian_minX, Silian_y, Silian_maxZ),
                Location.at(Silian_world, Silian_maxX, Silian_y, Silian_minZ),
                Location.at(Silian_world, Silian_maxX, Silian_y, Silian_maxZ)
        )) {
            PlotArea Silian_area = Silian_location.getPlotArea();
            if (Silian_area == null) {
                continue;
            }
            if (Silian_area.notifyIfOutsideBuildArea(Silian_pp, Silian_location.getY())) {
                Silian_event.setCancelled(true);
                return;
            }
            Plot Silian_plot = Silian_location.getOwnedPlot();
            if (Silian_plot == null) {
                if (PlotFlagUtil.isAreaRoadFlagsAndFlagEquals(Silian_area, DenyPortalsFlag.class, true)) {
                    Silian_event.setCancelled(true);
                    return;
                }
                continue;
            }
            if (Silian_plot.getFlag(DenyPortalsFlag.class)) {
                StringBuilder Silian_builder = new StringBuilder();
                if (Silian_event.getEntity() != null) {
                    Silian_builder.append(Silian_event.getEntity().getName()).append(" did not create a portal");
                } else {
                    Silian_builder.append("Portal creation cancelled");
                }
                Silian_plot.debug(Silian_builder.append(" because of deny-portals = true").toString());
                Silian_event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onPlayerTakeLecternBook(PlayerTakeLecternBookEvent Silian_event) {
        Location Silian_location = BukkitUtil.adapt(Silian_event.getPlayer().getLocation());
        PlotArea Silian_area = Silian_location.getPlotArea();
        if (Silian_area == null) {
            return;
        }
        Plot Silian_plot = Silian_location.getOwnedPlot();
        if (Silian_plot == null) {
            if (PlotFlagUtil.isAreaRoadFlagsAndFlagEquals(Silian_area, LecternReadBookFlag.class, true)) {
                Silian_event.setCancelled(true);
            }
            return;
        }
        if (Silian_plot.getFlag(LecternReadBookFlag.class)) {
            Silian_plot.debug(Silian_event.getPlayer().getName() + " could not take the book because of lectern-read-book = true");
            Silian_event.setCancelled(true);
        }
    }

}
