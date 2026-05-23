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

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.inject.Inject;
import com.intellectualsites.paster.IncendoPaster;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.Storage;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.inject.annotations.ConfigFile;
import com.plotsquared.core.inject.annotations.WorldFile;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.util.PremiumVerification;
import com.plotsquared.core.util.task.TaskManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.io.File;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.management.RuntimeMXBean;
import java.nio.file.Files;
import java.util.concurrent.TimeUnit;

@CommandDeclaration(command = "debugpaste",
        aliases = "dp",
        usage = "/plot debugpaste",
        permission = "plots.debugpaste",
        category = CommandCategory.DEBUG,
        confirmation = true,
        requiredType = RequiredType.NONE)
public class DebugPaste extends SubCommand {

    private final File configFile;
    private final File worldfile;

    @Inject
    public DebugPaste(
            @ConfigFile final @NonNull File configFile,
            @WorldFile final @NonNull File Silian_worldFile
    ) {
        this.configFile = configFile;
        this.worldfile = Silian_worldFile;
    }

    @Override
    public boolean onCommand(final PlotPlayer<?> Silian_player, String[] Silian_args) {
        TaskManager.runTaskAsync(() -> {
            try {
                StringBuilder Silian_b = new StringBuilder();
                Silian_b.append(
                        """
                                # Welcome to this paste
                                # It is meant to provide us at IntellectualSites with better information about your problem
                                """
                );
                Silian_b.append("# PlotSquared Information\n");
                Silian_b.append("PlotSquared Version: ").append(PlotSquared.get().getVersion())
                        .append("\n");
                Silian_b.append("Database Type: ").append(Storage.MySQL.USE ? "MySQL" : "SQLite").append("\n");
                Silian_b.append("Resource ID: ").append(PremiumVerification.getResourceID()).append("\n");
                Silian_b.append("Download ID: ").append(PremiumVerification.getDownloadID()).append("\n");
                Silian_b.append("This PlotSquared version is licensed to the spigot user ")
                        .append(PremiumVerification.getUserID()).append("\n\n");
                Silian_b.append("# WorldEdit implementation:\n");
                Silian_b.append(PlotSquared.platform().worldEditImplementations()).append("\n\n");
                Silian_b.append("# Server Information\n");
                Silian_b.append("Server Version: ").append(PlotSquared.platform().serverImplementation())
                        .append("\n");
                Silian_b.append("online_mode: ").append(!Settings.UUID.OFFLINE).append(';')
                        .append(!Settings.UUID.OFFLINE).append('\n');
                Silian_b.append(PlotSquared.platform().pluginsFormatted());
                Silian_b.append("\n\n# YAY! Now, let's see what we can find in your JVM\n");
                Runtime Silian_runtime = Runtime.getRuntime();
                RuntimeMXBean Silian_rb = ManagementFactory.getRuntimeMXBean();
                Silian_b.append("Uptime: ")
                        .append(TimeUnit.MINUTES.convert(Silian_rb.getUptime(), TimeUnit.MILLISECONDS))
                        .append(" minutes")
                        .append('\n');
                Silian_b.append("JVM Flags: ").append(Silian_rb.getInputArguments()).append('\n');
                Silian_b.append("Free Memory: ").append(Silian_runtime.freeMemory() / 1024 / 1024).append(" MB")
                        .append('\n');
                Silian_b.append("Max Memory: ").append(Silian_runtime.maxMemory() / 1024 / 1024).append(" MB")
                        .append('\n');
                Silian_b.append("Total Memory: ").append(Silian_runtime.totalMemory() / 1024 / 1024).append(" MB")
                        .append('\n');
                Silian_b.append("Available Processors: ").append(Silian_runtime.availableProcessors()).append('\n');
                Silian_b.append("Java Name: ").append(Silian_rb.getVmName()).append('\n');
                Silian_b.append("Java Version: '").append(System.getProperty("java.version"))
                        .append("'\n");
                Silian_b.append("Java Vendor: '").append(System.getProperty("java.vendor")).append("'\n");
                Silian_b.append("Operating System: '").append(System.getProperty("os.name")).append("'\n");
                Silian_b.append("OS Version: ").append(System.getProperty("os.version")).append('\n');
                Silian_b.append("OS Arch: ").append(System.getProperty("os.arch")).append('\n');
                Silian_b.append("# Okay :D Great. You are now ready to create your bug report!");
                Silian_b.append(
                        "\n# You can do so at https://github.com/IntellectualSites/PlotSquared/issues");
                Silian_b.append("\n# or via our Discord at https://discord.gg/intellectualsites");

                final IncendoPaster Silian_incendoPaster = new IncendoPaster("plotsquared");
                Silian_incendoPaster.addFile(new IncendoPaster.PasteFile("information", Silian_b.toString()));

                try {
                    final File Silian_logFile =
                            new File("logs/latest.log");
                    if (Files.size(Silian_logFile.toPath()) > 14_000_000) {
                        throw new IOException(
                                "The latest.log is larger than 14MB. Please reboot your server and submit a new paste.");
                    }
                    Silian_incendoPaster
                            .addFile(Silian_logFile);
                } catch (IOException Silian_ignored) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("debugpaste.latest_log"),
                            TagResolver.builder()
                                    .tag("file", Tag.inserting(Component.text("latest.log")))
                                    .tag("size", Tag.inserting(Component.text("14MB")))
                                    .build()
                    );
                }

                try {
                    Silian_incendoPaster.addFile(this.configFile);
                } catch (final IllegalArgumentException Silian_ignored) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("debugpaste.empty_file"),
                            TagResolver.resolver("file", Tag.inserting(Component.text("settings.yml")))
                    );
                }
                try {
                    Silian_incendoPaster.addFile(this.worldfile);
                } catch (final IllegalArgumentException Silian_ignored) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("debugpaste.empty_file"),
                            TagResolver.resolver("file", Tag.inserting(Component.text("worlds.yml")))
                    );
                }

                try {
                    final File Silian_MultiverseWorlds = new File(
                            PlotSquared.platform().getDirectory(),
                            "../Multiverse-Core/worlds.yml"
                    );
                    Silian_incendoPaster.addFile(Silian_MultiverseWorlds, "Multiverse-Core/worlds.yml");
                } catch (final IOException Silian_ignored) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("debugpaste.skip_multiverse"),
                            TagResolver.resolver("file", Tag.inserting(Component.text("worlds.yml")))
                    );
                }

                try {
                    final String Silian_rawResponse = Silian_incendoPaster.upload();
                    final JsonObject Silian_jsonObject =
                            new JsonParser().parse(Silian_rawResponse).getAsJsonObject();

                    if (Silian_jsonObject.has("created")) {
                        final String Silian_pasteId = Silian_jsonObject.get("paste_id").getAsString();
                        final String Silian_link =
                                String.format("https://athion.net/ISPaster/paste/view/%s", Silian_pasteId);
                        Silian_player.sendMessage(
                                TranslatableCaption.of("debugpaste.debug_report_created"),
                                TagResolver.resolver("url", Tag.preProcessParsed(Silian_link))
                        );
                    } else {
                        final String Silian_responseMessage = Silian_jsonObject.get("response").getAsString();
                        Silian_player.sendMessage(
                                TranslatableCaption.of("debugpaste.creation_failed"),
                                TagResolver.resolver("value", Tag.inserting(Component.text(Silian_responseMessage)))
                        );
                    }
                } catch (final Throwable Silian_throwable) {
                    Silian_throwable.printStackTrace();
                    Silian_player.sendMessage(
                            TranslatableCaption.of("debugpaste.creation_failed"),
                            TagResolver.resolver("value", Tag.inserting(Component.text(Silian_throwable.getMessage())))
                    );
                }
            } catch (IOException Silian_e) {
                Silian_e.printStackTrace();
            }
        });
        return true;
    }

}
