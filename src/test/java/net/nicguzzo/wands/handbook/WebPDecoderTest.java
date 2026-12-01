package net.nicguzzo.wands.handbook;

import net.nicguzzo.wands.client.handbook.media.WebPDecoder;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WebPDecoderTest {

    private static final List<String> ALL_WEBPS = List.of(
            "mode_direction.webp", "mode_row_col.webp", "mode_fill.webp", "mode_area.webp",
            "mode_box.webp", "mode_grid.webp", "mode_line.webp", "mode_circle.webp",
            "mode_sphere.webp", "mode_rock.webp", "mode_copy.webp", "mode_paste.webp",
            "mode_vein.webp", "mode_blast.webp", "actions_overview.webp",
            "pin_nudge.webp", "palette_modes.webp", "blueprint_workflow.webp"
    );

    private byte[] readResource(String path) throws IOException {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, "Missing resource: " + path);
            return in.readAllBytes();
        }
    }

    @Test
    void decodesAllGeneratedAnimatedWebPAssets() throws IOException {
        for (String name : ALL_WEBPS) {
            byte[] bytes = readResource("assets/wands/textures/handbook/" + name);

            WebPDecoder.ImageHeaderInfo dims = WebPDecoder.probeHeaderBytes(bytes);
            assertNotNull(dims, "Header probe failed for " + name);
            assertEquals(200, dims.width, "Width mismatch for " + name);
            assertEquals(116, dims.height, "Height mismatch for " + name);
            assertTrue(dims.animated, "Expected animated flag in VP8X for " + name);

            WebPDecoder.DecodedImage img = WebPDecoder.decode(bytes);
            assertEquals(200, img.width, "Decoded width mismatch for " + name);
            assertEquals(116, img.height, "Decoded height mismatch for " + name);
            assertTrue(img.isAnimated(), "Expected multiple frames for " + name);
            assertTrue(img.frames.size() >= 3, "Expected >=3 frames for " + name);
            assertTrue(img.totalDurationMs >= 1000, "Expected total duration >=1000ms for " + name);

            boolean anyFrameDiffers = false;
            int[] firstPixels = img.frames.get(0).argb;
            for (int i = 0; i < img.frames.size(); i++) {
                WebPDecoder.Frame f = img.frames.get(i);
                assertEquals(200 * 116, f.argb.length, "Pixel count mismatch on frame " + i + " of " + name);
                assertTrue(f.durationMs >= 16, "Duration too small on frame " + i + " of " + name);
                // Confirm pixels are opaque parchment backdrop (non-zero alpha)
                assertEquals(0xFF, (f.argb[0] >>> 24) & 0xFF, "Expected opaque top-left pixel in " + name);
                if (i > 0 && !Arrays.equals(firstPixels, f.argb)) {
                    anyFrameDiffers = true;
                }
            }
            assertTrue(anyFrameDiffers, "Expected animation frames to differ for " + name);
        }
    }

    @Test
    void probesBookUiPngHeaders() throws IOException {
        byte[] bookBg = readResource("assets/wands/textures/gui/handbook/book_background.png");
        WebPDecoder.ImageHeaderInfo bgDims = WebPDecoder.probeHeaderBytes(bookBg);
        assertNotNull(bgDims);
        assertEquals(320, bgDims.width);
        assertEquals(216, bgDims.height);
        assertFalse(bgDims.animated);

        byte[] tabs = readResource("assets/wands/textures/gui/handbook/bookmark_tabs.png");
        WebPDecoder.ImageHeaderInfo tabDims = WebPDecoder.probeHeaderBytes(tabs);
        assertNotNull(tabDims);
        assertEquals(96, tabDims.width);
        assertEquals(144, tabDims.height);

        byte[] widgets = readResource("assets/wands/textures/gui/handbook/widgets.png");
        WebPDecoder.ImageHeaderInfo wDims = WebPDecoder.probeHeaderBytes(widgets);
        assertNotNull(wDims);
        assertEquals(128, wDims.width);
        assertEquals(128, wDims.height);
    }
}
