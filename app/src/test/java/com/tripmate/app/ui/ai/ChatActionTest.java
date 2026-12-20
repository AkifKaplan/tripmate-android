package com.tripmate.app.ui.ai;
import org.junit.Test;
import static org.junit.Assert.*;
public class ChatActionTest {
    @Test public void bag() {
        assertEquals(3,ChatAction.detect("Valizime şemsiye ekle",0));
        assertEquals("ESYA|şemsiye",ChatAction.direct("Valizime şemsiye ekle",3));
    }
    @Test public void place() {
        assertEquals(1,ChatAction.detect("Planıma Taşköprü ekle",0));
        assertEquals("YER|1|Esnek|Taşköprü",ChatAction.direct("Planıma Taşköprü ekle",1));
    }
    @Test public void reference() {
        assertEquals(1,ChatAction.detect("Bu yerleri planıma ekle",0));
        assertEquals(3,ChatAction.detect("bunları ekle",3));
        assertEquals(-1,ChatAction.detect("ekle",0));
        assertNull(ChatAction.direct("Planıma bunları ekle",1));
        assertNull(ChatAction.direct("Valizime havlu ve şapka ekle",3));
    }
    @Test public void avoidsUnrelatedActions(){
        assertEquals(0,ChatAction.detect("Nasıl eklerim?",1));
        assertEquals(0,ChatAction.detect("Valize ekleme",3));
        assertEquals(0,ChatAction.detect("Bütçeye 500 TL ekle",1));
        assertEquals(0,ChatAction.detect("Adana'da ne yenir?",0));
    }
}
