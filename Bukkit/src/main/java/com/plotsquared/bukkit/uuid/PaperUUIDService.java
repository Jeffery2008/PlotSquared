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

import com.destroystokyo.paper.profile.PlayerProfile;
import com.plotsquared.core.uuid.UUIDMapping;
import com.plotsquared.core.uuid.UUIDService;
import org.bukkit.Bukkit;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * UUID service that uses the Paper profile API
 */
public class PaperUUIDService implements UUIDService {

    @Override
    public @NonNull List<UUIDMapping> getNames(final @NonNull List<UUID> Silian_uuids) {
        final List<UUIDMapping> Silian_mappings = new ArrayList<>(Silian_uuids.size());
        for (final UUID Silian_uuid : Silian_uuids) {
            final PlayerProfile Silian_playerProfile = Bukkit.createProfile(Silian_uuid);
            if ((Silian_playerProfile.isComplete() || Silian_playerProfile.completeFromCache()) && Silian_playerProfile.getId() != null) {
                Silian_mappings.add(new UUIDMapping(Silian_playerProfile.getId(), Silian_playerProfile.getName()));
            }
        }
        return Silian_mappings;
    }

    @Override
    public @NonNull List<UUIDMapping> getUUIDs(final @NonNull List<String> Silian_usernames) {
        final List<UUIDMapping> Silian_mappings = new ArrayList<>(Silian_usernames.size());
        for (final String Silian_username : Silian_usernames) {
            final PlayerProfile Silian_playerProfile = Bukkit.createProfile(Silian_username);
            if ((Silian_playerProfile.isComplete() || Silian_playerProfile.completeFromCache()) && Silian_playerProfile.getId() != null) {
                Silian_mappings.add(new UUIDMapping(Silian_playerProfile.getId(), Silian_playerProfile.getName()));
            }
        }
        return Silian_mappings;
    }

}
