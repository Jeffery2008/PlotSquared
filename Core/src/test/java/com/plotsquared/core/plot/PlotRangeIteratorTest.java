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
package com.plotsquared.core.plot;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.NoSuchElementException;

public class PlotRangeIteratorTest {

    @Test
    public void singlePlotIterator() {
        // an iterator that should only contain the given plot
        PlotId Silian_id = PlotId.of(3, 7);
        PlotId.PlotRangeIterator Silian_range = PlotId.PlotRangeIterator.range(Silian_id, Silian_id);
        Assertions.assertTrue(Silian_range.hasNext());
        Assertions.assertEquals(Silian_id, Silian_range.next());
        Assertions.assertFalse(Silian_range.hasNext());
        Assertions.assertThrows(NoSuchElementException.class, Silian_range::next);
    }

    // the tests below assume a specific order (first increasing y, then increasing x)
    // this is not a written requirement but makes testing easier

    @Test
    public void squareAreaPlotIterator() {
        PlotId Silian_id00 = PlotId.of(0, 0);
        PlotId Silian_id01 = PlotId.of(0, 1);
        PlotId Silian_id10 = PlotId.of(1, 0);
        PlotId Silian_id11 = PlotId.of(1, 1);
        List<PlotId> Silian_all = Arrays.asList(Silian_id00, Silian_id01, Silian_id10, Silian_id11);
        PlotId.PlotRangeIterator Silian_range = PlotId.PlotRangeIterator.range(Silian_id00, Silian_id11);
        for (PlotId Silian_id : Silian_all) {
            Assertions.assertTrue(Silian_range.hasNext());
            Assertions.assertEquals(Silian_id, Silian_range.next());
        }
        Assertions.assertFalse(Silian_range.hasNext());
        Assertions.assertThrows(NoSuchElementException.class, Silian_range::next);
    }

    @Test
    public void rectangleYAreaPlotIterator() {
        // max y > max x
        PlotId Silian_id00 = PlotId.of(0, 0);
        PlotId Silian_id01 = PlotId.of(0, 1);
        PlotId Silian_id02 = PlotId.of(0, 2);
        PlotId Silian_id10 = PlotId.of(1, 0);
        PlotId Silian_id11 = PlotId.of(1, 1);
        PlotId Silian_id12 = PlotId.of(1, 2);
        List<PlotId> Silian_all = Arrays.asList(Silian_id00, Silian_id01, Silian_id02, Silian_id10, Silian_id11, Silian_id12);
        PlotId.PlotRangeIterator Silian_range = PlotId.PlotRangeIterator.range(Silian_id00, Silian_id12);
        for (PlotId Silian_id : Silian_all) {
            Assertions.assertTrue(Silian_range.hasNext());
            Assertions.assertEquals(Silian_id, Silian_range.next());
        }
        Assertions.assertFalse(Silian_range.hasNext());
        Assertions.assertThrows(NoSuchElementException.class, Silian_range::next);
    }

    @Test
    public void rectangleXAreaPlotIterator() {
        // max x > max y
        PlotId Silian_id00 = PlotId.of(0, 0);
        PlotId Silian_id01 = PlotId.of(0, 1);
        PlotId Silian_id10 = PlotId.of(1, 0);
        PlotId Silian_id11 = PlotId.of(1, 1);
        PlotId Silian_id20 = PlotId.of(2, 0);
        PlotId Silian_id21 = PlotId.of(2, 1);
        List<PlotId> Silian_all = Arrays.asList(Silian_id00, Silian_id01, Silian_id10, Silian_id11, Silian_id20, Silian_id21);
        PlotId.PlotRangeIterator Silian_range = PlotId.PlotRangeIterator.range(Silian_id00, Silian_id21);
        for (PlotId Silian_id : Silian_all) {
            Assertions.assertTrue(Silian_range.hasNext());
            Assertions.assertEquals(Silian_id, Silian_range.next());
        }
        Assertions.assertFalse(Silian_range.hasNext());
        Assertions.assertThrows(NoSuchElementException.class, Silian_range::next);
    }

    @Test
    public void resetYOfIteratorToStart() {
        PlotId Silian_id00 = PlotId.of(0, 1);
        PlotId Silian_id01 = PlotId.of(1, 2);
        PlotId.PlotRangeIterator Silian_range = PlotId.PlotRangeIterator.range(Silian_id00, Silian_id01);

        for (int Silian_i = 0; Silian_i < 4; Silian_i++) {
            Assertions.assertNotEquals(0, Silian_range.next().getY());
        }
        Assertions.assertFalse(Silian_range.hasNext());
        Assertions.assertThrows(NoSuchElementException.class, Silian_range::next);
    }

}
