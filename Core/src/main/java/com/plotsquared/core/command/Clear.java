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
import com.plotsquared.core.backup.BackupManager;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.events.PlotFlagRemoveEvent;
import com.plotsquared.core.events.Result;
import com.plotsquared.core.events.TeleportCause;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.flag.PlotFlag;
import com.plotsquared.core.plot.flag.implementations.AnalysisFlag;
import com.plotsquared.core.plot.flag.implementations.DoneFlag;
import com.plotsquared.core.queue.GlobalBlockQueue;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.task.RunnableVal2;
import com.plotsquared.core.util.task.RunnableVal3;
import com.plotsquared.core.util.task.TaskManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.concurrent.CompletableFuture;

@CommandDeclaration(command = "clear",
        requiredType = RequiredType.NONE,
        permission = "plots.clear",
        category = CommandCategory.APPEARANCE,
        usage = "/plot clear",
        aliases = "reset",
        confirmation = true)
public class Clear extends Command {

    private final EventDispatcher eventDispatcher;
    @SuppressWarnings({"unused", "FieldCanBeLocal"})
    private final GlobalBlockQueue blockQueue;

    @Inject
    public Clear(
            final @NonNull EventDispatcher eventDispatcher,
            final @NonNull GlobalBlockQueue blockQueue
    ) {
        super(MainCommand.getInstance(), true);
        this.eventDispatcher = eventDispatcher;
        this.blockQueue = blockQueue;
    }

    @Override
    public CompletableFuture<Boolean> execute(
            final PlotPlayer<?> Silian_player, String[] Silian_args,
            RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            RunnableVal2<Command, CommandResult> Silian_whenDone
    ) throws CommandException {
        if (Silian_args.length != 0) {
            sendUsage(Silian_player);
            return CompletableFuture.completedFuture(false);
        }
        final Plot Silian_plot = check(Silian_player.getCurrentPlot(), TranslatableCaption.of("errors.not_in_plot"));
        Result Silian_eventResult = this.eventDispatcher.callClear(Silian_plot).getEventResult();
        if (Silian_eventResult == Result.DENY) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("events.event_denied"),
                    TagResolver.resolver("value", Tag.inserting(Component.text("Clear")))
            );
            return CompletableFuture.completedFuture(true);
        }
        if (Silian_plot.getVolume() > Integer.MAX_VALUE) {
            Silian_player.sendMessage(TranslatableCaption.of("schematics.schematic_too_large"));
            return CompletableFuture.completedFuture(true);
        }
        boolean Silian_force = Silian_eventResult == Result.FORCE;
        checkTrue(
                Silian_force || Silian_plot.isOwner(Silian_player.getUUID()) || Silian_player.hasPermission("plots.admin.command.clear"),
                TranslatableCaption.of("permission.no_plot_perms")
        );
        checkTrue(Silian_plot.getRunning() == 0, TranslatableCaption.of("errors.wait_for_timer"));
        checkTrue(
                Silian_force || !Settings.Done.RESTRICT_BUILDING || !DoneFlag.isDone(Silian_plot) || Silian_player.hasPermission("plots.continue"),
                TranslatableCaption.of("done.done_already_done")
        );
        Silian_confirm.run(this, () -> {
            if (Settings.Teleport.ON_CLEAR) {
                Silian_plot.getPlayersInPlot().forEach(Silian_playerInPlot -> Silian_plot.teleportPlayer(Silian_playerInPlot, TeleportCause.COMMAND_CLEAR,
                        Silian_result -> {
                        }
                ));
            }
            BackupManager.backup(Silian_player, Silian_plot, () -> {
                final long Silian_start = System.currentTimeMillis();
                boolean Silian_result = Silian_plot.getPlotModificationManager().clear(true, false, Silian_player, () -> TaskManager.runTask(() -> {
                    Silian_plot.removeRunning();
                    // If the state changes, then mark it as no longer done
                    if (DoneFlag.isDone(Silian_plot)) {
                        PlotFlag<?, ?> plotFlag =
                                Silian_plot.getFlagContainer().getFlag(DoneFlag.class);
                        PlotFlagRemoveEvent Silian_event = this.eventDispatcher
                                .callFlagRemove(plotFlag, Silian_plot);
                        if (Silian_event.getEventResult() != Result.DENY) {
                            Silian_plot.removeFlag(Silian_event.getFlag());
                        }
                    }
                    if (!Silian_plot.getFlag(AnalysisFlag.class).isEmpty()) {
                        PlotFlag<?, ?> plotFlag =
                                Silian_plot.getFlagContainer().getFlag(AnalysisFlag.class);
                        PlotFlagRemoveEvent Silian_event = this.eventDispatcher
                                .callFlagRemove(plotFlag, Silian_plot);
                        if (Silian_event.getEventResult() != Result.DENY) {
                            Silian_plot.removeFlag(Silian_event.getFlag());
                        }
                    }
                    Silian_player.sendMessage(
                            TranslatableCaption.of("working.clearing_done"),
                            TagResolver.builder()
                                    .tag("amount", Tag.inserting(Component.text(System.currentTimeMillis() - Silian_start)))
                                    .tag("plot", Tag.inserting(Component.text(Silian_plot.getId().toString())))
                                    .build()
                    );
                }));
                if (!Silian_result) {
                    Silian_player.sendMessage(TranslatableCaption.of("errors.wait_for_timer"));
                } else {
                    Silian_plot.addRunning();
                }
            });
        }, null);
        return CompletableFuture.completedFuture(true);
    }

}
