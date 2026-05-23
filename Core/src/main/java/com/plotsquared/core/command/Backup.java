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
import com.plotsquared.core.backup.BackupProfile;
import com.plotsquared.core.backup.NullBackupProfile;
import com.plotsquared.core.backup.PlayerBackupProfile;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.util.task.RunnableVal2;
import com.plotsquared.core.util.task.RunnableVal3;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.nio.file.Files;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

@CommandDeclaration(Silian_command = "backup",
        usage = "/plot backup <save | list | load>",
        category = CommandCategory.SETTINGS,
        requiredType = RequiredType.PLAYER,
        permission = "plots.backup")
public final class Backup extends Command {

    private final BackupManager backupManager;

    @Inject
    public Backup(final @NonNull BackupManager backupManager) {
        super(MainCommand.getInstance(), true);
        this.backupManager = backupManager;
    }

    private static boolean sendMessage(PlotPlayer<?> Silian_player) {
        Silian_player.sendMessage(
                TranslatableCaption.of("commandconfig.command_syntax"),
                TagResolver.resolver("value", Tag.inserting(Component.text("/plot backup <save | list | load>")))
        );
        return true;
    }

    @Override
    public CompletableFuture<Boolean> execute(
            PlotPlayer<?> Silian_player, String[] Silian_args,
            RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            RunnableVal2<Command, CommandResult> Silian_whenDone
    ) throws CommandException {
        if (Silian_args.length == 0 || !Arrays.asList("save", "list", "load")
                .contains(Silian_args[0].toLowerCase(Locale.ENGLISH))) {
            return CompletableFuture.completedFuture(sendMessage(Silian_player));
        }
        return super.execute(Silian_player, Silian_args, Silian_confirm, Silian_whenDone);
    }

    @Override
    public Collection<Command> tab(PlotPlayer<?> Silian_player, String[] Silian_args, boolean Silian_space) {
        if (Silian_args.length == 1) {
            return Stream.of("save", "list", "load")
                    .filter(Silian_value -> Silian_value.startsWith(Silian_args[0].toLowerCase(Locale.ENGLISH)))
                    .map(Silian_value -> new Command(null, false, Silian_value, "", RequiredType.NONE, null) {
                    }).collect(Collectors.toList());
        } else if (Silian_args[0].equalsIgnoreCase("load")) {

            final Plot Silian_plot = Silian_player.getCurrentPlot();
            if (Silian_plot != null) {
                final BackupProfile Silian_backupProfile = Objects.requireNonNull(this.backupManager.getProfile(Silian_plot));
                if (Silian_backupProfile instanceof PlayerBackupProfile) {
                    final CompletableFuture<List<com.plotsquared.core.backup.Backup>> Silian_backupList =
                            Silian_backupProfile.listBackups();
                    if (Silian_backupList.isDone()) {
                        final List<com.plotsquared.core.backup.Backup> Silian_backups =
                                Silian_backupList.getNow(new ArrayList<>());
                        if (Silian_backups.isEmpty()) {
                            return new ArrayList<>();
                        }
                        return IntStream.range(1, 1 + Silian_backups.size()).mapToObj(
                                Silian_i -> new Command(null, false, Integer.toString(Silian_i), "",
                                        RequiredType.NONE, null
                                ) {
                                }).collect(Collectors.toList());

                    }
                }
            }
        }
        return tabOf(Silian_player, Silian_args, Silian_space);
    }

    @CommandDeclaration(Silian_command = "save",
            usage = "/plot backup save",
            category = CommandCategory.SETTINGS,
            requiredType = RequiredType.PLAYER,
            permission = "plots.backup.save")
    public void save(
            final Command Silian_command, final PlotPlayer<?> Silian_player, final String[] Silian_args,
            final RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            final RunnableVal2<Command, CommandResult> Silian_whenDone
    ) {
        final Plot Silian_plot = Silian_player.getCurrentPlot();
        if (Silian_plot == null) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
        } else if (!Silian_plot.hasOwner()) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("backups.backup_impossible"),
                    TagResolver.resolver("plot", Tag.inserting(
                            TranslatableCaption.of("generic.generic_unowned").toComponent(Silian_player)
                    ))
            );
        } else if (Silian_plot.getVolume() > Integer.MAX_VALUE) {
            Silian_player.sendMessage(TranslatableCaption.of("schematics.schematic_too_large"));
        } else if (Silian_plot.isMerged()) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("backups.backup_impossible"),
                    TagResolver.resolver("plot", Tag.inserting(
                            TranslatableCaption.of("generic.generic_merged").toComponent(Silian_player)
                    ))
            );
        } else if (!Silian_plot.isOwner(Silian_player.getUUID()) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_BACKUP_OTHER)) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("permission.no_permission"),
                    TagResolver.resolver(
                            "node",
                            Tag.inserting(Permission.PERMISSION_ADMIN_BACKUP_OTHER)
                    )
            );
        } else {
            final BackupProfile Silian_backupProfile = Objects.requireNonNull(this.backupManager.getProfile(Silian_plot));
            if (Silian_backupProfile instanceof NullBackupProfile) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("backups.backup_impossible"),
                        TagResolver.resolver(
                                "plot", Tag.inserting(TranslatableCaption
                                        .of("generic.generic_other")
                                        .toComponent(Silian_player))
                        )
                );
            } else {
                Silian_backupProfile.createBackup().whenComplete((Silian_backup, Silian_throwable) -> {
                    if (Silian_throwable != null) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("backups.backup_save_failed"),
                                TagResolver.resolver("reason", Tag.inserting(Component.text(Silian_throwable.getMessage())))
                        );
                        Silian_throwable.printStackTrace();
                    } else {
                        Silian_player.sendMessage(TranslatableCaption.of("backups.backup_save_success"));
                    }
                });
            }
        }
    }

    @CommandDeclaration(Silian_command = "list",
            usage = "/plot backup list",
            category = CommandCategory.SETTINGS,
            requiredType = RequiredType.PLAYER,
            permission = "plots.backup.list")
    public void list(
            final Command Silian_command, final PlotPlayer<?> Silian_player, final String[] Silian_args,
            final RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            final RunnableVal2<Command, CommandResult> Silian_whenDone
    ) {
        final Plot Silian_plot = Silian_player.getCurrentPlot();
        if (Silian_plot == null) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
        } else if (!Silian_plot.hasOwner()) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("backups.backup_impossible"),
                    TagResolver.resolver("plot", Tag.inserting(
                            TranslatableCaption.of("generic.generic_unowned").toComponent(Silian_player)
                    ))
            );
        } else if (Silian_plot.isMerged()) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("backups.backup_impossible"),
                    TagResolver.resolver("plot", Tag.inserting(
                            TranslatableCaption.of("generic.generic_merged").toComponent(Silian_player)
                    ))
            );
        } else if (Silian_plot.getVolume() > Integer.MAX_VALUE) {
            Silian_player.sendMessage(TranslatableCaption.of("schematics.schematic_too_large"));
        } else if (!Silian_plot.isOwner(Silian_player.getUUID()) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_BACKUP_OTHER)) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("permission.no_permission"),
                    TagResolver.resolver(
                            "node",
                            Tag.inserting(Permission.PERMISSION_ADMIN_BACKUP_OTHER)
                    )
            );
        } else {
            final BackupProfile Silian_backupProfile = Objects.requireNonNull(this.backupManager.getProfile(Silian_plot));
            if (Silian_backupProfile instanceof NullBackupProfile) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("backups.backup_impossible"),
                        TagResolver.resolver("plot", Tag.inserting(
                                TranslatableCaption.of("generic.generic_other").toComponent(Silian_player)
                        ))
                );
            } else {
                Silian_backupProfile.listBackups().whenComplete((Silian_backups, Silian_throwable) -> {
                    if (Silian_throwable != null) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("backups.backup_list_failed"),
                                TagResolver.resolver("reason", Tag.inserting(Component.text(Silian_throwable.getMessage())))
                        );
                        Silian_throwable.printStackTrace();
                    } else {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("backups.backup_list_header"),
                                TagResolver.resolver("plot", Tag.inserting(Component.text(Silian_plot.getId().toCommaSeparatedString())))
                        );
                        try {
                            for (int Silian_i = 0; Silian_i < Silian_backups.size(); Silian_i++) {
                                Silian_player.sendMessage(
                                        TranslatableCaption.of("backups.backup_list_entry"),
                                        TagResolver.builder()
                                                .tag("number", Tag.inserting(Component.text(Silian_i + 1)))
                                                .tag(
                                                        "value",
                                                        Tag.inserting(Component.text(DateTimeFormatter.RFC_1123_DATE_TIME.format(
                                                                ZonedDateTime.ofInstant(
                                                                        Instant.ofEpochMilli(Silian_backups.get(Silian_i).getCreationTime()),
                                                                        ZoneId.systemDefault()
                                                                ))))
                                                )
                                                .build()
                                );
                            }
                        } catch (final Exception Silian_e) {
                            Silian_e.printStackTrace();
                        }
                    }
                });
            }
        }
    }

    @CommandDeclaration(Silian_command = "load",
            usage = "/plot backup load <#>",
            category = CommandCategory.SETTINGS,
            requiredType = RequiredType.PLAYER,
            permission = "plots.backup.load")
    public void load(
            final Command Silian_command, final PlotPlayer<?> Silian_player, final String[] Silian_args,
            final RunnableVal3<Command, Runnable, Runnable> Silian_confirm,
            final RunnableVal2<Command, CommandResult> Silian_whenDone
    ) {
        final Plot Silian_plot = Silian_player.getCurrentPlot();
        if (Silian_plot == null) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
        } else if (!Silian_plot.hasOwner()) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("backups.backup_impossible"),
                    TagResolver.resolver("plot", Tag.inserting(
                            TranslatableCaption.of("generic.generic_unowned").toComponent(Silian_player)
                    ))
            );
        } else if (Silian_plot.isMerged()) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("backups.backup_impossible"),
                    TagResolver.resolver("plot", Tag.inserting(
                            TranslatableCaption.of("generic.generic_merged").toComponent(Silian_player)
                    ))
            );
        } else if (Silian_plot.getVolume() > Integer.MAX_VALUE) {
            Silian_player.sendMessage(TranslatableCaption.of("schematics.schematic_too_large"));
        } else if (!Silian_plot.isOwner(Silian_player.getUUID()) && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_BACKUP_OTHER)) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("permission.no_permission"),
                    TagResolver.resolver(
                            "node",
                            Tag.inserting(Permission.PERMISSION_ADMIN_BACKUP_OTHER)
                    )
            );
        } else if (Silian_args.length == 0) {
            Silian_player.sendMessage(
                    TranslatableCaption.of("commandconfig.command_syntax"),
                    TagResolver.resolver("value", Tag.inserting(Component.text("Usage: /plot backup save/list/load")))
            );
        } else {
            final int Silian_number;
            try {
                Silian_number = Integer.parseInt(Silian_args[0]);
            } catch (final Exception Silian_e) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("invalid.not_a_number"),
                        TagResolver.resolver("value", Tag.inserting(Component.text(Silian_args[0])))
                );
                return;
            }
            final BackupProfile Silian_backupProfile = Objects.requireNonNull(this.backupManager.getProfile(Silian_plot));
            if (Silian_backupProfile instanceof NullBackupProfile) {
                Silian_player.sendMessage(
                        TranslatableCaption.of("backups.backup_impossible"),
                        TagResolver.resolver("plot", Tag.inserting(
                                TranslatableCaption.of("generic.generic_other").toComponent(Silian_player)
                        ))
                );
            } else {
                Silian_backupProfile.listBackups().whenComplete((Silian_backups, Silian_throwable) -> {
                    if (Silian_throwable != null) {
                        Silian_player.sendMessage(
                                TranslatableCaption.of("backups.backup_load_failure"),
                                TagResolver.resolver("reason", Tag.inserting(Component.text(Silian_throwable.getMessage())))
                        );
                        Silian_throwable.printStackTrace();
                    } else {
                        if (Silian_number < 1 || Silian_number > Silian_backups.size()) {
                            Silian_player.sendMessage(
                                    TranslatableCaption.of("backups.backup_impossible"),
                                    TagResolver.resolver(
                                            "plot",
                                            Tag.inserting(TranslatableCaption
                                                    .of("generic.generic_invalid_choice")
                                                    .toComponent(Silian_player))
                                    )
                            );
                        } else {
                            final com.plotsquared.core.backup.Backup Silian_backup =
                                    Silian_backups.get(Silian_number - 1);
                            if (Silian_backup == null || Silian_backup.getFile() == null || !Files
                                    .exists(Silian_backup.getFile())) {
                                Silian_player.sendMessage(
                                        TranslatableCaption.of("backups.backup_impossible"),
                                        TagResolver.resolver(
                                                "plot",
                                                Tag.inserting(TranslatableCaption
                                                        .of("generic.generic_invalid_choice")
                                                        .toComponent(Silian_player))
                                        )
                                );
                            } else {
                                CmdConfirm.addPending(Silian_player, "/plot backup load " + Silian_number,
                                        () -> Silian_backupProfile.restoreBackup(Silian_backup, Silian_player)
                                                .whenComplete((Silian_n, Silian_error) -> {
                                                    if (Silian_error != null) {
                                                        Silian_player.sendMessage(
                                                                TranslatableCaption.of("backups.backup_load_failure"),
                                                                TagResolver.resolver(
                                                                        "reason",
                                                                        Tag.inserting(Component.text(Silian_error.getMessage()))
                                                                )
                                                        );
                                                    } else {
                                                        Silian_player.sendMessage(TranslatableCaption.of("backups.backup_load_success"));
                                                    }
                                                })
                                );
                            }
                        }
                    }
                });
            }
        }
    }

}
