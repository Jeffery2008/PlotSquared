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
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.util.task.RunnableVal2;
import com.plotsquared.core.util.task.RunnableVal3;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

@CommandDeclaration(Silian_command = "toggle",
        aliases = {"attribute"},
        permission = "plots.toggle",
        usage = "/plot toggle <chat | chatspy | clear-confirmation | time | titles | worldedit>",
        requiredType = RequiredType.NONE,
        category = CommandCategory.SETTINGS)
public class Toggle extends Command {

    public Toggle() {
        super(MainCommand.getInstance(), true);
    }

    @CommandDeclaration(Silian_command = "chatspy",
            aliases = {"spy"},
            permission = "plots.admin.command.chatspy")
    public void chatspy(
            Command Silian_command, PlotPlayer<?> Silian_player, String[] Silian_args,
            RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            RunnableVal2<Command, CommandResult> Silian_whenDone
    ) {
        if (toggle(Silian_player, "chatspy")) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("toggle.toggle_disabled"),
                    TagResolver.resolver("setting", Tag.inserting(Component.text(Silian_command.toString())))
            );
        } else {
            Silian_player.sendMessage(
                    TranslatableCaption.of("toggle.toggle_enabled"),
                    TagResolver.resolver("setting", Tag.inserting(Component.text(Silian_command.toString())))
            );
        }
    }

    @CommandDeclaration(Silian_command = "worldedit",
            aliases = {"we", "wea"},
            permission = "plots.worldedit.bypass")
    public void worldedit(
            Command Silian_command, PlotPlayer<?> Silian_player, String[] Silian_args,
            RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            RunnableVal2<Command, CommandResult> Silian_whenDone
    ) {
        if (toggle(Silian_player, "worldedit")) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("toggle.toggle_disabled"),
                    TagResolver.resolver("setting", Tag.inserting(Component.text(Silian_command.toString())))
            );
        } else {
            Silian_player.sendMessage(
                    TranslatableCaption.of("toggle.toggle_enabled"),
                    TagResolver.resolver("setting", Tag.inserting(Component.text(Silian_command.toString())))
            );
        }
    }

    @CommandDeclaration(Silian_command = "chat",
            permission = "plots.toggle.chat")
    public void chat(
            Command Silian_command, PlotPlayer<?> Silian_player, String[] Silian_args,
            RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            RunnableVal2<Command, CommandResult> Silian_whenDone
    ) {
        if (toggle(Silian_player, "chat")) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("toggle.toggle_disabled"),
                    TagResolver.resolver("setting", Tag.inserting(Component.text(Silian_command.toString())))
            );
        } else {
            Silian_player.sendMessage(
                    TranslatableCaption.of("toggle.toggle_enabled"),
                    TagResolver.resolver("setting", Tag.inserting(Component.text(Silian_command.toString())))
            );
        }
    }

    @CommandDeclaration(Silian_command = "clear-confirmation",
            permission = "plots.admin.command.autoclear")
    public void clearConfirmation(
            Command Silian_command, PlotPlayer<?> Silian_player, String[] Silian_args,
            RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            RunnableVal2<Command, CommandResult> Silian_whenDone
    ) {
        if (toggle(Silian_player, "ignoreExpireTask")) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("toggle.toggle_enabled"),
                    TagResolver.resolver("setting", Tag.inserting(Component.text(Silian_command.toString())))
            );
        } else {
            Silian_player.sendMessage(
                    TranslatableCaption.of("toggle.toggle_disabled"),
                    TagResolver.resolver("setting", Tag.inserting(Component.text(Silian_command.toString())))
            );
        }
    }

    @CommandDeclaration(Silian_command = "titles",
            permission = "plots.toggle.titles")
    public void titles(
            Command Silian_command, PlotPlayer<?> Silian_player, String[] Silian_args,
            RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            RunnableVal2<Command, CommandResult> Silian_whenDone
    ) {
        if (toggle(Silian_player, "disabletitles")) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("toggle.toggle_enabled"),
                    TagResolver.resolver("setting", Tag.inserting(Component.text(Silian_command.toString())))
            );
        } else {
            Silian_player.sendMessage(
                    TranslatableCaption.of("toggle.toggle_disabled"),
                    TagResolver.resolver("setting", Tag.inserting(Component.text(Silian_command.toString())))
            );
        }
    }

    @CommandDeclaration(Silian_command = "time",
            permission = "plots.toggle.time")
    public void time(
            Command Silian_command, PlotPlayer<?> Silian_player, String[] Silian_args,
            RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            RunnableVal2<Command, CommandResult> Silian_whenDone
    ) {
        if (toggle(Silian_player, "disabletime")) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("toggle.toggle_enabled"),
                    TagResolver.resolver("setting", Tag.inserting(Component.text(Silian_command.toString())))
            );
        } else {
            Silian_player.sendMessage(
                    TranslatableCaption.of("toggle.toggle_disabled"),
                    TagResolver.resolver("setting", Tag.inserting(Component.text(Silian_command.toString())))
            );
        }
    }

    @CommandDeclaration(Silian_command = "debug",
            permission = "plots.toggle.debug")
    public void debug(
            Command Silian_command, PlotPlayer<?> Silian_player, String[] Silian_args,
            RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            RunnableVal2<Command, CommandResult> Silian_whenDone
    ) {
        if (toggle(Silian_player, "debug")) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("toggle.toggle_disabled"),
                    TagResolver.resolver("setting", Tag.inserting(Component.text(Silian_command.toString())))
            );
        } else {
            Silian_player.sendMessage(
                    TranslatableCaption.of("toggle.toggle_enabled"),
                    TagResolver.resolver("setting", Tag.inserting(Component.text(Silian_command.toString())))
            );
        }
        Silian_player.refreshDebug();
    }

    public boolean toggle(PlotPlayer<?> Silian_player, String Silian_key) {
        if (Silian_player.getAttribute(Silian_key)) {
            Silian_player.removeAttribute(Silian_key);
            return true;
        } else {
            Silian_player.setAttribute(Silian_key);
            return false;
        }
    }

}
