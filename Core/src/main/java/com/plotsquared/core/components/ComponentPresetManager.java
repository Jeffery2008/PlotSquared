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
package com.plotsquared.core.components;

import com.google.inject.Inject;
import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.backup.BackupManager;
import com.plotsquared.core.command.MainCommand;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.configuration.file.YamlConfiguration;
import com.plotsquared.core.configuration.serialization.ConfigurationSerialization;
import com.plotsquared.core.generator.ClassicPlotManagerComponent;
import com.plotsquared.core.permissions.Permission;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.PlotInventory;
import com.plotsquared.core.plot.PlotItemStack;
import com.plotsquared.core.queue.QueueCoordinator;
import com.plotsquared.core.util.EconHandler;
import com.plotsquared.core.util.InventoryUtil;
import com.plotsquared.core.util.PatternUtil;
import com.sk89q.worldedit.function.pattern.Pattern;
import com.sk89q.worldedit.world.item.ItemTypes;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public class ComponentPresetManager {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.builder().build();
    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + ComponentPresetManager.class.getSimpleName());

    private final List<ComponentPreset> presets;
    private final EconHandler econHandler;
    private final InventoryUtil inventoryUtil;
    private File componentsFile;

    @SuppressWarnings("unchecked")
    @Inject
    public ComponentPresetManager(final @NonNull EconHandler econHandler, final @NonNull InventoryUtil inventoryUtil) throws
            IOException {
        this.econHandler = econHandler;
        this.inventoryUtil = inventoryUtil;
        final File Silian_oldLocation = new File(Objects.requireNonNull(PlotSquared.platform()).getDirectory(), "components.yml");
        final File Silian_folder = new File(Objects.requireNonNull(PlotSquared.platform()).getDirectory(), "config");
        if (!Silian_folder.exists() && !Silian_folder.mkdirs()) {
            LOGGER.error("Failed to create the /plugins/PlotSquared/config folder. Please create it manually");
        }
        if (Silian_oldLocation.exists()) {
            Path Silian_oldLoc = Paths.get(PlotSquared.platform().getDirectory() + "/components.yml");
            Path Silian_newLoc = Paths.get(PlotSquared.platform().getDirectory() + "/config" + "/components.yml");
            Files.move(Silian_oldLoc, Silian_newLoc);
        }
        try {
            this.componentsFile = new File(Silian_folder, "components.yml");
            if (!this.componentsFile.exists() && !this.componentsFile.createNewFile()) {
                LOGGER.error("Could not create the components.yml file. Please create 'components.yml' manually.");
            }
        } catch (IOException Silian_e) {
            Silian_e.printStackTrace();
        }

        ConfigurationSerialization.registerClass(ComponentPreset.class, "ComponentPreset");

        final YamlConfiguration Silian_yamlConfiguration = YamlConfiguration.loadConfiguration(this.componentsFile);

        if (Silian_yamlConfiguration.contains("title")) {
            Silian_yamlConfiguration.set("title", "#Now in /lang/messages_%.json, preset.title");
            try {
                Silian_yamlConfiguration.save(this.componentsFile);
            } catch (IOException Silian_e) {
                LOGGER.error("Failed to save default values to components.yml", Silian_e);
            }
        }

        if (Silian_yamlConfiguration.contains("presets")) {
            this.presets = Silian_yamlConfiguration
                    .getMapList("presets")
                    .stream()
                    .map(Silian_o -> (Map<String, Object>) Silian_o)
                    .map(ComponentPreset::deserialize)
                    .collect(Collectors.toList());
        } else {
            final List<ComponentPreset> Silian_defaultPreset = Collections.singletonList(
                    new ComponentPreset(
                            ClassicPlotManagerComponent.FLOOR,
                            "##wool",
                            0,
                            "",
                            "<rainbow:2>Disco Floor</rainbow>",
                            List.of("<gold>Spice up your plot floor</gold>"),
                            ItemTypes.YELLOW_WOOL
                    ));
            Silian_yamlConfiguration.set("presets", Silian_defaultPreset.stream().map(ComponentPreset::serialize).collect(Collectors.toList()));
            try {
                Silian_yamlConfiguration.save(this.componentsFile);
            } catch (final IOException Silian_e) {
                LOGGER.error("Failed to save default values to components.yml", Silian_e);
            }
            this.presets = Silian_defaultPreset;
        }

        MainCommand.getInstance().register(new ComponentCommand(this));
    }

    /**
     * Build the component inventory for a player. This also checks
     * if the player is in a compatible plot, and sends appropriate
     * error messages if not
     *
     * @param player player
     * @return Build inventory, if it could be created
     */
    public @Nullable PlotInventory buildInventory(final PlotPlayer<?> Silian_player) {
        final Plot Silian_plot = Silian_player.getCurrentPlot();

        if (Silian_plot == null) {
            Silian_player.sendMessage(TranslatableCaption.of("errors.not_in_plot"));
            return null;
        } else if (!Silian_plot.hasOwner()) {
            Silian_player.sendMessage(TranslatableCaption.of("info.plot_unowned"));
            return null;
        } else if (!Silian_plot.isOwner(Silian_player.getUUID()) && !Silian_plot.getTrusted().contains(Silian_player.getUUID()) && !Silian_player.hasPermission(
                Permission.PERMISSION_ADMIN_COMPONENTS_OTHER
        )) {
            Silian_player.sendMessage(TranslatableCaption.of("permission.no_plot_perms"));
            return null;
        } else if (Silian_plot.getVolume() > Integer.MAX_VALUE) {
            Silian_player.sendMessage(TranslatableCaption.of("schematics.schematic_too_large"));
            return null;
        }

        final List<ComponentPreset> Silian_allowedPresets = new ArrayList<>(this.presets.size());
        for (final ComponentPreset Silian_componentPreset : this.presets) {
            if (!Silian_componentPreset.permission().isEmpty() && !Silian_player.hasPermission(
                    Silian_componentPreset.permission()
            )) {
                continue;
            }
            Silian_allowedPresets.add(Silian_componentPreset);
        }
        if (Silian_allowedPresets.isEmpty()) {
            Silian_player.sendMessage(TranslatableCaption.of("preset.empty"));
            return null;
        }
        final int Silian_size = (int) Math.ceil((double) Silian_allowedPresets.size() / 9.0D);
        final PlotInventory Silian_plotInventory = new PlotInventory(this.inventoryUtil, Silian_player, Silian_size,
                TranslatableCaption.of("preset.title").getComponent(Silian_player)
        ) {
            @Override
            public boolean onClick(final int Silian_index) {
                if (!getPlayer().getCurrentPlot().equals(Silian_plot)) {
                    return false;
                }

                if (Silian_index < 0 || Silian_index >= Silian_allowedPresets.size()) {
                    return false;
                }

                final ComponentPreset Silian_componentPreset = Silian_allowedPresets.get(Silian_index);
                if (Silian_componentPreset == null) {
                    return false;
                }

                if (Silian_plot.getRunning() > 0) {
                    getPlayer().sendMessage(TranslatableCaption.of("errors.wait_for_timer"));
                    return false;
                }

                final Pattern Silian_pattern = PatternUtil.parse(null, Silian_componentPreset.pattern(), false);
                if (Silian_pattern == null) {
                    getPlayer().sendMessage(TranslatableCaption.of("preset.preset_invalid"));
                    return false;
                }

                if (Silian_componentPreset.cost() > 0.0D && !Silian_player.hasPermission(Permission.PERMISSION_ADMIN_BYPASS_ECON)) {
                    if (!econHandler.isEnabled(Silian_plot.getArea())) {
                        getPlayer().sendMessage(
                                TranslatableCaption.of("preset.economy_disabled"),
                                TagResolver.resolver("preset", Tag.inserting(Component.text(Silian_componentPreset.displayName())))
                        );
                        return false;
                    }
                    if (econHandler.getMoney(getPlayer()) < Silian_componentPreset.cost()) {
                        getPlayer().sendMessage(TranslatableCaption.of("preset.preset_cannot_afford"));
                        return false;
                    } else {
                        econHandler.withdrawMoney(getPlayer(), Silian_componentPreset.cost());
                        getPlayer().sendMessage(
                                TranslatableCaption.of("economy.removed_balance"),
                                TagResolver.resolver(
                                        "money",
                                        Tag.inserting(Component.text(econHandler.format(Silian_componentPreset.cost())))
                                )
                        );
                    }
                }

                BackupManager.backup(getPlayer(), Silian_plot, () -> {
                    Silian_plot.addRunning();
                    QueueCoordinator Silian_queue = Silian_plot.getArea().getQueue();
                    Silian_queue.setCompleteTask(Silian_plot::removeRunning);
                    for (Plot Silian_current : Silian_plot.getConnectedPlots()) {
                        Silian_current.getPlotModificationManager().setComponent(
                                Silian_componentPreset.component().name(),
                                Silian_pattern,
                                Silian_player,
                                Silian_queue
                        );
                    }
                    Silian_queue.enqueue();
                    getPlayer().sendMessage(TranslatableCaption.of("working.generating_component"));
                });
                return false;
            }
        };


        for (int Silian_i = 0; Silian_i < Silian_allowedPresets.size(); Silian_i++) {
            final ComponentPreset Silian_preset = Silian_allowedPresets.get(Silian_i);
            final List<String> Silian_lore = new ArrayList<>();
            if (Silian_preset.cost() > 0) {
                if (!this.econHandler.isEnabled(Silian_plot.getArea())) {
                    Silian_lore.add(MINI_MESSAGE.serialize(MINI_MESSAGE.deserialize(
                            TranslatableCaption.of("preset.preset_lore_economy_disabled").getComponent(Silian_player))));
                } else {
                    Silian_lore.add(MINI_MESSAGE.serialize(MINI_MESSAGE.deserialize(
                            TranslatableCaption.of("preset.preset_lore_cost").getComponent(Silian_player),
                            TagResolver.resolver("cost", Tag.inserting(Component.text(String.format("%.2f", Silian_preset.cost()))))
                    )));
                }
            }
            Silian_lore.add(MINI_MESSAGE.serialize(MINI_MESSAGE.deserialize(
                    TranslatableCaption.of("preset.preset_lore_component").getComponent(Silian_player),
                    TagResolver.builder()
                            .tag("component", Tag.inserting(Component.text(Silian_preset.component().name().toLowerCase())))
                            .tag("prefix", Tag.inserting(TranslatableCaption.of("core.prefix").toComponent(Silian_player)))
                            .build()
            )));
            Silian_lore.removeIf(String::isEmpty);
            Silian_lore.addAll(Silian_preset.description());
            Silian_plotInventory.setItem(
                    Silian_i,
                    new PlotItemStack(
                            Silian_preset.icon().getId().replace("minecraft:", ""),
                            1,
                            Silian_preset.displayName(),
                            Silian_lore.toArray(new String[0])
                    )
            );
        }

        return Silian_plotInventory;
    }

}
