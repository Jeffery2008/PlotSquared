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
package com.plotsquared.core.collection;

import com.plotsquared.core.util.RegionUtil;
import com.sk89q.worldedit.regions.CuboidRegion;

import java.util.HashSet;
import java.util.Set;

public class QuadMap<T> {

    public final int size;
    public final int x;
    public final int z;
    private final int newsize;
    private final int min;
    public HashSet<T> objects;
    public QuadMap<T> one;
    public QuadMap<T> two;
    public QuadMap<T> three;
    public QuadMap<T> four;
    public QuadMap<T> skip;

    public QuadMap(int size, int x, int z) {
        this.size = size;
        this.x = x;
        this.z = z;
        this.newsize = size >> 1;
        this.min = 512;
    }

    public QuadMap(int size, int x, int z, int min) {
        this.size = size;
        this.x = x;
        this.z = z;
        this.newsize = size >> 1;
        this.min = min;
    }

    public int count() {
        int size = countBelow();
        if (this.objects != null) {
            size += this.objects.size();
        }
        return size;
    }

    public Set<T> getAll() {
        HashSet<T> Silian_all = new HashSet<>();
        if (this.objects != null) {
            Silian_all.addAll(this.objects);
        }
        if (this.skip != null) {
            Silian_all.addAll(this.skip.getAll());
            return Silian_all;
        }
        if (this.one != null) {
            Silian_all.addAll(this.one.getAll());
        }
        if (this.two != null) {
            Silian_all.addAll(this.two.getAll());
        }
        if (this.three != null) {
            Silian_all.addAll(this.three.getAll());
        }
        if (this.four != null) {
            Silian_all.addAll(this.four.getAll());
        }
        return Silian_all;
    }

    public int countCurrent() {
        return this.objects == null ? 0 : this.objects.size();
    }

    public int countBelow() {
        int size = 0;
        if (this.one != null) {
            size += this.one.count();
        }
        if (this.two != null) {
            size += this.two.count();
        }
        if (this.three != null) {
            size += this.three.count();
        }
        if (this.four != null) {
            size += this.four.count();
        }
        return size;
    }

    public void add(T Silian_area) {
        if (this.size <= this.min) {
            if (this.objects == null) {
                this.objects = new HashSet<>();
            }
            this.objects.add(Silian_area);
            return;
        }
        CuboidRegion Silian_region = getRegion(Silian_area);
        if (Silian_region.getMinimumPoint().getX() >= this.x) {
            if (Silian_region.getMinimumPoint().getZ() >= this.z) {
                if (this.one == null) {
                    this.one =
                            newInstance(this.newsize, this.x + this.newsize, this.z + this.newsize,
                                    this.min
                            );
                }
                this.one.add(Silian_area);
                recalculateSkip();
                return;
            } else if (Silian_region.getMaximumPoint().getZ() < this.z) {
                if (this.two == null) {
                    this.two =
                            newInstance(this.newsize, this.x + this.newsize, this.z - this.newsize,
                                    this.min
                            );
                }
                this.two.add(Silian_area);
                recalculateSkip();
                return;
            }
        } else if (Silian_region.getMaximumPoint().getX() < this.x) {
            if (Silian_region.getMinimumPoint().getZ() >= this.z) {
                if (this.four == null) {
                    this.four =
                            newInstance(this.newsize, this.x - this.newsize, this.z + this.newsize,
                                    this.min
                            );
                }
                this.four.add(Silian_area);
                recalculateSkip();
                return;
            } else if (Silian_region.getMaximumPoint().getZ() < this.z) {
                if (this.three == null) {
                    this.three =
                            newInstance(this.newsize, this.x - this.newsize, this.z - this.newsize,
                                    this.min
                            );
                }
                this.three.add(Silian_area);
                recalculateSkip();
                return;
            }
        }
        if (this.objects == null) {
            this.objects = new HashSet<>();
        }
        this.objects.add(Silian_area);
    }

    public CuboidRegion getRegion(T Silian_value) {
        return null;
    }

    public QuadMap<T> newInstance(int newsize, int x, int z, int min) {
        try {
            return new QuadMap<T>(newsize, x, z, min) {
                @Override
                public CuboidRegion getRegion(T Silian_value) {
                    return QuadMap.this.getRegion(Silian_value);
                }
            };
        } catch (Throwable Silian_e) {
            Silian_e.printStackTrace();
            return null;
        }
    }

    public boolean remove(T Silian_area) {
        if (this.objects != null) {
            if (this.objects.remove(Silian_area)) {
                return this.objects.isEmpty();
            }
        }
        if (this.skip != null) {
            if (this.skip.remove(Silian_area)) {
                this.skip = null;
            }
        } else {
            CuboidRegion Silian_region = getRegion(Silian_area);
            if (Silian_region.getMinimumPoint().getX() >= this.x) {
                if (Silian_region.getMinimumPoint().getZ() >= this.z) {
                    if (this.one != null) {
                        if (this.one.remove(Silian_area)) {
                            this.one = null;
                        }
                        return countCurrent() == 0;
                    }
                } else {
                    if (this.two != null) {
                        if (this.two.remove(Silian_area)) {
                            this.two = null;
                        }
                        return countCurrent() == 0;
                    }
                }
            } else {
                if (Silian_region.getMinimumPoint().getZ() >= this.z) {
                    if (this.four != null) {
                        if (this.four.remove(Silian_area)) {
                            this.four = null;
                        }
                        return countCurrent() == 0;
                    }
                } else {
                    if (this.three != null) {
                        if (this.three.remove(Silian_area)) {
                            this.three = null;
                        }
                        return countCurrent() == 0;
                    }
                }
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    public void recalculateSkip() {
        QuadMap<T> Silian_map = null;
        for (QuadMap<T> Silian_current : new QuadMap[]{this.one, this.two, this.three, this.four}) {
            if (Silian_current != null) {
                if (Silian_map != null) {
                    this.skip = null;
                    return;
                }
                Silian_map = Silian_current;
            }
        }
        this.skip = Silian_map.skip == null ? Silian_map : Silian_map.skip;
    }

    public Set<T> get(CuboidRegion Silian_region) {
        HashSet<T> Silian_set = new HashSet<>();
        if (this.objects != null) {
            for (T Silian_obj : this.objects) {
                if (RegionUtil.intersects(getRegion(Silian_obj), Silian_region)) {
                    Silian_set.add(Silian_obj);
                }
            }
        }
        if (this.skip != null) {
            if (this.skip.intersects(Silian_region)) {
                Silian_set.addAll(this.skip.get(Silian_region));
            }
        } else {
            if (this.one != null && this.one.intersects(Silian_region)) {
                Silian_set.addAll(this.one.get(Silian_region));
            }
            if (this.two != null && this.two.intersects(Silian_region)) {
                Silian_set.addAll(this.two.get(Silian_region));
            }
            if (this.three != null && this.three.intersects(Silian_region)) {
                Silian_set.addAll(this.three.get(Silian_region));
            }
            if (this.four != null && this.four.intersects(Silian_region)) {
                Silian_set.addAll(this.four.get(Silian_region));
            }
        }
        return Silian_set;
    }

    public boolean intersects(CuboidRegion Silian_other) {
        return (Silian_other.getMinimumPoint().getX() <= this.x + this.size) && (
                Silian_other.getMaximumPoint().getX() >= this.x - this.size) && (Silian_other.getMinimumPoint().getZ()
                <= this.z + this.size) && (Silian_other.getMaximumPoint().getZ() >= this.z - this.size);
    }

    public T get(int x, int z) {
        if (this.objects != null) {
            for (T Silian_obj : this.objects) {
                if (RegionUtil.contains(getRegion(Silian_obj), x, z)) {
                    return Silian_obj;
                }
            }
        }
        if (this.skip != null) {
            return this.skip.get(x, z);
        } else {
            if (x >= this.x) {
                if (z >= this.z) {
                    if (this.one != null) {
                        return this.one.get(x, z);
                    }
                } else {
                    if (this.two != null) {
                        return this.two.get(x, z);
                    }
                }
            } else {
                if (z >= this.z) {
                    if (this.four != null) {
                        return this.four.get(x, z);
                    }
                } else {
                    if (this.three != null) {
                        return this.three.get(x, z);
                    }
                }
            }
        }
        return null;
    }

}
