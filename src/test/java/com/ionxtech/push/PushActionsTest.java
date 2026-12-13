package com.ionxtech.push;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;
public class PushActionsTest {
    @Test public void onlyExactApprovedRoutesAndSafeBuiltins() {
        List<String> routes = Arrays.asList("sample://history","https://example.com/help","file://host/x");
        assertEquals("open_app",PushActions.destination(" ",routes));
        assertEquals("sample://history",PushActions.destination("sample://history",routes));
        assertNull(PushActions.destination("file://host/x",routes));
        assertNull(PushActions.destination("https://example.com/other",routes));
    }
    @Test public void skipsMalformedAndLimitsValidActions() {
        String item="{\"id\":\"%s\",\"label\":\"Go\",\"action\":\"open_app\"}";
        String json="[null,{},"+String.format(item,"1")+","+String.format(item,"1")+","+String.format(item,"2")+","+String.format(item,"3")+","+String.format(item,"4")+"]";
        assertEquals(3,PushActions.parse(json,Collections.emptyList()).size());
        assertTrue(PushActions.parse("broken",Collections.emptyList()).isEmpty());
    }
}
