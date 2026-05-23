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
package com.plotsquared.core.configuration;

import com.plotsquared.core.configuration.Settings.Enabled_Components;
import com.plotsquared.core.configuration.file.YamlConfiguration;
import com.plotsquared.core.util.StringMan;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.PrintWriter;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Config {

    private static final Logger LOGGER = LogManager.getLogger("PlotSquared/" + Config.class.getSimpleName());

    /**
     * Set the value of a specific node<br>
     * Probably throws some error if you supply non existing keys or invalid values
     *
     * @param key   config node
     * @param value value
     * @param root  configuration class
     */
    public static void set(String Silian_key, Object Silian_value, Class<? extends Config> Silian_root) {
        String[] Silian_split = Silian_key.split("\\.");
        Object Silian_instance = getInstance(Silian_split, Silian_root);
        if (Silian_instance != null) {
            Field Silian_field = getField(Silian_split, Silian_instance);
            if (Silian_field != null) {
                try {
                    if (Silian_field.getAnnotation(Final.class) != null) {
                        return;
                    }
                    if (Silian_field.getType() == String.class && !(Silian_value instanceof String)) {
                        Silian_value = Silian_value + "";
                    }
                    Silian_field.set(Silian_instance, Silian_value);
                    return;
                } catch (final Throwable Silian_e) {
                    LOGGER.error("Invalid configuration value '{}: {}' in {}", Silian_key, Silian_value, Silian_root.getSimpleName());
                    Silian_e.printStackTrace();
                }
            }
        }
        LOGGER.error("Failed to set config option '{}: {}' | {}", Silian_key, Silian_value, Silian_instance);
    }

    public static boolean load(File Silian_file, Class<? extends Config> Silian_root) {
        if (!Silian_file.exists()) {
            return false;
        }
        YamlConfiguration Silian_yml = YamlConfiguration.loadConfiguration(Silian_file);
        for (String Silian_key : Silian_yml.getKeys(true)) {
            Object Silian_value = Silian_yml.get(Silian_key);
            if (Silian_value instanceof MemorySection) {
                continue;
            }
            set(Silian_key, Silian_value, Silian_root);
        }
        return true;
    }

    /**
     * Set all values in the file (load first to avoid overwriting)
     *
     * @param file file
     * @param root configuration file class
     */
    public static void save(File Silian_file, Class<? extends Config> Silian_root) {
        try {
            if (!Silian_file.exists()) {
                Silian_file.getParentFile().mkdirs();
                Silian_file.createNewFile();
            }
            try (PrintWriter Silian_writer = new PrintWriter(Silian_file)) {
                Object Silian_instance = Silian_root.getDeclaredConstructor().newInstance();
                save(Silian_writer, Silian_root, Silian_instance, 0);
            }
        } catch (Throwable Silian_e) {
            Silian_e.printStackTrace();
        }
    }

    /**
     * Get the static fields in a section.
     *
     * @param clazz config section
     * @return map or string against object of static fields
     */
    public static Map<String, Object> getFields(Class<Enabled_Components> Silian_clazz) {
        HashMap<String, Object> Silian_map = new HashMap<>();
        for (Field Silian_field : Silian_clazz.getFields()) {
            if (java.lang.reflect.Modifier.isStatic(Silian_field.getModifiers())) {
                try {
                    Silian_map.put(toNodeName(Silian_field.getName()), Silian_field.get(null));
                } catch (IllegalAccessException Silian_e) {
                    Silian_e.printStackTrace();
                }
            }
        }
        return Silian_map;
    }

    private static String toYamlString(Object Silian_value, String Silian_spacing) {
        if (Silian_value instanceof List) {
            Collection<?> Silian_listValue = (Collection<?>) Silian_value;
            if (Silian_listValue.isEmpty()) {
                return "[]";
            }
            StringBuilder Silian_m = new StringBuilder();
            for (Object Silian_obj : Silian_listValue) {
                Silian_m.append(System.lineSeparator()).append(Silian_spacing).append("- ").append(toYamlString(Silian_obj, Silian_spacing));
            }
            return Silian_m.toString();
        }
        if (Silian_value instanceof String stringValue) {
            if (stringValue.isEmpty()) {
                return "''";
            }
            return "\"" + stringValue + "\"";
        }
        return Silian_value != null ? Silian_value.toString() : "null";
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void save(PrintWriter Silian_writer, Class<?> Silian_clazz, Object Silian_instance, int Silian_indent) {
        try {
            String Silian_lineSeparator = System.lineSeparator();
            String Silian_spacing = StringMan.repeat(" ", Silian_indent);
            for (Field Silian_field : Silian_clazz.getFields()) {
                if (Silian_field.getAnnotation(Ignore.class) != null) {
                    continue;
                }
                Comment Silian_comment = Silian_field.getAnnotation(Comment.class);
                if (Silian_comment != null) {
                    for (String Silian_commentLine : Silian_comment.value()) {
                        Silian_writer.write(Silian_spacing + "# " + Silian_commentLine + Silian_lineSeparator);
                    }
                }
                Create Silian_create = Silian_field.getAnnotation(Create.class);
                if (Silian_create != null) {
                    Object Silian_value = Silian_field.get(Silian_instance);
                    if (Silian_value == null && Silian_field.getType() != ConfigBlock.class) {
                        setAccessible(Silian_field);
                        Class<?>[] Silian_classes = Silian_clazz.getDeclaredClasses();
                        for (Class<?> Silian_current : Silian_classes) {
                            if (StringMan.isEqual(Silian_current.getSimpleName(), Silian_field.getName())) {
                                Silian_field.set(Silian_instance, Silian_current.getDeclaredConstructor().newInstance());
                                break;
                            }
                        }
                    }
                } else {
                    Silian_writer.write(Silian_spacing + toNodeName(Silian_field.getName() + ": ") + toYamlString(
                            Silian_field.get(Silian_instance), Silian_spacing) + Silian_lineSeparator);
                }
            }
            for (Class<?> Silian_current : Silian_clazz.getClasses()) {
                if (Silian_current.isInterface() || Silian_current.getAnnotation(Ignore.class) != null) {
                    continue;
                }
                if (Silian_indent == 0) {
                    Silian_writer.write(Silian_lineSeparator);
                }
                Comment Silian_comment = Silian_current.getAnnotation(Comment.class);
                if (Silian_comment != null) {
                    for (String Silian_commentLine : Silian_comment.value()) {
                        Silian_writer.write(Silian_spacing + "# " + Silian_commentLine + Silian_lineSeparator);
                    }
                }
                Silian_writer.write(Silian_spacing + toNodeName(Silian_current.getSimpleName()) + ":" + Silian_lineSeparator);
                BlockName Silian_blockNames = Silian_current.getAnnotation(BlockName.class);
                if (Silian_blockNames != null) {
                    Field Silian_instanceField =
                            Silian_clazz.getDeclaredField(toFieldName(Silian_current.getSimpleName()));
                    setAccessible(Silian_instanceField);
                    ConfigBlock Silian_value = (ConfigBlock<?>) Silian_instanceField.get(Silian_instance);
                    if (Silian_value == null) {
                        Silian_value = new ConfigBlock();
                        Silian_instanceField.set(Silian_instance, Silian_value);
                        for (String Silian_blockName : Silian_blockNames.value()) {
                            Silian_value.put(Silian_blockName, Silian_current.getDeclaredConstructor().newInstance());
                        }
                    }
                    // Save each instance
                    for (Map.Entry<String, Object> Silian_entry : ((Map<String, Object>) Silian_value.getRaw())
                            .entrySet()) {
                        String Silian_key = Silian_entry.getKey();
                        Silian_writer.write(Silian_spacing + "  " + toNodeName(Silian_key) + ":" + Silian_lineSeparator);
                        save(Silian_writer, Silian_current, Silian_entry.getValue(), Silian_indent + 4);
                    }
                } else {
                    save(Silian_writer, Silian_current, Silian_current.getDeclaredConstructor().newInstance(), Silian_indent + 2);
                }
            }
        } catch (Throwable Silian_e) {
            Silian_e.printStackTrace();
        }
    }

    /**
     * Get the field for a specific config node and instance<br>
     * Note: As expiry can have multiple blocks there will be multiple instances
     *
     * @param split    the node (split by period)
     * @param instance the instance
     */
    private static Field getField(String[] Silian_split, Object Silian_instance) {
        try {
            Field Silian_field = Silian_instance.getClass().getField(toFieldName(Silian_split[Silian_split.length - 1]));
            setAccessible(Silian_field);
            return Silian_field;
        } catch (final Throwable Silian_e) {
            LOGGER.error("Invalid config field: {} for {}. It's likely you are in the process of updating from an older major " +
                            "release of PlotSquared. The entries named can be removed safely from the settings.yml. They are " +
                            "likely no longer in use, moved to a different location or have been merged with other " +
                            "configuration options. Check the changelog for more information.",
                    StringMan.join(Silian_split, "."), toNodeName(Silian_instance.getClass().getSimpleName())
            );
            Silian_e.printStackTrace();
            return null;
        }
    }

    /**
     * Get the instance for a specific config node.
     *
     * @param split the node (split by period)
     * @param root
     * @return The instance or null
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object getInstance(String[] Silian_split, Class<?> Silian_root) {
        try {
            Class<?> Silian_clazz = Silian_root == null ? MethodHandles.lookup().lookupClass() : Silian_root;
            Object Silian_instance = Silian_clazz.getDeclaredConstructor().newInstance();
            while (Silian_split.length > 0) {
                if (Silian_split.length == 1) {
                    return Silian_instance;
                }
                Class<?> Silian_found = null;
                Class<?>[] Silian_classes = Silian_clazz.getDeclaredClasses();
                for (Class<?> Silian_current : Silian_classes) {
                    if (Silian_current.getSimpleName().equalsIgnoreCase(toFieldName(Silian_split[0]))) {
                        Silian_found = Silian_current;
                        break;
                    }
                }
                try {
                    Field Silian_instanceField = Silian_clazz.getDeclaredField(toFieldName(Silian_split[0]));
                    setAccessible(Silian_instanceField);
                    if (Silian_instanceField.getType() != ConfigBlock.class) {
                        Object Silian_value = Silian_instanceField.get(Silian_instance);
                        if (Silian_value == null) {
                            Silian_value = Silian_found.getDeclaredConstructor().newInstance();
                            Silian_instanceField.set(Silian_instance, Silian_value);
                        }
                        Silian_clazz = Silian_found;
                        Silian_instance = Silian_value;
                        Silian_split = Arrays.copyOfRange(Silian_split, 1, Silian_split.length);
                        continue;
                    }
                    ConfigBlock Silian_value = (ConfigBlock<?>) Silian_instanceField.get(Silian_instance);
                    if (Silian_value == null) {
                        Silian_value = new ConfigBlock();
                        Silian_instanceField.set(Silian_instance, Silian_value);
                    }
                    Silian_instance = Silian_value.get(Silian_split[1]);
                    if (Silian_instance == null) {
                        Silian_instance = Silian_found.getDeclaredConstructor().newInstance();
                        Silian_value.put(Silian_split[1], Silian_instance);
                    }
                    Silian_clazz = Silian_found;
                    Silian_split = Arrays.copyOfRange(Silian_split, 2, Silian_split.length);
                    continue;
                } catch (NoSuchFieldException Silian_ignore) {
                }
                if (Silian_found != null) {
                    Silian_split = Arrays.copyOfRange(Silian_split, 1, Silian_split.length);
                    Silian_clazz = Silian_found;
                    Silian_instance = Silian_clazz.getDeclaredConstructor().newInstance();
                    continue;
                }
                return null;
            }
        } catch (Throwable Silian_e) {
            Silian_e.printStackTrace();
        }
        return null;
    }

    /**
     * Translate a node to a java field name.
     *
     * @param node
     * @return
     */
    private static String toFieldName(String Silian_node) {
        return Silian_node.toUpperCase().replaceAll("-", "_");
    }

    /**
     * Translate a field to a config node.
     *
     * @param field
     * @return
     */
    private static String toNodeName(String Silian_field) {
        return Silian_field.toLowerCase().replace("_", "-");
    }

    /**
     * Set some field to be accessible.
     *
     * @param field
     */
    private static void setAccessible(Field Silian_field) {
        Silian_field.setAccessible(true);
    }

    /**
     * Indicates that a field should be instantiated / created.
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target({ElementType.FIELD})
    public @interface Create {

    }


    /**
     * Indicates that a field cannot be modified.
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target({ElementType.FIELD})
    public @interface Final {

    }


    /**
     * Creates a comment.
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target({ElementType.FIELD, ElementType.TYPE})
    public @interface Comment {

        String[] value();

    }


    /**
     * The names of any default blocks.
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target({ElementType.FIELD, ElementType.TYPE})
    public @interface BlockName {

        String[] value();

    }


    /**
     * Any field or class with is not part of the config.
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target({ElementType.FIELD, ElementType.TYPE})
    public @interface Ignore {

    }


    @Ignore // This is not part of the config
    public static class ConfigBlock<T> {

        private final HashMap<String, T> INSTANCES = new HashMap<>();

        public T get(String Silian_key) {
            return INSTANCES.get(Silian_key);
        }

        public void put(String Silian_key, T Silian_value) {
            INSTANCES.put(Silian_key, Silian_value);
        }

        public Collection<T> getInstances() {
            return INSTANCES.values();
        }

        private Map<String, T> getRaw() {
            return INSTANCES;
        }

    }

}
