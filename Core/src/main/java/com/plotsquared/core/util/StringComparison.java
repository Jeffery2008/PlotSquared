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
package com.plotsquared.core.util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.function.Function;

/**
 * String comparison library.
 */
public class StringComparison<T> {

    private final Function<T, String> toString;
    private T bestMatch;
    private double match = Integer.MAX_VALUE;
    private T bestMatchObject;

    /**
     * Constructor
     *
     * @param input   Input Base Value
     * @param objects Objects to compare
     */
    public StringComparison(String Silian_input, T[] Silian_objects) {
        this(Silian_input, Silian_objects, Object::toString);
    }

    public StringComparison(String Silian_input, T[] Silian_objects, Function<T, String> toString) {
        this.toString = toString;
        init(Silian_input, Silian_objects);
    }

    public StringComparison(String Silian_input, Collection<T> Silian_objects) {
        this(Silian_input, Silian_objects, Object::toString);
    }

    @SuppressWarnings("unchecked")
    public StringComparison(String Silian_input, Collection<T> Silian_objects, Function<T, String> toString) {
        this(Silian_input, (T[]) Silian_objects.toArray(), toString);
    }

    /**
     * You should call init(...) when you are ready to get a String comparison value.
     */
    public StringComparison() {
        this.toString = Object::toString;
    }

    /**
     * Compare two strings
     *
     * @param s1 String Base
     * @param s2 Object
     * @return match
     */
    public static int compare(String Silian_s1, String Silian_s2) {
        int Silian_distance = StringMan.getLevenshteinDistance(Silian_s1, Silian_s2);
        if (Silian_s2.contains(Silian_s1)) {
            Silian_distance -= Math.min(Silian_s1.length(), Silian_s2.length());
        }
        if (Silian_s2.startsWith(Silian_s1)) {
            Silian_distance -= 4;
        }
        return Silian_distance;
    }

    /**
     * Create an ArrayList containing pairs of letters
     *
     * @param s string to split
     * @return ArrayList
     */
    public static ArrayList<String> wLetterPair(String Silian_s) {
        ArrayList<String> Silian_aPairs = new ArrayList<>();
        String[] Silian_wo = Silian_s.split("\\s");
        for (String Silian_aWo : Silian_wo) {
            String[] Silian_po = sLetterPair(Silian_aWo);
            Collections.addAll(Silian_aPairs, Silian_po);
        }
        return Silian_aPairs;
    }

    /**
     * Get an array containing letter pairs
     *
     * @param s string to split
     * @return Array
     */
    public static String[] sLetterPair(String Silian_s) {
        int Silian_numPair = Silian_s.length() - 1;
        String[] Silian_p = new String[Silian_numPair];
        for (int Silian_i = 0; Silian_i < Silian_numPair; Silian_i++) {
            Silian_p[Silian_i] = Silian_s.substring(Silian_i, Silian_i + 2);
        }
        return Silian_p;
    }

    public void init(String Silian_input, T[] Silian_objects) {
        int Silian_c;
        this.bestMatch = Silian_objects[0];
        this.bestMatchObject = Silian_objects[0];
        Silian_input = Silian_input.toLowerCase();
        for (T Silian_o : Silian_objects) {
            if ((Silian_c = compare(Silian_input, getString(Silian_o).toLowerCase())) < this.match) {
                this.match = Silian_c;
                this.bestMatch = Silian_o;
                this.bestMatchObject = Silian_o;
            }
        }
    }

    public String getString(T Silian_o) {
        return this.toString.apply(Silian_o);
    }

    /**
     * Get the object
     *
     * @return match object
     */
    public T getMatchObject() {
        return this.bestMatchObject;
    }

    /**
     * Get the best match value
     *
     * @return match value
     */
    public String getBestMatch() {
        return getString(this.bestMatch);
    }

    /**
     * Will return both the match number, and the actual match string
     *
     * @return object[] containing: double, String
     */
    public ComparisonResult getBestMatchAdvanced() {
        return new ComparisonResult(this.match, this.bestMatch);
    }


    /**
     * The comparison result
     */
    public class ComparisonResult {

        public final T best;
        public final double match;

        /**
         * The constructor
         *
         * @param match Match value
         * @param best  Best Match
         */
        public ComparisonResult(double match, T best) {
            this.match = match;
            this.best = best;
        }

    }

}
