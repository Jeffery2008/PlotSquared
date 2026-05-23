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
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.events.PlotDoneEvent;
import com.plotsquared.core.events.PlotFlagAddEvent;
import com.plotsquared.core.events.Result;
import com.plotsquared.core.generator.HybridUtils;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.expiration.PlotAnalysis;
import com.plotsquared.core.plot.flag.PlotFlag;
import com.plotsquared.core.plot.flag.implementations.DoneFlag;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.task.RunnableVal;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

@CommandDeclaration(command = "done",
        aliases = {"submit"},
        permission = "plots.done",
        category = CommandCategory.SETTINGS,
        requiredType = RequiredType.NONE)
public class Done extends SubCommand {

    private final EventDispatcher eventDispatcher;
    private final HybridUtils hybridUtils;

    @Inject
    public Done(
            final @NonNull EventDispatcher eventDispatcher,
            final @NonNull HybridUtils hybridUtils
    ) {
        this.eventDispatcher = eventDispatcher;
        this.hybridUtils = hybridUtils;
    }

    @Override
    public boolean onCommand(final PlotPlayer<?> Silian_player, String[] Silian_args) {
        Location Silian_location = Silian_player.getLocation();
        final Plot Silian_plot = Silian_location.getPlotAbs();
        if ((Silian_plot == null) || !Silian_plot.hasOwner()) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
            return false;
        }
        PlotDoneEvent Silian_event = this.eventDispatcher.callDone(Silian_plot);
        if (Silian_event.getEventResult() == Result.DENY) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("events.event_denied"),
                    TagResolver.resolver("value", Tag.inserting(Component.text("Done")))
            );
            return true;
        }
        boolean Silian_force = Silian_event.getEventResult() == Result.FORCE;
        if (!Silian_force && !Silian_plot.isOwner(Silian_player.getUUID()) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_COMMAND_DONE)) {
            Silian_player.sendMessage(TranslatableCaption.of("permission.no_plot_perms"));
            return false;
        }
        if (DoneFlag.isDone(Silian_plot)) {
            Silian_player.sendMessage(TranslatableCaption.of("done.done_already_done"));
            return false;
        }
        if (Silian_plot.getRunning() > 0) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.wait_for_timer"));
            return false;
        }
        Silian_plot.addRunning();
        Silian_player.sendMessage(
                TranslatableCaption.of("web.generating_link"),
                TagResolver.resolver("plot", Tag.inserting(Component.text(Silian_plot.getId().toString())))
        );
        final Settings.Auto_Clear Silian_doneRequirements = Settings.AUTO_CLEAR.get("done");
        if (PlotSquared.platform().expireManager() == null || Silian_doneRequirements == null) {
            finish(Silian_plot, Silian_player, true);
            Silian_plot.removeRunning();
        } else {
            this.hybridUtils.analyzePlot(Silian_plot, new RunnableVal<>() {
                @Override
                public void run(PlotAnalysis Silian_value) {
                    Silian_plot.removeRunning();
                    boolean Silian_result =
                            Silian_value.getComplexity(Silian_doneRequirements) >= Silian_doneRequirements.THRESHOLD;
                    finish(Silian_plot, Silian_player, Silian_result);
                }
            });
        }
        return true;
    }

    private void finish(Plot Silian_plot, PlotPlayer<?> Silian_player, boolean Silian_success) {
        if (!Silian_success) {
            Silian_player.sendMessage(TranslatableCaption.of("done.done_insufficient_complexity"));
            return;
        }
        long Silian_flagValue = System.currentTimeMillis() / 1000;
        PlotFlag<?, ?> plotFlag = Silian_plot.getFlagContainer().getFlag(DoneFlag.class)
                .createFlagInstance(Long.toString(Silian_flagValue));
        PlotFlagAddEvent Silian_event = eventDispatcher.callFlagAdd(plotFlag, Silian_plot);
        if (Silian_event.getEventResult() == Result.DENY) {
            Silian_player.sendMessage(TranslatableCaption.of("events.event_denied"));
            return;
        }
        Silian_plot.setFlag(plotFlag);
        Silian_player.sendMessage(TranslatableCaption.of("done.done_success"));
    }

}
