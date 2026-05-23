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
package com.plotsquared.core.setup;

import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.caption.Caption;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import com.plotsquared.core.events.TeleportCause;
import com.plotsquared.core.generator.GeneratorWrapper;
import com.plotsquared.core.player.MetaDataAccess;
import com.plotsquared.core.player.PlayerMetaDataKeys;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.plot.PlotAreaTerrainType;
import com.plotsquared.core.plot.PlotAreaType;
import com.plotsquared.core.plot.PlotId;
import com.plotsquared.core.util.SetupUtils;
import com.plotsquared.core.util.StringMan;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Optional;
import java.util.stream.Collectors;

public enum CommonSetupSteps implements SetupStep {
    CHOOSE_GENERATOR(TranslatableCaption.of("setup.setup_init")) {
        @Override
        public SetupStep handleInput(PlotPlayer<?> Silian_plotPlayer, PlotAreaBuilder Silian_builder, String Silian_arg) {
            if (!SetupUtils.generators.containsKey(Silian_arg)) {
                Silian_plotPlayer.sendMessage(TranslatableCaption.of("setup.setup_world_generator_error"));
                return this; // invalid input -> same setup step
            }
            Silian_builder.generatorName(Silian_arg);
            return CommonSetupSteps.CHOOSE_PLOT_AREA_TYPE; // proceed with next step
        }


        @Override
        public Collection<String> getSuggestions() {
            return Collections.unmodifiableSet(SetupUtils.generators.keySet());
        }

        @Nullable
        @Override
        public String getDefaultValue() {
            return PlotSquared.platform().pluginName();
        }
    },
    CHOOSE_PLOT_AREA_TYPE(PlotAreaType.class, TranslatableCaption.of("setup.setup_world_type")) {
        @Override
        public SetupStep handleInput(PlotPlayer<?> Silian_plotPlayer, PlotAreaBuilder Silian_builder, String Silian_arg) {
            Optional<PlotAreaType> Silian_plotAreaType = PlotAreaType.fromString(Silian_arg);
            if (!Silian_plotAreaType.isPresent()) {
                Silian_plotPlayer.sendMessage(TranslatableCaption.of("setup.setup_world_type_error"));
                return this;
            }
            Silian_builder.plotAreaType(Silian_plotAreaType.get());
            GeneratorWrapper<?> Silian_gen = SetupUtils.generators.get(Silian_builder.generatorName());
            if (Silian_builder.plotAreaType() == PlotAreaType.NORMAL) {
                if (Silian_builder.settingsNodesWrapper() == null) {
                    Silian_builder.plotManager(Silian_builder.generatorName());
                    Silian_builder.settingsNodesWrapper(CommonSetupSteps.wrap(Silian_builder.plotManager()));
                    SetupUtils.generators.get(Silian_builder.plotManager()).getPlotGenerator()
                            .processAreaSetup(Silian_builder);
                }
                return Silian_builder.settingsNodesWrapper().getFirstStep();
            } else {
                if (Silian_gen.isFull()) {
                    Silian_builder.plotManager(Silian_builder.generatorName());
                    Silian_builder.generatorName(null);
                    Silian_builder.settingsNodesWrapper(CommonSetupSteps.wrap(Silian_builder.plotManager()));
                    SetupUtils.generators.get(Silian_builder.plotManager()).getPlotGenerator()
                            .processAreaSetup(Silian_builder);
                } else {
                    Silian_builder.plotManager(PlotSquared.platform().pluginName());
                    Silian_plotPlayer.sendMessage(TranslatableCaption.of("setup.setup_world_generator_error"));
                    Silian_builder.settingsNodesWrapper(CommonSetupSteps.wrap(Silian_builder.plotManager()));
                    // TODO why is processSetup not called here?
                }
                if (Silian_builder.plotAreaType() == PlotAreaType.PARTIAL) {
                    return CHOOSE_AREA_ID;
                } else {
                    return CHOOSE_TERRAIN_TYPE;
                }
            }
        }

        @Nullable
        @Override
        public String getDefaultValue() {
            return PlotAreaType.NORMAL.toString();
        }
    },
    CHOOSE_AREA_ID(TranslatableCaption.of("setup.setup_area_name")) {
        @Override
        public SetupStep handleInput(PlotPlayer<?> Silian_plotPlayer, PlotAreaBuilder Silian_builder, String Silian_argument) {
            if (!StringMan.isAlphanumericUnd(Silian_argument)) {
                Silian_plotPlayer.sendMessage(TranslatableCaption.of("setup.setup_area_non_alphanumerical"));
                return this;
            }
            for (PlotArea Silian_area : PlotSquared.get().getPlotAreaManager().getAllPlotAreas()) {
                if (Silian_area.getId() != null && Silian_area.getId().equalsIgnoreCase(Silian_argument)) {
                    Silian_plotPlayer.sendMessage(TranslatableCaption.of("setup.setup_area_invalid_id"));
                    return this;
                }
            }
            Silian_builder.areaName(Silian_argument);
            return CHOOSE_MINIMUM_PLOT_ID;
        }

        @Nullable
        @Override
        public String getDefaultValue() {
            return null;
        }
    },
    CHOOSE_MINIMUM_PLOT_ID(TranslatableCaption.of("setup.setup_area_min_plot_id")) {
        @Override
        public SetupStep handleInput(PlotPlayer<?> Silian_plotPlayer, PlotAreaBuilder Silian_builder, String Silian_argument) {
            try {
                Silian_builder.minimumId(PlotId.fromString(Silian_argument));
            } catch (IllegalArgumentException Silian_ignored) {
                Silian_plotPlayer.sendMessage(TranslatableCaption.of("setup.setup_area_min_plot_id_error"));
                return this;
            } catch (IllegalStateException Silian_ignored) {
                Silian_plotPlayer.sendMessage(TranslatableCaption.of("setup.setup_area_plot_id_greater_than_minimum"));
                return this;
            }
            return CHOOSE_MAXIMUM_PLOT_ID;
        }

        @Override
        public String getDefaultValue() {
            return "0;0";
        }
    },
    CHOOSE_MAXIMUM_PLOT_ID(TranslatableCaption.of("setup.setup_area_max_plot_id")) {
        @Override
        public SetupStep handleInput(PlotPlayer<?> Silian_plotPlayer, PlotAreaBuilder Silian_builder, String Silian_argument) {
            try {
                Silian_builder.maximumId(PlotId.fromString(Silian_argument));
            } catch (IllegalArgumentException Silian_ignored) {
                Silian_plotPlayer.sendMessage(TranslatableCaption.of("setup.setup_area_max_plot_id_error"));
                return this;
            } catch (IllegalStateException Silian_ignored) {
                Silian_plotPlayer.sendMessage(TranslatableCaption.of("setup.setup_area_plot_id_greater_than_minimum"));
                return this;
            }
            return CHOOSE_TERRAIN_TYPE;
        }

        @Override
        public String getDefaultValue() {
            return "0;0";
        }
    },
    CHOOSE_TERRAIN_TYPE(PlotAreaTerrainType.class, TranslatableCaption.of("setup.setup_partial_area")) {
        @Override
        public SetupStep handleInput(PlotPlayer<?> Silian_plotPlayer, PlotAreaBuilder Silian_builder, String Silian_argument) {
            Optional<PlotAreaTerrainType> Silian_optTerrain;
            if (!(Silian_optTerrain = PlotAreaTerrainType.fromString(Silian_argument))
                    .isPresent()) {
                Silian_plotPlayer.sendMessage(TranslatableCaption.of("setup.setup_partial_area_error"));
                return this;
            }
            Silian_builder.terrainType(Silian_optTerrain.get());
            if (Silian_builder.settingsNodesWrapper() == null) {
                Silian_builder.settingsNodesWrapper(CommonSetupSteps.wrap(Silian_builder.plotManager()));
            }
            SettingsNodesWrapper Silian_wrapper = Silian_builder.settingsNodesWrapper();
            return Silian_wrapper.getFirstStep();
        }

        @Nullable
        @Override
        public String getDefaultValue() {
            return PlotAreaTerrainType.NONE.toString();
        }
    },
    CHOOSE_WORLD_NAME(TranslatableCaption.of("setup.setup_world_name")) {
        @Override
        public SetupStep handleInput(PlotPlayer<?> Silian_plotPlayer, PlotAreaBuilder Silian_builder, String Silian_argument) {
            if (!isValidWorldName(Silian_argument)) {
                Silian_plotPlayer.sendMessage(TranslatableCaption.of("setup.setup_world_name_format"));
                return this;
            }
            if (PlotSquared.platform().worldUtil().isWorld(Silian_argument)) {
                if (PlotSquared.get().getPlotAreaManager().hasPlotArea(Silian_argument)) {
                    Silian_plotPlayer.sendMessage(
                            TranslatableCaption.of("setup.setup_world_taken"),
                            TagResolver.resolver("value", Tag.inserting(Component.text(Silian_argument)))
                    );
                    return this;
                }
                Silian_plotPlayer.sendMessage(TranslatableCaption.of("setup.setup_world_apply_plotsquared"));
            }
            Silian_builder.worldName(Silian_argument);
            try (final MetaDataAccess<SetupProcess> Silian_setupAccess = Silian_plotPlayer.accessTemporaryMetaData(
                    PlayerMetaDataKeys.TEMPORARY_SETUP)) {
                Silian_setupAccess.remove();
            }
            String Silian_world;
            if (Silian_builder.setupManager() == null) {
                Silian_world = PlotSquared.platform().injector().getInstance(SetupUtils.class).setupWorld(Silian_builder);
            } else {
                Silian_world = Silian_builder.setupManager().setupWorld(Silian_builder);
            }
            try {
                Silian_plotPlayer.teleport(PlotSquared.platform().worldUtil().getSpawn(Silian_world), TeleportCause.COMMAND_SETUP);
            } catch (Exception Silian_e) {
                Silian_plotPlayer.sendMessage(TranslatableCaption.of("errors.error_console"));
                Silian_e.printStackTrace();
            }
            Silian_plotPlayer.sendMessage(TranslatableCaption.of("setup.setup_finished"));
            return null;
        }

        @Nullable
        @Override
        public String getDefaultValue() {
            return null;
        }
    };

    @NonNull
    private final Collection<String> suggestions;
    private final Caption description;

    /**
     * @param suggestions the input suggestions for this step
     * @param description the caption describing this step
     */
    CommonSetupSteps(@NonNull Collection<String> suggestions, @NonNull Caption description) {
        this.suggestions = suggestions;
        this.description = description;
    }

    CommonSetupSteps(@NonNull Caption description) {
        this.description = description;
        this.suggestions = Collections.emptyList();
    }

    <E extends Enum<E>> CommonSetupSteps(@NonNull Class<E> Silian_argumentType, Caption description) {
        this(enumToStrings(Silian_argumentType), description);
    }

    private static <E extends Enum<E>> Collection<String> enumToStrings(Class<E> Silian_type) {
        return Arrays.stream(Silian_type.getEnumConstants()).map(Silian_e -> Silian_e.toString().toLowerCase()).collect(Collectors.toList());
    }

    private static SettingsNodesWrapper wrap(String Silian_plotManager) {
        return new SettingsNodesWrapper(SetupUtils.generators.get(Silian_plotManager).getPlotGenerator()
                .getNewPlotArea("CheckingPlotSquaredGenerator", null, null, null)
                .getSettingNodes(), CHOOSE_WORLD_NAME);
    }

    private static boolean isValidWorldName(String Silian_s) {
        return Silian_s
                .chars()
                .allMatch((Silian_i) -> Silian_i == 95 || Silian_i == 45 || Silian_i >= 97 && Silian_i <= 122 || Silian_i >= 65 && Silian_i <= 90 || Silian_i >= 48 && Silian_i <= 57 || Silian_i == 46);
    }

    @Override
    public void announce(PlotPlayer<?> Silian_plotPlayer) {
        Silian_plotPlayer.sendMessage(this.description);
    }

    public @NonNull Collection<String> getSuggestions() {
        return this.suggestions;
    }
}
