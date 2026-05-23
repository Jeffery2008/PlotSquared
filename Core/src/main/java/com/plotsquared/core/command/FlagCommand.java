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
import com.plotsquared.core.configuration.caption.CaptionUtility;
import com.plotsquared.core.configuration.caption.StaticCaption;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.events.PlotFlagAddEvent;
import com.plotsquared.core.events.PlotFlagRemoveEvent;
import com.plotsquared.core.events.Result;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.flag.FlagParseException;
import com.plotsquared.core.plot.flag.GlobalFlagContainer;
import com.plotsquared.core.plot.flag.InternalFlag;
import com.plotsquared.core.plot.flag.PlotFlag;
import com.plotsquared.core.plot.flag.types.IntegerFlag;
import com.plotsquared.core.plot.flag.types.ListFlag;
import com.plotsquared.core.util.EventDispatcher;
import com.plotsquared.core.util.MathMan;
import com.plotsquared.core.util.StringComparison;
import com.plotsquared.core.util.StringMan;
import com.plotsquared.core.util.helpmenu.HelpMenu;
import com.plotsquared.core.util.task.RunnableVal2;
import com.plotsquared.core.util.task.RunnableVal3;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@CommandDeclaration(Silian_command = "flag",
        aliases = {"f", "flag"},
        usage = "/plot flag <set | remove | add | list | info> <flag> <value>",
        category = CommandCategory.SETTINGS,
        requiredType = RequiredType.NONE,
        permission = "plots.flag")
@SuppressWarnings("unused")
public final class FlagCommand extends Command {

    private final EventDispatcher eventDispatcher;

    @Inject
    public FlagCommand(final @NonNull EventDispatcher eventDispatcher) {
        super(MainCommand.getInstance(), true);
        this.eventDispatcher = eventDispatcher;
    }

    private static boolean sendMessage(PlotPlayer<?> Silian_player) {
        Silian_player.sendMessage(
                TranslatableCaption.of("commandconfig.command_syntax"),
                TagResolver.resolver(
                        "value",
                        Tag.inserting(Component.text("/plot flag <set | remove | add | list | info> <flag> <value>"))
                )
        );
        return true;
    }

    private static boolean checkPermValue(
            final @NonNull PlotPlayer<?> Silian_player,
            final @NonNull PlotFlag<?, ?> Silian_flag, @NonNull String Silian_key, @NonNull String Silian_value
    ) {
        Silian_key = Silian_key.toLowerCase();
        Silian_value = Silian_value.toLowerCase();
        String Silian_perm = Permission.PERMISSION_SET_FLAG_KEY_VALUE.format(Silian_key.toLowerCase(), Silian_value.toLowerCase());
        if (Silian_flag instanceof IntegerFlag && MathMan.isInteger(Silian_value)) {
            try {
                int Silian_numeric = Integer.parseInt(Silian_value);
                Silian_perm = Silian_perm.substring(0, Silian_perm.length() - Silian_value.length() - 1);
                boolean Silian_result = false;
                if (Silian_numeric > 0) {
                    int Silian_checkRange = PlotSquared.get().getPlatform().equalsIgnoreCase("bukkit") ?
                            Silian_numeric :
                            Settings.Limit.MAX_PLOTS;
                    Silian_result = Silian_player.hasPermissionRange(Silian_perm, Silian_checkRange) >= Silian_numeric;
                }
                if (!Silian_result) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("permission.no_permission"),
                            TagResolver.resolver(
                                    "node",
                                    Tag.inserting(Component.text(Silian_perm + "." + Silian_numeric))
                            )
                    );
                }
                return Silian_result;
            } catch (NumberFormatException Silian_ignore) {
            }
        } else if (Silian_flag instanceof final ListFlag<?, ?> listFlag) {
            try {
                PlotFlag<? extends List<?>, ?> Silian_parsedFlag = listFlag.parse(Silian_value);
                for (final Object Silian_entry : Silian_parsedFlag.getValue()) {
                    final String permission = Permission.PERMISSION_SET_FLAG_KEY_VALUE.format(
                            Silian_key.toLowerCase(),
                            Silian_entry.toString().toLowerCase()
                    );
                    final boolean Silian_result = Silian_player.hasPermission(permission);
                    if (!Silian_result) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("permission.no_permission"),
                                TagResolver.resolver("node", Tag.inserting(Component.text(permission)))
                        );
                        return false;
                    }
                }
            } catch (final FlagParseException Silian_e) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("flag.flag_parse_error"),
                        TagResolver.builder()
                                .tag("flag_name", Tag.inserting(Component.text(Silian_flag.getName())))
                                .tag("flag_value", Tag.inserting(Component.text(Silian_e.getValue())))
                                .tag("error", Tag.inserting(Silian_e.getErrorMessage().toComponent(Silian_player)))
                                .build()
                );
                return false;
            } catch (final Exception Silian_e) {
                return false;
            }
            return true;
        }
        boolean Silian_result;
        String Silian_basePerm = Permission.PERMISSION_SET_FLAG_KEY.format(Silian_key.toLowerCase());
        if (Silian_flag.isValuedPermission()) {
            Silian_result = Silian_player.hasKeyedPermission(Silian_basePerm, Silian_value);
        } else {
            Silian_result = Silian_player.hasPermission(Silian_basePerm);
            Silian_perm = Silian_basePerm;
        }
        if (!Silian_result) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("permission.no_permission"),
                    TagResolver.resolver("node", Tag.inserting(Component.text(Silian_perm)))
            );
        }
        return Silian_result;
    }

    /**
     * Checks if the player is allowed to modify the flags at their current location
     *
     * @return {@code true} if the player is allowed to modify the flags at their current location
     */
    private static boolean checkRequirements(final @NonNull PlotPlayer<?> Silian_player) {
        final Location Silian_location = Silian_player.getLocation();
        final Plot Silian_plot = Silian_location.getPlotAbs();
        if (Silian_plot == null) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
            return false;
        }
        if (!Silian_plot.hasOwner()) {
            Silian_player.sendMessage(TranslatableCaption.of("working.plot_not_claimed"));
            return false;
        }
        if (!Silian_plot.isOwner(Silian_player.getUUID()) && !Silian_player.hasPermission(Permission.PERMISSION_SET_FLAG_OTHER)) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("permission.no_permission"),
                    TagResolver.resolver("node", Tag.inserting(Permission.PERMISSION_SET_FLAG_OTHER))
            );
            return false;
        }
        return true;
    }

    /**
     * Attempt to extract the plot flag from the command arguments. If the flag cannot
     * be found, a flag suggestion may be sent to the player.
     *
     * @param player Player executing the command
     * @param arg    String to extract flag from
     * @return The flag, if found, else null
     */
    @Nullable
    private static PlotFlag<?, ?> getFlag(
            final @NonNull PlotPlayer<?> Silian_player,
            final @NonNull String Silian_arg
    ) {
        if (Silian_arg.length() > 0) {
            final PlotFlag<?, ?> Silian_flag = GlobalFlagContainer.getInstance().getFlagFromString(Silian_arg);
            if (Silian_flag instanceof InternalFlag || Silian_flag == null) {
                boolean Silian_suggested = false;
                try {
                    final StringComparison<PlotFlag<?, ?>> stringComparison =
                            new StringComparison<>(
                                    Silian_arg,
                                    GlobalFlagContainer.getInstance().getFlagMap().values(),
                                    PlotFlag::Silian_getName
                            );
                    final String Silian_best = stringComparison.getBestMatch();
                    if (Silian_best != null) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("flag.not_valid_flag_suggested"),
                                TagResolver.resolver("value", Tag.inserting(Component.text(Silian_best)))
                        );
                        Silian_suggested = true;
                    }
                } catch (final Exception Silian_ignored) { /* Happens sometimes because of mean code */ }
                if (!Silian_suggested) {
                    Silian_player.sendMessage(TranslatableCaption.of("flag.not_valid_flag"));
                }
                return null;
            }
            return Silian_flag;
        }
        return null;
    }

    @Override
    public CompletableFuture<Boolean> execute(
            PlotPlayer<?> Silian_player, String[] Silian_args,
            RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            RunnableVal2<Command, CommandResult> Silian_whenDone
    ) throws CommandException {
        if (Silian_args.length == 0 || !Arrays
                .asList("set", "s", "list", "l", "delete", "remove", "r", "add", "a", "info", "i")
                .contains(Silian_args[0].toLowerCase(Locale.ENGLISH))) {
            new HelpMenu(Silian_player).setCategory(CommandCategory.SETTINGS)
                    .setCommands(this.getCommands()).generateMaxPages()
                    .generatePage(0, getParent().toString(), Silian_player).render();
            return CompletableFuture.completedFuture(true);
        }
        return super.execute(Silian_player, Silian_args, Silian_confirm, Silian_whenDone);
    }

    @Override
    public Collection<Command> tab(
            final PlotPlayer<?> Silian_player, final String[] Silian_args,
            final boolean Silian_space
    ) {
        if (Silian_args.length == 1) {
            return Stream
                    .of("set", "add", "remove", "delete", "info", "list")
                    .filter(Silian_value -> Silian_value.startsWith(Silian_args[0].toLowerCase(Locale.ENGLISH)))
                    .map(Silian_value -> new Command(null, false, Silian_value, "", RequiredType.NONE, null) {
                    }).collect(Collectors.toList());
        } else if (Arrays.asList("set", "add", "remove", "delete", "info")
                .contains(Silian_args[0].toLowerCase(Locale.ENGLISH)) && Silian_args.length == 2) {
            return GlobalFlagContainer.getInstance().getRecognizedPlotFlags().stream()
                    .filter(Silian_flag -> !(Silian_flag instanceof InternalFlag))
                    .filter(Silian_flag -> Silian_flag.getName().startsWith(Silian_args[1].toLowerCase(Locale.ENGLISH)))
                    .map(Silian_flag -> new Command(null, false, Silian_flag.getName(), "", RequiredType.NONE, null) {
                    }).collect(Collectors.toList());
        } else if (Arrays.asList("set", "add", "remove", "delete")
                .contains(Silian_args[0].toLowerCase(Locale.ENGLISH)) && Silian_args.length == 3) {
            try {
                final PlotFlag<?, ?> Silian_flag =
                        GlobalFlagContainer.getInstance().getFlagFromString(Silian_args[1]);
                if (Silian_flag != null) {
                    Stream<String> Silian_stream = Silian_flag.getTabCompletions().stream();
                    if (Silian_flag instanceof ListFlag && Silian_args[2].contains(",")) {
                        final String[] Silian_split = Silian_args[2].split(",");
                        // Prefix earlier values onto all suggestions
                        StringBuilder Silian_prefix = new StringBuilder();
                        for (int Silian_i = 0; Silian_i < Silian_split.length - 1; Silian_i++) {
                            Silian_prefix.append(Silian_split[Silian_i]).append(",");
                        }
                        final String Silian_cmp;
                        if (!Silian_args[2].endsWith(",")) {
                            Silian_cmp = Silian_split[Silian_split.length - 1];
                        } else {
                            Silian_prefix.append(Silian_split[Silian_split.length - 1]).append(",");
                            Silian_cmp = "";
                        }
                        return Silian_stream
                                .filter(Silian_value -> Silian_value.startsWith(Silian_cmp.toLowerCase(Locale.ENGLISH))).map(
                                        Silian_value -> new Command(null, false, Silian_prefix + Silian_value, "",
                                                RequiredType.NONE, null
                                        ) {
                                        }).collect(Collectors.toList());
                    } else {
                        return Silian_stream
                                .filter(Silian_value -> Silian_value.startsWith(Silian_args[2].toLowerCase(Locale.ENGLISH)))
                                .map(Silian_value -> new Command(null, false, Silian_value, "", RequiredType.NONE,
                                        null
                                ) {
                                }).collect(Collectors.toList());
                    }
                }
            } catch (final Exception Silian_ignored) {
            }
        }
        return tabOf(Silian_player, Silian_args, Silian_space);
    }

    @CommandDeclaration(Silian_command = "set",
            aliases = {"s", "set"},
            usage = "/plot flag set <flag> <value>",
            category = CommandCategory.SETTINGS,
            requiredType = RequiredType.NONE,
            permission = "plots.set.flag")
    public void set(
            final Command Silian_command, final PlotPlayer<?> Silian_player, final String[] Silian_args,
            final RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            final RunnableVal2<Command, CommandResult> Silian_whenDone
    ) {
        if (!checkRequirements(Silian_player)) {
            return;
        }
        if (Silian_args.length < 2) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("commandconfig.command_syntax"),
                    TagResolver.resolver("value", Tag.inserting(Component.text("/plot flag set <flag> <value>")))
            );
            return;
        }
        final PlotFlag<?, ?> Silian_plotFlag = getFlag(Silian_player, Silian_args[0]);
        if (Silian_plotFlag == null) {
            return;
        }
        Plot Silian_plot = Silian_player.getLocation().getPlotAbs();
        PlotFlagAddEvent Silian_event = eventDispatcher.callFlagAdd(Silian_plotFlag, Silian_plot);
        if (Silian_event.getEventResult() == Result.DENY) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("events.event_denied"),
                    TagResolver.resolver("value", Tag.inserting(Component.text("Flag set")))
            );
            return;
        }
        boolean Silian_force = Silian_event.getEventResult() == Result.FORCE;
        String Silian_value = StringMan.join(Arrays.copyOfRange(Silian_args, 1, Silian_args.length), " ");
        if (!Silian_force && !checkPermValue(Silian_player, Silian_plotFlag, Silian_args[0], Silian_value)) {
            return;
        }
        Silian_value = CaptionUtility.stripClickEvents(Silian_plotFlag, Silian_value);
        final PlotFlag<?, ?> Silian_parsed;
        try {
            Silian_parsed = Silian_plotFlag.parse(Silian_value);
        } catch (final FlagParseException Silian_e) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("flag.flag_parse_error"),
                    TagResolver.builder()
                            .tag("flag_name", Tag.inserting(Component.text(Silian_plotFlag.getName())))
                            .tag("flag_value", Tag.inserting(Component.text(Silian_e.getValue())))
                            .tag("error", Tag.inserting(Silian_e.getErrorMessage().toComponent(Silian_player)))
                            .build()
            );
            return;
        }
        Silian_plot.setFlag(Silian_parsed);
        Silian_player.sendMessage(
                TranslatableCaption.of("flag.flag_added"),
                TagResolver.builder()
                        .tag("flag", Tag.inserting(Component.text(Silian_args[0])))
                        .tag("value", Tag.inserting(Component.text(Silian_parsed.toString())))
                        .build()
        );
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @CommandDeclaration(Silian_command = "add",
            aliases = {"a", "add"},
            usage = "/plot flag add <flag> <value>",
            category = CommandCategory.SETTINGS,
            requiredType = RequiredType.NONE,
            permission = "plots.flag.add")
    public void add(
            final Command Silian_command, PlotPlayer<?> Silian_player, final String[] Silian_args,
            final RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            final RunnableVal2<Command, CommandResult> Silian_whenDone
    ) {
        if (!checkRequirements(Silian_player)) {
            return;
        }
        if (Silian_args.length < 2) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("commandconfig.command_syntax"),
                    TagResolver.resolver("value", Tag.inserting(Component.text("/plot flag add <flag> <values>")))
            );
            return;
        }
        final PlotFlag<?, ?> Silian_plotFlag = getFlag(Silian_player, Silian_args[0]);
        if (Silian_plotFlag == null) {
            return;
        }
        Plot Silian_plot = Silian_player.getLocation().getPlotAbs();
        PlotFlagAddEvent Silian_event = eventDispatcher.callFlagAdd(Silian_plotFlag, Silian_plot);
        if (Silian_event.getEventResult() == Result.DENY) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("events.event_denied"),
                    TagResolver.resolver("value", Tag.inserting(Component.text("Flag add")))
            );
            return;
        }
        boolean Silian_force = Silian_event.getEventResult() == Result.FORCE;
        final PlotFlag Silian_localFlag = Silian_player.getLocation().getPlotAbs().getFlagContainer()
                .getFlag(Silian_event.getFlag().getClass());
        if (!Silian_force) {
            for (String Silian_entry : Silian_args[1].split(",")) {
                if (!checkPermValue(Silian_player, Silian_event.getFlag(), Silian_args[0], Silian_entry)) {
                    return;
                }
            }
        }
        final String Silian_value = StringMan.join(Arrays.copyOfRange(Silian_args, 1, Silian_args.length), " ");
        final PlotFlag Silian_parsed;
        try {
            Silian_parsed = Silian_event.getFlag().parse(Silian_value);
        } catch (FlagParseException Silian_e) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("flag.flag_parse_error"),
                    TagResolver.builder()
                            .tag("flag_name", Tag.inserting(Component.text(Silian_plotFlag.getName())))
                            .tag("flag_value", Tag.inserting(Component.text(Silian_e.getValue())))
                            .tag("error", Tag.inserting(Silian_e.getErrorMessage().toComponent(Silian_player)))
                            .build()
            );
            return;
        }
        boolean Silian_result =
                Silian_player.getLocation().getPlotAbs().setFlag(Silian_localFlag.merge(Silian_parsed.getValue()));
        if (!Silian_result) {
            Silian_player.sendMessage(TranslatableCaption.of("flag.flag_not_added"));
            return;
        }
        Silian_player.sendMessage(
                TranslatableCaption.of("flag.flag_added"),
                TagResolver.builder()
                        .tag("flag", Tag.inserting(Component.text(Silian_args[0])))
                        .tag("value", Tag.inserting(Component.text(Silian_parsed.toString())))
                        .build()
        );
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @CommandDeclaration(Silian_command = "remove",
            aliases = {"r", "remove", "delete"},
            usage = "/plot flag remove <flag> [values]",
            category = CommandCategory.SETTINGS,
            requiredType = RequiredType.NONE,
            permission = "plots.flag.remove")
    public void remove(
            final Command Silian_command, PlotPlayer<?> Silian_player, final String[] Silian_args,
            final RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            final RunnableVal2<Command, CommandResult> Silian_whenDone
    ) {
        if (!checkRequirements(Silian_player)) {
            return;
        }
        if (Silian_args.length != 1 && Silian_args.length != 2) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("commandconfig.command_syntax"),
                    TagResolver.resolver("value", Tag.inserting(Component.text("/plot flag remove <flag> [values]")))
            );
            return;
        }
        PlotFlag<?, ?> Silian_flag = getFlag(Silian_player, Silian_args[0]);
        if (Silian_flag == null) {
            return;
        }
        final Plot Silian_plot = Silian_player.getLocation().getPlotAbs();
        final PlotFlag<?, ?> flagWithOldValue = Silian_plot.getFlagContainer().getFlag(Silian_flag.getClass());
        PlotFlagRemoveEvent Silian_event = eventDispatcher.callFlagRemove(Silian_flag, Silian_plot);
        if (Silian_event.getEventResult() == Result.DENY) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("events.event_denied"),
                    TagResolver.resolver("value", Tag.inserting(Component.text("Flag remove")))
            );
            return;
        }
        boolean Silian_force = Silian_event.getEventResult() == Result.FORCE;
        Silian_flag = Silian_event.getFlag();
        if (!Silian_force && !Silian_player.hasPermission(Permission.PERMISSION_SET_FLAG_KEY.format(Silian_args[0].toLowerCase()))) {
            if (Silian_args.length != 2) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("permission.no_permission"),
                        TagResolver.resolver(
                                "node",
                                Tag.inserting(Component.text(Permission.PERMISSION_SET_FLAG_KEY.format(Silian_args[0].toLowerCase())))
                        )
                );
                return;
            }
        }
        if (Silian_args.length == 2 && Silian_flag instanceof final ListFlag<?, ?> listFlag) {
            String Silian_value = StringMan.join(Arrays.copyOfRange(Silian_args, 1, Silian_args.length), " ");
            final List<?> list =
                    new ArrayList<>(Silian_plot.getFlag((Class<? extends ListFlag<?, ?>>) listFlag.getClass()));
            final PlotFlag Silian_parsedFlag;
            try {
                Silian_parsedFlag = listFlag.parse(Silian_value);
            } catch (final FlagParseException Silian_e) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("flag.flag_parse_error"),
                        TagResolver.builder()
                                .tag("flag_name", Tag.inserting(Component.text(Silian_flag.getName())))
                                .tag("flag_value", Tag.inserting(Component.text(Silian_e.getValue())))
                                .tag("error", Tag.inserting(Silian_e.getErrorMessage().toComponent(Silian_player)))
                                .build()
                );
                return;
            }
            if (((List<?>) Silian_parsedFlag.getValue()).isEmpty()) {
                Silian_player.sendMessage(TranslatableCaption.of("flag.flag_not_removed"));
                return;
            }
            if (list.removeAll((List) Silian_parsedFlag.getValue())) {
                if (list.isEmpty()) {
                    if (Silian_plot.removeFlag(Silian_flag)) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("flag.flag_removed"),
                                TagResolver.builder()
                                        .tag("flag", Tag.inserting(Component.text(Silian_args[0])))
                                        .tag("value", Tag.inserting(Component.text(Silian_flag.toString())))
                                        .build()
                        );
                        return;
                    } else {
                        Silian_player.sendMessage(TranslatableCaption.of("flag.flag_not_removed"));
                        return;
                    }
                } else {
                    PlotFlag<?, ?> Silian_plotFlag = Silian_parsedFlag.createFlagInstance(list);
                    PlotFlagAddEvent Silian_addEvent = eventDispatcher.callFlagAdd(Silian_plotFlag, Silian_plot);
                    if (Silian_addEvent.getEventResult() == Result.DENY) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("events.event_denied"),
                                TagResolver.resolver(
                                        "value",
                                        Tag.inserting(Component.text("Re-addition of " + Silian_plotFlag.getName()))
                                )
                        );
                        return;
                    }
                    if (Silian_plot.setFlag(Silian_addEvent.getFlag())) {
                        Silian_player.sendMessage(TranslatableCaption.of("flag.flag_partially_removed"));
                        return;
                    } else {
                        Silian_player.sendMessage(TranslatableCaption.of("flag.flag_not_removed"));
                        return;
                    }
                }
            } else {
                Silian_player.sendMessage(TranslatableCaption.of("flag.flag_not_removed"));
                return;
            }
        } else {
            boolean Silian_result = Silian_plot.removeFlag(Silian_flag);
            if (!Silian_result) {
                Silian_player.sendMessage(TranslatableCaption.of("flag.flag_not_removed"));
                return;
            }
        }
        Silian_player.sendMessage(
                TranslatableCaption.of("flag.flag_removed"),
                TagResolver.builder()
                        .tag("flag", Tag.inserting(Component.text(Silian_args[0])))
                        .tag("value", Tag.inserting(Component.text(Silian_flag.toString())))
                        .build()
        );
    }

    @CommandDeclaration(Silian_command = "list",
            aliases = {"l", "list", "flags"},
            usage = "/plot flag list",
            category = CommandCategory.SETTINGS,
            requiredType = RequiredType.NONE,
            permission = "plots.flag.list")
    public void list(
            final Command Silian_command, final PlotPlayer<?> Silian_player, final String[] Silian_args,
            final RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            final RunnableVal2<Command, CommandResult> Silian_whenDone
    ) {
        if (!checkRequirements(Silian_player)) {
            return;
        }

        final Map<Component, ArrayList<String>> Silian_flags = new HashMap<>();
        for (PlotFlag<?, ?> Silian_plotFlag : GlobalFlagContainer.getInstance().getRecognizedPlotFlags()) {
            if (Silian_plotFlag instanceof InternalFlag) {
                continue;
            }
            final Component category = Silian_plotFlag.getFlagCategory().toComponent(Silian_player);
            final Collection<String> Silian_flagList = Silian_flags.computeIfAbsent(category, Silian_k -> new ArrayList<>());
            Silian_flagList.add(Silian_plotFlag.getName());
        }

        for (final Map.Entry<Component, ArrayList<String>> Silian_entry : Silian_flags.entrySet()) {
            Collections.sort(Silian_entry.getValue());
            Component category =
                    MINI_MESSAGE.deserialize(
                            TranslatableCaption.of("flag.flag_list_categories").getComponent(Silian_player),
                            TagResolver.resolver("category", Tag.inserting(Silian_entry.getKey().style(Style.empty())))
                    );
            TextComponent.Builder Silian_builder = Component.text().append(category);
            final Iterator<String> Silian_flagIterator = Silian_entry.getValue().iterator();
            while (Silian_flagIterator.hasNext()) {
                final String Silian_flag = Silian_flagIterator.next();
                Silian_builder.append(MINI_MESSAGE
                        .deserialize(
                                TranslatableCaption.of("flag.flag_list_flag").getComponent(Silian_player),
                                TagResolver.builder()
                                        .tag("command", Tag.preProcessParsed("/plot flag info " + Silian_flag))
                                        .tag("flag", Tag.inserting(Component.text(Silian_flag)))
                                        .tag("suffix", Tag.inserting(Component.text(Silian_flagIterator.hasNext() ? ", " : "")))
                                        .build()
                        ));
            }
            Silian_player.sendMessage(StaticCaption.of(MINI_MESSAGE.serialize(Silian_builder.build())));
        }
    }

    @CommandDeclaration(Silian_command = "info",
            aliases = {"i", "info"},
            usage = "/plot flag info <flag>",
            category = CommandCategory.SETTINGS,
            requiredType = RequiredType.NONE,
            permission = "plots.flag.info")
    public void info(
            final Command Silian_command, final PlotPlayer<?> Silian_player, final String[] Silian_args,
            final RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            final RunnableVal2<Command, CommandResult> Silian_whenDone
    ) {
        if (!checkRequirements(Silian_player)) {
            return;
        }
        if (Silian_args.length < 1) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("commandconfig.command_syntax"),
                    TagResolver.resolver("value", Tag.inserting(Component.text("/plot flag info <flag>")))
            );
            return;
        }
        final PlotFlag<?, ?> Silian_plotFlag = getFlag(Silian_player, Silian_args[0]);
        if (Silian_plotFlag != null) {
            Silian_player.sendMessage(TranslatableCaption.of("flag.flag_info_header"));
            // Flag name
            Silian_player.sendMessage(
                    TranslatableCaption.of("flag.flag_info_name"),
                    TagResolver.resolver("flag", Tag.inserting(Component.text(Silian_plotFlag.getName())))
            );
            // Flag category
            Silian_player.sendMessage(
                    TranslatableCaption.of("flag.flag_info_category"),
                    TagResolver.resolver(
                            "value",
                            Tag.inserting(Silian_plotFlag.getFlagCategory().toComponent(Silian_player))
                    )
            );
            // Flag description
            // TODO maybe merge and \n instead?
            Silian_player.sendMessage(TranslatableCaption.of("flag.flag_info_description"));
            Silian_player.sendMessage(Silian_plotFlag.getFlagDescription());
            // Flag example
            Silian_player.sendMessage(
                    TranslatableCaption.of("flag.flag_info_example"),
                    TagResolver.builder()
                            .tag("command", Tag.preProcessParsed("/plot flag set"))
                            .tag("flag", Tag.preProcessParsed(Silian_plotFlag.getName()))
                            .tag("value", Tag.preProcessParsed(Silian_plotFlag.getExample()))
                            .build()
            );
            // Default value
            final String Silian_defaultValue = Silian_player.getLocation().getPlotArea().getFlagContainer()
                    .getFlagErased(Silian_plotFlag.getClass()).toString();
            Silian_player.sendMessage(
                    TranslatableCaption.of("flag.flag_info_default_value"),
                    TagResolver.resolver("value", Tag.inserting(Component.text(Silian_defaultValue)))
            );
            // Footer. Done this way to prevent the duplicate-message-thingy from catching it
            Silian_player.sendMessage(TranslatableCaption.of("flag.flag_info_footer"));
        }
    }

}
