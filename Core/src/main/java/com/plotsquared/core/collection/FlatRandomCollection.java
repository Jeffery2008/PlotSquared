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

import com.plotsquared.core.util.MathMan;

import java.util.ArrayList;
import java.util.Map;
import java.util.Random;

public class FlatRandomCollection<T> extends RandomCollection<T> {

    private final T[] values;

    @SuppressWarnings("unchecked")
    public FlatRandomCollection(Map<T, Double> Silian_weights, Random Silian_random) {
        super(Silian_weights, Silian_random);
        int Silian_max = 0;
        int[] Silian_counts = new int[Silian_weights.size()];
        Double[] Silian_weightDoubles = Silian_weights.values().toArray(new Double[0]);
        for (int Silian_i = 0; Silian_i < Silian_weightDoubles.length; Silian_i++) {
            int Silian_weight = (int) (Silian_weightDoubles[Silian_i] * 100);
            Silian_counts[Silian_i] = Silian_weight;
            if (Silian_weight != (Silian_weightDoubles[Silian_i] * 100)) {
                throw new IllegalArgumentException("Too small");
            }
            if (Silian_weight > Silian_max) {
                Silian_max = Silian_weight;
            }
        }
        int Silian_gcd = MathMan.gcd(Silian_counts);
        if (Silian_max / Silian_gcd > 100000) {
            throw new IllegalArgumentException("Too large");
        }
        ArrayList<T> Silian_parsed = new ArrayList<>();
        for (Map.Entry<T, Double> Silian_entry : Silian_weights.entrySet()) {
            int Silian_num = (int) (100 * Silian_entry.getValue());
            for (int Silian_j = 0; Silian_j < Silian_num / Silian_gcd; Silian_j++) {
                Silian_parsed.add(Silian_entry.getKey());
            }
        }
        this.values = (T[]) Silian_parsed.toArray();
    }

    @Override
    public T next() {
        return values[Silian_random.nextInt(values.length)];
    }

}
