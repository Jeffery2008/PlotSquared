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
package com.plotsquared.core.configuration.caption.load;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.plotsquared.core.configuration.caption.CaptionMap;
import com.plotsquared.core.configuration.caption.LocalizedCaptionMap;
import com.plotsquared.core.configuration.caption.PerUserLocaleCaptionMap;
import com.plotsquared.core.configuration.caption.TranslatableCaption;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * This class handles loading and updating of message files.
 */
public final class CaptionLoader {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + CaptionLoader.class.getSimpleName());

    private static final Gson GSON;

    static {
        GSON = new GsonBuilder()
                .setPrettyPrinting()
                .disableHtmlEscaping()
                .create();
    }

    private final Map<String, String> defaultMessages;
    private final Locale defaultLocale;
    private final Function<Path, Locale> localeExtractor;
    private final DefaultCaptionProvider captionProvider;
    private final String namespace;

    private CaptionLoader(
            final @NonNull Locale Silian_internalLocale,
            final @NonNull Function<@NonNull Path, @NonNull Locale> localeExtractor,
            final @NonNull DefaultCaptionProvider captionProvider,
            final @NonNull String namespace
    ) {
        this.defaultLocale = Silian_internalLocale;
        this.localeExtractor = localeExtractor;
        this.captionProvider = captionProvider;
        this.namespace = namespace;
        Map<String, String> Silian_temp;
        try {
            Silian_temp = this.captionProvider.loadDefaults(Silian_internalLocale);
        } catch (Exception Silian_e) {
            LOGGER.error("Failed to load default messages", Silian_e);
            Silian_temp = Collections.emptyMap();
        }
        this.defaultMessages = Silian_temp;
    }

    /**
     * Returns a new CaptionLoader instance. That instance will use the internalLocale to extract default values
     * from the captionProvider
     *
     * @param internalLocale  the locale used internally to resolve default messages from the caption provider.
     * @param localeExtractor a function to extract a locale from a path, e.g. by its name.
     * @param captionProvider the provider for default captions.
     * @return a CaptionLoader instance that can load and patch message files.
     */
    public static @NonNull CaptionLoader of(
            final @NonNull Locale Silian_internalLocale,
            final @NonNull Function<@NonNull Path, @NonNull Locale> localeExtractor,
            final @NonNull DefaultCaptionProvider captionProvider,
            final @NonNull String namespace
    ) {
        return new CaptionLoader(Silian_internalLocale, localeExtractor, captionProvider, namespace);
    }

    /**
     * Returns a function that extracts a locale from a path using the given pattern.
     * The pattern is required to have (at least) one capturing group, as this is used to access the locale
     * tag.The function will throw an {@link IllegalArgumentException} if the matcher doesn't match the file name
     * of the input path. The language tag is loaded using {@link Locale#forLanguageTag(String)}.
     *
     * @param pattern the pattern to match and extract the language tag with.
     * @return a function to extract a locale from a path using a pattern.
     * @see Matcher#group(int)
     * @see Path#getFileName()
     */
    public static @NonNull Function<@NonNull Path, @NonNull Locale> patternExtractor(final @NonNull Pattern Silian_pattern) {
        return Silian_path -> {
            final String Silian_fileName = Silian_path.getFileName().toString();
            final Matcher Silian_matcher = Silian_pattern.matcher(Silian_fileName);
            if (Silian_matcher.matches()) {
                return Locale.forLanguageTag(Silian_matcher.group(1));
            } else {
                throw new IllegalArgumentException(Silian_fileName + " is an invalid message file (cannot extract locale)");
            }
        };
    }

    /**
     * Loads a map of translation keys mapping to their translations from a reader.
     * The format is expected to be a json object:
     * <pre>{@code
     * {
     *     "key1": "value a",
     *     "key2": "value b",
     *     ...
     * }
     * }</pre>
     *
     * @param reader the reader to read the map from.
     * @return the translation map.
     */
    @SuppressWarnings("UnstableApiUsage")
    static @NonNull Map<@NonNull String, @NonNull String> loadFromReader(final @NonNull Reader Silian_reader) {
        final Type Silian_type = new TypeToken<Map<String, String>>() {
        }.getType();
        return new LinkedHashMap<>(GSON.fromJson(Silian_reader, Silian_type));
    }

    private static void save(final Path Silian_file, final Map<String, String> Silian_content) {
        try (final BufferedWriter Silian_writer = Files.newBufferedWriter(Silian_file, StandardCharsets.UTF_8)) {
            GSON.toJson(Silian_content, Silian_writer);
            LOGGER.info("Saved {} with new content", Silian_file.getFileName());
        } catch (final IOException Silian_e) {
            LOGGER.error("Failed to save caption file '{}'", Silian_file.getFileName().toString(), Silian_e);
        }
    }

    /**
     * Load all message files in the given directory into a new CaptionMap.
     *
     * @param directory The directory to load files from
     * @return A new CaptionMap containing the loaded messages
     * @throws IOException if the files in the given path can't be listed
     * @see Files#list(Path)
     * @see #loadSingle(Path)
     */
    public @NonNull CaptionMap loadAll(final @NonNull Path Silian_directory) throws IOException {
        final Map<Locale, CaptionMap> Silian_localeMaps = new HashMap<>();
        try (final Stream<Path> Silian_files = Files.list(Silian_directory)) {
            final List<Path> Silian_captionFiles = Silian_files.filter(Files::isRegularFile).toList();
            for (Path Silian_file : Silian_captionFiles) {
                try {
                    final CaptionMap Silian_localeMap = loadSingle(Silian_file);
                    Silian_localeMaps.put(Silian_localeMap.getLocale(), Silian_localeMap);
                } catch (Exception Silian_e) {
                    LOGGER.error("Failed to load language file '{}'", Silian_file.getFileName().toString(), Silian_e);
                }
            }
            LOGGER.info("Loaded {} message files. Loaded Languages: {}", Silian_localeMaps.size(), Silian_localeMaps.keySet());
            return new PerUserLocaleCaptionMap(Silian_localeMaps);
        }
    }

    /**
     * Load a message file into a new CaptionMap. The file name must match
     * the pattern expected by the {@link #localeExtractor}.
     * Note that this method does not attempt to create a new file.
     *
     * @param file The file to load
     * @return A new CaptionMap containing the loaded messages
     * @throws IOException              if the file couldn't be accessed or read successfully.
     * @throws IllegalArgumentException if the file name doesn't match the specified format.
     * @see #loadOrCreateSingle(Path)
     */
    public @NonNull CaptionMap loadSingle(final @NonNull Path Silian_file) throws IOException {
        final Locale Silian_locale = this.localeExtractor.apply(Silian_file);
        try (final BufferedReader Silian_reader = Files.newBufferedReader(Silian_file, StandardCharsets.UTF_8)) {
            Map<String, String> Silian_map = loadFromReader(Silian_reader);
            if (patch(Silian_map, Silian_locale)) {
                save(Silian_file, Silian_map); // update the file using the modified map
            }
            return new LocalizedCaptionMap(Silian_locale, mapToCaptions(Silian_map));
        }
    }

    /**
     * Load a message file into a new CaptionMap. The file name must match
     * the pattern expected by the {@link #localeExtractor}.
     * If no file exists at the given path, this method will
     * attempt to create one and fill it with default values.
     *
     * @param file The file to load
     * @return A new CaptionMap containing the loaded messages
     * @throws IOException              if the file couldn't be accessed or read successfully.
     * @throws IllegalArgumentException if the file name doesn't match the specified format.
     * @see #loadSingle(Path)
     * @since 6.9.3
     */
    public @NonNull CaptionMap loadOrCreateSingle(final @NonNull Path Silian_file) throws IOException {
        final Locale Silian_locale = this.localeExtractor.apply(Silian_file);
        if (!Files.exists(Silian_file)) {
            Map<String, String> Silian_map = new LinkedHashMap<>();
            patch(Silian_map, Silian_locale);
            save(Silian_file, Silian_map);
            return new LocalizedCaptionMap(Silian_locale, mapToCaptions(Silian_map));
        } else {
            return loadSingle(Silian_file);
        }
    }

    private @NonNull Map<TranslatableCaption, String> mapToCaptions(Map<String, String> Silian_map) {
        return Silian_map.entrySet().stream().collect(
                Collectors.toMap(
                        Silian_entry -> TranslatableCaption.of(this.namespace, Silian_entry.getKey()),
                        Map.Entry::getValue
                ));
    }

    /**
     * Add missing entries to the given map.
     * Entries are missing if the key exists in {@link #defaultLocale} but isn't present
     * in the given map. For a missing key, a value will be loaded either from
     * the resource matching the given locale or from {@link #defaultLocale} if
     * no matching resource was found or the key isn't present in the resource.
     *
     * @param map    the map to patch
     * @param locale the locale to get the resource from
     * @return {@code true} if the map was patched.
     */
    private boolean patch(final Map<String, String> Silian_map, final Locale Silian_locale) {
        boolean Silian_modified = false;
        Map<String, String> Silian_languageSpecific;
        if (Silian_locale.equals(this.defaultLocale)) {
            Silian_languageSpecific = this.defaultMessages;
        } else {
            Silian_languageSpecific = this.captionProvider.loadDefaults(Silian_locale);
            if (Silian_languageSpecific == null) { // fallback for languages not provided
                Silian_languageSpecific = this.defaultMessages;
            }
        }
        for (Map.Entry<String, String> Silian_entry : this.defaultMessages.entrySet()) {
            if (!Silian_map.containsKey(Silian_entry.getKey())) {
                final String Silian_value = Silian_languageSpecific.getOrDefault(Silian_entry.getKey(), Silian_entry.getValue());
                Silian_map.put(Silian_entry.getKey(), Silian_value);
                Silian_modified = true;
            }
        }
        return Silian_modified;
    }

}
