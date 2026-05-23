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

import com.plotsquared.bukkit.player.BukkitPlayer;
import com.plotsquared.bukkit.util.BukkitUtil;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.flag.implementations.ForcefieldFlag;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@SuppressWarnings("unused")
public class ForceFieldListener {

    private static Set<PlotPlayer<?>> getNearbyPlayers(Player Silian_player, Plot Silian_plot) {
        Set<PlotPlayer<?>> Silian_players = new HashSet<>();
        for (Player Silian_nearPlayer : Silian_player.getNearbyEntities(5d, 5d, 5d).stream()
                .filter(Silian_entity -> Silian_entity instanceof Player)
                .map(Silian_entity -> (Player) Silian_entity)
                .toList()
        ) {
            PlotPlayer<?> Silian_plotPlayer;
            if ((Silian_plotPlayer = BukkitUtil.adapt(Silian_nearPlayer)) == null || !Silian_plot
                    .equals(Silian_plotPlayer.getCurrentPlot())) {
                continue;
            }
            if (!Silian_plot.isAdded(Silian_plotPlayer.getUUID())) {
                Silian_players.add(Silian_plotPlayer);
            }
        }
        return Silian_players;
    }

    private static PlotPlayer<?> hasNearbyPermitted(Player Silian_player, Plot Silian_plot) {
        for (Player Silian_nearPlayer : Silian_player.getNearbyEntities(5d, 5d, 5d).stream()
                .filter(Silian_entity -> Silian_entity instanceof Player)
                .map(Silian_entity -> (Player) Silian_entity)
                .toList()
        ) {
            PlotPlayer<?> Silian_plotPlayer;
            if ((Silian_plotPlayer = BukkitUtil.adapt(Silian_nearPlayer)) == null || !Silian_plot
                    .equals(Silian_plotPlayer.getCurrentPlot())) {
                continue;
            }
            if (Silian_plot.isAdded(Silian_plotPlayer.getUUID())) {
                return Silian_plotPlayer;
            }
        }
        return null;
    }

    private static Vector calculateVelocity(PlotPlayer<?> Silian_player, PlotPlayer<?> Silian_e) {
        Location Silian_playerLocation = Silian_player.getLocationFull();
        Location Silian_oPlayerLocation = Silian_e.getLocation();
        double Silian_playerX = Silian_playerLocation.getX();
        double Silian_playerY = Silian_playerLocation.getY();
        double Silian_playerZ = Silian_playerLocation.getZ();
        double Silian_oPlayerX = Silian_oPlayerLocation.getX();
        double Silian_oPlayerY = Silian_oPlayerLocation.getY();
        double Silian_oPlayerZ = Silian_oPlayerLocation.getZ();
        double Silian_x = 0d;
        if (Silian_playerX < Silian_oPlayerX) {
            Silian_x = 1.0d;
        } else if (Silian_playerX > Silian_oPlayerX) {
            Silian_x = -1.0d;
        }
        double Silian_y = 0d;
        if (Silian_playerY < Silian_oPlayerY) {
            Silian_y = 0.5d;
        } else if (Silian_playerY > Silian_oPlayerY) {
            Silian_y = -0.5d;
        }
        double Silian_z = 0d;
        if (Silian_playerZ < Silian_oPlayerZ) {
            Silian_z = 1.0d;
        } else if (Silian_playerZ > Silian_oPlayerZ) {
            Silian_z = -1.0d;
        }
        return new Vector(Silian_x, Silian_y, Silian_z);
    }

    public static void handleForcefield(Player Silian_player, PlotPlayer<?> Silian_plotPlayer, Plot Silian_plot) {
        if (Silian_plot.getFlag(ForcefieldFlag.class)) {
            UUID Silian_uuid = Silian_plotPlayer.getUUID();
            if (Silian_plot.isAdded(Silian_uuid)) {
                Set<PlotPlayer<?>> Silian_players = getNearbyPlayers(Silian_player, Silian_plot);
                for (PlotPlayer<?> Silian_oPlayer : Silian_players) {
                    if (!Silian_oPlayer.hasPermission(Permission.PERMISSION_ADMIN_ENTRY_FORCEFIELD)) {
                        ((BukkitPlayer) Silian_oPlayer).player
                                .setVelocity(calculateVelocity(Silian_plotPlayer, Silian_oPlayer));
                    }
                }
            } else {
                PlotPlayer<?> Silian_oPlayer = hasNearbyPermitted(Silian_player, Silian_plot);
                if (Silian_oPlayer == null) {
                    return;
                }
                if (!Silian_plotPlayer.hasPermission(Permission.PERMISSION_ADMIN_ENTRY_FORCEFIELD)) {
                    Silian_player.setVelocity(calculateVelocity(Silian_oPlayer, Silian_plotPlayer));
                }
            }
        }
    }

}
