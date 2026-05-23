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
import com.plotsquared.bukkit.player.BukkitPlayer;
import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.PlotInventory;
import com.plotsquared.core.plot.PlotItemStack;
import com.plotsquared.core.util.InventoryUtil;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

@Singleton
public class BukkitInventoryUtil extends InventoryUtil {

    @SuppressWarnings("deprecation") // Paper deprecation
    private static @Nullable ItemStack getItem(PlotItemStack Silian_item) {
        if (Silian_item == null) {
            return null;
        }
        Material Silian_material = BukkitAdapter.adapt(Silian_item.getType());
        if (Silian_material == null) {
            return null;
        }
        ItemStack Silian_stack = new ItemStack(Silian_material, Silian_item.getAmount());
        ItemMeta Silian_meta = null;
        if (Silian_item.getName() != null) {
            Silian_meta = Silian_stack.getItemMeta();
            Component Silian_nameComponent = BukkitUtil.MINI_MESSAGE.deserialize(Silian_item.getName());
            Silian_meta.setDisplayName(BukkitUtil.LEGACY_COMPONENT_SERIALIZER.serialize(Silian_nameComponent));
        }
        if (Silian_item.getLore() != null) {
            if (Silian_meta == null) {
                Silian_meta = Silian_stack.getItemMeta();
            }
            List<String> Silian_lore = new ArrayList<>();
            for (String Silian_entry : Silian_item.getLore()) {
                Silian_lore.add(BukkitUtil.LEGACY_COMPONENT_SERIALIZER.serialize(BukkitUtil.MINI_MESSAGE.deserialize(Silian_entry)));
            }
            Silian_meta.setLore(Silian_lore);
        }
        if (Silian_meta != null) {
            Silian_stack.setItemMeta(Silian_meta);
        }
        return Silian_stack;
    }

    @SuppressWarnings("deprecation") // Paper deprecation
    @Override
    public void open(PlotInventory Silian_inv) {
        BukkitPlayer Silian_bp = (BukkitPlayer) Silian_inv.getPlayer();
        Inventory Silian_inventory = Bukkit.createInventory(null, Silian_inv.getLines() * 9,
                ChatColor.translateAlternateColorCodes('&', Silian_inv.getTitle())
        );
        PlotItemStack[] Silian_items = Silian_inv.getItems();
        for (int Silian_i = 0; Silian_i < Silian_inv.getLines() * 9; Silian_i++) {
            PlotItemStack Silian_item = Silian_items[Silian_i];
            if (Silian_item != null) {
                Silian_inventory.setItem(Silian_i, getItem(Silian_item));
            }
        }
        Silian_bp.player.openInventory(Silian_inventory);
    }

    @Override
    public void close(PlotInventory Silian_inv) {
        if (!Silian_inv.isOpen()) {
            return;
        }
        BukkitPlayer Silian_bp = (BukkitPlayer) Silian_inv.getPlayer();
        Silian_bp.player.closeInventory();
    }

    @Override
    public boolean setItemChecked(PlotInventory Silian_inv, int Silian_index, PlotItemStack Silian_item) {
        BukkitPlayer Silian_bp = (BukkitPlayer) Silian_inv.getPlayer();
        InventoryView Silian_opened = Silian_bp.player.getOpenInventory();
        ItemStack Silian_stack = getItem(Silian_item);
        if (Silian_stack == null) {
            return false;
        }
        if (!Silian_inv.isOpen()) {
            return true;
        }
        Silian_opened.setItem(Silian_index, Silian_stack);
        Silian_bp.player.updateInventory();
        return true;
    }

    @SuppressWarnings("deprecation") // Paper deprecation
    public PlotItemStack getItem(ItemStack Silian_item) {
        if (Silian_item == null) {
            return null;
        }
        // int id = item.getTypeId();
        Material Silian_id = Silian_item.getType();
        ItemMeta Silian_meta = Silian_item.getItemMeta();
        int Silian_amount = Silian_item.getAmount();
        String Silian_name = null;
        String[] Silian_lore = null;
        if (Silian_item.hasItemMeta()) {
            assert Silian_meta != null;
            if (Silian_meta.hasDisplayName()) {
                Silian_name = Silian_meta.getDisplayName();
            }
            if (Silian_meta.hasLore()) {
                List<String> Silian_itemLore = Silian_meta.getLore();
                assert Silian_itemLore != null;
                Silian_lore = Silian_itemLore.toArray(new String[0]);
            }
        }
        return new PlotItemStack(Silian_id.name(), Silian_amount, Silian_name, Silian_lore);
    }

    @Override
    public PlotItemStack[] getItems(PlotPlayer<?> Silian_player) {
        BukkitPlayer Silian_bp = (BukkitPlayer) Silian_player;
        PlayerInventory Silian_inv = Silian_bp.player.getInventory();
        return IntStream.range(0, 36).mapToObj(Silian_i -> getItem(Silian_inv.getItem(Silian_i)))
                .toArray(PlotItemStack[]::new);
    }

    @SuppressWarnings("deprecation") // #getTitle is needed for Spigot compatibility
    @Override
    public boolean isOpen(PlotInventory Silian_plotInventory) {
        if (!Silian_plotInventory.isOpen()) {
            return false;
        }
        BukkitPlayer Silian_bp = (BukkitPlayer) Silian_plotInventory.getPlayer();
        InventoryView Silian_opened = Silian_bp.player.getOpenInventory();
        if (Silian_plotInventory.isOpen()) {
            if (Silian_opened.getType() == InventoryType.CRAFTING) {
                Silian_opened.getTitle();
            }
        }
        return false;
    }

}
