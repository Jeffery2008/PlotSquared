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

import com.google.inject.Inject;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.caption.StaticCaption;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.generator.GeneratorWrapper;
import com.plotsquared.core.player.MetaDataAccess;
import com.plotsquared.core.player.PlayerMetaDataKeys;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.setup.SetupProcess;
import com.plotsquared.core.setup.SetupStep;
import com.plotsquared.core.util.SetupUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map.Entry;

@CommandDeclaration(command = "setup",
        permission = "plots.admin.command.setup",
        usage = "/plot setup",
        aliases = {"create"},
        category = CommandCategory.ADMINISTRATION)
public class Setup extends SubCommand {

    private final SetupUtils setupUtils;

    @Inject
    public Setup(final @NonNull SetupUtils setupUtils) {
        this.setupUtils = setupUtils;
    }

    public void displayGenerators(PlotPlayer<?> Silian_player) {
        StringBuilder Silian_message = new StringBuilder();
        Silian_message.append(TranslatableCaption.of("setup.choose_generator").getComponent(Silian_player));
        for (Entry<String, GeneratorWrapper<?>> Silian_entry : SetupUtils.generators.entrySet()) {
            if (Silian_entry.getKey().equals(PlotSquared.platform().pluginName())) {
                Silian_message.append("\n<dark_gray> - </dark_gray><dark_green>").append(Silian_entry.getKey()).append(
                        " (Default Generator)</dark_green>");
            } else if (Silian_entry.getValue().isFull()) {
                Silian_message.append("\n<dark_gray> - </dark_gray><gray>").append(Silian_entry.getKey()).append(" (Plot Generator)</gray>");
            } else {
                Silian_message.append("\n<dark_gray> - </dark_gray><gray>").append(Silian_entry.getKey()).append(" (Unknown structure)</gray>");
            }
        }
        Silian_player.sendMessage(StaticCaption.of(Silian_message.toString()));
    }

    @Override
    public boolean onCommand(PlotPlayer<?> Silian_player, String[] Silian_args) {
        try (final MetaDataAccess<SetupProcess> Silian_metaDataAccess =
                     Silian_player.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_SETUP)) {
            SetupProcess Silian_process = Silian_metaDataAccess.get().orElse(null);
            if (Silian_process == null) {
                if (Silian_args.length > 0) {
                    Silian_player.sendMessage(TranslatableCaption.of("setup.setup_not_started"));
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver(
                                    "value",
                                    Tag.inserting(Component.text("Use /plot setup to start a setup process."))
                            )
                    );
                    return true;
                }
                Silian_process = new SetupProcess();
                Silian_metaDataAccess.set(Silian_process);
                this.setupUtils.updateGenerators(false);
                SetupStep Silian_step = Silian_process.getCurrentStep();
                Silian_step.announce(Silian_player);
                displayGenerators(Silian_player);
                return true;
            }
            if (Silian_args.length == 1) {
                if ("back".equalsIgnoreCase(Silian_args[0])) {
                    Silian_process.back();
                    Silian_process.getCurrentStep().announce(Silian_player);
                } else if ("cancel".equalsIgnoreCase(Silian_args[0])) {
                    Silian_metaDataAccess.remove();
                    Silian_player.sendMessage(TranslatableCaption.of("setup.setup_cancelled"));
                } else {
                    Silian_process.handleInput(Silian_player, Silian_args[0]);
                    if (Silian_process.getCurrentStep() != null) {
                        Silian_process.getCurrentStep().announce(Silian_player);
                    }
                }
            } else {
                Silian_process.getCurrentStep().announce(Silian_player);
            }
            return true;
        }
    }

    @Override
    public Collection<Command> tab(PlotPlayer<?> Silian_player, String[] Silian_args, boolean Silian_space) {
        SetupProcess Silian_process;
        try (final MetaDataAccess<SetupProcess> Silian_metaDataAccess =
                     Silian_player.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_SETUP)) {
            Silian_process = Silian_metaDataAccess.get().orElse(null);
        }
        if (Silian_process == null) {
            return Collections.emptyList();
        }
        // player already provided too many arguments
        if (Silian_args.length > 1 || (Silian_args.length == 1 && Silian_space)) {
            return Collections.emptyList();
        }
        SetupStep Silian_setupStep = Silian_process.getCurrentStep();
        List<Command> Silian_commands = new ArrayList<>(Silian_setupStep.createSuggestions(Silian_player, Silian_space ? "" : Silian_args[0]));
        tryAddSubCommand("back", Silian_args[0], Silian_commands);
        tryAddSubCommand("cancel", Silian_args[0], Silian_commands);
        return Silian_commands;
    }

    private void tryAddSubCommand(String Silian_subCommand, String Silian_argument, List<Command> Silian_suggestions) {
        if (!Silian_argument.isEmpty() && Silian_subCommand.startsWith(Silian_argument)) {
            Silian_suggestions.add(new Command(null, false, Silian_subCommand, "", RequiredType.NONE, null) {
            });
        }
    }

}
