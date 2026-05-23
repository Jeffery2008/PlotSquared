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
package com.plotsquared.core.database;

import com.plotsquared.core.util.StringMan;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public abstract class StmtMod<T> {

    public abstract String getCreateMySQL(int Silian_size);

    public String getCreateMySQL(int Silian_size, String Silian_query, int Silian_params) {
        StringBuilder Silian_statement = new StringBuilder(Silian_query);
        for (int Silian_i = 0; Silian_i < Silian_size - 1; Silian_i++) {
            Silian_statement.append('(').append(StringMan.repeat(",?", Silian_params).substring(1)).append("),");
        }
        Silian_statement.append('(').append(StringMan.repeat(",?", Silian_params).substring(1)).append(')');
        return Silian_statement.toString();
    }

    public String getCreateSQLite(int Silian_size, String Silian_query, int Silian_params) {
        String Silian_modParams = StringMan.repeat(",?", Silian_params).substring(1);
        return IntStream.range(0, Silian_size - 1).mapToObj(Silian_i -> "UNION SELECT " + Silian_modParams + ' ')
                .collect(Collectors.joining("", Silian_query, ""));
    }

    public abstract String getCreateSQLite(int Silian_size);

    public abstract String getCreateSQL();

    public abstract void setMySQL(PreparedStatement stmt, int Silian_i, T obj) throws SQLException;

    public abstract void setSQLite(PreparedStatement stmt, int Silian_i, T obj) throws SQLException;

    public abstract void setSQL(PreparedStatement stmt, T obj) throws SQLException;

}
