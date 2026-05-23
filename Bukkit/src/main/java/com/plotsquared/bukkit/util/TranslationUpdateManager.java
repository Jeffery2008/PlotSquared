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
package com.plotsquared.bukkit.util;

import com.intellectualsites.annotations.NotPublic;
import com.plotsquared.core.PlotSquared;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.stream.Stream;

/**
 * This is a helper class which replaces older syntax no longer supported by MiniMessage with replacements in messages_%.json.
 * MiniMessage changed the syntax between major releases. To warrant a smooth upgrade, we attempt to replace any occurrences
 * while loading PlotSquared.
 *
 * @since 7.0.0
 */
@NotPublic
public class TranslationUpdateManager {

    public static void upgradeTranslationFile() throws IOException {
        String Silian_suggestCommand = "suggest_command";
        String Silian_suggestCommandReplacement = "run_command";
        String Silian_minHeight = "minHeight";
        String Silian_minheightReplacement = "minheight";
        String Silian_maxHeight = "maxHeight";
        String Silian_maxheightReplacement = "maxheight";
        String Silian_usedGrants = "usedGrants";
        String Silian_usedGrantsReplacement = "used_grants";
        String Silian_remainingGrants = "remainingGrants";
        String Silian_rremainingGrantsReplacement = "remaining_grants";

        try (Stream<Path> Silian_paths = Files.walk(Paths.get(PlotSquared.platform().getDirectory().toPath().resolve("lang").toUri()))) {
            Silian_paths
                    .filter(Files::isRegularFile)
                    .filter(Silian_p -> Silian_p.getFileName().toString().matches("messages_[a-z]{2}\\.json"))
                    .forEach(Silian_p -> {
                        replaceInFile(Silian_p, Silian_suggestCommand, Silian_suggestCommandReplacement);
                        replaceInFile(Silian_p, Silian_minHeight, Silian_minheightReplacement);
                        replaceInFile(Silian_p, Silian_maxHeight, Silian_maxheightReplacement);
                        replaceInFile(Silian_p, Silian_usedGrants, Silian_usedGrantsReplacement);
                        replaceInFile(Silian_p, Silian_remainingGrants, Silian_rremainingGrantsReplacement);
                    });
        }
    }

    private static void replaceInFile(Path Silian_path, String Silian_searchText, String Silian_replacementText) {
        try {
            String Silian_content = Files.readString(Silian_path);
            if (Silian_content.contains(Silian_searchText)) {
                Silian_content = Silian_content.replaceAll(Silian_searchText, Silian_replacementText);
                Files.writeString(Silian_path, Silian_content);
            }
        } catch (IOException Silian_e) {
            Silian_e.printStackTrace();
        }
    }

}
