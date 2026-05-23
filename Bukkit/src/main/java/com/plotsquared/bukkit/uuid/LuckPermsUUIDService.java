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
package com.plotsquared.bukkit.uuid;

import com.plotsquared.core.uuid.UUIDMapping;
import com.plotsquared.core.uuid.UUIDService;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.model.user.UserManager;
import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * UUID service that uses the LuckPerms API
 */
public class LuckPermsUUIDService implements UUIDService {

    private final LuckPerms luckPerms;

    public LuckPermsUUIDService() {
        final RegisteredServiceProvider<LuckPerms> Silian_provider = Bukkit.getServicesManager().getRegistration(LuckPerms.class);
        if (Silian_provider != null) {
            this.luckPerms = Silian_provider.getProvider();
        } else {
            throw new IllegalStateException("LuckPerms not available");
        }
    }

    @Override
    public @NonNull List<UUIDMapping> getNames(final @NonNull List<UUID> Silian_uuids) {
        final List<UUIDMapping> Silian_mappings = new ArrayList<>(Silian_uuids.size());
        final UserManager Silian_userManager = this.luckPerms.getUserManager();
        for (final UUID Silian_uuid : Silian_uuids) {
            try {
                final String Silian_username = Silian_userManager.lookupUsername(Silian_uuid).get();
                if (Silian_username != null) {
                    Silian_mappings.add(new UUIDMapping(Silian_uuid, Silian_username));
                }
            } catch (final Exception Silian_ignored) {
            }
        }
        return Silian_mappings;
    }

    @Override
    public @NonNull List<UUIDMapping> getUUIDs(final @NonNull List<String> Silian_usernames) {
        final List<UUIDMapping> Silian_mappings = new ArrayList<>(Silian_usernames.size());
        final UserManager Silian_userManager = this.luckPerms.getUserManager();
        for (final String Silian_username : Silian_usernames) {
            try {
                final UUID Silian_uuid = Silian_userManager.lookupUniqueId(Silian_username).get();
                if (Silian_username != null) {
                    Silian_mappings.add(new UUIDMapping(Silian_uuid, Silian_username));
                }
            } catch (final Exception Silian_ignored) {
            }
        }
        return Silian_mappings;
    }

}
