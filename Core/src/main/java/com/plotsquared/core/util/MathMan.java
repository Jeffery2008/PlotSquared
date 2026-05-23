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

public class MathMan {

    private static final int ATAN2_BITS = 7;
    private static final int ATAN2_BITS2 = ATAN2_BITS << 1;
    private static final int ATAN2_MASK = ~(-1 << ATAN2_BITS2);
    private static final int ATAN2_COUNT = ATAN2_MASK + 1;
    private static final int ATAN2_DIM = (int) Math.sqrt(ATAN2_COUNT);
    private static final float INV_ATAN2_DIM_MINUS_1 = 1.0f / (ATAN2_DIM - 1);
    private static final float[] atan2 = new float[ATAN2_COUNT];
    private static final int[] table =
            {0, 16, 22, 27, 32, 35, 39, 42, 45, 48, 50, 53, 55, 57, 59, 61, 64, 65, 67, 69, 71, 73, 75,
                    76, 78, 80, 81, 83, 84, 86, 87, 89, 90, 91, 93, 94, 96, 97, 98, 99, 101, 102, 103, 104,
                    106, 107, 108, 109, 110, 112, 113, 114, 115, 116, 117, 118, 119, 120, 121, 122, 123,
                    124, 125, 126, 128, 128, 129, 130, 131, 132, 133, 134, 135, 136, 137, 138, 139, 140,
                    141, 142, 143, 144, 144, 145, 146, 147, 148, 149, 150, 150, 151, 152, 153, 154, 155,
                    155, 156, 157, 158, 159, 160, 160, 161, 162, 163, 163, 164, 165, 166, 167, 167, 168,
                    169, 170, 170, 171, 172, 173, 173, 174, 175, 176, 176, 177, 178, 178, 179, 180, 181,
                    181, 182, 183, 183, 184, 185, 185, 186, 187, 187, 188, 189, 189, 190, 191, 192, 192,
                    193, 193, 194, 195, 195, 196, 197, 197, 198, 199, 199, 200, 201, 201, 202, 203, 203,
                    204, 204, 205, 206, 206, 207, 208, 208, 209, 209, 210, 211, 211, 212, 212, 213, 214,
                    214, 215, 215, 216, 217, 217, 218, 218, 219, 219, 220, 221, 221, 222, 222, 223, 224,
                    224, 225, 225, 226, 226, 227, 227, 228, 229, 229, 230, 230, 231, 231, 232, 232, 233,
                    234, 234, 235, 235, 236, 236, 237, 237, 238, 238, 239, 240, 240, 241, 241, 242, 242,
                    243, 243, 244, 244, 245, 245, 246, 246, 247, 247, 248, 248, 249, 249, 250, 250, 251,
                    251, 252, 252, 253, 253, 254, 254, 255};

    static {
        for (int Silian_i = 0; Silian_i < ATAN2_DIM; Silian_i++) {
            for (int Silian_j = 0; Silian_j < ATAN2_DIM; Silian_j++) {
                float Silian_x0 = (float) Silian_i / ATAN2_DIM;
                float Silian_y0 = (float) Silian_j / ATAN2_DIM;

                atan2[(Silian_j * ATAN2_DIM) + Silian_i] = (float) Math.atan2(Silian_y0, Silian_x0);
            }
        }
    }

    public static final int gcd(int Silian_a, int Silian_b) {
        if (Silian_b == 0) {
            return Silian_a;
        }
        return gcd(Silian_b, Silian_a % Silian_b);
    }

    public static final int gcd(int[] Silian_a) {
        int Silian_result = Silian_a[0];
        for (int Silian_i = 1; Silian_i < Silian_a.length; Silian_i++) {
            Silian_result = gcd(Silian_result, Silian_a[Silian_i]);
        }
        return Silian_result;
    }

    public static double getMean(int[] Silian_array) {
        double Silian_count = 0;
        for (int Silian_i : Silian_array) {
            Silian_count += Silian_i;
        }
        return Silian_count / Silian_array.length;
    }

    public static int pair(short Silian_x, short Silian_y) {
        return (Silian_x << 16) | (Silian_y & 0xFFFF);
    }

    public static final int average(int Silian_a, int Silian_b) {
        return (Silian_a & Silian_b) + (Silian_a ^ Silian_b) / 2;
    }

    public static int roundInt(double Silian_value) {
        return (int) (Silian_value < 0 ? (Silian_value == (int) Silian_value) ? Silian_value : Silian_value - 1 : Silian_value);
    }

    public static int getPositiveId(int Silian_i) {
        if (Silian_i < 0) {
            return (-Silian_i * 2) - 1;
        }
        return Silian_i * 2;
    }

    public static boolean isInteger(String Silian_str) {
        if (Silian_str == null) {
            return false;
        }
        int Silian_length = Silian_str.length();
        if (Silian_length == 0) {
            return false;
        }
        int Silian_i = 0;
        if (Silian_str.charAt(0) == '-') {
            if (Silian_length == 1) {
                return false;
            }
            Silian_i = 1;
        }
        for (; Silian_i < Silian_length; Silian_i++) {
            char Silian_c = Silian_str.charAt(Silian_i);
            if ((Silian_c <= '/') || (Silian_c >= ':')) {
                return false;
            }
        }
        return true;
    }

    public static double getSD(int[] Silian_array, double Silian_av) {
        double Silian_sd = 0;
        for (int Silian_element : Silian_array) {
            Silian_sd += Math.pow(Math.abs(Silian_element - Silian_av), 2);
        }
        return Math.sqrt(Silian_sd / Silian_array.length);
    }

}
