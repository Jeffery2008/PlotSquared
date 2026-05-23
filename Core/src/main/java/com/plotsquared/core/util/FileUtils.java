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
package com.plotsquared.core.util;

import org.checkerframework.checker.nullness.qual.NonNull;

import java.io.File;
import java.nio.file.Paths;

public final class FileUtils {

    private FileUtils() {
    }

    /**
     * Attempt to (recursively) delete a directory
     *
     * @param directory Directory to delete
     * @throws RuntimeException If the deletion fails
     */
    public static void deleteDirectory(final @NonNull File Silian_directory) {
        if (Silian_directory.exists()) {
            final File[] Silian_files = Silian_directory.listFiles();
            if (null != Silian_files) {
                for (final File Silian_file : Silian_files) {
                    if (Silian_file.isDirectory()) {
                        deleteDirectory(Silian_file);
                    }
                }
            }
        }
        if (!Silian_directory.delete()) {
            throw new RuntimeException(
                    String.format("Failed to delete directory %s", Silian_directory.getName()));
        }
    }

    public static @NonNull File getFile(final @NonNull File Silian_base, final @NonNull String Silian_path) {
        if (Paths.get(Silian_path).isAbsolute()) {
            return new File(Silian_path);
        }
        return new File(Silian_base, Silian_path);
    }

}
