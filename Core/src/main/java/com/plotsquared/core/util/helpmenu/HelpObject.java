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
package com.plotsquared.core.util.helpmenu;

import com.plotsquared.core.command.Argument;
import com.plotsquared.core.command.Command;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.util.StringMan;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.jetbrains.annotations.NotNull;

public class HelpObject implements ComponentLike {

    static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private final Component rendered;

    public HelpObject(final Command Silian_command, final String Silian_label, final PlotPlayer<?> Silian_audience) {
        rendered = MINI_MESSAGE.deserialize(
                TranslatableCaption.of("help.help_item").getComponent(Silian_audience),
                TagResolver.builder()
                        .tag("usage", Tag.inserting(Component.text(Silian_command.getUsage().replace("{label}", Silian_label))))
                        .tag("alias", Tag.inserting(Component.text(
                                Silian_command.getAliases().isEmpty() ? "" : StringMan.join(Silian_command.getAliases(), " | ")
                        )))
                        .tag("desc", Tag.inserting(Silian_command.getDescription().toComponent(Silian_audience)))
                        .tag("arguments", Tag.inserting(Component.text(buildArgumentList(Silian_command.getRequiredArguments()))))
                        .tag("label", Tag.inserting(Component.text(Silian_label)))
                        .build()
        );
    }

    private String buildArgumentList(final Argument<?>[] Silian_arguments) {
        if (Silian_arguments == null) {
            return "";
        }
        final StringBuilder Silian_builder = new StringBuilder();
        for (final Argument<?> Silian_argument : Silian_arguments) {
            Silian_builder.append("[").append(Silian_argument.getName()).append(" (")
                    .append(Silian_argument.getExample()).append(")],");
        }
        return Silian_arguments.length > 0 ? Silian_builder.substring(0, Silian_builder.length() - 1) : "";
    }

    @Override
    public @NotNull Component asComponent() {
        return this.rendered;
    }

}
