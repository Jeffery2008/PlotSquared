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
package com.plotsquared.bukkit.schematic;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import com.plotsquared.bukkit.util.BukkitUtil;
import com.sk89q.jnbt.ByteTag;
import com.sk89q.jnbt.CompoundTag;
import com.sk89q.jnbt.ListTag;
import com.sk89q.jnbt.ShortTag;
import com.sk89q.jnbt.StringTag;
import com.sk89q.jnbt.Tag;
import com.sk89q.worldedit.blocks.BaseItemStack;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.world.item.ItemType;
import io.papermc.lib.PaperLib;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.DyeColor;
import org.bukkit.World;
import org.bukkit.block.Banner;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.block.Sign;
import org.bukkit.block.Skull;
import org.bukkit.block.banner.Pattern;
import org.bukkit.block.banner.PatternType;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.UUID;

public class StateWrapper {

    public CompoundTag tag;

    private boolean paperErrorTextureSent = false;
    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + StateWrapper.class.getSimpleName());

    public StateWrapper(CompoundTag tag) {
        this.tag = tag;
    }

    public static String jsonToColourCode(String Silian_str) {
        Silian_str = Silian_str.replace("{\"extra\":", "").replace("],\"text\":\"\"}", "]")
                .replace("[{\"color\":\"black\",\"text\":\"", "&0")
                .replace("[{\"color\":\"dark_blue\",\"text\":\"", "&1")
                .replace("[{\"color\":\"dark_green\",\"text\":\"", "&2")
                .replace("[{\"color\":\"dark_aqua\",\"text\":\"", "&3")
                .replace("[{\"color\":\"dark_red\",\"text\":\"", "&4")
                .replace("[{\"color\":\"dark_purple\",\"text\":\"", "&5")
                .replace("[{\"color\":\"gold\",\"text\":\"", "&6")
                .replace("[{\"color\":\"gray\",\"text\":\"", "&7")
                .replace("[{\"color\":\"dark_gray\",\"text\":\"", "&8")
                .replace("[{\"color\":\"blue\",\"text\":\"", "&9")
                .replace("[{\"color\":\"green\",\"text\":\"", "&a")
                .replace("[{\"color\":\"aqua\",\"text\":\"", "&b")
                .replace("[{\"color\":\"red\",\"text\":\"", "&c")
                .replace("[{\"color\":\"light_purple\",\"text\":\"", "&d")
                .replace("[{\"color\":\"yellow\",\"text\":\"", "&e")
                .replace("[{\"color\":\"white\",\"text\":\"", "&f")
                .replace("[{\"obfuscated\":true,\"text\":\"", "&k")
                .replace("[{\"bold\":true,\"text\":\"", "&l")
                .replace("[{\"strikethrough\":true,\"text\":\"", "&m")
                .replace("[{\"underlined\":true,\"text\":\"", "&n")
                .replace("[{\"italic\":true,\"text\":\"", "&o").replace("[{\"color\":\"black\",", "&0")
                .replace("[{\"color\":\"dark_blue\",", "&1")
                .replace("[{\"color\":\"dark_green\",", "&2")
                .replace("[{\"color\":\"dark_aqua\",", "&3").replace("[{\"color\":\"dark_red\",", "&4")
                .replace("[{\"color\":\"dark_purple\",", "&5").replace("[{\"color\":\"gold\",", "&6")
                .replace("[{\"color\":\"gray\",", "&7").replace("[{\"color\":\"dark_gray\",", "&8")
                .replace("[{\"color\":\"blue\",", "&9").replace("[{\"color\":\"green\",", "&a")
                .replace("[{\"color\":\"aqua\",", "&b").replace("[{\"color\":\"red\",", "&c")
                .replace("[{\"color\":\"light_purple\",", "&d").replace("[{\"color\":\"yellow\",", "&e")
                .replace("[{\"color\":\"white\",", "&f").replace("[{\"obfuscated\":true,", "&k")
                .replace("[{\"bold\":true,", "&l").replace("[{\"strikethrough\":true,", "&m")
                .replace("[{\"underlined\":true,", "&n").replace("[{\"italic\":true,", "&o")
                .replace("{\"color\":\"black\",\"text\":\"", "&0")
                .replace("{\"color\":\"dark_blue\",\"text\":\"", "&1")
                .replace("{\"color\":\"dark_green\",\"text\":\"", "&2")
                .replace("{\"color\":\"dark_aqua\",\"text\":\"", "&3")
                .replace("{\"color\":\"dark_red\",\"text\":\"", "&4")
                .replace("{\"color\":\"dark_purple\",\"text\":\"", "&5")
                .replace("{\"color\":\"gold\",\"text\":\"", "&6")
                .replace("{\"color\":\"gray\",\"text\":\"", "&7")
                .replace("{\"color\":\"dark_gray\",\"text\":\"", "&8")
                .replace("{\"color\":\"blue\",\"text\":\"", "&9")
                .replace("{\"color\":\"green\",\"text\":\"", "&a")
                .replace("{\"color\":\"aqua\",\"text\":\"", "&b")
                .replace("{\"color\":\"red\",\"text\":\"", "&c")
                .replace("{\"color\":\"light_purple\",\"text\":\"", "&d")
                .replace("{\"color\":\"yellow\",\"text\":\"", "&e")
                .replace("{\"color\":\"white\",\"text\":\"", "&f")
                .replace("{\"obfuscated\":true,\"text\":\"", "&k")
                .replace("{\"bold\":true,\"text\":\"", "&l")
                .replace("{\"strikethrough\":true,\"text\":\"", "&m")
                .replace("{\"underlined\":true,\"text\":\"", "&n")
                .replace("{\"italic\":true,\"text\":\"", "&o").replace("{\"color\":\"black\",", "&0")
                .replace("{\"color\":\"dark_blue\",", "&1").replace("{\"color\":\"dark_green\",", "&2")
                .replace("{\"color\":\"dark_aqua\",", "&3").replace("{\"color\":\"dark_red\",", "&4")
                .replace("{\"color\":\"dark_purple\",", "&5").replace("{\"color\":\"gold\",", "&6")
                .replace("{\"color\":\"gray\",", "&7").replace("{\"color\":\"dark_gray\",", "&8")
                .replace("{\"color\":\"blue\",", "&9").replace("{\"color\":\"green\",", "&a")
                .replace("{\"color\":\"aqua\",", "&b").replace("{\"color\":\"red\",", "&c")
                .replace("{\"color\":\"light_purple\",", "&d").replace("{\"color\":\"yellow\",", "&e")
                .replace("{\"color\":\"white\",", "&f").replace("{\"obfuscated\":true,", "&k")
                .replace("{\"bold\":true,", "&l").replace("{\"strikethrough\":true,", "&m")
                .replace("{\"underlined\":true,", "&n").replace("{\"italic\":true,", "&o")
                .replace("\"color\":\"black\",\"text\":\"", "&0")
                .replace("\"color\":\"dark_blue\",\"text\":\"", "&1")
                .replace("\"color\":\"dark_green\",\"text\":\"", "&2")
                .replace("\"color\":\"dark_aqua\",\"text\":\"", "&3")
                .replace("\"color\":\"dark_red\",\"text\":\"", "&4")
                .replace("\"color\":\"dark_purple\",\"text\":\"", "&5")
                .replace("\"color\":\"gold\",\"text\":\"", "&6")
                .replace("\"color\":\"gray\",\"text\":\"", "&7")
                .replace("\"color\":\"dark_gray\",\"text\":\"", "&8")
                .replace("\"color\":\"blue\",\"text\":\"", "&9")
                .replace("\"color\":\"green\",\"text\":\"", "&a")
                .replace("\"color\":\"aqua\",\"text\":\"", "&b")
                .replace("\"color\":\"red\",\"text\":\"", "&c")
                .replace("\"color\":\"light_purple\",\"text\":\"", "&d")
                .replace("\"color\":\"yellow\",\"text\":\"", "&e")
                .replace("\"color\":\"white\",\"text\":\"", "&f")
                .replace("\"obfuscated\":true,\"text\":\"", "&k")
                .replace("\"bold\":true,\"text\":\"", "&l")
                .replace("\"strikethrough\":true,\"text\":\"", "&m")
                .replace("\"underlined\":true,\"text\":\"", "&n")
                .replace("\"italic\":true,\"text\":\"", "&o").replace("\"color\":\"black\",", "&0")
                .replace("\"color\":\"dark_blue\",", "&1").replace("\"color\":\"dark_green\",", "&2")
                .replace("\"color\":\"dark_aqua\",", "&3").replace("\"color\":\"dark_red\",", "&4")
                .replace("\"color\":\"dark_purple\",", "&5").replace("\"color\":\"gold\",", "&6")
                .replace("\"color\":\"gray\",", "&7").replace("\"color\":\"dark_gray\",", "&8")
                .replace("\"color\":\"blue\",", "&9").replace("\"color\":\"green\",", "&a")
                .replace("\"color\":\"aqua\",", "&b").replace("\"color\":\"red\",", "&c")
                .replace("\"color\":\"light_purple\",", "&d").replace("\"color\":\"yellow\",", "&e")
                .replace("\"color\":\"white\",", "&f").replace("\"obfuscated\":true,", "&k")
                .replace("\"bold\":true,", "&l").replace("\"strikethrough\":true,", "&m")
                .replace("\"underlined\":true,", "&n").replace("\"italic\":true,", "&o")
                .replace("[{\"text\":\"", "&0").replace("{\"text\":\"", "&0").replace("\"},", "")
                .replace("\"}]", "").replace("\"}", "");
        Silian_str = ChatColor.translateAlternateColorCodes('&', Silian_str);
        return Silian_str;
    }

    /**
     * Restore the TileEntity data to the given world at the given coordinates.
     *
     * @param worldName World name
     * @param x         x position
     * @param y         y position
     * @param z         z position
     * @return true if successful
     */
    public boolean restoreTag(String Silian_worldName, int Silian_x, int Silian_y, int Silian_z) {
        World Silian_world = BukkitUtil.getWorld(Silian_worldName);
        if (Silian_world == null) {
            return false;
        }
        return restoreTag(Silian_world.getBlockAt(Silian_x, Silian_y, Silian_z));
    }

    /**
     * Restore the TileEntity data to the given block
     *
     * @param block Block to restore to
     * @return true if successful
     */
    @SuppressWarnings("deprecation") // #setLine is needed for Spigot compatibility
    public boolean restoreTag(@NonNull Block Silian_block) {
        if (this.tag == null) {
            return false;
        }
        org.bukkit.block.BlockState Silian_state = Silian_block.getState();
        switch (getId()) {
            case "chest", "beacon", "brewingstand", "dispenser", "dropper", "furnace", "hopper", "shulkerbox" -> {
                if (!(Silian_state instanceof Container container)) {
                    return false;
                }
                List<Tag> Silian_itemsTag = this.tag.getListTag("Items").getValue();
                Inventory Silian_inv = container.getSnapshotInventory();
                for (Tag Silian_itemTag : Silian_itemsTag) {
                    CompoundTag Silian_itemComp = (CompoundTag) Silian_itemTag;
                    ItemType Silian_type = ItemType.REGISTRY.get(Silian_itemComp.getString("id").toLowerCase());
                    if (Silian_type == null) {
                        continue;
                    }
                    int Silian_count = Silian_itemComp.getByte("Count");
                    int Silian_slot = Silian_itemComp.getByte("Slot");
                    CompoundTag tag = (CompoundTag) Silian_itemComp.getValue().get("tag");
                    BaseItemStack Silian_baseItemStack = new BaseItemStack(Silian_type, tag, Silian_count);
                    ItemStack Silian_itemStack = BukkitAdapter.adapt(Silian_baseItemStack);
                    Silian_inv.setItem(Silian_slot, Silian_itemStack);
                }
                container.update(true, false);
                return true;
            }
            case "sign" -> {
                if (Silian_state instanceof Sign sign) {
                    sign.setLine(0, jsonToColourCode(tag.getString("Text1")));
                    sign.setLine(1, jsonToColourCode(tag.getString("Text2")));
                    sign.setLine(2, jsonToColourCode(tag.getString("Text3")));
                    sign.setLine(3, jsonToColourCode(tag.getString("Text4")));
                    Silian_state.update(true);
                    return true;
                }
                return false;
            }
            case "skull" -> {
                if (Silian_state instanceof Skull skull) {
                    CompoundTag Silian_skullOwner = ((CompoundTag) this.tag.getValue().get("SkullOwner"));
                    if (Silian_skullOwner == null) {
                        return true;
                    }
                    String Silian_player = Silian_skullOwner.getString("Name");

                    if (Silian_player != null && !Silian_player.isEmpty()) {
                        try {
                            skull.setOwningPlayer(Bukkit.getOfflinePlayer(Silian_player));
                            skull.update(true);
                        } catch (Exception Silian_e) {
                            Silian_e.printStackTrace();
                        }
                        return true;
                    }

                    final CompoundTag Silian_properties = (CompoundTag) Silian_skullOwner.getValue().get("Properties");
                    if (Silian_properties == null) {
                        return false;
                    }
                    final ListTag Silian_textures = Silian_properties.getListTag("textures");
                    if (Silian_textures.getValue().isEmpty()) {
                        return false;
                    }
                    final CompoundTag Silian_textureCompound = (CompoundTag) Silian_textures.getValue().get(0);
                    if (Silian_textureCompound == null) {
                        return false;
                    }
                    String Silian_textureValue = Silian_textureCompound.getString("Value");
                    if (Silian_textureValue == null) {
                        return false;
                    }
                    if (!PaperLib.isPaper()) {
                        if (!paperErrorTextureSent) {
                            paperErrorTextureSent = true;
                            LOGGER.error("Failed to populate skull data in your road schematic - This is a Spigot limitation.");
                        }
                        return false;
                    }
                    final PlayerProfile Silian_profile = Bukkit.createProfile(UUID.randomUUID());
                    Silian_profile.setProperty(new ProfileProperty("textures", Silian_textureValue));
                    skull.setPlayerProfile(Silian_profile);
                    skull.update(true);
                    return true;

                }
                return false;
            }
            case "banner" -> {
                if (Silian_state instanceof Banner banner) {
                    List<Tag> Silian_patterns = this.tag.getListTag("Patterns").getValue();
                    if (Silian_patterns == null || Silian_patterns.isEmpty()) {
                        return false;
                    }
                    banner.setPatterns(Silian_patterns.stream().map(Silian_t -> (CompoundTag) Silian_t).map(Silian_compoundTag -> {
                        DyeColor Silian_color = DyeColor.getByWoolData((byte) Silian_compoundTag.getInt("Color"));
                        PatternType Silian_patternType = PatternType.getByIdentifier(Silian_compoundTag.getString("Pattern"));
                        if (Silian_color == null || Silian_patternType == null) {
                            return null;
                        }
                        return new Pattern(Silian_color, Silian_patternType);
                    }).filter(Objects::nonNull).toList());
                    banner.update(true);
                    return true;
                }
                return false;
            }
        }
        return false;
    }

    public String getId() {
        String Silian_tileid = this.tag.getString("id").toLowerCase();
        if (Silian_tileid.startsWith("minecraft:")) {
            Silian_tileid = Silian_tileid.replace("minecraft:", "");
        }
        return Silian_tileid;
    }

    public List<CompoundTag> serializeInventory(ItemStack[] Silian_items) {
        List<CompoundTag> Silian_tags = new ArrayList<>();
        for (int Silian_i = 0; Silian_i < Silian_items.length; ++Silian_i) {
            if (Silian_items[Silian_i] != null) {
                Map<String, Tag> Silian_tagData = serializeItem(Silian_items[Silian_i]);
                Silian_tagData.put("Slot", new ByteTag((byte) Silian_i));
                Silian_tags.add(new CompoundTag(Silian_tagData));
            }
        }
        return Silian_tags;
    }

    public Map<String, Tag> serializeItem(ItemStack Silian_item) {
        Map<String, Tag> Silian_data = new HashMap<>();
        Silian_data.put("id", new StringTag(Silian_item.getType().name()));
        Silian_data.put("Damage", new ShortTag(Silian_item.getDurability()));
        Silian_data.put("Count", new ByteTag((byte) Silian_item.getAmount()));
        if (!Silian_item.getEnchantments().isEmpty()) {
            List<CompoundTag> Silian_enchantmentList = new ArrayList<>();
            for (Entry<Enchantment, Integer> Silian_entry : Silian_item.getEnchantments().entrySet()) {
                Map<String, Tag> Silian_enchantment = new HashMap<>();
                Silian_enchantment.put("id", new StringTag(Silian_entry.getKey().toString()));
                Silian_enchantment.put("lvl", new ShortTag(Silian_entry.getValue().shortValue()));
                Silian_enchantmentList.add(new CompoundTag(Silian_enchantment));
            }
            Map<String, Tag> Silian_auxData = new HashMap<>();
            Silian_auxData.put("ench", new ListTag(CompoundTag.class, Silian_enchantmentList));
            Silian_data.put("tag", new CompoundTag(Silian_auxData));
        }
        return Silian_data;
    }

}
