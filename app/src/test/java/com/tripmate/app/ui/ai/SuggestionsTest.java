package com.tripmate.app.ui.ai;

import org.junit.Test;
import static org.junit.Assert.*;

public class SuggestionsTest {
    @Test public void validPlan() {
        Suggestions.Item x = Suggestions.parse("Gezi\nYER|2|Öğle|Kaleiçi",false,2).get(0);
        assertEquals("Kaleiçi",x.name);
        assertEquals("Öğle",x.slot);
        assertEquals(2,x.day);
    }
    @Test public void rejectInvalid() {
        assertTrue(Suggestions.parse("YER|0|Sabah|A\nYER|3|Öğle|B\nYER|1|Önce|C\nYER|??|Öğle|D\nESYA|Havlu",false,2).isEmpty());
    }
    @Test public void deduplicate() {
        assertEquals(1,Suggestions.parse("ESYA|Şemsiye\n- ESYA | ŞEMSİYE\nESYA|   \nYER|1|Sabah|A",true,1).size());
        assertEquals(1,Suggestions.parse("YER|1|Sabah|Kale içi\nYER|2|Akşam|Kale-İçi",false,2).size());
    }
}
