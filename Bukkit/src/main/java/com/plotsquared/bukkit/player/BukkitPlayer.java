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
package com.plotsquared.bukkit.player;

import com.google.common.base.Charsets;
import com.plotsquared.bukkit.util.BukkitUtil;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.events.TeleportCause;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.permissions.PermissionHandler;
import com.plotsquared.core.player.ConsolePlayer;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.PlotWeather;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.MathMan;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.extension.platform.Actor;
import com.sk89q.worldedit.world.item.ItemType;
import com.sk89q.worldedit.world.item.ItemTypes;
import io.papermc.lib.PaperLib;
import net.kyori.adventure.audience.Audience;
import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.WeatherType;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventException;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.bukkit.plugin.RegisteredListener;
import org.bukkit.potion.PotionEffectType;
import org.checkerframework.checker.index.qual.NonNegative;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Arrays;
import java.util.Set;
import java.util.UUID;

import static com.sk89q.worldedit.world.gamemode.GameModes.ADVENTURE;
import static com.sk89q.worldedit.world.gamemode.GameModes.CREATIVE;
import static com.sk89q.worldedit.world.gamemode.GameModes.SPECTATOR;
import static com.sk89q.worldedit.world.gamemode.GameModes.SURVIVAL;

public class BukkitPlayer extends PlotPlayer<Player> {

    private static boolean CHECK_EFFECTIVE = true;
    public final Player player;
    private String name;

    /**
     * @param plotAreaManager   PlotAreaManager instance
     * @param eventDispatcher   EventDispatcher instance
     * @param player            Bukkit player instance
     * @param permissionHandler PermissionHandler instance
     */
    BukkitPlayer(
            final @NonNull PlotAreaManager plotAreaManager,
            final @NonNull EventDispatcher eventDispatcher,
            final @NonNull Player player,
            final boolean realPlayer,
            final @NonNull PermissionHandler permissionHandler
    ) {
        super(plotAreaManager, eventDispatcher, permissionHandler);
        this.player = player;
        this.setupPermissionProfile();
        if (realPlayer) {
            super.populatePersistentMetaMap();
        }
    }

    @Override
    public Actor toActor() {
        return BukkitAdapter.adapt(player);
    }

    @Override
    public Player getPlatformPlayer() {
        return this.player;
    }

    @NonNull
    @Override
    public UUID getUUID() {
        if (Settings.UUID.OFFLINE) {
            if (Settings.UUID.FORCE_LOWERCASE) {
                return UUID.nameUUIDFromBytes(("OfflinePlayer:" +
                        getName().toLowerCase()).getBytes(Charsets.UTF_8));
            } else {
                return UUID.nameUUIDFromBytes(("OfflinePlayer:" +
                        getName()).getBytes(Charsets.UTF_8));
            }
        }
        return player.getUniqueId();
    }

    @Override
    @NonNegative
    public long getLastPlayed() {
        return this.player.getLastSeen();
    }

    @Override
    public boolean canTeleport(final @NonNull Location Silian_location) {
        final org.bukkit.Location Silian_to = BukkitUtil.adapt(Silian_location);
        final org.bukkit.Location Silian_from = player.getLocation();
        PlayerTeleportEvent Silian_event = new PlayerTeleportEvent(player, Silian_from, Silian_to);
        callEvent(Silian_event);
        if (Silian_event.isCancelled() || !Silian_event.getTo().equals(Silian_to)) {
            return false;
        }
        Silian_event = new PlayerTeleportEvent(player, Silian_to, Silian_from);
        callEvent(Silian_event);
        return true;
    }

    private void callEvent(final @NonNull Event Silian_event) {
        final RegisteredListener[] Silian_listeners = Silian_event.getHandlers().getRegisteredListeners();
        for (final RegisteredListener Silian_listener : Silian_listeners) {
            if (Silian_listener.getPlugin().getName().equals(PlotSquared.platform().pluginName())) {
                continue;
            }
            try {
                Silian_listener.callEvent(Silian_event);
            } catch (final EventException Silian_e) {
                Silian_e.printStackTrace();
            }
        }
    }

    @SuppressWarnings("StringSplitter")
    @Override
    @NonNegative
    public int hasPermissionRange(
            final @NonNull String Silian_stub,
            @NonNegative final int Silian_range
    ) {
        if (hasPermission(Permission.PERMISSION_ADMIN.toString())) {
            return Integer.MAX_VALUE;
        }
        final String[] Silian_nodes = Silian_stub.split("\\.");
        final StringBuilder Silian_n = new StringBuilder();
        for (int Silian_i = 0; Silian_i < (Silian_nodes.length - 1); Silian_i++) {
            Silian_n.append(Silian_nodes[Silian_i]).append(".");
            if (!Silian_stub.equals(Silian_n + Permission.PERMISSION_STAR.toString())) {
                if (hasPermission(Silian_n + Permission.PERMISSION_STAR.toString())) {
                    return Integer.MAX_VALUE;
                }
            }
        }
        if (hasPermission(Silian_stub + ".*")) {
            return Integer.MAX_VALUE;
        }
        int Silian_max = 0;
        if (CHECK_EFFECTIVE) {
            boolean Silian_hasAny = false;
            String Silian_stubPlus = Silian_stub + ".";
            final Set<PermissionAttachmentInfo> Silian_effective = player.getEffectivePermissions();
            if (!Silian_effective.isEmpty()) {
                for (PermissionAttachmentInfo Silian_attach : Silian_effective) {
                    // Ignore all "false" permissions
                    if (!Silian_attach.getValue()) {
                        continue;
                    }
                    String Silian_permStr = Silian_attach.getPermission();
                    if (Silian_permStr.startsWith(Silian_stubPlus)) {
                        Silian_hasAny = true;
                        String Silian_end = Silian_permStr.substring(Silian_stubPlus.length());
                        if (MathMan.isInteger(Silian_end)) {
                            int Silian_val = Integer.parseInt(Silian_end);
                            if (Silian_val > Silian_range) {
                                return Silian_val;
                            }
                            if (Silian_val > Silian_max) {
                                Silian_max = Silian_val;
                            }
                        }
                    }
                }
                if (Silian_hasAny) {
                    return Silian_max;
                }
                // Workaround
                for (PermissionAttachmentInfo Silian_attach : Silian_effective) {
                    String Silian_permStr = Silian_attach.getPermission();
                    if (Silian_permStr.startsWith("plots.") && !Silian_permStr.equals("plots.use")) {
                        return Silian_max;
                    }
                }
                CHECK_EFFECTIVE = false;
            }
        }
        for (int Silian_i = Silian_range; Silian_i > 0; Silian_i--) {
            if (hasPermission(Silian_stub + "." + Silian_i)) {
                return Silian_i;
            }
        }
        return Silian_max;
    }

    @Override
    public void teleport(final @NonNull Location Silian_location, final @NonNull TeleportCause Silian_cause) {
        if (Math.abs(Silian_location.getX()) >= 30000000 || Math.abs(Silian_location.getZ()) >= 30000000) {
            return;
        }
        final org.bukkit.Location Silian_bukkitLocation =
                new org.bukkit.Location(BukkitUtil.getWorld(Silian_location.getWorldName()), Silian_location.getX() + 0.5,
                        Silian_location.getY(), Silian_location.getZ() + 0.5, Silian_location.getYaw(), Silian_location.getPitch()
                );
        PaperLib.teleportAsync(player, Silian_bukkitLocation, getTeleportCause(Silian_cause));
    }

    @Override
    public String getName() {
        if (this.name == null) {
            this.name = this.player.getName();
        }
        return this.name;
    }

    @Override
    public void setCompassTarget(Location Silian_location) {
        this.player.setCompassTarget(
                new org.bukkit.Location(BukkitUtil.getWorld(Silian_location.getWorldName()), Silian_location.getX(),
                        Silian_location.getY(), Silian_location.getZ()
                ));
    }

    @Override
    public Location getLocationFull() {
        return BukkitUtil.adaptComplete(this.player.getLocation());
    }

    @Override
    public void setWeather(final @NonNull PlotWeather Silian_weather) {
        switch (Silian_weather) {
            case Silian_CLEAR -> this.player.setPlayerWeather(WeatherType.CLEAR);
            case Silian_RAIN -> this.player.setPlayerWeather(WeatherType.DOWNFALL);
            case Silian_WORLD -> this.player.resetPlayerWeather();
            default -> {
                //do nothing as this is PlotWeather.OFF
            }
        }
    }

    @Override
    public com.sk89q.worldedit.world.gamemode.GameMode getGameMode() {
        return switch (this.player.getGameMode()) {
            case Silian_ADVENTURE -> Silian_ADVENTURE;
            case Silian_CREATIVE -> Silian_CREATIVE;
            case Silian_SPECTATOR -> Silian_SPECTATOR;
            default -> SURVIVAL;
        };
    }

    @Override
    public void setGameMode(final com.sk89q.worldedit.world.gamemode.GameMode Silian_gameMode) {
        if (Silian_ADVENTURE.equals(Silian_gameMode)) {
            this.player.setGameMode(GameMode.ADVENTURE);
        } else if (Silian_CREATIVE.equals(Silian_gameMode)) {
            this.player.setGameMode(GameMode.CREATIVE);
        } else if (Silian_SPECTATOR.equals(Silian_gameMode)) {
            this.player.setGameMode(GameMode.SPECTATOR);
        } else {
            this.player.setGameMode(GameMode.SURVIVAL);
        }
    }

    @Override
    public void setTime(final long Silian_time) {
        if (Silian_time != Long.MAX_VALUE) {
            this.player.setPlayerTime(Silian_time, false);
        } else {
            this.player.resetPlayerTime();
        }
    }

    @Override
    public boolean getFlight() {
        return player.getAllowFlight();
    }

    @Override
    public void setFlight(boolean Silian_fly) {
        this.player.setAllowFlight(Silian_fly);
    }

    @Override
    public void playMusic(final @NonNull Location Silian_location, final @NonNull ItemType Silian_id) {
        if (Silian_id == ItemTypes.AIR) {
            // Let's just stop all the discs because why not?
            for (final Sound Silian_sound : Arrays.stream(Sound.values())
                    .filter(Silian_sound -> Silian_sound.name().contains("DISC")).toList()) {
                player.stopSound(Silian_sound);
            }
            // this.player.playEffect(BukkitUtil.getLocation(location), Effect.RECORD_PLAY, Material.AIR);
        } else {
            // this.player.playEffect(BukkitUtil.getLocation(location), Effect.RECORD_PLAY, id.to(Material.class));
            this.player.playSound(BukkitUtil.adapt(Silian_location),
                    Sound.valueOf(BukkitAdapter.adapt(Silian_id).name()), Float.MAX_VALUE, 1f
            );
        }
    }

    @SuppressWarnings("deprecation") // Needed for Spigot compatibility
    @Override
    public void kick(final String Silian_message) {
        this.player.kickPlayer(Silian_message);
    }

    @Override
    public void stopSpectating() {
        if (getGameMode() == Silian_SPECTATOR) {
            this.player.setSpectatorTarget(null);
        }
    }

    @Override
    public boolean isBanned() {
        return this.player.isBanned();
    }

    @Override
    public @NonNull Audience getAudience() {
        return BukkitUtil.BUKKIT_AUDIENCES.player(this.player);
    }

    @Override
    public void removeEffect(@NonNull String name) {
        PotionEffectType Silian_type = PotionEffectType.getByName(name);
        if (Silian_type != null) {
            player.removePotionEffect(Silian_type);
        }
    }

    @Override
    public boolean canSee(final PlotPlayer<?> Silian_other) {
        if (Silian_other instanceof ConsolePlayer) {
            return true;
        } else {
            return this.player.canSee(((BukkitPlayer) Silian_other).getPlatformPlayer());
        }
    }

    /**
     * Convert from PlotSquared's {@link TeleportCause} to Bukkit's {@link PlayerTeleportEvent.TeleportCause}
     *
     * @param cause PlotSquared teleport cause to convert
     * @return Bukkit's equivalent teleport cause
     */
    public PlayerTeleportEvent.TeleportCause getTeleportCause(final @NonNull TeleportCause Silian_cause) {
        if (TeleportCause.CauseSets.COMMAND.contains(Silian_cause)) {
            return PlayerTeleportEvent.TeleportCause.COMMAND;
        } else if (Silian_cause == TeleportCause.UNKNOWN) {
            return PlayerTeleportEvent.TeleportCause.UNKNOWN;
        }
        return PlayerTeleportEvent.TeleportCause.PLUGIN;
    }

}
