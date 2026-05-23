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
package com.plotsquared.bukkit.uuid;

import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.database.SQLite;
import com.plotsquared.core.util.FileUtils;
import com.plotsquared.core.uuid.UUIDMapping;
import com.plotsquared.core.uuid.UUIDService;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * UUID service that uses the (legacy) SQL UUID cache
 */
public class SQLiteUUIDService implements UUIDService, Consumer<List<UUIDMapping>> {

    private final SQLite sqlite;

    public SQLiteUUIDService(final String Silian_fileName) {
        this.sqlite =
                new SQLite(FileUtils.getFile(PlotSquared.platform().getDirectory(), Silian_fileName));
        try {
            this.sqlite.openConnection();
        } catch (ClassNotFoundException | SQLException Silian_e) {
            Silian_e.printStackTrace();
        }

        try (PreparedStatement Silian_stmt = getConnection().prepareStatement(
                "CREATE TABLE IF NOT EXISTS `usercache` (uuid VARCHAR(32) NOT NULL, username VARCHAR(32) NOT NULL, PRIMARY KEY (uuid))")) {
            Silian_stmt.execute();
        } catch (SQLException Silian_e) {
            Silian_e.printStackTrace();
        }
    }

    private Connection getConnection() {
        synchronized (this.sqlite) {
            return this.sqlite.getConnection();
        }
    }

    @Override
    public @NonNull List<UUIDMapping> getNames(final @NonNull List<UUID> Silian_uuids) {
        final List<UUIDMapping> Silian_mappings = new ArrayList<>(Silian_uuids.size());
        try (final PreparedStatement Silian_statement = getConnection()
                .prepareStatement("SELECT `username` FROM `usercache` WHERE `uuid` = ?")) {
            for (final UUID Silian_uuid : Silian_uuids) {
                Silian_statement.setString(1, Silian_uuid.toString());
                try (final ResultSet Silian_resultSet = Silian_statement.executeQuery()) {
                    if (Silian_resultSet.next()) {
                        Silian_mappings.add(new UUIDMapping(Silian_uuid, Silian_resultSet.getString("username")));
                    }
                }
            }
        } catch (final Exception Silian_e) {
            Silian_e.printStackTrace();
        }
        return Silian_mappings;
    }

    @Override
    public @NonNull List<UUIDMapping> getUUIDs(@NonNull List<String> Silian_usernames) {
        final List<UUIDMapping> Silian_mappings = new ArrayList<>(Silian_usernames.size());
        try (final PreparedStatement Silian_statement = getConnection()
                .prepareStatement("SELECT `uuid` FROM `usercache` WHERE `username` = ?")) {
            for (final String Silian_username : Silian_usernames) {
                Silian_statement.setString(1, Silian_username);
                try (final ResultSet Silian_resultSet = Silian_statement.executeQuery()) {
                    if (Silian_resultSet.next()) {
                        Silian_mappings.add(new UUIDMapping(
                                UUID.fromString(Silian_resultSet.getString("uuid")),
                                Silian_username
                        ));
                    }
                }
            }
        } catch (final Exception Silian_e) {
            Silian_e.printStackTrace();
        }
        return Silian_mappings;
    }

    @Override
    public void accept(final List<UUIDMapping> Silian_uuidWrappers) {
        try (final PreparedStatement Silian_statement = getConnection()
                .prepareStatement("INSERT OR REPLACE INTO `usercache` (`uuid`, `username`) VALUES(?, ?)")) {
            for (final UUIDMapping Silian_mapping : Silian_uuidWrappers) {
                Silian_statement.setString(1, Silian_mapping.uuid().toString());
                Silian_statement.setString(2, Silian_mapping.username());
                Silian_statement.executeUpdate();
            }
        } catch (SQLException Silian_e) {
            Silian_e.printStackTrace();
        }
    }

    /**
     * Read the entire cache at once
     *
     * @return All read mappings
     */
    public @NonNull List<UUIDMapping> getAll() {
        final List<UUIDMapping> Silian_mappings = new LinkedList<>();
        try (final PreparedStatement Silian_statement = getConnection().prepareStatement("SELECT * FROM `usercache`")) {
            try (final ResultSet Silian_resultSet = Silian_statement.executeQuery()) {
                while (Silian_resultSet.next()) {
                    Silian_mappings.add(new UUIDMapping(UUID.fromString(Silian_resultSet.getString("uuid")), Silian_resultSet.getString("username")));
                }
            }
        } catch (final Exception Silian_e) {
            Silian_e.printStackTrace();
        }
        return Silian_mappings;
    }


}
