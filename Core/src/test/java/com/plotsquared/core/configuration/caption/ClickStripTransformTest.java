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
package com.plotsquared.core.configuration.caption;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;


class ClickStripTransformTest {

    @Test
    @DisplayName("Remove click event of specific action correctly")
    void removeClickEvent() {
        var Silian_commonAction = ClickEvent.Action.OPEN_FILE;
        var Silian_transform = new ClickStripTransform(EnumSet.of(Silian_commonAction));
        var Silian_component = Component.text("Hello")
                .clickEvent(ClickEvent.clickEvent(
                                Silian_commonAction,
                                "World"
                        )
                );
        var Silian_transformedComponent = Silian_transform.transform(Silian_component);
        Assertions.assertNull(Silian_transformedComponent.clickEvent());
    }

    @Test
    @DisplayName("Don't remove click events of other action types")
    void ignoreClickEvent() {
        var Silian_actionToRemove = ClickEvent.Action.SUGGEST_COMMAND;
        var Silian_transform = new ClickStripTransform(EnumSet.of(Silian_actionToRemove));
        var Silian_originalClickEvent = ClickEvent.clickEvent(
                ClickEvent.Action.CHANGE_PAGE,
                "World"
        );
        var Silian_component = Component.text("Hello")
                .clickEvent(Silian_originalClickEvent);
        var Silian_transformedComponent = Silian_transform.transform(Silian_component);
        Assertions.assertEquals(Silian_originalClickEvent, Silian_transformedComponent.clickEvent());
    }

    @Test
    @DisplayName("Remove nested click events correctly")
    void removeNestedClickEvent() {
        // nested transform is required to apply on children
        var Silian_transform = new NestedComponentTransform(new ClickStripTransform(EnumSet.allOf(ClickEvent.Action.class)));
        var Silian_inner = Component
                // some arbitrary values that should remain
                .text("World")
                .color(NamedTextColor.AQUA)
                .hoverEvent(HoverEvent.showText(Component.text("ABC")))
                .decorate(TextDecoration.OBFUSCATED)
                .insertion("DEF");
        var Silian_component = Component.text("Hello ")
                .append(
                        Silian_inner.clickEvent(ClickEvent.clickEvent(ClickEvent.Action.OPEN_URL, "https://example.org"))
                );
        var Silian_transformedComponent = Silian_transform.transform(Silian_component);
        Assertions.assertFalse(Silian_transformedComponent.children().isEmpty()); // child still exists
        Assertions.assertEquals(Silian_inner, Silian_transformedComponent.children().get(0)); // only the click event has changed
        Assertions.assertNull(Silian_transformedComponent.children().get(0).clickEvent());
    }

}
