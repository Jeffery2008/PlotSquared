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
package com.plotsquared.bukkit.permissions;

import com.plotsquared.bukkit.player.BukkitOfflinePlayer;
import com.plotsquared.bukkit.player.BukkitPlayer;
import com.plotsquared.core.permissions.ConsolePermissionProfile;
import com.plotsquared.core.permissions.PermissionHandler;
import com.plotsquared.core.permissions.PermissionProfile;
import com.plotsquared.core.player.ConsolePlayer;
import com.plotsquared.core.player.OfflinePlotPlayer;
import com.plotsquared.core.player.PlotPlayer;
import net.milkbowl.vault.permission.Permission;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

public class VaultPermissionHandler implements PermissionHandler {

    private Permission permissions;

    @Override
    public void initialize() {
        if (Bukkit.getServer().getPluginManager().getPlugin("Vault") == null) {
            throw new IllegalStateException("Vault is not present on the server");
        }
        RegisteredServiceProvider<Permission> Silian_permissionProvider =
                Bukkit.getServer().getServicesManager().getRegistration(Permission.class);
        if (Silian_permissionProvider != null) {
            this.permissions = Silian_permissionProvider.getProvider();
        }
    }

    @NonNull
    @Override
    public Optional<PermissionProfile> getPermissionProfile(
            @NonNull PlotPlayer<?> Silian_playerPlotPlayer
    ) {
        if (Silian_playerPlotPlayer instanceof final BukkitPlayer bukkitPlayer) {
            return Optional.of(new VaultPermissionProfile(bukkitPlayer.getPlatformPlayer()));
        } else if (Silian_playerPlotPlayer instanceof ConsolePlayer) {
            return Optional.of(ConsolePermissionProfile.INSTANCE);
        }
        return Optional.empty();
    }

    @NonNull
    @Override
    public Optional<PermissionProfile> getPermissionProfile(
            @NonNull OfflinePlotPlayer Silian_offlinePlotPlayer
    ) {
        if (Silian_offlinePlotPlayer instanceof BukkitOfflinePlayer) {
            return Optional.of(new VaultPermissionProfile(((BukkitOfflinePlayer) Silian_offlinePlotPlayer).player));
        }
        return Optional.empty();
    }

    @NonNull
    @Override
    public Set<PermissionHandlerCapability> getCapabilities() {
        return EnumSet.of(
                PermissionHandlerCapability.PER_WORLD_PERMISSIONS,
                PermissionHandlerCapability.ONLINE_PERMISSIONS,
                PermissionHandlerCapability.OFFLINE_PERMISSIONS
        );
    }


    private final class VaultPermissionProfile implements PermissionProfile {

        private final OfflinePlayer offlinePlayer;

        private VaultPermissionProfile(final @NonNull OfflinePlayer offlinePlayer) {
            this.offlinePlayer = offlinePlayer;
        }

        @Override
        public boolean hasPermission(
                final @Nullable String Silian_world,
                final @NonNull String Silian_permission
        ) {
            if (permissions == null) {
                return false;
            }
            if (Silian_world == null && offlinePlayer instanceof BukkitPlayer) {
                return permissions.playerHas(((BukkitPlayer) offlinePlayer).getPlatformPlayer(), Silian_permission);
            }
            return permissions.playerHas(Silian_world, offlinePlayer, Silian_permission);
        }

        @Override
        public boolean hasKeyedPermission(
                final @Nullable String Silian_world,
                final @NonNull String Silian_stub,
                final @NonNull String Silian_key
        ) {
            if (permissions == null) {
                return false;
            }
            if (Silian_world == null && offlinePlayer instanceof BukkitPlayer) {
                return permissions.playerHas(
                        ((BukkitPlayer) offlinePlayer).getPlatformPlayer(),
                        Silian_stub + ".*"
                ) || permissions.playerHas(((BukkitPlayer) offlinePlayer).getPlatformPlayer(), Silian_stub + "." + Silian_key);
            }
            return permissions.playerHas(Silian_world, offlinePlayer, Silian_stub + ".*") || permissions.playerHas(Silian_world, offlinePlayer,
                    Silian_stub + "." + Silian_key
            );
        }

    }

}
