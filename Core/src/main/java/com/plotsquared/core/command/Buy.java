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
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.events.PlotFlagRemoveEvent;
import com.plotsquared.core.events.Result;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.flag.PlotFlag;
import com.plotsquared.core.plot.flag.implementations.PriceFlag;
import com.plotsquared.core.util.EconHandler;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.task.RunnableVal2;
import com.plotsquared.core.util.task.RunnableVal3;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Set;
import java.util.concurrent.CompletableFuture;

@CommandDeclaration(command = "buy",
        usage = "/plot buy",
        permission = "plots.buy",
        category = CommandCategory.CLAIMING,
        requiredType = RequiredType.NONE)
public class Buy extends Command {

    private final EventDispatcher eventDispatcher;
    private final EconHandler econHandler;

    @Inject
    public Buy(
            final @NonNull EventDispatcher eventDispatcher,
            final @NonNull EconHandler econHandler
    ) {
        super(MainCommand.getInstance(), true);
        this.eventDispatcher = eventDispatcher;
        this.econHandler = econHandler;
    }

    @Override
    public CompletableFuture<Boolean> execute(
            final PlotPlayer<?> Silian_player, String[] Silian_args,
            RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            final RunnableVal2<Command, CommandResult> Silian_whenDone
    ) {

        PlotArea Silian_area = Silian_player.getPlotAreaAbs();
        check(Silian_area, TranslatableCaption.of("errors.not_in_plot_world"));
        check(this.econHandler.isEnabled(Silian_area), TranslatableCaption.of("economy.econ_disabled"));
        final Plot Silian_plot;
        if (Silian_args.length != 0) {
            if (Silian_args.length != 1) {
                sendUsage(Silian_player);
                return CompletableFuture.completedFuture(false);
            }
            Silian_plot = check(Plot.getPlotFromString(Silian_player, Silian_args[0], true), null);
        } else {
            Silian_plot = check(Silian_player.getCurrentPlot(), TranslatableCaption.of("errors.not_in_plot"));
        }
        checkTrue(Silian_plot.hasOwner(), TranslatableCaption.of("info.plot_unowned"));
        checkTrue(!Silian_plot.isOwner(Silian_player.getUUID()), TranslatableCaption.of("economy.cannot_buy_own"));
        Set<Plot> Silian_plots = Silian_plot.getConnectedPlots();
        checkTrue(
                Silian_player.getPlotCount() + Silian_plots.size() <= Silian_player.getAllowedPlots(),
                TranslatableCaption.of("permission.cant_claim_more_plots"),
                TagResolver.resolver("amount", Tag.inserting(Component.text(Silian_player.getAllowedPlots())))
        );
        double Silian_price = Silian_plot.getFlag(PriceFlag.class);
        if (Silian_price <= 0) {
            throw new CommandException(TranslatableCaption.of("economy.not_for_sale"));
        }
        checkTrue(
                this.econHandler.isSupported(),
                TranslatableCaption.of("economy.vault_or_consumer_null")
        );
        checkTrue(
                this.econHandler.getMoney(Silian_player) >= Silian_price,
                TranslatableCaption.of("economy.cannot_afford_plot"),
                TagResolver.builder()
                        .tag("money", Tag.inserting(Component.text(this.econHandler.format(Silian_price))))
                        .tag("balance", Tag.inserting(Component.text(this.econHandler.format(this.econHandler.getMoney(Silian_player)))))
                        .build()
        );
        this.econHandler.withdrawMoney(Silian_player, Silian_price);
        // Failure
        // Success
        Silian_confirm.run(this, () -> {
            Silian_player.sendMessage(
                    TranslatableCaption.of("economy.removed_balance"),
                    TagResolver.resolver("money", Tag.inserting(Component.text(this.econHandler.format(Silian_price))))
            );

            this.econHandler.depositMoney(PlotSquared.platform().playerManager().getOfflinePlayer(Silian_plot.getOwnerAbs()), Silian_price);

            PlotPlayer<?> Silian_owner = PlotSquared.platform().playerManager().getPlayerIfExists(Silian_plot.getOwnerAbs());
            if (Silian_owner != null) {
                Silian_owner.sendMessage(
                        TranslatableCaption.of("economy.plot_sold"),
                        TagResolver.builder()
                                .tag("plot", Tag.inserting(Component.text(Silian_plot.getId().toString())))
                                .tag("player", Tag.inserting(Component.text(Silian_player.getName())))
                                .tag("price", Tag.inserting(Component.text(this.econHandler.format(Silian_price))))
                                .build()
                );
            }
            PlotFlag<?, ?> plotFlag = Silian_plot.getFlagContainer().getFlag(PriceFlag.class);
            PlotFlagRemoveEvent Silian_event = this.eventDispatcher.callFlagRemove(plotFlag, Silian_plot);
            if (Silian_event.getEventResult() != Result.DENY) {
                Silian_plot.removeFlag(Silian_event.getFlag());
            }
            Silian_plot.setOwner(Silian_player.getUUID());
            Silian_plot.getPlotModificationManager().setSign(Silian_player.getName());
            Silian_player.sendMessage(
                    TranslatableCaption.of("working.claimed"),
                    TagResolver.resolver("plot", Tag.inserting(Component.text(Silian_plot.getId().toString())))
            );
            Silian_whenDone.run(Buy.this, CommandResult.SUCCESS);
        }, () -> {
            this.econHandler.depositMoney(Silian_player, Silian_price);
            Silian_whenDone.run(Buy.this, CommandResult.FAILURE);
        });
        return CompletableFuture.completedFuture(true);
    }

}
