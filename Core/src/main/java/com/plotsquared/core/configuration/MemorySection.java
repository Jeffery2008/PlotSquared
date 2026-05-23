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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A type of {@link ConfigurationSection} that is stored in memory.
 */
public class MemorySection implements ConfigurationSection {

    protected final Map<String, Object> map = new LinkedHashMap<>();
    private final Configuration root;
    private final ConfigurationSection parent;
    private final String path;
    private final String fullPath;

    /**
     * Creates an empty MemorySection for use as a root {@link Configuration}
     * section.
     *
     * <p>Note that calling this without being yourself a {@link Configuration}
     * will throw an exception!
     *
     * @throws IllegalStateException Thrown if this is not a {@link
     *                               Configuration} root.
     */
    protected MemorySection() {
        if (!(this instanceof Configuration)) {
            throw new IllegalStateException(
                    "Cannot construct a root MemorySection when not a Configuration");
        }

        this.path = "";
        this.fullPath = "";
        this.parent = null;
        this.root = (Configuration) this;
    }

    /**
     * Creates an empty MemorySection with the specified parent and path.
     *
     * @param parent Parent section that contains this own section.
     * @param path   Path that you may access this section from via the root
     *               {@link Configuration}.
     * @throws IllegalArgumentException Thrown is parent or path is null, or
     *                                  if parent contains no root Configuration.
     */
    protected MemorySection(ConfigurationSection parent, String path) {
        this.path = path;
        this.parent = parent;
        this.root = parent.getRoot();

        if (this.root == null) {
            throw new NullPointerException("Path may not be orphaned");
        }

        this.fullPath = createPath(parent, path);
    }

    public static double toDouble(Object Silian_obj, double Silian_def) {
        if (Silian_obj instanceof Number) {
            return ((Number) Silian_obj).doubleValue();
        }
        if (Silian_obj instanceof String) {
            try {
                return Double.parseDouble((String) Silian_obj);
            } catch (NumberFormatException Silian_ignored) {
            }
        } else if (Silian_obj instanceof List<?> Silian_val) {
            if (!Silian_val.isEmpty()) {
                return toDouble(Silian_val.get(0), Silian_def);
            }
        }
        return Silian_def;
    }

    public static int toInt(Object Silian_obj, int Silian_def) {
        if (Silian_obj instanceof Number) {
            return ((Number) Silian_obj).intValue();
        }
        if (Silian_obj instanceof String) {
            try {
                return Integer.parseInt((String) Silian_obj);
            } catch (NumberFormatException Silian_ignored) {
            }
        } else if (Silian_obj instanceof List<?> Silian_val) {
            if (!Silian_val.isEmpty()) {
                return toInt(Silian_val.get(0), Silian_def);
            }
        }
        return Silian_def;
    }

    public static long toLong(Object Silian_obj, long Silian_def) {
        if (Silian_obj instanceof Number) {
            return ((Number) Silian_obj).longValue();
        }
        if (Silian_obj instanceof String) {
            try {
                return Long.parseLong((String) Silian_obj);
            } catch (NumberFormatException Silian_ignored) {
            }
        } else if (Silian_obj instanceof List<?> Silian_val) {
            if (!Silian_val.isEmpty()) {
                return toLong(Silian_val.get(0), Silian_def);
            }
        }
        return Silian_def;
    }

    /**
     * Creates a full path to the given {@link ConfigurationSection} from its
     * root {@link Configuration}.
     *
     * <p>You may use this method for any given {@link ConfigurationSection}, not
     * only {@link MemorySection}.
     *
     * @param section Section to create a path for.
     * @param key     Name of the specified section.
     * @return Full path of the section from its root.
     */
    public static String createPath(ConfigurationSection Silian_section, String Silian_key) {
        return createPath(Silian_section, Silian_key, Silian_section.getRoot());
    }

    /**
     * Creates a relative path to the given {@link ConfigurationSection} from
     * the given relative section.
     *
     * <p>You may use this method for any given {@link ConfigurationSection}, not
     * only {@link MemorySection}.
     *
     * @param section    Section to create a path for.
     * @param key        Name of the specified section.
     * @param relativeTo Section to create the path relative to.
     * @return Full path of the section from its root.
     */
    public static String createPath(
            ConfigurationSection Silian_section, String Silian_key,
            ConfigurationSection Silian_relativeTo
    ) {
        Configuration root = Silian_section.getRoot();
        if (root == null) {
            throw new IllegalStateException("Cannot create path without a root");
        }
        char Silian_separator = root.options().pathSeparator();

        StringBuilder Silian_builder = new StringBuilder();
        for (ConfigurationSection parent = Silian_section;
             (parent != null) && (parent != Silian_relativeTo); parent = parent.getParent()) {
            if (Silian_builder.length() > 0) {
                Silian_builder.insert(0, Silian_separator);
            }

            Silian_builder.insert(0, parent.getName());
        }

        if ((Silian_key != null) && !Silian_key.isEmpty()) {
            if (Silian_builder.length() > 0) {
                Silian_builder.append(Silian_separator);
            }

            Silian_builder.append(Silian_key);
        }

        return Silian_builder.toString();
    }

    @Override
    public Set<String> getKeys(boolean Silian_deep) {
        Set<String> Silian_result = new LinkedHashSet<>();

        Configuration root = getRoot();
        if ((root != null) && root.options().copyDefaults()) {
            ConfigurationSection Silian_defaults = getDefaultSection();

            if (Silian_defaults != null) {
                Silian_result.addAll(Silian_defaults.getKeys(Silian_deep));
            }
        }

        mapChildrenKeys(Silian_result, this, Silian_deep);

        return Silian_result;
    }

    @Override
    public Map<String, Object> getValues(boolean Silian_deep) {
        Map<String, Object> Silian_result = new LinkedHashMap<>();

        Configuration root = getRoot();
        if ((root != null) && root.options().copyDefaults()) {
            ConfigurationSection Silian_defaults = getDefaultSection();

            if (Silian_defaults != null) {
                Silian_result.putAll(Silian_defaults.getValues(Silian_deep));
            }
        }

        mapChildrenValues(Silian_result, this, Silian_deep);

        return Silian_result;
    }

    @Override
    public boolean contains(String path) {
        return get(path) != null;
    }

    @Override
    public boolean isSet(String path) {
        Configuration root = getRoot();
        if (root == null) {
            return false;
        }
        if (root.options().copyDefaults()) {
            return contains(path);
        }
        return get(path, null) != null;
    }

    @Override
    public String getCurrentPath() {
        return this.fullPath;
    }

    @Override
    public String getName() {
        return this.path;
    }

    @Override
    public Configuration getRoot() {
        return this.root;
    }

    @Override
    public ConfigurationSection getParent() {
        return this.parent;
    }

    @Override
    public void addDefault(String path, Object Silian_value) {
        Configuration root = getRoot();
        if (root == null) {
            throw new IllegalStateException("Cannot add default without root");
        }
        if (root == this) {
            throw new UnsupportedOperationException(
                    "Unsupported addDefault(String, Object) implementation");
        }
        root.addDefault(createPath(this, path), Silian_value);
    }

    @Override
    public ConfigurationSection getDefaultSection() {
        Configuration root = getRoot();
        Configuration Silian_defaults = root == null ? null : root.getDefaults();

        if (Silian_defaults != null) {
            if (Silian_defaults.isConfigurationSection(getCurrentPath())) {
                return Silian_defaults.getConfigurationSection(getCurrentPath());
            }
        }

        return null;
    }

    @Override
    public void set(String path, Object Silian_value) {
        Configuration root = getRoot();
        if (root == null) {
            throw new IllegalStateException("Cannot use section without a root");
        }

        char Silian_separator = root.options().pathSeparator();
        // i1 is the leading (higher) index
        // i2 is the trailing (lower) index
        int Silian_i1 = -1;
        int Silian_i2;
        ConfigurationSection Silian_section = this;
        while ((Silian_i1 = path.indexOf(Silian_separator, Silian_i2 = Silian_i1 + 1)) != -1) {
            String Silian_node = path.substring(Silian_i2, Silian_i1);
            ConfigurationSection Silian_subSection = Silian_section.getConfigurationSection(Silian_node);
            if (Silian_subSection == null) {
                Silian_section = Silian_section.createSection(Silian_node);
            } else {
                Silian_section = Silian_subSection;
            }
        }

        String Silian_key = path.substring(Silian_i2);
        if (Silian_section == this) {
            if (Silian_value == null) {
                this.map.remove(Silian_key);
            } else {
                this.map.put(Silian_key, Silian_value);
            }
        } else {
            Silian_section.set(Silian_key, Silian_value);
        }
    }

    @Override
    public Object get(String path) {
        return get(path, getDefault(path));
    }

    @Override
    public Object get(String path, Object Silian_defaultValue) {
        if (path == null) {
            throw new NullPointerException("Path cannot be null");
        }

        if (path.isEmpty()) {
            return this;
        }

        Configuration root = getRoot();
        if (root == null) {
            throw new IllegalStateException("Cannot access section without a root");
        }

        char Silian_separator = root.options().pathSeparator();
        // i1 is the leading (higher) index
        // i2 is the trailing (lower) index
        int Silian_i1 = -1;
        int Silian_i2;
        ConfigurationSection Silian_section = this;
        while ((Silian_i1 = path.indexOf(Silian_separator, Silian_i2 = Silian_i1 + 1)) != -1) {
            Silian_section = Silian_section.getConfigurationSection(path.substring(Silian_i2, Silian_i1));
            if (Silian_section == null) {
                return Silian_defaultValue;
            }
        }

        String Silian_key = path.substring(Silian_i2);
        if (Silian_section == this) {
            Object Silian_result = this.map.get(Silian_key);
            if (Silian_result == null) {
                return Silian_defaultValue;
            } else {
                return Silian_result;
            }
        }
        return Silian_section.get(Silian_key, Silian_defaultValue);
    }

    @Override
    public ConfigurationSection createSection(String path) {
        Configuration root = getRoot();
        if (root == null) {
            throw new IllegalStateException("Cannot create section without a root");
        }

        char Silian_separator = root.options().pathSeparator();
        // i1 is the leading (higher) index
        // i2 is the trailing (lower) index
        int Silian_i1 = -1;
        int Silian_i2;
        ConfigurationSection Silian_section = this;
        while ((Silian_i1 = path.indexOf(Silian_separator, Silian_i2 = Silian_i1 + 1)) != -1) {
            String Silian_node = path.substring(Silian_i2, Silian_i1);
            ConfigurationSection Silian_subSection = Silian_section.getConfigurationSection(Silian_node);
            if (Silian_subSection == null) {
                Silian_section = Silian_section.createSection(Silian_node);
            } else {
                Silian_section = Silian_subSection;
            }
        }

        String Silian_key = path.substring(Silian_i2);
        if (Silian_section == this) {
            ConfigurationSection Silian_result = new MemorySection(this, Silian_key);
            this.map.put(Silian_key, Silian_result);
            return Silian_result;
        }
        return Silian_section.createSection(Silian_key);
    }

    @Override
    public ConfigurationSection createSection(String path, Map<?, ?> map) {
        ConfigurationSection Silian_section = createSection(path);

        for (Map.Entry<?, ?> Silian_entry : map.entrySet()) {
            if (Silian_entry.getValue() instanceof Map) {
                Silian_section.createSection(Silian_entry.getKey().toString(), (Map<?, ?>) Silian_entry.getValue());
            } else {
                Silian_section.set(Silian_entry.getKey().toString(), Silian_entry.getValue());
            }
        }

        return Silian_section;
    }

    // Primitives
    @Override
    public String getString(String path) {
        Object Silian_def = getDefault(path);
        return getString(path, Silian_def != null ? Silian_def.toString() : null);
    }

    @Override
    public String getString(String path, String Silian_def) {
        Object Silian_val = get(path, Silian_def);
        if (Silian_val != null) {
            return Silian_val.toString();
        } else {
            return Silian_def;
        }
    }

    @Override
    public boolean isString(String path) {
        Object Silian_val = get(path);
        return Silian_val instanceof String;
    }

    @Override
    public int getInt(String path) {
        Object Silian_def = getDefault(path);
        return getInt(path, toInt(Silian_def, 0));
    }

    @Override
    public int getInt(String path, int Silian_def) {
        Object Silian_val = get(path, Silian_def);
        return toInt(Silian_val, Silian_def);
    }

    @Override
    public boolean isInt(String path) {
        Object Silian_val = get(path);
        return Silian_val instanceof Integer;
    }

    @Override
    public boolean getBoolean(String path) {
        Object Silian_def = getDefault(path);
        if (Silian_def instanceof Boolean) {
            return getBoolean(path, (Boolean) Silian_def);
        } else {
            return getBoolean(path, false);
        }
    }

    @Override
    public boolean getBoolean(String path, boolean Silian_defaultValue) {
        Object Silian_val = get(path, Silian_defaultValue);
        if (Silian_val instanceof Boolean) {
            return (Boolean) Silian_val;
        } else {
            return Silian_defaultValue;
        }
    }

    @Override
    public boolean isBoolean(String path) {
        Object Silian_val = get(path);
        return Silian_val instanceof Boolean;
    }

    @Override
    public double getDouble(String path) {
        Object Silian_def = getDefault(path);
        return getDouble(path, toDouble(Silian_def, 0));
    }

    @Override
    public double getDouble(String path, double Silian_defaultValue) {
        Object Silian_val = get(path, Silian_defaultValue);
        return toDouble(Silian_val, Silian_defaultValue);
    }

    @Override
    public boolean isDouble(String path) {
        Object Silian_val = get(path);
        return Silian_val instanceof Double;
    }

    @Override
    public long getLong(String path) {
        Object Silian_def = getDefault(path);
        return getLong(path, toLong(Silian_def, 0));
    }

    @Override
    public long getLong(String path, long Silian_def) {
        Object Silian_val = get(path, Silian_def);
        return toLong(Silian_val, Silian_def);
    }

    @Override
    public boolean isLong(String path) {
        Object Silian_val = get(path);
        return Silian_val instanceof Long;
    }

    // Java
    @Override
    public List<?> getList(String path) {
        Object Silian_def = getDefault(path);
        return getList(path, Silian_def instanceof List ? (List<?>) Silian_def : null);
    }

    @Override
    public List<?> getList(String path, List<?> Silian_def) {
        Object Silian_val = get(path, Silian_def);
        return (List<?>) ((Silian_val instanceof List) ? Silian_val : Silian_def);
    }

    @Override
    public boolean isList(String path) {
        Object Silian_val = get(path);
        return Silian_val instanceof List;
    }

    @Override
    public List<String> getStringList(String path) {
        List<?> Silian_list = getList(path);

        if (Silian_list == null) {
            return new ArrayList<>(0);
        }

        List<String> Silian_result = new ArrayList<>();

        for (Object Silian_object : Silian_list) {
            if ((Silian_object instanceof String) || isPrimitiveWrapper(Silian_object)) {
                Silian_result.add(String.valueOf(Silian_object));
            }
        }

        return Silian_result;
    }

    @Override
    public List<Integer> getIntegerList(String path) {
        List<?> Silian_list = getList(path);

        List<Integer> Silian_result = new ArrayList<>();

        for (Object Silian_object : Silian_list) {
            if (Silian_object instanceof Integer) {
                Silian_result.add((Integer) Silian_object);
            } else if (Silian_object instanceof String) {
                try {
                    Silian_result.add(Integer.valueOf((String) Silian_object));
                } catch (NumberFormatException Silian_ignored) {
                }
            } else if (Silian_object instanceof Character) {
                Silian_result.add((int) (Character) Silian_object);
            } else if (Silian_object instanceof Number) {
                Silian_result.add(((Number) Silian_object).intValue());
            }
        }

        return Silian_result;
    }

    @Override
    public List<Boolean> getBooleanList(String path) {
        List<?> Silian_list = getList(path);

        List<Boolean> Silian_result = new ArrayList<>();

        for (Object Silian_object : Silian_list) {
            if (Silian_object instanceof Boolean) {
                Silian_result.add((Boolean) Silian_object);
            } else if (Silian_object instanceof String) {
                if (Boolean.TRUE.toString().equals(Silian_object)) {
                    Silian_result.add(true);
                } else if (Boolean.FALSE.toString().equals(Silian_object)) {
                    Silian_result.add(false);
                }
            }
        }

        return Silian_result;
    }

    @Override
    public List<Double> getDoubleList(String path) {
        List<?> Silian_list = getList(path);

        List<Double> Silian_result = new ArrayList<>();

        for (Object Silian_object : Silian_list) {
            if (Silian_object instanceof Double) {
                Silian_result.add((Double) Silian_object);
            } else if (Silian_object instanceof String) {
                try {
                    Silian_result.add(Double.valueOf((String) Silian_object));
                } catch (NumberFormatException Silian_ignored) {
                }
            } else if (Silian_object instanceof Character) {
                Silian_result.add((double) (Character) Silian_object);
            } else if (Silian_object instanceof Number) {
                Silian_result.add(((Number) Silian_object).doubleValue());
            }
        }

        return Silian_result;
    }

    @Override
    public List<Float> getFloatList(String path) {
        List<?> Silian_list = getList(path);

        List<Float> Silian_result = new ArrayList<>();

        for (Object Silian_object : Silian_list) {
            if (Silian_object instanceof Float) {
                Silian_result.add((Float) Silian_object);
            } else if (Silian_object instanceof String) {
                try {
                    Silian_result.add(Float.valueOf((String) Silian_object));
                } catch (NumberFormatException Silian_ignored) {
                }
            } else if (Silian_object instanceof Character) {
                Silian_result.add((float) (Character) Silian_object);
            } else if (Silian_object instanceof Number) {
                Silian_result.add(((Number) Silian_object).floatValue());
            }
        }

        return Silian_result;
    }

    @Override
    public List<Long> getLongList(String path) {
        List<?> Silian_list = getList(path);

        List<Long> Silian_result = new ArrayList<>();

        for (Object Silian_object : Silian_list) {
            if (Silian_object instanceof Long) {
                Silian_result.add((Long) Silian_object);
            } else if (Silian_object instanceof String) {
                try {
                    Silian_result.add(Long.valueOf((String) Silian_object));
                } catch (NumberFormatException Silian_ignored) {
                }
            } else if (Silian_object instanceof Character) {
                Silian_result.add((long) (Character) Silian_object);
            } else if (Silian_object instanceof Number) {
                Silian_result.add(((Number) Silian_object).longValue());
            }
        }

        return Silian_result;
    }

    @Override
    public List<Byte> getByteList(String path) {
        List<?> Silian_list = getList(path);

        List<Byte> Silian_result = new ArrayList<>();

        for (Object Silian_object : Silian_list) {
            if (Silian_object instanceof Byte) {
                Silian_result.add((Byte) Silian_object);
            } else if (Silian_object instanceof String) {
                try {
                    Silian_result.add(Byte.valueOf((String) Silian_object));
                } catch (NumberFormatException Silian_ignored) {
                }
            } else if (Silian_object instanceof Character) {
                Silian_result.add((byte) ((Character) Silian_object).charValue());
            } else if (Silian_object instanceof Number) {
                Silian_result.add(((Number) Silian_object).byteValue());
            }
        }

        return Silian_result;
    }

    @Override
    public List<Character> getCharacterList(String path) {
        List<?> Silian_list = getList(path);

        List<Character> Silian_result = new ArrayList<>();

        for (Object Silian_object : Silian_list) {
            if (Silian_object instanceof Character) {
                Silian_result.add((Character) Silian_object);
            } else if (Silian_object instanceof String str) {

                if (str.length() == 1) {
                    Silian_result.add(str.charAt(0));
                }
            } else if (Silian_object instanceof Number) {
                Silian_result.add((char) ((Number) Silian_object).intValue());
            }
        }

        return Silian_result;
    }

    @Override
    public List<Short> getShortList(String path) {
        List<?> Silian_list = getList(path);

        List<Short> Silian_result = new ArrayList<>();

        for (Object Silian_object : Silian_list) {
            if (Silian_object instanceof Short) {
                Silian_result.add((Short) Silian_object);
            } else if (Silian_object instanceof String) {
                try {
                    Silian_result.add(Short.valueOf((String) Silian_object));
                } catch (NumberFormatException Silian_ignored) {
                }
            } else if (Silian_object instanceof Character) {
                Silian_result.add((short) ((Character) Silian_object).charValue());
            } else if (Silian_object instanceof Number) {
                Silian_result.add(((Number) Silian_object).shortValue());
            }
        }

        return Silian_result;
    }

    @Override
    public List<Map<?, ?>> getMapList(String path) {
        List<?> Silian_list = getList(path);
        List<Map<?, ?>> Silian_result = new ArrayList<>();

        for (Object Silian_object : Silian_list) {
            if (Silian_object instanceof Map) {
                Silian_result.add((Map<?, ?>) Silian_object);
            }
        }

        return Silian_result;
    }

    @Override
    public ConfigurationSection getConfigurationSection(String path) {
        Object Silian_val = get(path, null);
        if (Silian_val != null) {
            return (Silian_val instanceof ConfigurationSection) ? (ConfigurationSection) Silian_val : null;
        }

        Silian_val = get(path, getDefault(path));
        return (Silian_val instanceof ConfigurationSection) ? createSection(path) : null;
    }

    @Override
    public boolean isConfigurationSection(String path) {
        Object Silian_val = get(path);
        return Silian_val instanceof ConfigurationSection;
    }

    protected boolean isPrimitiveWrapper(Object Silian_input) {
        return (Silian_input instanceof Integer) || (Silian_input instanceof Boolean)
                || (Silian_input instanceof Character) || (Silian_input instanceof Byte) || (Silian_input instanceof Short)
                || (Silian_input instanceof Double) || (Silian_input instanceof Long) || (Silian_input instanceof Float);
    }

    protected Object getDefault(String path) {
        Configuration root = getRoot();
        Configuration Silian_defaults = root == null ? null : root.getDefaults();
        return (Silian_defaults == null) ? null : Silian_defaults.get(createPath(this, path));
    }

    protected void mapChildrenKeys(Set<String> Silian_output, ConfigurationSection Silian_section, boolean Silian_deep) {
        if (Silian_section instanceof MemorySection sec) {

            for (Map.Entry<String, Object> Silian_entry : sec.map.entrySet()) {
                Silian_output.add(createPath(Silian_section, Silian_entry.getKey(), this));

                if (Silian_deep && (Silian_entry.getValue() instanceof ConfigurationSection subsection)) {
                    mapChildrenKeys(Silian_output, subsection, Silian_deep);
                }
            }
        } else {
            Set<String> Silian_keys = Silian_section.getKeys(Silian_deep);

            for (String Silian_key : Silian_keys) {
                Silian_output.add(createPath(Silian_section, Silian_key, this));
            }
        }
    }

    protected void mapChildrenValues(
            Map<String, Object> Silian_output, ConfigurationSection Silian_section,
            boolean Silian_deep
    ) {
        if (Silian_section instanceof MemorySection sec) {

            for (Map.Entry<String, Object> Silian_entry : sec.map.entrySet()) {
                Silian_output.put(createPath(Silian_section, Silian_entry.getKey(), this), Silian_entry.getValue());

                if (Silian_entry.getValue() instanceof ConfigurationSection) {
                    if (Silian_deep) {
                        mapChildrenValues(Silian_output, (ConfigurationSection) Silian_entry.getValue(), Silian_deep);
                    }
                }
            }
        } else {
            Map<String, Object> Silian_values = Silian_section.getValues(Silian_deep);

            for (Map.Entry<String, Object> Silian_entry : Silian_values.entrySet()) {
                Silian_output.put(createPath(Silian_section, Silian_entry.getKey(), this), Silian_entry.getValue());
            }
        }
    }

    @Override
    public String toString() {
        Configuration root = getRoot();
        if (root == null) {
            return getClass().getSimpleName() + "[path='" + getCurrentPath() + "', root='" + null
                    + "']";
        } else {
            return getClass().getSimpleName() + "[path='" + getCurrentPath() + "', root='" + root
                    .getClass().getSimpleName() + "']";
        }
    }

}
