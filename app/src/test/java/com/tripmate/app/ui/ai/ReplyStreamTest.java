package com.tripmate.app.ui.ai;
import org.junit.Test;
import static org.junit.Assert.*;
import okhttp3.ResponseBody;
import java.util.*;
public class ReplyStreamTest {
    private static String part(String text) {
        return "data: {\"choices\":[{\"delta\":{\"content\":\""+text+"\"}}]}\n\n";
    }
    @Test public void streams() throws Exception {
        List<String> updates=new ArrayList<>();
        String s=": ready\n\n"+part("Ada")+part("na")+"data: [DONE]\n\n";
        assertEquals("Adana",ReplyStream.read(ResponseBody.create(null,s),updates::add));
        assertEquals("Ada",updates.get(0));
    }
    @Test(expected=java.io.EOFException.class) public void truncated() throws Exception {
        ReplyStream.read(ResponseBody.create(null,part("Ada")),s->{});
    }
    @Test public void differentErrors(){
        assertTrue(ReplyStream.describe(new java.net.SocketTimeoutException()).contains("zaman aşımına"));
        assertTrue(ReplyStream.describe(new java.net.UnknownHostException()).contains("DNS"));
    }
}
