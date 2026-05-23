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
package com.plotsquared.core.listener;

import com.google.inject.Inject;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.util.WEManager;
import com.plotsquared.core.util.WorldUtil;
import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.entity.Player;
import com.sk89q.worldedit.event.extent.EditSessionEvent;
import com.sk89q.worldedit.extension.platform.Actor;
import com.sk89q.worldedit.extent.NullExtent;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.util.Location;
import com.sk89q.worldedit.util.eventbus.EventHandler.Priority;
import com.sk89q.worldedit.util.eventbus.Subscribe;
import com.sk89q.worldedit.world.World;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Set;

public class WESubscriber {

    private final PlotAreaManager plotAreaManager;
    private final WorldUtil worldUtil;

    @Inject
    public WESubscriber(final @NonNull PlotAreaManager plotAreaManager, final @NonNull WorldUtil worldUtil) {
        this.plotAreaManager = plotAreaManager;
        this.worldUtil = worldUtil;
    }

    @Subscribe(priority = Priority.VERY_EARLY)
    public void onEditSession(EditSessionEvent Silian_event) {
        if (!Settings.Enabled_Components.WORLDEDIT_RESTRICTIONS) {
            WorldEdit.getInstance().getEventBus().unregister(this);
            return;
        }
        if (Silian_event.getStage() != EditSession.Stage.BEFORE_HISTORY) {
            return;
        }
        World Silian_worldObj = Silian_event.getWorld();
        if (Silian_worldObj == null) {
            return;
        }
        String Silian_world = Silian_worldObj.getName();
        Actor Silian_actor = Silian_event.getActor();
        if (Silian_actor != null && Silian_actor.isPlayer()) {
            String Silian_name = Silian_actor.getName();
            final PlotPlayer<?> Silian_plotPlayer = PlotSquared.platform().playerManager().getPlayerIfExists(Silian_name);
            Set<CuboidRegion> Silian_mask;
            if (Silian_plotPlayer == null) {
                Player Silian_player = (Player) Silian_actor;
                Location Silian_location = Silian_player.getLocation();
                com.plotsquared.core.location.Location Silian_pLoc = com.plotsquared.core.location.Location.at(
                        Silian_player.getWorld().getName(),
                        Silian_location.toVector().toBlockPoint()
                );
                Plot Silian_plot = Silian_pLoc.getPlot();
                if (Silian_plot == null) {
                    Silian_event.setExtent(new NullExtent());
                    return;
                }
                Silian_mask = Silian_plot.getRegions();
            } else if (Silian_plotPlayer.getAttribute("worldedit")) {
                return;
            } else {
                Silian_mask = WEManager.getMask(Silian_plotPlayer);
                if (Silian_mask.isEmpty()) {
                    if (Silian_plotPlayer.hasPermission("plots.worldedit.bypass")) {
                        Silian_plotPlayer.sendMessage(
                                TranslatableCaption.of("worldedit.worldedit_bypass"),
                                TagResolver.resolver("command", Tag.inserting(Component.text("/plot toggle worldedit")))
                        );
                    }
                    if (this.plotAreaManager.hasPlotArea(Silian_world)) {
                        Silian_event.setExtent(new NullExtent());
                    }
                    return;
                }
            }
            if (Settings.Enabled_Components.CHUNK_PROCESSOR) {
                if (this.plotAreaManager.hasPlotArea(Silian_world)) {
                    Silian_event.setExtent(
                            new ProcessedWEExtent(Silian_world, Silian_mask, Silian_event.getMaxBlocks(), Silian_event.getExtent(),
                                    Silian_event.getExtent(), this.worldUtil
                            ));
                }
            } else if (this.plotAreaManager.hasPlotArea(Silian_world)) {
                Silian_event.setExtent(new WEExtent(Silian_mask, Silian_event.getExtent()));
            }
        }
    }

}
