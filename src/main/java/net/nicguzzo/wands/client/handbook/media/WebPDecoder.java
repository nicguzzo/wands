package net.nicguzzo.wands.client.handbook.media;

import com.twelvemonkeys.imageio.plugins.webp.WebPImageReaderSpi;

import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Pure-Java static and animated WebP decoder.
 * Uses directly-instantiated TwelveMonkeys WebPImageReader (bypassing ImageIO SPI
 * so shading/relocation works cleanly across Fabric, Forge, and NeoForge) paired with
 * a lightweight RIFF VP8X/ANIM/ANMF parser and ARGB software compositor (no Graphics2D/Toolkit).
 */
public final class WebPDecoder {

    private static final int VP8X_FLAG_ALPHA = 0x10;
    private static final int VP8X_FLAG_ANIM = 0x02;
    private static final int DEFAULT_MIN_FRAME_MS = 100;
    private static final int MIN_VALID_DURATION_MS = 16;

    private static final WebPImageReaderSpi READER_SPI = new WebPImageReaderSpi();

    private WebPDecoder() {}

    public static final class Frame {
        public final int[] argb;
        public final int durationMs;

        public Frame(int[] argb, int durationMs) {
            this.argb = argb;
            this.durationMs = durationMs;
        }
    }

    public static final class DecodedImage {
        public final int width;
        public final int height;
        public final List<Frame> frames;
        public final int totalDurationMs;

        public DecodedImage(int width, int height, List<Frame> frames) {
            this.width = width;
            this.height = height;
            this.frames = Collections.unmodifiableList(frames);
            int total = 0;
            for (Frame f : frames) {
                total += Math.max(1, f.durationMs);
            }
            this.totalDurationMs = total;
        }

        public boolean isAnimated() {
            return frames.size() > 1;
        }
    }

    private static final class AnmfChunk {
        final int x;
        final int y;
        final int width;
        final int height;
        final int durationMs;
        final boolean disposeToBg;
        final boolean noBlend;
        final byte[] subChunks;

        AnmfChunk(int x, int y, int width, int height, int durationMs,
                  boolean disposeToBg, boolean noBlend, byte[] subChunks) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.durationMs = durationMs;
            this.disposeToBg = disposeToBg;
            this.noBlend = noBlend;
            this.subChunks = subChunks;
        }
    }

    public static final class ImageHeaderInfo {
        public final int width;
        public final int height;
        public final boolean animated;

        public ImageHeaderInfo(int width, int height, boolean animated) {
            this.width = width;
            this.height = height;
            this.animated = animated;
        }
    }

    /**
     * Pure-Java header dimension probe for PNG (IHDR) and WebP (VP8X/VP8/VP8L).
     */
    public static ImageHeaderInfo probeHeaderBytes(byte[] header) {
        if (header == null || header.length < 24) return null;

        if ((header[0] & 0xFF) == 0x89 && header[1] == 'P' && header[2] == 'N' && header[3] == 'G') {
            int w = ((header[16] & 0xFF) << 24) | ((header[17] & 0xFF) << 16)
                    | ((header[18] & 0xFF) << 8) | (header[19] & 0xFF);
            int h = ((header[20] & 0xFF) << 24) | ((header[21] & 0xFF) << 16)
                    | ((header[22] & 0xFF) << 8) | (header[23] & 0xFF);
            if (w > 0 && h > 0) return new ImageHeaderInfo(w, h, false);
        }

        if (header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P') {
            if (header.length >= 30 && header[12] == 'V' && header[13] == 'P' && header[14] == '8') {
                char kind = (char) header[15];
                if (kind == 'X') {
                    boolean anim = (header[20] & 0x02) != 0;
                    int w = ((header[24] & 0xFF) | ((header[25] & 0xFF) << 8) | ((header[26] & 0xFF) << 16)) + 1;
                    int h = ((header[27] & 0xFF) | ((header[28] & 0xFF) << 8) | ((header[29] & 0xFF) << 16)) + 1;
                    if (w > 0 && h > 0) return new ImageHeaderInfo(w, h, anim);
                } else if (kind == ' ' && header.length >= 30) {
                    int w = ((header[26] & 0xFF) | ((header[27] & 0xFF) << 8)) & 0x3FFF;
                    int h = ((header[28] & 0xFF) | ((header[29] & 0xFF) << 8)) & 0x3FFF;
                    if (w > 0 && h > 0) return new ImageHeaderInfo(w, h, false);
                } else if (kind == 'L' && header.length >= 25) {
                    int bits = (header[21] & 0xFF) | ((header[22] & 0xFF) << 8)
                            | ((header[23] & 0xFF) << 16) | ((header[24] & 0xFF) << 24);
                    int w = (bits & 0x3FFF) + 1;
                    int h = ((bits >>> 14) & 0x3FFF) + 1;
                    if (w > 0 && h > 0) return new ImageHeaderInfo(w, h, false);
                }
            }
        }
        return null;
    }

    public static DecodedImage decode(byte[] data) throws IOException {
        if (data == null || data.length < 12) {
            throw new IOException("WebP data too short");
        }
        if (!matchFourCC(data, 0, "RIFF") || !matchFourCC(data, 8, "WEBP")) {
            throw new IOException("Not a valid RIFF/WEBP stream");
        }

        int canvasW = -1;
        int canvasH = -1;
        boolean hasAnimFlag = false;
        int bgArgb = 0x00000000;
        List<AnmfChunk> anmfChunks = new ArrayList<>();

        int pos = 12;
        while (pos + 8 <= data.length) {
            String fourCC = new String(data, pos, 4, StandardCharsets.US_ASCII);
            int chunkSize = readUint32LE(data, pos + 4);
            if (chunkSize < 0 || pos + 8L + chunkSize > data.length) {
                break;
            }
            int payloadStart = pos + 8;

            if ("VP8X".equals(fourCC) && chunkSize >= 10) {
                int flags = data[payloadStart] & 0xFF;
                hasAnimFlag = (flags & VP8X_FLAG_ANIM) != 0;
                canvasW = readUint24LE(data, payloadStart + 4) + 1;
                canvasH = readUint24LE(data, payloadStart + 7) + 1;
            } else if ("ANIM".equals(fourCC) && chunkSize >= 6) {
                int b = data[payloadStart] & 0xFF;
                int g = data[payloadStart + 1] & 0xFF;
                int r = data[payloadStart + 2] & 0xFF;
                int a = data[payloadStart + 3] & 0xFF;
                bgArgb = (a << 24) | (r << 16) | (g << 8) | b;
            } else if ("ANMF".equals(fourCC) && chunkSize > 16) {
                int fx = readUint24LE(data, payloadStart) * 2;
                int fy = readUint24LE(data, payloadStart + 3) * 2;
                int fw = readUint24LE(data, payloadStart + 6) + 1;
                int fh = readUint24LE(data, payloadStart + 9) + 1;
                int dur = readUint24LE(data, payloadStart + 12);
                if (dur < MIN_VALID_DURATION_MS) {
                    dur = DEFAULT_MIN_FRAME_MS;
                }
                int flags = data[payloadStart + 15] & 0xFF;
                boolean disposeToBg = (flags & 0x01) != 0;
                boolean noBlend = (flags & 0x02) != 0;
                byte[] subChunks = Arrays.copyOfRange(data, payloadStart + 16, payloadStart + chunkSize);
                anmfChunks.add(new AnmfChunk(fx, fy, fw, fh, dur, disposeToBg, noBlend, subChunks));
            }

            int paddedSize = (chunkSize & 1) == 1 ? chunkSize + 1 : chunkSize;
            pos = payloadStart + paddedSize;
        }

        if (!hasAnimFlag || anmfChunks.isEmpty()) {
            BufferedImage img = decodeSingleWebP(data);
            int w = img.getWidth();
            int h = img.getHeight();
            int[] pixels = new int[w * h];
            img.getRGB(0, 0, w, h, pixels, 0, w);
            return new DecodedImage(w, h, Collections.singletonList(new Frame(pixels, 0)));
        }

        if (canvasW <= 0 || canvasH <= 0) {
            throw new IOException("Animated WebP missing valid VP8X canvas dimensions");
        }

        int[] canvas = new int[canvasW * canvasH];
        Arrays.fill(canvas, bgArgb);
        List<Frame> frames = new ArrayList<>(anmfChunks.size());

        AnmfChunk prevChunk = null;
        for (AnmfChunk chunk : anmfChunks) {
            if (prevChunk != null && prevChunk.disposeToBg) {
                clearRect(canvas, canvasW, canvasH, prevChunk.x, prevChunk.y, prevChunk.width, prevChunk.height, bgArgb);
            }

            byte[] wrapped = wrapSingleFrameWebP(chunk.width, chunk.height, chunk.subChunks);
            BufferedImage frameImg = decodeSingleWebP(wrapped);
            int fw = frameImg.getWidth();
            int fh = frameImg.getHeight();
            int[] framePixels = new int[fw * fh];
            frameImg.getRGB(0, 0, fw, fh, framePixels, 0, fw);

            compositeFrame(canvas, canvasW, canvasH, framePixels, fw, fh, chunk.x, chunk.y, chunk.noBlend);
            frames.add(new Frame(Arrays.copyOf(canvas, canvas.length), chunk.durationMs));
            prevChunk = chunk;
        }

        return new DecodedImage(canvasW, canvasH, frames);
    }

    private static BufferedImage decodeSingleWebP(byte[] webpBytes) throws IOException {
        ImageReader reader = READER_SPI.createReaderInstance();
        try (ImageInputStream iis = new MemoryCacheImageInputStream(new ByteArrayInputStream(webpBytes))) {
            reader.setInput(iis, true, true);
            BufferedImage img = reader.read(0);
            if (img == null) {
                throw new IOException("WebPImageReader returned null image");
            }
            return img;
        } finally {
            reader.dispose();
        }
    }

    /**
     * Wraps ANMF frame payload sub-chunks (VP8, VP8L, or ALPH+VP8) in a valid single-frame RIFF WEBP container.
     */
    private static byte[] wrapSingleFrameWebP(int frameW, int frameH, byte[] subChunks) throws IOException {
        boolean hasAlph = false;
        boolean hasLossless = false;
        int pos = 0;
        while (pos + 8 <= subChunks.length) {
            String cc = new String(subChunks, pos, 4, StandardCharsets.US_ASCII);
            int sz = readUint32LE(subChunks, pos + 4);
            if ("ALPH".equals(cc)) {
                hasAlph = true;
            } else if ("VP8L".equals(cc)) {
                hasLossless = true;
            }
            if (sz < 0) break;
            int padded = (sz & 1) == 1 ? sz + 1 : sz;
            pos += 8 + padded;
        }

        // Ensure subChunks payload is padded to even length if needed
        boolean needsPad = (subChunks.length & 1) == 1;
        int bodyLen = subChunks.length + (needsPad ? 1 : 0);

        ByteArrayOutputStream out = new ByteArrayOutputStream(32 + bodyLen);
        boolean needVp8x = hasAlph;
        int riffPayloadSize = 4 + (needVp8x ? 18 : 0) + bodyLen;

        out.write('R'); out.write('I'); out.write('F'); out.write('F');
        writeUint32LE(out, riffPayloadSize);
        out.write('W'); out.write('E'); out.write('B'); out.write('P');

        if (needVp8x) {
            out.write('V'); out.write('P'); out.write('8'); out.write('X');
            writeUint32LE(out, 10);
            out.write(VP8X_FLAG_ALPHA);
            out.write(0); out.write(0); out.write(0);
            writeUint24LE(out, Math.max(0, frameW - 1));
            writeUint24LE(out, Math.max(0, frameH - 1));
        }

        out.write(subChunks);
        if (needsPad) {
            out.write(0);
        }
        return out.toByteArray();
    }

    private static void clearRect(int[] canvas, int canvasW, int canvasH,
                                  int rx, int ry, int rw, int rh, int bgArgb) {
        int x0 = Math.max(0, rx);
        int y0 = Math.max(0, ry);
        int x1 = Math.min(canvasW, rx + rw);
        int y1 = Math.min(canvasH, ry + rh);
        for (int y = y0; y < y1; y++) {
            Arrays.fill(canvas, y * canvasW + x0, y * canvasW + x1, bgArgb);
        }
    }

    private static void compositeFrame(int[] canvas, int canvasW, int canvasH,
                                       int[] framePixels, int fw, int fh,
                                       int offsetX, int offsetY, boolean noBlend) {
        int startX = Math.max(0, -offsetX);
        int startY = Math.max(0, -offsetY);
        int endX = Math.min(fw, canvasW - offsetX);
        int endY = Math.min(fh, canvasH - offsetY);

        for (int y = startY; y < endY; y++) {
            int dstRow = (offsetY + y) * canvasW;
            int srcRow = y * fw;
            for (int x = startX; x < endX; x++) {
                int src = framePixels[srcRow + x];
                int dstIdx = dstRow + offsetX + x;
                if (noBlend) {
                    canvas[dstIdx] = src;
                } else {
                    canvas[dstIdx] = blendOver(src, canvas[dstIdx]);
                }
            }
        }
    }

    private static int blendOver(int src, int dst) {
        int sa = (src >>> 24) & 0xFF;
        if (sa == 255) return src;
        if (sa == 0) return dst;

        int da = (dst >>> 24) & 0xFF;
        int invSa = 255 - sa;
        int outA = sa + ((da * invSa + 127) / 255);
        if (outA == 0) return 0;

        int sr = (src >>> 16) & 0xFF;
        int sg = (src >>> 8) & 0xFF;
        int sb = src & 0xFF;

        int dr = (dst >>> 16) & 0xFF;
        int dg = (dst >>> 8) & 0xFF;
        int db = dst & 0xFF;

        int daInvSa = (da * invSa + 127) / 255;
        int outR = (sr * sa + dr * daInvSa + outA / 2) / outA;
        int outG = (sg * sa + dg * daInvSa + outA / 2) / outA;
        int outB = (sb * sa + db * daInvSa + outA / 2) / outA;

        return (clampByte(outA) << 24)
                | (clampByte(outR) << 16)
                | (clampByte(outG) << 8)
                | clampByte(outB);
    }

    private static int clampByte(int v) {
        return v < 0 ? 0 : Math.min(255, v);
    }

    private static boolean matchFourCC(byte[] data, int off, String cc) {
        return data[off] == cc.charAt(0)
                && data[off + 1] == cc.charAt(1)
                && data[off + 2] == cc.charAt(2)
                && data[off + 3] == cc.charAt(3);
    }

    private static int readUint24LE(byte[] data, int off) {
        return (data[off] & 0xFF)
                | ((data[off + 1] & 0xFF) << 8)
                | ((data[off + 2] & 0xFF) << 16);
    }

    private static int readUint32LE(byte[] data, int off) {
        return (data[off] & 0xFF)
                | ((data[off + 1] & 0xFF) << 8)
                | ((data[off + 2] & 0xFF) << 16)
                | ((data[off + 3] & 0xFF) << 24);
    }

    private static void writeUint24LE(ByteArrayOutputStream out, int val) {
        out.write(val & 0xFF);
        out.write((val >>> 8) & 0xFF);
        out.write((val >>> 16) & 0xFF);
    }

    private static void writeUint32LE(ByteArrayOutputStream out, int val) {
        out.write(val & 0xFF);
        out.write((val >>> 8) & 0xFF);
        out.write((val >>> 16) & 0xFF);
        out.write((val >>> 24) & 0xFF);
    }
}
