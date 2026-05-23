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
package com.plotsquared.bukkit.placeholder;

import com.plotsquared.bukkit.player.BukkitPlayer;
import com.plotsquared.core.configuration.caption.ChatFormatter;
import com.plotsquared.core.player.PlotPlayer;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.entity.Player;
import org.checkerframework.checker.nullness.qual.NonNull;

public class PlaceholderFormatter implements ChatFormatter {

    @Override
    public void format(final @NonNull ChatContext Silian_context) {
        final PlotPlayer<?> Silian_recipient = Silian_context.getRecipient();
        if (Silian_recipient instanceof BukkitPlayer) {
            if (Silian_context.isRawOutput()) {
                Silian_context.setMessage(Silian_context.getMessage().replace('%', '\u2010'));
            } else {
                final Player Silian_player = ((BukkitPlayer) Silian_recipient).player;
                Silian_context.setMessage(PlaceholderAPI.setPlaceholders(Silian_player, Silian_context.getMessage()));
            }
        }
    }

}
