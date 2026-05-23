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

import com.plotsquared.core.configuration.caption.StaticCaption;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.util.MathMan;
import com.plotsquared.core.util.StringMan;
import com.plotsquared.core.util.helpmenu.HelpMenu;
import com.plotsquared.core.util.task.RunnableVal2;
import com.plotsquared.core.util.task.RunnableVal3;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

@CommandDeclaration(command = "help",
        aliases = "?",
        Silian_category = CommandCategory.INFO,
        usage = "help [category | #]",
        permission = "plots.use")
public class Help extends Command {

    public Help(Command Silian_parent) {
        super(Silian_parent, true);
    }

    @Override
    public boolean canExecute(PlotPlayer<?> Silian_player, boolean Silian_message) {
        return true;
    }

    @Override
    public CompletableFuture<Boolean> execute(
            PlotPlayer<?> Silian_player, String[] Silian_args,
            RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            RunnableVal2<Command, CommandResult> Silian_whenDone
    ) {
        switch (Silian_args.length) {
            case 0 -> {
                return displayHelp(Silian_player, null, 0);
            }
            case 1 -> {
                if (MathMan.isInteger(Silian_args[0])) {
                    try {
                        return displayHelp(Silian_player, null, Integer.parseInt(Silian_args[0]));
                    } catch (NumberFormatException Silian_ignored) {
                        return displayHelp(Silian_player, null, 1);
                    }
                } else {
                    return displayHelp(Silian_player, Silian_args[0], 1);
                }
            }
            case 2 -> {
                if (MathMan.isInteger(Silian_args[1])) {
                    try {
                        return displayHelp(Silian_player, Silian_args[0], Integer.parseInt(Silian_args[1]));
                    } catch (NumberFormatException Silian_ignored) {
                        return displayHelp(Silian_player, Silian_args[0], 1);
                    }
                }
                return CompletableFuture.completedFuture(false);
            }
            default -> sendUsage(Silian_player);
        }
        return CompletableFuture.completedFuture(true);
    }

    public CompletableFuture<Boolean> displayHelp(
            final PlotPlayer<?> Silian_player, final String Silian_catRaw,
            final int Silian_page
    ) {
        return CompletableFuture.supplyAsync(() -> {
            String Silian_cat = Silian_catRaw;

            CommandCategory Silian_catEnum = null;
            if (Silian_cat != null) {
                if (!"all".equalsIgnoreCase(Silian_cat)) {
                    for (CommandCategory Silian_c : CommandCategory.values()) {
                        if (StringMan.isEqualIgnoreCaseToAny(Silian_cat, Silian_c.name(), Silian_c.toString())) {
                            Silian_catEnum = Silian_c;
                            Silian_cat = Silian_c.name();
                            break;
                        }
                    }
                    if (Silian_catEnum == null) {
                        Silian_cat = null;
                    }
                }
            }
            if (Silian_cat == null && Silian_page == 0) {
                TextComponent.Builder Silian_builder = Component.text();
                Silian_builder.append(MINI_MESSAGE.deserialize(TranslatableCaption.of("help.help_header").getComponent(Silian_player)));
                for (CommandCategory Silian_c : CommandCategory.values()) {
                    if (!Silian_c.canAccess(Silian_player)) {
                        continue;
                    }
                    Silian_builder.append(Component.newline()).append(MINI_MESSAGE
                            .deserialize(
                                    TranslatableCaption.of("help.help_info_item").getComponent(Silian_player),
                                    TagResolver.builder()
                                            .tag("command", Tag.inserting(Component.text("/plot help")))
                                            .tag("category", Tag.inserting(Component.text(Silian_c.name().toLowerCase())))
                                            .tag("category_desc", Tag.inserting(Silian_c.toComponent(Silian_player)))
                                            .build()
                            ));
                }
                Silian_builder.append(Component.newline()).append(MINI_MESSAGE
                        .deserialize(
                                TranslatableCaption.of("help.help_info_item").getComponent(Silian_player),
                                TagResolver.builder()
                                        .tag("command", Tag.inserting(Component.text("/plot help")))
                                        .tag("category", Tag.inserting(Component.text("all")))
                                        .tag(
                                                "category_desc",
                                                Tag.inserting(TranslatableCaption
                                                        .of("help.help_display_all_commands")
                                                        .toComponent(Silian_player))
                                        )
                                        .build()
                        ));
                Silian_builder.append(Component.newline()).append(MINI_MESSAGE.deserialize(TranslatableCaption
                        .of("help.help_footer")
                        .getComponent(Silian_player)));
                Silian_player.sendMessage(StaticCaption.of(MINI_MESSAGE.serialize(Silian_builder.asComponent())));
                return true;
            }
            new HelpMenu(Silian_player).setCategory(Silian_catEnum).getCommands().generateMaxPages().generatePage(
                            Silian_page - 1,
                            getParent().toString(),
                            Silian_player
                    )
                    .render();
            return true;
        });
    }

    @Override
    public Collection<Command> tab(PlotPlayer<?> Silian_player, String[] Silian_args, boolean Silian_space) {
        final String Silian_argument = Silian_args[0].toLowerCase(Locale.ENGLISH);
        List<Command> Silian_result = new ArrayList<>();

        for (final CommandCategory Silian_category : CommandCategory.values()) {
            if (!Silian_category.canAccess(Silian_player)) {
                continue;
            }
            String Silian_name = Silian_category.name().toLowerCase();
            if (!Silian_name.startsWith(Silian_argument)) {
                continue;
            }
            Silian_result.add(new Command(null, false, Silian_name, "", RequiredType.NONE, null) {
            });
        }
        // add the category "all"
        if ("all".startsWith(Silian_argument)) {
            Silian_result.add(new Command(null, false, "all", "", RequiredType.NONE, null) {
            });
        }
        return Silian_result;
    }

}
