package net.nicguzzo.wands.client.handbook.media;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.nicguzzo.wands.WandsMod;
import net.nicguzzo.wands.client.handbook.HandbookCompat;
import net.nicguzzo.wands.client.handbook.HandbookCompat.DynamicHandbookTexture;
import net.nicguzzo.wands.compat.RcId;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Lazy GPU texture manager for handbook PNG and static/animated WebP media.
 * Uses monotonic wall-clock time so animations continue smoothly while singleplayer is paused,
 * and frees all DynamicTextures cleanly when the HandbookScreen closes.
 */
public final class HandbookImageCache {

    public static final class ImageDimensions {
        public final int width;
        public final int height;
        public final boolean animated;

        public ImageDimensions(int width, int height, boolean animated) {
            this.width = width;
            this.height = height;
            this.animated = animated;
        }
    }

    private static final class CachedImage {
        final RcId renderId;
        final int width;
        final int height;
        final WebPDecoder.DecodedImage webp; // null for native PNG
        final DynamicHandbookTexture dynamicTexture; // null for native PNG
        final NativeImage nativeImage;       // null for native PNG
        int currentFrame = 0;
        long startTimeMs;
        boolean paused = false;
        long pausedElapsedMs = 0;

        CachedImage(RcId renderId, int width, int height,
                    WebPDecoder.DecodedImage webp, DynamicHandbookTexture dynamicTexture, NativeImage nativeImage) {
            this.renderId = renderId;
            this.width = width;
            this.height = height;
            this.webp = webp;
            this.dynamicTexture = dynamicTexture;
            this.nativeImage = nativeImage;
            this.startTimeMs = monotonicMillis();
        }

        boolean isAnimated() {
            return webp != null && webp.isAnimated();
        }

        void togglePause() {
            if (!isAnimated()) return;
            long now = monotonicMillis();
            if (!paused) {
                pausedElapsedMs = now - startTimeMs;
                paused = true;
            } else {
                startTimeMs = now - pausedElapsedMs;
                paused = false;
            }
        }

        void updateFrameIfNeeded() {
            if (!isAnimated() || paused || dynamicTexture == null || nativeImage == null) {
                return;
            }
            long elapsed = (monotonicMillis() - startTimeMs) % Math.max(1, webp.totalDurationMs);
            int targetFrame = 0;
            long acc = 0;
            for (int i = 0; i < webp.frames.size(); i++) {
                acc += Math.max(1, webp.frames.get(i).durationMs);
                if (elapsed < acc) {
                    targetFrame = i;
                    break;
                }
            }
            if (targetFrame != currentFrame) {
                currentFrame = targetFrame;
                uploadFrame(webp.frames.get(currentFrame).argb);
            }
        }

        void uploadFrame(int[] argb) {
            if (nativeImage == null || dynamicTexture == null) return;
            int idx = 0;
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    HandbookCompat.setNativeImagePixelARGB(nativeImage, x, y, argb[idx++]);
                }
            }
            dynamicTexture.upload();
        }
    }

    private final Map<String, CachedImage> cache = new HashMap<>();
    private final Map<String, ImageDimensions> dimCache = new HashMap<>();
    private final Map<String, Boolean> failed = new HashMap<>();
    private int dynamicCounter = 0;

    public static long monotonicMillis() {
        return System.nanoTime() / 1_000_000L;
    }

    /**
     * Quickly reads image dimensions from resource headers (PNG IHDR or WebP RIFF/VP8X/VP8/VP8L)
     * without decoding full pixel buffers, so pagination can size images across all chapters fast.
     */
    public ImageDimensions probeDimensions(RcId resourceId) {
        if (resourceId == null || resourceId.id() == null) {
            return new ImageDimensions(120, 72, false);
        }
        String key = resourceId.toString();
        ImageDimensions cached = dimCache.get(key);
        if (cached != null) return cached;

        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getResourceManager() == null) {
            return new ImageDimensions(120, 72, false);
        }

        ImageDimensions probed = probeFromResourceManager(mc.getResourceManager(), resourceId);
        dimCache.put(key, probed);
        return probed;
    }

    private ImageDimensions probeFromResourceManager(ResourceManager rm, RcId resourceId) {
        try {
            Optional<Resource> res = rm.getResource(resourceId.id());
            if (res.isEmpty()) {
                return new ImageDimensions(120, 72, false);
            }
            try (InputStream in = res.get().open()) {
                byte[] header = in.readNBytes(64);
                ImageDimensions dims = probeHeaderBytes(header);
                if (dims != null) return dims;
            }
        } catch (IOException e) {
            WandsMod.LOGGER.warn("Failed to probe handbook image dimensions for {}", resourceId, e);
        }
        return new ImageDimensions(120, 72, false);
    }

    public static ImageDimensions probeHeaderBytes(byte[] header) {
        WebPDecoder.ImageHeaderInfo info = WebPDecoder.probeHeaderBytes(header);
        return info != null ? new ImageDimensions(info.width, info.height, info.animated) : null;
    }

    public boolean render(GuiGraphicsExtractor gui, RcId resourceId, int x, int y, int drawW, int drawH) {
        CachedImage img = getOrLoad(resourceId);
        if (img == null) {
            return false;
        }
        img.updateFrameIfNeeded();
        HandbookCompat.blitFullScaled(gui, img.renderId, x, y, drawW, drawH, img.width, img.height);
        return true;
    }

    public boolean isAnimated(RcId resourceId) {
        if (resourceId == null) return false;
        CachedImage img = cache.get(resourceId.toString());
        if (img != null) return img.isAnimated();
        ImageDimensions d = dimCache.get(resourceId.toString());
        return d != null && d.animated;
    }

    public boolean isPaused(RcId resourceId) {
        if (resourceId == null) return false;
        CachedImage img = cache.get(resourceId.toString());
        return img != null && img.paused;
    }

    public void togglePause(RcId resourceId) {
        if (resourceId == null) return;
        CachedImage img = cache.get(resourceId.toString());
        if (img != null) {
            img.togglePause();
        }
    }

    private CachedImage getOrLoad(RcId resourceId) {
        if (resourceId == null || resourceId.id() == null) return null;
        String key = resourceId.toString();
        CachedImage existing = cache.get(key);
        if (existing != null) return existing;
        if (Boolean.TRUE.equals(failed.get(key))) return null;

        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getResourceManager() == null) return null;

        String path = resourceId.getPath().toLowerCase(java.util.Locale.ROOT);
        if (path.endsWith(".png")) {
            ImageDimensions dims = probeDimensions(resourceId);
            CachedImage pngImg = new CachedImage(resourceId, dims.width, dims.height, null, null, null);
            cache.put(key, pngImg);
            return pngImg;
        }

        if (path.endsWith(".webp")) {
            try {
                Optional<Resource> res = mc.getResourceManager().getResource(resourceId.id());
                if (res.isEmpty()) {
                    failed.put(key, true);
                    return null;
                }
                byte[] bytes;
                try (InputStream in = res.get().open()) {
                    bytes = in.readAllBytes();
                }
                WebPDecoder.DecodedImage decoded = WebPDecoder.decode(bytes);
                NativeImage nativeImg = new NativeImage(decoded.width, decoded.height, false);
                String dynPath = "handbook_dyn/" + (dynamicCounter++);
                RcId dynId = RcId.fromNamespaceAndPath(WandsMod.MOD_ID, dynPath);
                DynamicHandbookTexture dynTex = null;
                CachedImage entry;
                try {
                    dynTex = new DynamicHandbookTexture("wands_" + dynPath, nativeImg);
                    entry = new CachedImage(dynId, decoded.width, decoded.height, decoded, dynTex, nativeImg);
                    entry.uploadFrame(decoded.frames.get(0).argb);
                    dynTex.register(dynId);
                } catch (RuntimeException failure) {
                    if (dynTex == null) {
                        nativeImg.close();
                    } else {
                        dynTex.close();
                    }
                    throw failure;
                }
                cache.put(key, entry);
                dimCache.put(key, new ImageDimensions(decoded.width, decoded.height, decoded.isAnimated()));
                return entry;
            } catch (Exception e) {
                WandsMod.LOGGER.warn("Failed to decode WebP handbook image {}: {}", resourceId, e.getMessage());
                failed.put(key, true);
                return null;
            }
        }

        failed.put(key, true);
        return null;
    }

    public void disposeAll() {
        for (CachedImage img : cache.values()) {
            if (img.dynamicTexture != null) {
                try {
                    HandbookCompat.releaseDynamicTexture(img.renderId);
                } catch (Exception ignored) {}
                try {
                    img.dynamicTexture.close();
                } catch (Exception ignored) {}
            }
        }
        cache.clear();
        dimCache.clear();
        failed.clear();
    }
}
