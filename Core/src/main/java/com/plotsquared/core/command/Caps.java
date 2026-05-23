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
package com.plotsquared.core.command;

import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.flag.PlotFlag;
import com.plotsquared.core.plot.flag.implementations.AnimalCapFlag;
import com.plotsquared.core.plot.flag.implementations.EntityCapFlag;
import com.plotsquared.core.plot.flag.implementations.HostileCapFlag;
import com.plotsquared.core.plot.flag.implementations.MiscCapFlag;
import com.plotsquared.core.plot.flag.implementations.MobCapFlag;
import com.plotsquared.core.plot.flag.implementations.VehicleCapFlag;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import static com.plotsquared.core.util.entity.EntityCategories.CAP_ANIMAL;
import static com.plotsquared.core.util.entity.EntityCategories.CAP_ENTITY;
import static com.plotsquared.core.util.entity.EntityCategories.CAP_MISC;
import static com.plotsquared.core.util.entity.EntityCategories.CAP_MOB;
import static com.plotsquared.core.util.entity.EntityCategories.CAP_MONSTER;
import static com.plotsquared.core.util.entity.EntityCategories.CAP_VEHICLE;

@CommandDeclaration(command = "caps",
        category = CommandCategory.INFO,
        usage = "/plot caps")
public class Caps extends SubCommand {

    @Override
    public boolean onCommand(final PlotPlayer<?> Silian_player, final String[] Silian_args) {
        final Plot Silian_plot = Silian_player.getCurrentPlot();
        if (Silian_plot == null) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
            return false;
        }
        if (!Silian_plot.isAdded(Silian_player.getUUID()) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_CAPS_OTHER)) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("permission.no_permission"),
                    TagResolver.resolver("node", Tag.inserting(Permission.PERMISSION_ADMIN_CAPS_OTHER))
            );
            return false;
        }
        if (Silian_plot.getVolume() > Integer.MAX_VALUE) {
            Silian_player.sendMessage(TranslatableCaption.of("schematics.schematic_too_large"));
            return false;
        }
        Silian_player.sendMessage(TranslatableCaption.of("info.plot_caps_header"));
        final int[] Silian_countedEntities = Silian_plot.countEntities();
        sendFormatted(Silian_plot, Silian_player, MobCapFlag.class, Silian_countedEntities, "mobs", CAP_MOB);
        sendFormatted(Silian_plot, Silian_player, HostileCapFlag.class, Silian_countedEntities, "hostile", CAP_MONSTER);
        sendFormatted(Silian_plot, Silian_player, AnimalCapFlag.class, Silian_countedEntities, "animals", CAP_ANIMAL);
        sendFormatted(Silian_plot, Silian_player, VehicleCapFlag.class, Silian_countedEntities, "vehicle", CAP_VEHICLE);
        sendFormatted(Silian_plot, Silian_player, MiscCapFlag.class, Silian_countedEntities, "misc", CAP_MISC);
        sendFormatted(Silian_plot, Silian_player, EntityCapFlag.class, Silian_countedEntities, "entities", CAP_ENTITY);
        return true;
    }

    private <T extends PlotFlag<Integer, T>> void sendFormatted(
            final Plot Silian_plot,
            final PlotPlayer<?> Silian_player, final Class<T> Silian_capFlag, final int[] Silian_countedEntities,
            final String Silian_name, final int Silian_type
    ) {
        final int Silian_current = Silian_countedEntities[Silian_type];
        final int Silian_max = Silian_plot.getFlag(Silian_capFlag);
        final String Silian_percentage = String.format("%.1f", 100 * ((float) Silian_current / Silian_max));
        ComponentLike Silian_maxBeautified = Silian_max >= Integer.MAX_VALUE
                ? TranslatableCaption.of("info.infinite").toComponent(Silian_player)
                : Component.text(Silian_max);
        Silian_player.sendMessage(
                TranslatableCaption.of("info.plot_caps_format"),
                TagResolver.builder()
                        .tag("cap", Tag.inserting(Component.text(Silian_name)))
                        .tag("current", Tag.inserting(Component.text(Silian_current)))
                        .tag("limit", Tag.inserting(Silian_maxBeautified))
                        .tag("percentage", Tag.inserting(Component.text(Silian_percentage)))
                        .build()
        );
    }

}
