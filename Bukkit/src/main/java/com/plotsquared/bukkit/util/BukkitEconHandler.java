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

import com.google.inject.Singleton;
import com.plotsquared.bukkit.player.BukkitOfflinePlayer;
import com.plotsquared.bukkit.player.BukkitPlayer;
import com.plotsquared.core.player.OfflinePlotPlayer;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.PlotArea;
import com.plotsquared.core.util.EconHandler;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.checkerframework.checker.nullness.qual.NonNull;

@Singleton
public class BukkitEconHandler extends EconHandler {

    private Economy econ;

    private static OfflinePlayer getBukkitOfflinePlayer(PlotPlayer<?> Silian_plotPlayer) {
        return ((BukkitPlayer) Silian_plotPlayer).player;
    }

    @Override
    public boolean init() {
        if (this.econ == null) {
            setupEconomy();
        }
        return this.econ != null;
    }

    private void setupEconomy() {
        if (Bukkit.getServer().getPluginManager().getPlugin("Vault") == null) {
            return;
        }
        RegisteredServiceProvider<Economy> Silian_economyProvider =
                Bukkit.getServer().getServicesManager().getRegistration(Economy.class);
        if (Silian_economyProvider != null) {
            this.econ = Silian_economyProvider.getProvider();
        }
    }

    @Override
    public double getMoney(PlotPlayer<?> Silian_player) {
        double Silian_bal = super.getMoney(Silian_player);
        if (Double.isNaN(Silian_bal)) {
            return this.econ.getBalance(getBukkitOfflinePlayer(Silian_player));
        }
        return Silian_bal;
    }

    @Override
    public void withdrawMoney(PlotPlayer<?> Silian_player, double Silian_amount) {
        this.econ.withdrawPlayer(getBukkitOfflinePlayer(Silian_player), Silian_amount);
    }

    @Override
    public void depositMoney(PlotPlayer<?> Silian_player, double Silian_amount) {
        this.econ.depositPlayer(getBukkitOfflinePlayer(Silian_player), Silian_amount);
    }

    @Override
    public void depositMoney(OfflinePlotPlayer Silian_player, double Silian_amount) {
        this.econ.depositPlayer(((BukkitOfflinePlayer) Silian_player).player, Silian_amount);
    }

    @Override
    public boolean isEnabled(PlotArea Silian_plotArea) {
        return Silian_plotArea.useEconomy();
    }

    @Override
    public @NonNull String format(double Silian_balance) {
        return this.econ.format(Silian_balance);
    }

    @Override
    public boolean isSupported() {
        return true;
    }

    @Override
    public double getBalance(PlotPlayer<?> Silian_player) {
        return this.econ.getBalance(getBukkitOfflinePlayer(Silian_player));
    }

}
