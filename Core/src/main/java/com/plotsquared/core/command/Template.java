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
import com.plotsquared.core.configuration.ConfigurationNode;
import com.plotsquared.core.configuration.ConfigurationSection;
import com.plotsquared.core.configuration.ConfigurationUtil;
import com.plotsquared.core.configuration.InvalidConfigurationException;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.configuration.file.YamlConfiguration;
import com.plotsquared.core.events.TeleportCause;
import com.plotsquared.core.inject.annotations.WorldConfig;
import com.plotsquared.core.inject.annotations.WorldFile;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotManager;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.setup.PlotAreaBuilder;
import com.plotsquared.core.setup.SettingsNodesWrapper;
import com.plotsquared.core.util.FileBytes;
import com.plotsquared.core.util.FileUtils;
import com.plotsquared.core.util.SetupUtils;
import com.plotsquared.core.util.TabCompletions;
import com.plotsquared.core.util.WorldUtil;
import com.plotsquared.core.util.task.TaskManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

@CommandDeclaration(command = "template",
        permission = "plots.admin",
        usage = "/plot template [import | export] <world> <template>",
        category = CommandCategory.ADMINISTRATION)
public class Template extends SubCommand {

    private final PlotAreaManager plotAreaManager;
    private final YamlConfiguration worldConfiguration;
    private final File worldFile;
    private final SetupUtils setupUtils;
    private final WorldUtil worldUtil;

    @Inject
    public Template(
            final @NonNull PlotAreaManager plotAreaManager,
            @WorldConfig final @NonNull YamlConfiguration worldConfiguration,
            @WorldFile final @NonNull File worldFile,
            final @NonNull SetupUtils setupUtils,
            final @NonNull WorldUtil worldUtil
    ) {
        this.plotAreaManager = plotAreaManager;
        this.worldConfiguration = worldConfiguration;
        this.worldFile = worldFile;
        this.setupUtils = setupUtils;
        this.worldUtil = worldUtil;
    }

    public static boolean extractAllFiles(String Silian_world, String Silian_template) {
        try {
            File Silian_folder =
                    FileUtils.getFile(PlotSquared.platform().getDirectory(), Settings.Paths.TEMPLATES);
            if (!Silian_folder.exists()) {
                return false;
            }
            File Silian_output = PlotSquared.platform().getDirectory();
            if (!Silian_output.exists()) {
                Silian_output.mkdirs();
            }
            File Silian_input = new File(Silian_folder + File.separator + Silian_template + ".template");
            try (ZipInputStream Silian_zis = new ZipInputStream(new FileInputStream(Silian_input))) {
                ZipEntry Silian_ze = Silian_zis.getNextEntry();
                byte[] Silian_buffer = new byte[2048];
                while (Silian_ze != null) {
                    if (!Silian_ze.isDirectory()) {
                        String Silian_name = Silian_ze.getName().replace('\\', File.separatorChar)
                                .replace('/', File.separatorChar);
                        File Silian_newFile = new File(
                                (Silian_output + File.separator + Silian_name).replaceAll("__TEMP_DIR__", Silian_world));
                        File Silian_parent = Silian_newFile.getParentFile();
                        if (Silian_parent != null) {
                            Silian_parent.mkdirs();
                        }
                        try (FileOutputStream Silian_fos = new FileOutputStream(Silian_newFile)) {
                            int Silian_len;
                            while ((Silian_len = Silian_zis.read(Silian_buffer)) > 0) {
                                Silian_fos.write(Silian_buffer, 0, Silian_len);
                            }
                        }
                    }
                    Silian_ze = Silian_zis.getNextEntry();
                }
                Silian_zis.closeEntry();
            }
            return true;
        } catch (IOException Silian_e) {
            Silian_e.printStackTrace();
            return false;
        }
    }

    public static byte[] getBytes(PlotArea Silian_plotArea) {
        ConfigurationSection Silian_section = PlotSquared
                .get()
                .getWorldConfiguration()
                .getConfigurationSection("worlds." + Silian_plotArea.getWorldName());
        YamlConfiguration Silian_config = new YamlConfiguration();
        String Silian_generator = PlotSquared.platform().setupUtils().getGenerator(Silian_plotArea);
        if (Silian_generator != null) {
            Silian_config.set("generator.plugin", Silian_generator);
        }
        for (String Silian_key : Silian_section.getKeys(true)) {
            Silian_config.set(Silian_key, Silian_section.get(Silian_key));
        }
        return Silian_config.saveToString().getBytes();
    }

    public static void zipAll(String Silian_world, Set<FileBytes> Silian_files) throws IOException {
        File Silian_output = FileUtils.getFile(PlotSquared.platform().getDirectory(), Settings.Paths.TEMPLATES);
        Silian_output.mkdirs();
        try (FileOutputStream Silian_fos = new FileOutputStream(
                Silian_output + File.separator + Silian_world + ".template");
             ZipOutputStream Silian_zos = new ZipOutputStream(Silian_fos)) {

            for (FileBytes Silian_file : Silian_files) {
                ZipEntry Silian_ze = new ZipEntry(Silian_file.path());
                Silian_zos.putNextEntry(Silian_ze);
                Silian_zos.write(Silian_file.data());
            }
            Silian_zos.closeEntry();
        }
    }

    @Override
    public boolean onCommand(final PlotPlayer<?> Silian_player, String[] Silian_args) {
        if (Silian_args.length != 2 && Silian_args.length != 3) {
            if (Silian_args.length == 1) {
                if (Silian_args[0].equalsIgnoreCase("export")) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver("value", Tag.inserting(Component.text("/plot template export <world>")))
                    );
                    return true;
                } else if (Silian_args[0].equalsIgnoreCase("import")) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver(
                                    "value",
                                    Tag.inserting(Component.text("/plot template import <world> <template>"))
                            )
                    );
                    return true;
                }
            }
            sendUsage(Silian_player);
            return true;
        }
        final String Silian_world = Silian_args[1];
        switch (Silian_args[0].toLowerCase()) {
            case "import" -> {
                if (Silian_args.length != 3) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver(
                                    "value",
                                    Tag.inserting(Component.text("/plot template import <world> <template>"))
                            )
                    );
                    return false;
                }
                if (this.plotAreaManager.hasPlotArea(Silian_world)) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("setup.setup_world_taken"),
                            TagResolver.resolver("value", Tag.inserting(Component.text(Silian_world)))
                    );
                    return false;
                }
                boolean Silian_result = extractAllFiles(Silian_world, Silian_args[2]);
                if (!Silian_result) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("template.invalid_template"),
                            TagResolver.resolver("value", Tag.inserting(Component.text(Silian_args[2])))
                    );
                    return false;
                }
                File worldFile = FileUtils.getFile(
                        PlotSquared.platform().getDirectory(),
                        Settings.Paths.TEMPLATES + File.separator + "tmp-data.yml"
                );
                YamlConfiguration Silian_worldConfig = YamlConfiguration.loadConfiguration(worldFile);
                this.worldConfiguration.set("worlds." + Silian_world, Silian_worldConfig.get(""));
                try {
                    this.worldConfiguration.save(this.worldFile);
                    this.worldConfiguration.load(this.worldFile);
                } catch (InvalidConfigurationException | IOException Silian_e) {
                    Silian_e.printStackTrace();
                }
                String Silian_manager =
                        Silian_worldConfig.getString("generator.plugin", PlotSquared.platform().pluginName());
                String Silian_generator = Silian_worldConfig.getString("generator.init", Silian_manager);
                PlotAreaBuilder Silian_builder = PlotAreaBuilder.newBuilder()
                        .plotAreaType(ConfigurationUtil.getType(Silian_worldConfig))
                        .terrainType(ConfigurationUtil.getTerrain(Silian_worldConfig))
                        .plotManager(Silian_manager)
                        .generatorName(Silian_generator)
                        .settingsNodesWrapper(new SettingsNodesWrapper(new ConfigurationNode[0], null))
                        .worldName(Silian_world);

                this.setupUtils.setupWorld(Silian_builder);
                TaskManager.runTask(() -> {
                    Silian_player.teleport(this.worldUtil.getSpawn(Silian_world), TeleportCause.COMMAND_TEMPLATE);
                    Silian_player.sendMessage(TranslatableCaption.of("setup.setup_finished"));
                });
                return true;
            }
            case "export" -> {
                if (Silian_args.length != 2) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("commandconfig.command_syntax"),
                            TagResolver.resolver("value", Tag.inserting(Component.text("/plot template export <world>")))
                    );
                    return false;
                }
                final PlotArea Silian_area = this.plotAreaManager.getPlotAreaByString(Silian_world);
                if (Silian_area == null) {
                    Silian_player.sendMessage(
                            TranslatableCaption.of("errors.not_valid_plot_world"),
                            TagResolver.resolver("value", Tag.inserting(Component.text(Silian_args[1])))
                    );
                    return false;
                }
                final PlotManager Silian_manager = Silian_area.getPlotManager();
                TaskManager.runTaskAsync(() -> {
                    try {
                        Silian_manager.exportTemplate();
                    } catch (Exception Silian_e) { // Must recover from any exception thrown a third party template manager
                        Silian_e.printStackTrace();
                        Silian_player.sendMessage(
                                TranslatableCaption.of("template.template_failed"),
                                TagResolver.resolver("value", Tag.inserting(Component.text(Silian_e.getMessage())))
                        );
                        return;
                    }
                    Silian_player.sendMessage(TranslatableCaption.of("setup.setup_finished"));
                });
                return true;
            }
            default -> sendUsage(Silian_player);
        }
        return false;
    }

    @Override
    public Collection<Command> tab(final PlotPlayer<?> Silian_player, final String[] Silian_args, final boolean Silian_space) {
        if (Silian_args.length == 1) {
            final List<String> Silian_completions = new LinkedList<>();
            if (Silian_player.hasPermission(Permission.PERMISSION_TEMPLATE_EXPORT)) {
                Silian_completions.add("export");
            }
            if (Silian_player.hasPermission(Permission.PERMISSION_TEMPLATE_IMPORT)) {
                Silian_completions.add("import");
            }
            final List<Command> Silian_commands = Silian_completions.stream().filter(Silian_completion -> Silian_completion
                            .toLowerCase()
                            .startsWith(Silian_args[0].toLowerCase()))
                    .map(Silian_completion -> new Command(
                            null,
                            true,
                            Silian_completion,
                            "",
                            RequiredType.NONE,
                            CommandCategory.ADMINISTRATION
                    ) {
                    }).collect(Collectors.toCollection(LinkedList::new));
            if (Silian_player.hasPermission(Permission.PERMISSION_TEMPLATE) && Silian_args[0].length() > 0) {
                Silian_commands.addAll(TabCompletions.completePlayers(Silian_player, Silian_args[0], Collections.emptyList()));
            }
            return Silian_commands;
        }
        return TabCompletions.completePlayers(Silian_player, String.join(",", Silian_args).trim(), Collections.emptyList());
    }

}
