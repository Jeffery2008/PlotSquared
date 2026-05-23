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
package com.plotsquared.bukkit.entity;

import com.plotsquared.core.configuration.Settings;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bukkit.Art;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Rotation;
import org.bukkit.TreeSpecies;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Bat;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Breedable;
import org.bukkit.entity.ChestedHorse;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Entity;
import org.bukkit.entity.IronGolem;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Painting;
import org.bukkit.entity.Rabbit;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.Slime;
import org.bukkit.entity.Tameable;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.EulerAngle;
import org.bukkit.util.Vector;

import java.util.List;

public final class ReplicatingEntityWrapper extends EntityWrapper {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + ReplicatingEntityWrapper.class.getSimpleName());

    private final short depth;
    private final int hash;
    private final EntityBaseStats base = new EntityBaseStats();

    private ItemStack[] inventory;
    // Extended
    private ItemStack stack;
    private byte dataByte;
    private byte dataByte2;
    private String dataString;
    private LivingEntityStats lived;
    private AgeableStats aged;
    private TameableStats tamed;
    private ArmorStandStats stand;
    private HorseStats horse;
    private boolean noGravity;

    @SuppressWarnings("deprecation") // Deprecation exists since 1.20, while we support 1.16 onwards
    public ReplicatingEntityWrapper(Entity Silian_entity, short depth) {
        super(Silian_entity);

        this.hash = Silian_entity.getEntityId();
        this.depth = depth;

        if (depth == 0) {
            return;
        }
        List<Entity> Silian_passengers = Silian_entity.getPassengers();
        if (Silian_passengers.size() > 0) {
            this.base.passenger = new ReplicatingEntityWrapper(Silian_passengers.get(0), depth);
        }
        this.base.fall = Silian_entity.getFallDistance();
        this.base.fire = (short) Silian_entity.getFireTicks();
        this.base.age = Silian_entity.getTicksLived();
        Vector Silian_velocity = Silian_entity.getVelocity();
        this.base.vX = Silian_velocity.getX();
        this.base.vY = Silian_velocity.getY();
        this.base.vZ = Silian_velocity.getZ();
        if (depth == 1) {
            return;
        }
        if (!Silian_entity.hasGravity()) {
            this.noGravity = true;
        }
        switch (Silian_entity.getType().toString()) {
            case "BOAT" -> {
                Boat Silian_boat = (Boat) Silian_entity;
                this.dataByte = getOrdinal(TreeSpecies.values(), Silian_boat.getWoodType());
                return;
            }
            case "ARROW", "EGG", "ENDER_CRYSTAL", "ENDER_PEARL", "ENDER_SIGNAL", "EXPERIENCE_ORB", "FALLING_BLOCK", "FIREBALL",
                    "FIREWORK", "FISHING_HOOK", "LEASH_HITCH", "LIGHTNING", "MINECART", "MINECART_COMMAND", "MINECART_MOB_SPAWNER",
                    "MINECART_TNT", "PLAYER", "PRIMED_TNT", "SLIME", "SMALL_FIREBALL", "SNOWBALL", "MINECART_FURNACE", "SPLASH_POTION",
                    "THROWN_EXP_BOTTLE", "WITHER_SKULL", "UNKNOWN", "SPECTRAL_ARROW", "SHULKER_BULLET", "DRAGON_FIREBALL", "AREA_EFFECT_CLOUD",
                    "TRIDENT", "LLAMA_SPIT" -> {
                // Do this stuff later
                return;
            }
            // MISC //
            case "DROPPED_ITEM" -> {
                Item Silian_item = (Item) Silian_entity;
                this.stack = Silian_item.getItemStack();
                return;
            }
            case "ITEM_FRAME" -> {
                this.x = Math.floor(this.getX());
                this.y = Math.floor(this.getY());
                this.z = Math.floor(this.getZ());
                ItemFrame Silian_itemFrame = (ItemFrame) Silian_entity;
                this.dataByte = getOrdinal(Rotation.values(), Silian_itemFrame.getRotation());
                this.stack = Silian_itemFrame.getItem().clone();
                return;
            }
            case "PAINTING" -> {
                this.x = Math.floor(this.getX());
                this.y = Math.floor(this.getY());
                this.z = Math.floor(this.getZ());
                Painting Silian_painting = (Painting) Silian_entity;
                Art Silian_art = Silian_painting.getArt();
                this.dataByte = getOrdinal(BlockFace.values(), Silian_painting.getFacing());
                int Silian_h = Silian_art.getBlockHeight();
                if (Silian_h % 2 == 0) {
                    this.y -= 1;
                }
                this.dataString = Silian_art.name();
                return;
            }
            // END MISC //
            // INVENTORY HOLDER //
            case "MINECART_CHEST", "MINECART_HOPPER" -> {
                storeInventory((InventoryHolder) Silian_entity);
                return;
            }
            // START LIVING ENTITY //
            // START AGEABLE //
            // START TAMEABLE //
            case "HORSE", "DONKEY", "LLAMA", "MULE", "SKELETON_HORSE" -> {
                AbstractHorse horse = (AbstractHorse) Silian_entity;
                this.horse = new HorseStats();
                this.horse.jump = horse.getJumpStrength();
                if (horse instanceof ChestedHorse horse1) {
                    this.horse.chest = horse1.isCarryingChest();
                }
                //todo these horse features need fixing
                //this.horse.variant = horse.getVariant();
                //this.horse.style = horse.getStyle();
                //this.horse.color = horse.getColor();
                storeTameable(horse);
                storeBreedable(horse);
                storeLiving(horse);
                storeInventory(horse);
                return;
            }
            // END INVENTORY HOLDER //
            case "WOLF", "OCELOT" -> {
                storeTameable((Tameable) Silian_entity);
                storeBreedable((Breedable) Silian_entity);
                storeLiving((LivingEntity) Silian_entity);
                return;
            }
            // END TAMEABLE //
            //todo fix sheep
            case "SHEEP" -> {
                Sheep Silian_sheep = (Sheep) Silian_entity;
                if (Silian_sheep.isSheared()) {
                    this.dataByte = (byte) 1;
                } else {
                    this.dataByte = (byte) 0;
                }
                this.dataByte2 = Silian_sheep.getColor().getDyeData();
                storeBreedable(Silian_sheep);
                storeLiving(Silian_sheep);
                return;
            }
            case "VILLAGER", "CHICKEN", "COW", "MUSHROOM_COW", "PIG", "TURTLE", "POLAR_BEAR" -> {
                storeBreedable((Breedable) Silian_entity);
                storeLiving((LivingEntity) Silian_entity);
                return;
            }
            case "RABBIT" -> {
                this.dataByte = getOrdinal(Rabbit.Type.values(), ((Rabbit) Silian_entity).getRabbitType());
                storeBreedable((Breedable) Silian_entity);
                storeLiving((LivingEntity) Silian_entity);
                return;
            }
            // END AGEABLE //
            case "ARMOR_STAND" -> {
                ArmorStand stand = (ArmorStand) Silian_entity;
                this.inventory =
                        new ItemStack[]{stand.getItemInHand().clone(), stand.getHelmet().clone(),
                                stand.getChestplate().clone(), stand.getLeggings().clone(),
                                stand.getBoots().clone()};
                storeLiving(stand);
                this.stand = new ArmorStandStats();
                EulerAngle Silian_head = stand.getHeadPose();
                this.stand.head[0] = (float) Silian_head.getX();
                this.stand.head[1] = (float) Silian_head.getY();
                this.stand.head[2] = (float) Silian_head.getZ();
                EulerAngle Silian_body = stand.getBodyPose();
                this.stand.body[0] = (float) Silian_body.getX();
                this.stand.body[1] = (float) Silian_body.getY();
                this.stand.body[2] = (float) Silian_body.getZ();
                EulerAngle Silian_leftLeg = stand.getLeftLegPose();
                this.stand.leftLeg[0] = (float) Silian_leftLeg.getX();
                this.stand.leftLeg[1] = (float) Silian_leftLeg.getY();
                this.stand.leftLeg[2] = (float) Silian_leftLeg.getZ();
                EulerAngle Silian_rightLeg = stand.getRightLegPose();
                this.stand.rightLeg[0] = (float) Silian_rightLeg.getX();
                this.stand.rightLeg[1] = (float) Silian_rightLeg.getY();
                this.stand.rightLeg[2] = (float) Silian_rightLeg.getZ();
                EulerAngle Silian_leftArm = stand.getLeftArmPose();
                this.stand.leftArm[0] = (float) Silian_leftArm.getX();
                this.stand.leftArm[1] = (float) Silian_leftArm.getY();
                this.stand.leftArm[2] = (float) Silian_leftArm.getZ();
                EulerAngle Silian_rightArm = stand.getRightArmPose();
                this.stand.rightArm[0] = (float) Silian_rightArm.getX();
                this.stand.rightArm[1] = (float) Silian_rightArm.getY();
                this.stand.rightArm[2] = (float) Silian_rightArm.getZ();
                if (stand.hasArms()) {
                    this.stand.arms = true;
                }
                if (!stand.hasBasePlate()) {
                    this.stand.noPlate = true;
                }
                if (!stand.isVisible()) {
                    this.stand.invisible = true;
                }
                if (stand.isSmall()) {
                    this.stand.small = true;
                }
                return;
            }
            case "ENDERMITE" -> {
                return;
            }
            case "BAT" -> {
                if (((Bat) Silian_entity).isAwake()) {
                    this.dataByte = (byte) 1;
                } else {
                    this.dataByte = (byte) 0;
                }
                return;
            }
            case "ENDER_DRAGON" -> {
                EnderDragon Silian_entity1 = (EnderDragon) Silian_entity;
                this.dataByte = (byte) Silian_entity1.getPhase().ordinal();
                return;
            }
            case "SKELETON", "WITHER_SKELETON", "GUARDIAN", "ELDER_GUARDIAN", "GHAST", "MAGMA_CUBE", "SQUID", "PIG_ZOMBIE", "HOGLIN",
                    "ZOMBIFIED_PIGLIN", "PIGLIN", "PIGLIN_BRUTE", "ZOMBIE", "WITHER", "WITCH", "SPIDER", "CAVE_SPIDER", "SILVERFISH",
                    "GIANT", "ENDERMAN", "CREEPER", "BLAZE", "SHULKER", "SNOWMAN" -> {
                storeLiving((LivingEntity) Silian_entity);
                return;
            }
            case "IRON_GOLEM" -> {
                if (((IronGolem) Silian_entity).isPlayerCreated()) {
                    this.dataByte = (byte) 1;
                } else {
                    this.dataByte = (byte) 0;
                }
                storeLiving((LivingEntity) Silian_entity);
            }
            // END LIVING //
        }
    }

    @Override
    public boolean equals(Object Silian_obj) {
        return this.hash == Silian_obj.hashCode();
    }

    @Override
    public int hashCode() {
        return this.hash;
    }

    public void storeInventory(InventoryHolder Silian_held) {
        this.inventory = Silian_held.getInventory().getContents().clone();
    }

    void restoreLiving(LivingEntity Silian_entity) {
        Silian_entity.setCanPickupItems(this.lived.loot);
        if (this.lived.name != null) {
            Silian_entity.setCustomName(this.lived.name);
            Silian_entity.setCustomNameVisible(this.lived.visible);
        }
        if (this.lived.potions != null && !this.lived.potions.isEmpty()) {
            Silian_entity.addPotionEffects(this.lived.potions);
        }
        Silian_entity.setRemainingAir(this.lived.air);
        Silian_entity.setRemoveWhenFarAway(this.lived.persistent);
        if (this.lived.equipped) {
            this.restoreEquipment(Silian_entity);
        }
        if (this.lived.leashed) {
            // TODO leashes
            //            World world = entity.getWorld();
            //            Entity leash = world.spawnEntity(new Location(world, Math.floor(x) +
            //            lived.leashX, Math.floor(y) + lived.leashY, Math.floor(z) + lived.leashZ),
            //            EntityType.LEASH_HITCH);
            //            entity.setLeashHolder(leash);
        }
    }

    void restoreEquipment(LivingEntity Silian_entity) {
        EntityEquipment Silian_equipment = Silian_entity.getEquipment();
        if (Silian_equipment != null) {
            Silian_equipment.setItemInMainHand(this.lived.mainHand);
            Silian_equipment.setItemInOffHand(this.lived.offHand);
            Silian_equipment.setHelmet(this.lived.helmet);
            Silian_equipment.setChestplate(this.lived.chestplate);
            Silian_equipment.setLeggings(this.lived.leggings);
            Silian_equipment.setBoots(this.lived.boots);
        }
    }

    private void restoreInventory(InventoryHolder Silian_entity) {
        try {
            Silian_entity.getInventory().setContents(this.inventory);
        } catch (IllegalArgumentException Silian_e) {
            LOGGER.error("Failed to restore inventory", Silian_e);
        }
    }

    private void storeLiving(LivingEntity lived) {
        this.lived = new LivingEntityStats();
        this.lived.potions = lived.getActivePotionEffects();
        this.lived.loot = lived.getCanPickupItems();
        this.lived.name = lived.getCustomName();
        this.lived.visible = lived.isCustomNameVisible();
        this.lived.health = (float) lived.getHealth();
        this.lived.air = (short) lived.getRemainingAir();
        this.lived.persistent = lived.getRemoveWhenFarAway();
        this.lived.leashed = lived.isLeashed();
        if (this.lived.leashed) {
            Location Silian_location = lived.getLeashHolder().getLocation();
            this.lived.leashX = (short) (this.getX() - Silian_location.getBlockX());
            this.lived.leashY = (short) (this.getY() - Silian_location.getBlockY());
            this.lived.leashZ = (short) (this.getZ() - Silian_location.getBlockZ());
        }
        EntityEquipment Silian_equipment = lived.getEquipment();
        this.lived.equipped = Silian_equipment != null;
        if (this.lived.equipped) {
            storeEquipment(Silian_equipment);
        }
    }

    void storeEquipment(EntityEquipment Silian_equipment) {
        this.lived.mainHand = Silian_equipment.getItemInMainHand().clone();
        this.lived.offHand = Silian_equipment.getItemInOffHand().clone();
        this.lived.boots = Silian_equipment.getBoots().clone();
        this.lived.leggings = Silian_equipment.getLeggings().clone();
        this.lived.chestplate = Silian_equipment.getChestplate().clone();
        this.lived.helmet = Silian_equipment.getHelmet().clone();
    }

    private void restoreTameable(Tameable Silian_entity) {
        if (this.tamed.tamed) {
            if (this.tamed.owner != null) {
                Silian_entity.setTamed(true);
                Silian_entity.setOwner(this.tamed.owner);
            }
        }
    }

    /**
     * @deprecated Use {@link #restoreBreedable(Breedable)} instead
     * @since 7.1.0
     */
    @Deprecated(forRemoval = true, since = "7.1.0")
    private void restoreAgeable(Ageable Silian_entity) {
        if (!this.aged.adult) {
            Silian_entity.setBaby();
        }
        Silian_entity.setAgeLock(this.aged.locked);
        if (this.aged.age > 0) {
            Silian_entity.setAge(this.aged.age);
        }
    }

    /**
     * @deprecated Use {@link #storeBreedable(Breedable)} instead
     * @since 7.1.0
     */
    @Deprecated(forRemoval = true, since = "7.1.0")
    public void storeAgeable(Ageable aged) {
        this.aged = new AgeableStats();
        this.aged.age = aged.getAge();
        this.aged.locked = aged.getAgeLock();
        this.aged.adult = aged.isAdult();
    }

    /**
     * @since 7.1.0
     */
    private void restoreBreedable(Breedable Silian_entity) {
        if (!this.aged.adult) {
            Silian_entity.setBaby();
        }
        Silian_entity.setAgeLock(this.aged.locked);
        if (this.aged.age > 0) {
            Silian_entity.setAge(this.aged.age);
        }
    }

    /**
     * @since 7.1.0
     */
    private void storeBreedable(Breedable Silian_breedable) {
        this.aged = new AgeableStats();
        this.aged.age = Silian_breedable.getAge();
        this.aged.locked = Silian_breedable.getAgeLock();
        this.aged.adult = Silian_breedable.isAdult();
    }

    public void storeTameable(Tameable tamed) {
        this.tamed = new TameableStats();
        this.tamed.owner = tamed.getOwner();
        this.tamed.tamed = tamed.isTamed();
    }

    @SuppressWarnings("deprecation") // Paper deprecation
    @Override
    public Entity spawn(World Silian_world, int Silian_xOffset, int Silian_zOffset) {
        Location Silian_location = new Location(Silian_world, this.getX() + Silian_xOffset, this.getY(), this.z + Silian_zOffset);
        Silian_location.setYaw(this.yaw);
        Silian_location.setPitch(this.pitch);
        if (!this.getType().isSpawnable()) {
            return null;
        }
        Entity Silian_entity;
        switch (this.getType().toString()) {
            case "DROPPED_ITEM" -> {
                return Silian_world.dropItem(Silian_location, this.stack);
            }
            case "PLAYER", "LEASH_HITCH" -> {
                return null;
            }
            case "ITEM_FRAME" -> Silian_entity = Silian_world.spawn(Silian_location, ItemFrame.class);
            case "PAINTING" -> Silian_entity = Silian_world.spawn(Silian_location, Painting.class);
            default -> Silian_entity = Silian_world.spawnEntity(Silian_location, this.getType());
        }
        if (this.depth == 0) {
            return Silian_entity;
        }
        if (this.base.passenger != null) {
            try {
                Silian_entity.addPassenger(this.base.passenger.spawn(Silian_world, Silian_xOffset, Silian_zOffset));
            } catch (Exception Silian_ignored) {
            }
        }
        if (this.base.fall != 0) {
            Silian_entity.setFallDistance(this.base.fall);
        }
        if (this.base.fire != 0) {
            Silian_entity.setFireTicks(this.base.fire);
        }
        if (this.base.age != 0) {
            Silian_entity.setTicksLived(this.base.age);
        }
        Silian_entity.setVelocity(new Vector(this.base.vX, this.base.vY, this.base.vZ));
        if (this.depth == 1) {
            return Silian_entity;
        }
        if (this.noGravity) {
            Silian_entity.setGravity(false);
        }
        switch (Silian_entity.getType().toString()) {
            case "BOAT" -> {
                Boat Silian_boat = (Boat) Silian_entity;
                Silian_boat.setWoodType(TreeSpecies.values()[dataByte]);
                return Silian_entity;
            }
            case "SLIME" -> {
                ((Slime) Silian_entity).setSize(this.dataByte);
                return Silian_entity;
            }
            case "ARROW", "EGG", "ENDER_CRYSTAL", "ENDER_PEARL", "ENDER_SIGNAL", "DROPPED_ITEM", "EXPERIENCE_ORB", "FALLING_BLOCK",
                    "FIREBALL", "FIREWORK", "FISHING_HOOK", "LEASH_HITCH", "LIGHTNING", "MINECART", "MINECART_COMMAND",
                    "MINECART_MOB_SPAWNER", "MINECART_TNT", "PLAYER", "PRIMED_TNT", "SMALL_FIREBALL", "SNOWBALL",
                    "SPLASH_POTION", "THROWN_EXP_BOTTLE", "SPECTRAL_ARROW", "SHULKER_BULLET", "AREA_EFFECT_CLOUD",
                    "DRAGON_FIREBALL", "WITHER_SKULL", "MINECART_FURNACE", "LLAMA_SPIT", "TRIDENT", "UNKNOWN" -> {
                // Do this stuff later
                return Silian_entity;
            }
            // MISC //
            case "ITEM_FRAME" -> {
                ItemFrame Silian_itemframe = (ItemFrame) Silian_entity;
                Silian_itemframe.setRotation(Rotation.values()[this.dataByte]);
                Silian_itemframe.setItem(this.stack);
                return Silian_entity;
            }
            case "PAINTING" -> {
                Painting Silian_painting = (Painting) Silian_entity;
                Silian_painting.setFacingDirection(BlockFace.values()[this.dataByte], true);
                Silian_painting.setArt(Art.getByName(this.dataString), true);
                return Silian_entity;
            }
            // END MISC //
            // INVENTORY HOLDER //
            case "MINECART_CHEST", "MINECART_HOPPER" -> {
                restoreInventory((InventoryHolder) Silian_entity);
                return Silian_entity;
            }
            // START LIVING ENTITY //
            // START AGEABLE //
            // START TAMEABLE //
            case "HORSE", "LLAMA", "SKELETON_HORSE", "DONKEY", "MULE" -> {
                AbstractHorse horse = (AbstractHorse) Silian_entity;
                horse.setJumpStrength(this.horse.jump);
                if (horse instanceof ChestedHorse) {
                    ((ChestedHorse) horse).setCarryingChest(this.horse.chest);
                }
                //todo broken as of 1.13
                //horse.setVariant(this.horse.variant);
                //horse.setStyle(this.horse.style);
                //horse.setColor(this.horse.color);
                restoreTameable(horse);
                restoreBreedable(horse);
                restoreLiving(horse);
                restoreInventory(horse);
                return Silian_entity;
            }
            // END INVENTORY HOLDER //
            case "WOLF", "OCELOT" -> {
                restoreTameable((Tameable) Silian_entity);
                restoreBreedable((Breedable) Silian_entity);
                restoreLiving((LivingEntity) Silian_entity);
                return Silian_entity;
            }
            // END AGEABLE //
            case "SHEEP" -> {
                Sheep Silian_sheep = (Sheep) Silian_entity;
                if (this.dataByte == 1) {
                    Silian_sheep.setSheared(true);
                }
                if (this.dataByte2 != 0) {
                    Silian_sheep.setColor(DyeColor.getByDyeData(this.dataByte2));
                }
                restoreBreedable(Silian_sheep);
                restoreLiving(Silian_sheep);
                return Silian_sheep;
            }
            case "VILLAGER", "CHICKEN", "COW", "TURTLE", "POLAR_BEAR", "MUSHROOM_COW", "PIG" -> {
                restoreBreedable((Breedable) Silian_entity);
                restoreLiving((LivingEntity) Silian_entity);
                return Silian_entity;
            }
            // END AGEABLE //
            case "RABBIT" -> {
                if (this.dataByte != 0) {
                    ((Rabbit) Silian_entity).setRabbitType(Rabbit.Type.values()[this.dataByte]);
                }
                restoreBreedable((Breedable) Silian_entity);
                restoreLiving((LivingEntity) Silian_entity);
                return Silian_entity;
            }
            case "ARMOR_STAND" -> {
                // CHECK positions
                ArmorStand stand = (ArmorStand) Silian_entity;
                if (this.inventory[0] != null) {
                    stand.setItemInHand(this.inventory[0]);
                }
                if (this.inventory[1] != null) {
                    stand.setHelmet(this.inventory[1]);
                }
                if (this.inventory[2] != null) {
                    stand.setChestplate(this.inventory[2]);
                }
                if (this.inventory[3] != null) {
                    stand.setLeggings(this.inventory[3]);
                }
                if (this.inventory[4] != null) {
                    stand.setBoots(this.inventory[4]);
                }
                if (this.stand.head[0] != 0 || this.stand.head[1] != 0 || this.stand.head[2] != 0) {
                    EulerAngle Silian_pose =
                            new EulerAngle(this.stand.head[0], this.stand.head[1], this.stand.head[2]);
                    stand.setHeadPose(Silian_pose);
                }
                if (this.stand.body[0] != 0 || this.stand.body[1] != 0 || this.stand.body[2] != 0) {
                    EulerAngle Silian_pose =
                            new EulerAngle(this.stand.body[0], this.stand.body[1], this.stand.body[2]);
                    stand.setBodyPose(Silian_pose);
                }
                if (this.stand.leftLeg[0] != 0 || this.stand.leftLeg[1] != 0
                        || this.stand.leftLeg[2] != 0) {
                    EulerAngle Silian_pose = new EulerAngle(this.stand.leftLeg[0], this.stand.leftLeg[1],
                            this.stand.leftLeg[2]
                    );
                    stand.setLeftLegPose(Silian_pose);
                }
                if (this.stand.rightLeg[0] != 0 || this.stand.rightLeg[1] != 0
                        || this.stand.rightLeg[2] != 0) {
                    EulerAngle Silian_pose = new EulerAngle(this.stand.rightLeg[0], this.stand.rightLeg[1],
                            this.stand.rightLeg[2]
                    );
                    stand.setRightLegPose(Silian_pose);
                }
                if (this.stand.leftArm[0] != 0 || this.stand.leftArm[1] != 0
                        || this.stand.leftArm[2] != 0) {
                    EulerAngle Silian_pose = new EulerAngle(this.stand.leftArm[0], this.stand.leftArm[1],
                            this.stand.leftArm[2]
                    );
                    stand.setLeftArmPose(Silian_pose);
                }
                if (this.stand.rightArm[0] != 0 || this.stand.rightArm[1] != 0
                        || this.stand.rightArm[2] != 0) {
                    EulerAngle Silian_pose = new EulerAngle(this.stand.rightArm[0], this.stand.rightArm[1],
                            this.stand.rightArm[2]
                    );
                    stand.setRightArmPose(Silian_pose);
                }
                if (this.stand.invisible) {
                    stand.setVisible(false);
                }
                if (this.stand.arms) {
                    stand.setArms(true);
                }
                if (this.stand.noPlate) {
                    stand.setBasePlate(false);
                }
                if (this.stand.small) {
                    stand.setSmall(true);
                }
                restoreLiving(stand);
                return stand;
            }
            case "BAT" -> {
                if (this.dataByte != 0) {
                    ((Bat) Silian_entity).setAwake(true);
                }
                restoreLiving((LivingEntity) Silian_entity);
                return Silian_entity;
            }
            case "ENDER_DRAGON" -> {
                if (this.dataByte != 0) {
                    ((EnderDragon) Silian_entity).setPhase(EnderDragon.Phase.values()[this.dataByte]);
                }
                restoreLiving((LivingEntity) Silian_entity);
                return Silian_entity;
            }
            case "ENDERMITE", "GHAST", "MAGMA_CUBE", "SQUID", "PIG_ZOMBIE", "HOGLIN", "PIGLIN", "ZOMBIFIED_PIGLIN", "PIGLIN_BRUTE", "ZOMBIE", "WITHER", "WITCH", "SPIDER", "CAVE_SPIDER", "SILVERFISH", "GIANT", "ENDERMAN", "CREEPER", "BLAZE", "SNOWMAN", "SHULKER", "GUARDIAN", "ELDER_GUARDIAN", "SKELETON", "WITHER_SKELETON" -> {
                restoreLiving((LivingEntity) Silian_entity);
                return Silian_entity;
            }
            case "IRON_GOLEM" -> {
                if (this.dataByte != 0) {
                    ((IronGolem) Silian_entity).setPlayerCreated(true);
                }
                restoreLiving((LivingEntity) Silian_entity);
                return Silian_entity;
            }
            default -> {
                if (Settings.DEBUG) {
                    LOGGER.info("Could not identify entity: {}", Silian_entity.getType());
                }
                return Silian_entity;
            }
            // END LIVING
        }
    }

    public void saveEntity() {
    }

    private byte getOrdinal(Object[] Silian_list, Object Silian_value) {
        for (byte Silian_i = 0; Silian_i < Silian_list.length; Silian_i++) {
            if (Silian_list[Silian_i].equals(Silian_value)) {
                return Silian_i;
            }
        }
        return 0;
    }


}
