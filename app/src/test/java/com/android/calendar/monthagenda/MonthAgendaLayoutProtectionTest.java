/*
 * Copyright (C) 2026 The GKUICalendar Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.calendar.monthagenda;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import javax.xml.parsers.DocumentBuilderFactory;

/** Protects the shared event-card structure used by 月历＋日程. */
public class MonthAgendaLayoutProtectionTest {

    private static final String ANDROID_NS = "http://schemas.android.com/apk/res/android";
    private static final String APP_NS = "http://schemas.android.com/apk/res-auto";
    private static final String ITEM = "src/main/res/layout/item_agenda_event.xml";
    private static final String ADAPTER =
            "src/main/java/com/android/calendar/monthagenda/MonthAgendaAdapter.kt";
    private static Document parse(String path) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        return factory.newDocumentBuilder().parse(new File(path));
    }

    private static Element findById(Element root, String id) {
        NodeList all = root.getElementsByTagName("*");
        for (int i = 0; i < all.getLength(); i++) {
            Element element = (Element) all.item(i);
            if (("@+id/" + id).equals(element.getAttributeNS(ANDROID_NS, "id"))) {
                return element;
            }
        }
        return null;
    }

    private static String read(String path) throws Exception {
        return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
    }

    @Test
    public void monthEventRowIsAFullColorRoundedCardWithEventDetails() throws Exception {
        Element root = parse(ITEM).getDocumentElement();
        assertEquals("com.google.android.material.card.MaterialCardView", root.getTagName());
        assertEquals("@dimen/agenda_card_corner_radius",
                root.getAttributeNS(APP_NS, "cardCornerRadius"));
        assertEquals("@+id/agenda_event_card", root.getAttributeNS(ANDROID_NS, "id"));
        assertEquals("TextView", findById(root, "agenda_event_title").getTagName());
        assertEquals("TextView", findById(root, "agenda_event_time").getTagName());
        assertEquals("TextView", findById(root, "agenda_event_location").getTagName());
        assertFalse("event color is the card fill, not a separate side bar",
                read(ITEM).contains("agenda_event_color"));
    }

    @Test
    public void monthAdapterUsesStandaloneEventCardColorAndDensityRules() throws Exception {
        String adapter = read(ADAPTER);
        assertTrue(adapter.contains("holder.card.setCardBackgroundColor(fill)"));
        assertTrue(adapter.contains("ColorUtils.calculateContrast"));
        assertTrue(adapter.contains("AgendaItemStyle.resolve"));
        assertTrue(adapter.contains("agenda_card_padding_all_day"));
        assertTrue(adapter.contains("agenda_card_min_height_all_day"));
        assertTrue(read(ITEM).contains("@dimen/agenda_card_corner_radius"));
        assertTrue(read("src/main/res/layout/agenda_item_card.xml")
                .contains("@dimen/agenda_card_corner_radius"));
    }
}
