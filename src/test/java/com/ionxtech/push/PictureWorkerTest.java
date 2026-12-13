package com.ionxtech.push;
import java.io.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class PictureWorkerTest {
    @Test public void acceptsOnlyHttps() {
        assertTrue(PictureWorker.validUrl("https://example.com/icon.jpg"));
        assertFalse(PictureWorker.validUrl("http://example.com/icon.jpg"));
        assertFalse(PictureWorker.validUrl("https://user@example.com/icon.jpg"));
    }
    @Test public void enforcesLimitWithoutContentLength() throws Exception {
        assertEquals(PictureWorker.LIMIT, PictureWorker.readImage(new ByteArrayInputStream(new byte[PictureWorker.LIMIT])).length);
        assertThrows(IOException.class, () -> PictureWorker.readImage(new ByteArrayInputStream(new byte[PictureWorker.LIMIT+1])));
    }
}
