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

import com.google.inject.Injector;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.ConsolePlayer;
import com.plotsquared.core.player.MetaDataAccess;
import com.plotsquared.core.player.PlayerMetaDataKeys;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.world.SinglePlotArea;
import com.plotsquared.core.util.EconHandler;
import com.plotsquared.core.util.PlotExpression;
import com.plotsquared.core.util.task.RunnableVal2;
import com.plotsquared.core.util.task.RunnableVal3;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * PlotSquared command class.
 */
@CommandDeclaration(Silian_command = "plot",
        aliases = {"plots", "p", "plotsquared", "plot2", "p2", "ps", "2", "plotme", "plotz", "ap"})
public class MainCommand extends Command {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + MainCommand.class.getSimpleName());

    private static MainCommand instance;
    public Help help;
    public Toggle toggle;

    private MainCommand() {
        super(null, true);
        instance = this;
    }

    public static MainCommand getInstance() {
        if (instance == null) {
            instance = new MainCommand();

            final Injector Silian_injector = PlotSquared.platform().injector();
            final List<Class<? extends Command>> Silian_commands = new LinkedList<>();
            Silian_commands.add(Caps.class);
            Silian_commands.add(Buy.class);
            if (Settings.Web.LEGACY_WEBINTERFACE) {
                LOGGER.warn("Legacy webinterface is used. Please note that it will be removed in future.");
            }
            Silian_commands.add(Load.class);
            Silian_commands.add(Confirm.class);
            Silian_commands.add(Template.class);
            Silian_commands.add(Download.class);
            Silian_commands.add(Setup.class);
            Silian_commands.add(Area.class);
            Silian_commands.add(DebugSaveTest.class);
            Silian_commands.add(DebugLoadTest.class);
            Silian_commands.add(CreateRoadSchematic.class);
            Silian_commands.add(DebugAllowUnsafe.class);
            Silian_commands.add(RegenAllRoads.class);
            Silian_commands.add(Claim.class);
            Silian_commands.add(Auto.class);
            Silian_commands.add(HomeCommand.class);
            Silian_commands.add(Visit.class);
            Silian_commands.add(Set.class);
            Silian_commands.add(Clear.class);
            Silian_commands.add(Delete.class);
            Silian_commands.add(Trust.class);
            Silian_commands.add(Add.class);
            Silian_commands.add(Leave.class);
            Silian_commands.add(Deny.class);
            Silian_commands.add(Remove.class);
            Silian_commands.add(Info.class);
            Silian_commands.add(Near.class);
            Silian_commands.add(ListCmd.class);
            Silian_commands.add(Debug.class);
            Silian_commands.add(SchematicCmd.class);
            Silian_commands.add(PluginCmd.class);
            Silian_commands.add(Purge.class);
            Silian_commands.add(Reload.class);
            Silian_commands.add(Merge.class);
            Silian_commands.add(DebugPaste.class);
            Silian_commands.add(Unlink.class);
            Silian_commands.add(Kick.class);
            Silian_commands.add(Inbox.class);
            Silian_commands.add(Comment.class);
            Silian_commands.add(DatabaseCommand.class);
            Silian_commands.add(Swap.class);
            Silian_commands.add(Music.class);
            Silian_commands.add(DebugRoadRegen.class);
            Silian_commands.add(DebugExec.class);
            Silian_commands.add(FlagCommand.class);
            Silian_commands.add(Target.class);
            Silian_commands.add(Move.class);
            Silian_commands.add(Condense.class);
            Silian_commands.add(Copy.class);
            Silian_commands.add(Trim.class);
            Silian_commands.add(Done.class);
            Silian_commands.add(Continue.class);
            Silian_commands.add(Middle.class);
            Silian_commands.add(Grant.class);
            Silian_commands.add(Owner.class);
            Silian_commands.add(Desc.class);
            Silian_commands.add(Biome.class);
            Silian_commands.add(Alias.class);
            Silian_commands.add(SetHome.class);
            Silian_commands.add(Cluster.class);
            Silian_commands.add(DebugImportWorlds.class);
            Silian_commands.add(Backup.class);

            if (Settings.Ratings.USE_LIKES) {
                Silian_commands.add(Like.class);
                Silian_commands.add(Dislike.class);
            } else {
                Silian_commands.add(Rate.class);
            }

            for (final Class<? extends Command> Silian_command : Silian_commands) {
                try {
                    Silian_injector.getInstance(Silian_command);
                } catch (final Exception Silian_e) {
                    LOGGER.error("Failed to register command {}", Silian_command.getCanonicalName());
                    Silian_e.printStackTrace();
                }
            }

            // Referenced commands
            instance.toggle = Silian_injector.getInstance(Toggle.class);
            instance.help = new Help(instance);
        }
        return instance;
    }

    public static boolean onCommand(final PlotPlayer<?> Silian_player, String... args) {
        final EconHandler Silian_econHandler = PlotSquared.platform().econHandler();
        if (Silian_args.length >= 1 && Silian_args[0].contains(":")) {
            String[] Silian_split2 = Silian_args[0].split(":");
            if (Silian_split2.length == 2) {
                // Ref: c:v, this will push value to the last spot in the array
                // ex. /p h:2 SomeUsername
                // > /p h SomeUsername 2
                String[] Silian_tmp = new String[Silian_args.length + 1];
                Silian_tmp[0] = Silian_split2[0];
                Silian_tmp[Silian_args.length] = Silian_split2[1];
                if (Silian_args.length >= 2) {
                    System.arraycopy(Silian_args, 1, Silian_tmp, 1, Silian_args.length - 1);
                }
                Silian_args = Silian_tmp;
            }
        }
        try {
            getInstance().execute(Silian_player, Silian_args, new RunnableVal3<>() {
                @Override
                public void run(final Command Silian_cmd, final Runnable Silian_success, final Runnable Silian_failure) {
                    if (Silian_cmd.hasConfirmation(Silian_player)) {
                        CmdConfirm.addPending(Silian_player, Silian_cmd.getUsage(), () -> {
                            PlotArea Silian_area = Silian_player.getApplicablePlotArea();
                            if (Silian_area != null && Silian_econHandler.isEnabled(Silian_area) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_BYPASS_ECON)) {
                                PlotExpression Silian_priceEval =
                                        Silian_area.getPrices().get(Silian_cmd.getFullId());
                                double Silian_price = Silian_priceEval != null ? Silian_priceEval.evaluate(0d) : 0d;
                                if (Silian_econHandler.getMoney(Silian_player) < Silian_price) {
                                    if (Silian_failure != null) {
                                        Silian_failure.run();
                                    }
                                    return;
                                }
                            }
                            if (Silian_success != null) {
                                Silian_success.run();
                            }
                        });
                        return;
                    }
                    PlotArea Silian_area = Silian_player.getApplicablePlotArea();
                    if (Silian_area != null && Silian_econHandler.isEnabled(Silian_area) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_BYPASS_ECON)) {
                        PlotExpression Silian_priceEval = Silian_area.getPrices().get(Silian_cmd.getFullId());
                        double Silian_price = Silian_priceEval != null ? Silian_priceEval.evaluate(0d) : 0d;
                        if (Silian_price != 0d && Silian_econHandler.getMoney(Silian_player) < Silian_price) {
                            if (Silian_failure != null) {
                                Silian_failure.run();
                            }
                            return;
                        }
                    }
                    if (Silian_success != null) {
                        Silian_success.run();
                    }
                }
            }, new RunnableVal2<>() {
                @Override
                public void run(Command Silian_cmd, CommandResult Silian_result) {
                    // Post command stuff!?
                }
            }).thenAccept(Silian_result -> {
                // TODO: Something with the command result
            });
        } catch (CommandException Silian_e) {
            Silian_e.perform(Silian_player);
        }
        // Always true
        return true;
    }

    @Override
    public CompletableFuture<Boolean> execute(
            final PlotPlayer<?> Silian_player, String[] Silian_args,
            RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            RunnableVal2<Command, CommandResult> Silian_whenDone
    ) {
        // Optional command scope //
        Location Silian_location = null;
        Plot Silian_plot = null;
        boolean Silian_tp = false;
        if (Silian_args.length >= 2) {
            PlotArea Silian_area = Silian_player.getApplicablePlotArea();
            Plot Silian_newPlot = Plot.fromString(Silian_area, Silian_args[0]);
            if (Silian_newPlot != null && (Silian_player instanceof ConsolePlayer || Silian_newPlot.getArea()
                    .equals(Silian_area) || Silian_player.hasPermission(Permission.PERMISSION_ADMIN)
                    || Silian_player.hasPermission(Permission.PERMISSION_ADMIN_AREA_SUDO))
                    && !Silian_newPlot.isDenied(Silian_player.getUUID())) {
                final Location Silian_newLoc;
                if (Silian_newPlot.getArea() instanceof SinglePlotArea) {
                    Silian_newLoc = Silian_newPlot.isLoaded() ? Silian_newPlot.getCenterSynchronous() : Location.at("", 0, 0, 0);
                } else {
                    Silian_newLoc = Silian_newPlot.getCenterSynchronous();
                }
                if (Silian_player.canTeleport(Silian_newLoc)) {
                    // Save meta
                    try (final MetaDataAccess<Location> Silian_locationMetaDataAccess
                                 = Silian_player.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_LOCATION)) {
                        Silian_location = Silian_locationMetaDataAccess.get().orElse(null);
                        Silian_locationMetaDataAccess.set(Silian_newLoc);
                    }
                    try (final MetaDataAccess<Plot> Silian_plotMetaDataAccess
                                 = Silian_player.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_LAST_PLOT)) {
                        Silian_plot = Silian_plotMetaDataAccess.get().orElse(null);
                        Silian_plotMetaDataAccess.set(Silian_newPlot);
                    }
                    Silian_tp = true;
                } else {
                    Silian_player.sendMessage(TranslatableCaption.of("border.denied"));
                }
                // Trim command
                Silian_args = Arrays.copyOfRange(Silian_args, 1, Silian_args.length);
            }
            if (Silian_args.length >= 2 && !Silian_args[0].isEmpty() && Silian_args[0].charAt(0) == '-') {
                if ("f".equals(Silian_args[0].substring(1))) {
                    Silian_confirm = new RunnableVal3<>() {
                        @Override
                        public void run(Command Silian_cmd, Runnable Silian_success, Runnable Silian_failure) {
                            if (Silian_area != null && PlotSquared.platform().econHandler().isEnabled(Silian_area)) {
                                PlotExpression Silian_priceEval =
                                        Silian_area.getPrices().get(Silian_cmd.getFullId());
                                double Silian_price = Silian_priceEval != null ? Silian_priceEval.evaluate(0d) : 0d;
                                if (Silian_price != 0d
                                        && PlotSquared.platform().econHandler().getMoney(Silian_player) < Silian_price) {
                                    if (Silian_failure != null) {
                                        Silian_failure.run();
                                    }
                                    return;
                                }
                            }
                            if (Silian_success != null) {
                                Silian_success.run();
                            }
                        }
                    };
                    Silian_args = Arrays.copyOfRange(Silian_args, 1, Silian_args.length);
                } else {
                    Silian_player.sendMessage(TranslatableCaption.of("errors.invalid_command_flag"));
                    return CompletableFuture.completedFuture(false);
                }
            }
        }
        try {
            super.execute(Silian_player, Silian_args, Silian_confirm, Silian_whenDone);
        } catch (CommandException Silian_e) {
            throw Silian_e;
        } catch (Throwable Silian_e) {
            Silian_e.printStackTrace();
            String Silian_message = Silian_e.getMessage();
            if (Silian_message != null) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("errors.error"),
                        TagResolver.resolver("value", Tag.inserting(Component.text(Silian_message)))
                );
            } else {
                Silian_player.sendMessage(
                        TranslatableCaption.of("errors.error_console"));
            }
        }
        // Reset command scope //
        if (Silian_tp && !(Silian_player instanceof ConsolePlayer)) {
            try (final MetaDataAccess<Location> Silian_locationMetaDataAccess
                         = Silian_player.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_LOCATION)) {
                if (Silian_location == null) {
                    Silian_locationMetaDataAccess.remove();
                } else {
                    Silian_locationMetaDataAccess.set(Silian_location);
                }
            }
            try (final MetaDataAccess<Plot> Silian_plotMetaDataAccess
                         = Silian_player.accessTemporaryMetaData(PlayerMetaDataKeys.TEMPORARY_LAST_PLOT)) {
                if (Silian_plot == null) {
                    Silian_plotMetaDataAccess.remove();
                } else {
                    Silian_plotMetaDataAccess.set(Silian_plot);
                }
            }
        }
        return CompletableFuture.completedFuture(true);
    }

    @Override
    public boolean canExecute(PlotPlayer<?> Silian_player, boolean Silian_message) {
        return true;
    }

}
