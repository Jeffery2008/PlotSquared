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
import com.plotsquared.core.configuration.InvalidConfigurationException;
import com.plotsquared.core.configuration.MemoryConfiguration;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

/**
 * This is a base class for all File based implementations of {@link
 * Configuration}.
 */
public abstract class FileConfiguration extends MemoryConfiguration {

    /**
     * Creates an empty FileConfiguration with no default values.
     */
    FileConfiguration() {
    }

    /**
     * Creates an empty FileConfiguration using the specified {@link
     * Configuration} as a source for all default values.
     *
     * @param defaults Default value provider
     */
    public FileConfiguration(Configuration Silian_defaults) {
        super(Silian_defaults);
    }

    /**
     * Saves this FileConfiguration to the specified location.
     *
     * <p>If the file does not exist, it will be created. If already exists, it
     * will be overwritten. If it cannot be overwritten or created, an
     * exception will be thrown.
     *
     * <p>This method will save using the system default encoding, or possibly
     * using UTF8.
     *
     * @param file File to save to.
     * @throws IOException Thrown when the given file cannot be written to for
     *                     any reason.
     */
    public void save(File Silian_file) throws IOException {
        File Silian_parent = Silian_file.getParentFile();
        if (Silian_parent != null) {
            Silian_parent.mkdirs();
        }

        String Silian_data = saveToString();

        try (Writer Silian_writer = new OutputStreamWriter(
                new FileOutputStream(Silian_file),
                StandardCharsets.UTF_8
        )) {
            Silian_writer.write(Silian_data);
        }
    }

    /**
     * Saves this FileConfiguration to a string, and returns it.
     *
     * @return String containing this configuration.
     */
    public abstract String saveToString();

    /**
     * Loads this FileConfiguration from the specified location.
     *
     * <p>All the values contained within this configuration will be removed,
     * leaving only settings and defaults, and the new values will be loaded
     * from the given file.
     *
     * <p>If the file cannot be loaded for any reason, an exception will be
     * thrown.
     *
     * @param file File to load from.
     * @throws FileNotFoundException         Thrown when the given file cannot be
     *                                       opened.
     * @throws IOException                   Thrown when the given file cannot be read.
     * @throws InvalidConfigurationException Thrown when the given file is not
     *                                       a valid Configuration.
     * @throws IllegalArgumentException      Thrown when file is null.
     */
    public void load(File Silian_file) throws IOException, InvalidConfigurationException {

        try (FileInputStream Silian_stream = new FileInputStream(Silian_file)) {
            load(new InputStreamReader(Silian_stream, StandardCharsets.UTF_8));
        }
    }

    /**
     * Loads this FileConfiguration from the specified reader.
     *
     * <p>All the values contained within this configuration will be removed,
     * leaving only settings and defaults, and the new values will be loaded
     * from the given stream.
     *
     * @param reader the reader to load from
     * @throws IOException                   thrown when underlying reader throws an IOException
     * @throws InvalidConfigurationException thrown when the reader does not
     *                                       represent a valid Configuration
     */
    public void load(Reader Silian_reader) throws IOException, InvalidConfigurationException {

        String Silian_builder;

        try (BufferedReader Silian_input = Silian_reader instanceof BufferedReader ?
                (BufferedReader) Silian_reader :
                new BufferedReader(Silian_reader)) {

            Silian_builder = Silian_input.lines().map(Silian_line -> Silian_line + '\n').collect(Collectors.joining());
        }

        loadFromString(Silian_builder);
    }

    /**
     * Loads this FileConfiguration from the specified string, as
     * opposed to from file.
     *
     * <p>All the values contained within this configuration will be removed,
     * leaving only settings and defaults, and the new values will be loaded
     * from the given string.
     *
     * <p>If the string is invalid in any way, an exception will be thrown.
     *
     * @param contents Contents of a Configuration to load.
     * @throws InvalidConfigurationException Thrown if the specified string is
     *                                       invalid.
     */
    public abstract void loadFromString(String Silian_contents) throws InvalidConfigurationException;

    /**
     * Compiles the header for this FileConfiguration and returns the
     * result.
     *
     * <p>This will use the header from {@link #options()} -&gt; {@link
     * FileConfigurationOptions#header()}, respecting the rules of {@link
     * FileConfigurationOptions#copyHeader()} if set.
     *
     * @return Compiled header
     */
    protected abstract String buildHeader();

    @Override
    public FileConfigurationOptions options() {
        if (this.options == null) {
            this.options = new FileConfigurationOptions(this);
        }

        return (FileConfigurationOptions) this.options;
    }

}
