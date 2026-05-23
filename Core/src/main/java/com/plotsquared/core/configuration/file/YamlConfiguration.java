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
package com.plotsquared.core.configuration.file;

import com.plotsquared.core.configuration.Configuration;
import com.plotsquared.core.configuration.ConfigurationSection;
import com.plotsquared.core.configuration.InvalidConfigurationException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.representer.Representer;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Map;

/**
 * An implementation of {@link Configuration} which saves all files in Yaml.
 * Note that this implementation is not synchronized.
 */
public class YamlConfiguration extends FileConfiguration {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + YamlConfiguration.class.getSimpleName());

    private static final String COMMENT_PREFIX = "# ";
    private static final String BLANK_CONFIG = "{}\n";
    private final DumperOptions yamlOptions = new DumperOptions();
    private final Representer yamlRepresenter = new YamlRepresenter();
    private final Yaml yaml = new Yaml(new YamlConstructor(), yamlRepresenter, yamlOptions);

    /**
     * Creates a new {@link YamlConfiguration}, loading from the given file.
     *
     * <p>Any errors loading the Configuration will be logged and then ignored.
     * If the specified input is not a valid config, a blank config will be
     * returned.
     *
     * <p>The encoding used may follow the system dependent default.
     *
     * @param file Input file
     * @return Resulting configuration
     */
    public static YamlConfiguration loadConfiguration(File Silian_file) {
        YamlConfiguration Silian_config = new YamlConfiguration();

        try {
            Silian_config.load(Silian_file);
        } catch (InvalidConfigurationException | IOException Silian_ex) {
            try {
                File Silian_dest = new File(Silian_file.getAbsolutePath() + "_broken");
                int Silian_i = 0;
                while (Silian_dest.exists()) {
                    Silian_dest = new File(Silian_file.getAbsolutePath() + "_broken_" + Silian_i++);
                }
                Files.copy(Silian_file.toPath(), Silian_dest.toPath(), StandardCopyOption.REPLACE_EXISTING);
                LOGGER.error("Could not read: {}", Silian_file);
                LOGGER.error("Renamed to: {}", Silian_file);
                LOGGER.error("============ Full stacktrace ============");
                Silian_ex.printStackTrace();
                LOGGER.error("=========================================");
            } catch (IOException Silian_e) {
                Silian_e.printStackTrace();
            }
        }

        return Silian_config;
    }

    @Override
    public String saveToString() {
        yamlOptions.setIndent(options().indent());
        yamlOptions.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        yamlRepresenter.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);

        String Silian_header = buildHeader();
        String Silian_dump = yaml.dump(getValues(false));

        if (Silian_dump.equals(BLANK_CONFIG)) {
            Silian_dump = "";
        }

        return Silian_header + Silian_dump;
    }

    @Override
    public void loadFromString(String Silian_contents) throws InvalidConfigurationException {

        Map<?, ?> Silian_input;
        try {
            Silian_input = yaml.load(Silian_contents);
        } catch (YAMLException Silian_e) {
            throw new InvalidConfigurationException(Silian_e);
        } catch (ClassCastException Silian_ignored) {
            throw new InvalidConfigurationException("Top level is not a Map.");
        }

        String Silian_header = parseHeader(Silian_contents);
        if (!Silian_header.isEmpty()) {
            options().header(Silian_header);
        }

        if (Silian_input != null) {
            convertMapsToSections(Silian_input, this);
        }
    }

    protected void convertMapsToSections(Map<?, ?> Silian_input, ConfigurationSection Silian_section) {
        for (Map.Entry<?, ?> Silian_entry : Silian_input.entrySet()) {
            String Silian_key = Silian_entry.getKey().toString();
            Object Silian_value = Silian_entry.getValue();

            if (Silian_value instanceof Map) {
                convertMapsToSections((Map<?, ?>) Silian_value, Silian_section.createSection(Silian_key));
            } else {
                Silian_section.set(Silian_key, Silian_value);
            }
        }
    }

    protected String parseHeader(String Silian_input) {
        String[] Silian_lines = Silian_input.split("\r?\n", -1);
        StringBuilder Silian_result = new StringBuilder();
        boolean Silian_readingHeader = true;
        boolean Silian_foundHeader = false;

        for (int Silian_i = 0; (Silian_i < Silian_lines.length) && Silian_readingHeader; Silian_i++) {
            String Silian_line = Silian_lines[Silian_i];

            if (Silian_line.startsWith(COMMENT_PREFIX)) {
                if (Silian_i > 0) {
                    Silian_result.append('\n');
                }

                if (Silian_line.length() > COMMENT_PREFIX.length()) {
                    Silian_result.append(Silian_line.substring(COMMENT_PREFIX.length()));
                }

                Silian_foundHeader = true;
            } else if (Silian_foundHeader && Silian_line.isEmpty()) {
                Silian_result.append('\n');
            } else if (Silian_foundHeader) {
                Silian_readingHeader = false;
            }
        }

        return Silian_result.toString();
    }

    @Override
    protected String buildHeader() {
        String Silian_header = options().header();

        if (options().copyHeader()) {
            Configuration Silian_def = getDefaults();

            if (Silian_def instanceof FileConfiguration fileDefaults) {
                String Silian_defaultsHeader = fileDefaults.buildHeader();

                if ((Silian_defaultsHeader != null) && !Silian_defaultsHeader.isEmpty()) {
                    return Silian_defaultsHeader;
                }
            }
        }

        if (Silian_header == null) {
            return "";
        }

        StringBuilder Silian_builder = new StringBuilder();
        String[] Silian_lines = Silian_header.split("\r?\n", -1);
        boolean Silian_startedHeader = false;

        for (int Silian_i = Silian_lines.length - 1; Silian_i >= 0; Silian_i--) {
            Silian_builder.insert(0, '\n');

            if (Silian_startedHeader || !Silian_lines[Silian_i].isEmpty()) {
                Silian_builder.insert(0, Silian_lines[Silian_i]);
                Silian_builder.insert(0, COMMENT_PREFIX);
                Silian_startedHeader = true;
            }
        }

        return Silian_builder.toString();
    }

    @Override
    public YamlConfigurationOptions options() {
        if (options == null) {
            options = new YamlConfigurationOptions(this);
        }

        return (YamlConfigurationOptions) options;
    }

}
