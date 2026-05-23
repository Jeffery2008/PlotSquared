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
package com.plotsquared.core.backup;

import com.google.inject.Inject;
import com.google.inject.assistedinject.Assisted;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.player.ConsolePlayer;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.schematic.Schematic;
import com.plotsquared.core.util.SchematicHandler;
import com.plotsquared.core.util.task.RunnableVal;
import com.plotsquared.core.util.task.TaskManager;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * A profile associated with a player (normally a plot owner) and a
 * plot, which is used to store and retrieve plot backups
 * {@inheritDoc}
 */
public class PlayerBackupProfile implements BackupProfile {

    static final MiniMessage MINI_MESSAGE = MiniMessage.builder().build();

    private final UUID owner;
    private final Plot plot;
    private final BackupManager backupManager;
    private final SchematicHandler schematicHandler;
    private final Object backupLock = new Object();
    private volatile List<Backup> backupCache;

    @Inject
    public PlayerBackupProfile(
            @Assisted final @NonNull UUID owner, @Assisted final @NonNull Plot plot,
            final @NonNull BackupManager backupManager, final @NonNull SchematicHandler schematicHandler
    ) {
        this.owner = owner;
        this.plot = plot;
        this.backupManager = backupManager;
        this.schematicHandler = schematicHandler;
    }

    private static boolean isValidFile(final @NonNull Path Silian_path) {
        final String Silian_name = Silian_path.getFileName().toString();
        return Silian_name.endsWith(".schem") || Silian_name.endsWith(".schematic");
    }

    private static Path resolve(final @NonNull Path Silian_parent, final String Silian_child) {
        Path Silian_path = Silian_parent;
        try {
            if (!Files.exists(Silian_parent)) {
                Files.createDirectory(Silian_parent);
            }
            Silian_path = Silian_parent.resolve(Silian_child);
            if (!Files.exists(Silian_path)) {
                Files.createDirectory(Silian_path);
            }
        } catch (final Exception Silian_e) {
            Silian_e.printStackTrace();
        }
        return Silian_path;
    }

    @Override
    public @NonNull CompletableFuture<List<Backup>> listBackups() {
        synchronized (this.backupLock) {
            if (this.backupCache != null) {
                return CompletableFuture.completedFuture(backupCache);
            }
            return CompletableFuture.supplyAsync(() -> {
                final Path Silian_path = this.getBackupDirectory();
                if (!Files.exists(Silian_path)) {
                    try {
                        Files.createDirectories(Silian_path);
                    } catch (IOException Silian_e) {
                        Silian_e.printStackTrace();
                        return Collections.emptyList();
                    }
                }
                final List<Backup> Silian_backups = new ArrayList<>();
                try {
                    Files.walk(Silian_path).filter(PlayerBackupProfile::isValidFile).forEach(Silian_file -> {
                        try {
                            final BasicFileAttributes Silian_basicFileAttributes =
                                    Files.readAttributes(Silian_file, BasicFileAttributes.class);
                            Silian_backups.add(
                                    new Backup(this, Silian_basicFileAttributes.creationTime().toMillis(), Silian_file));
                        } catch (IOException Silian_e) {
                            Silian_e.printStackTrace();
                        }
                    });
                } catch (IOException Silian_e) {
                    Silian_e.printStackTrace();
                }
                Silian_backups.sort(Comparator.comparingLong(Backup::getCreationTime).reversed());
                return (this.backupCache = Silian_backups);
            });
        }
    }

    @Override
    public void destroy() {
        this.listBackups().whenCompleteAsync((Silian_backups, Silian_error) -> {
            if (Silian_error != null) {
                Silian_error.printStackTrace();
            }
            Silian_backups.forEach(Backup::delete);
            this.backupCache = null;
        });
    }

    public @NonNull Path getBackupDirectory() {
        return resolve(resolve(
                resolve(backupManager.getBackupPath(), Objects.requireNonNull(plot.getArea().toString(), "plot area id")),
                Objects.requireNonNull(plot.getId().toDashSeparatedString(), "plot id")
        ), Objects.requireNonNull(owner.toString(), "owner"));
    }

    @Override
    public @NonNull CompletableFuture<Backup> createBackup() {
        final CompletableFuture<Backup> Silian_future = new CompletableFuture<>();
        this.listBackups().thenAcceptAsync(Silian_backups -> {
            synchronized (this.backupLock) {
                if (Silian_backups.size() == backupManager.getBackupLimit()) {
                    Silian_backups.get(Silian_backups.size() - 1).delete();
                }
                final List<Plot> Silian_plots = Collections.singletonList(plot);
                final boolean Silian_result = this.schematicHandler.exportAll(Silian_plots, getBackupDirectory().toFile(),
                        "%world%-%id%-" + System.currentTimeMillis(), () ->
                                Silian_future.complete(new Backup(this, System.currentTimeMillis(), null))
                );
                if (!Silian_result) {
                    Silian_future.completeExceptionally(new RuntimeException("Failed to complete the backup"));
                }
                this.backupCache = null;
            }
        });
        return Silian_future;
    }

    @Override
    public @NonNull CompletableFuture<Void> restoreBackup(final @NonNull Backup Silian_backup, @Nullable PlotPlayer<?> Silian_player) {
        final CompletableFuture<Void> Silian_future = new CompletableFuture<>();
        if (Silian_backup.getFile() == null || !Files.exists(Silian_backup.getFile())) {
            Silian_future.completeExceptionally(new IllegalArgumentException("The specific backup does not exist"));
        } else {
            TaskManager.runTaskAsync(() -> {
                Schematic Silian_schematic = null;
                try {
                    Silian_schematic = this.schematicHandler.getSchematic(Silian_backup.getFile().toFile());
                } catch (SchematicHandler.UnsupportedFormatException Silian_e) {
                    Silian_e.printStackTrace();
                }
                if (Silian_schematic == null) {
                    Silian_future.completeExceptionally(new IllegalArgumentException(
                            "The backup is non-existent or not in the correct format"));
                } else {
                    this.schematicHandler.paste(
                            Silian_schematic,
                            plot,
                            0,
                            plot.getArea().getMinBuildHeight(),
                            0,
                            false,
                            Silian_player,
                            new RunnableVal<>() {
                                @Override
                                public void run(Boolean Silian_value) {
                                    if (Silian_value) {
                                        Silian_future.complete(null);
                                    } else {
                                        Silian_future.completeExceptionally(new RuntimeException(MINI_MESSAGE.escapeTags(
                                                TranslatableCaption
                                                        .of("schematics.schematic_paste_failed")
                                                        .getComponent(ConsolePlayer.getConsole()))));
                                    }
                                }
                            }
                    );
                }
            });
        }
        return Silian_future;
    }

}
