package net.execheinz.upgrader.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

public final class WheelRenderer {
   private static final Map<String, WheelRenderer.Baked> SLOTS = new HashMap<>();
   private static final int AA = 4;
   private static WheelRenderer.Sink capture;
   private static final WheelRenderer.HexRuns[] HEX_CACHE = new WheelRenderer.HexRuns[]{new WheelRenderer.HexRuns(), new WheelRenderer.HexRuns()};
   private static int hexSlot;
   private static final int OFFSET = 32768;

   public static void arc(GuiGraphicsExtractor graphics, float cx, float cy, float innerRadius, float outerRadius, float startDeg, float sweepDeg, int argb) {
      arc(graphics, cx, cy, innerRadius, outerRadius, startDeg, sweepDeg, argb, argb);
   }

   public static void arc(
      GuiGraphicsExtractor graphics, float cx, float cy, float innerRadius, float outerRadius, float startDeg, float sweepDeg, int fromArgb, int toArgb
   ) {
      if (!(sweepDeg <= 0.0F)) {
         sweepDeg = Math.min(sweepDeg, 360.0F);
         arcFill(graphics, cx, cy, innerRadius, outerRadius, startDeg, sweepDeg, fromArgb, toArgb, false);
      }
   }

   public static void movingArc(
      GuiGraphicsExtractor graphics, float cx, float cy, float innerRadius, float outerRadius, float startDeg, float sweepDeg, int argb
   ) {
      if (!(sweepDeg <= 0.0F)) {
         sweepDeg = Math.min(sweepDeg, 360.0F);
         arcFill(graphics, cx, cy, innerRadius, outerRadius, startDeg, sweepDeg, argb, argb, true);
      }
   }

   public static void disc(GuiGraphicsExtractor graphics, float cx, float cy, float radius, int argb) {
      arc(graphics, cx, cy, 0.0F, radius, 0.0F, 360.0F, argb);
   }

   public static void tickRing(
      GuiGraphicsExtractor graphics,
      float cx,
      float cy,
      float innerRadius,
      float outerRadius,
      float rotationDeg,
      int count,
      int majorEvery,
      int minorArgb,
      int majorArgb
   ) {
      for (int i = 0; i < count; i++) {
         boolean major = i % majorEvery == 0;
         int color = major ? majorArgb : minorArgb;
         float inner = major ? innerRadius - 1.5F : innerRadius;
         float outer = major ? outerRadius + 1.0F : outerRadius;
         float half = major ? 0.9F : 0.5F;
         double angle = Math.toRadians(rotationDeg + 360.0F * i / count);
         float sin = (float)Math.sin(angle);
         float cos = (float)Math.cos(angle);
         float px = cos * half;
         float py = sin * half;
         quadFill(
            graphics,
            new float[]{cx + sin * outer + px, cx + sin * inner + px, cx + sin * inner - px, cx + sin * outer - px},
            new float[]{cy - cos * outer + py, cy - cos * inner + py, cy - cos * inner - py, cy - cos * outer - py},
            color,
            false
         );
      }
   }

   public static void pointer(GuiGraphicsExtractor graphics, float cx, float cy, float tipRadius, float baseRadius, float angleDeg, float halfWidth, int argb) {
      double angle = Math.toRadians(angleDeg);
      float sin = (float)Math.sin(angle);
      float cos = (float)Math.cos(angle);
      float ux = sin;
      float uy = -cos;
      float tx = cos;
      float ty = sin;
      float baseX = cx + ux * baseRadius;
      float baseY = cy + uy * baseRadius;
      triangle(
         graphics,
         cx + ux * tipRadius,
         cy + uy * tipRadius,
         baseX + tx * halfWidth,
         baseY + ty * halfWidth,
         baseX - tx * halfWidth,
         baseY - ty * halfWidth,
         argb
      );
   }

   public static void triangle(GuiGraphicsExtractor graphics, float x1, float y1, float x2, float y2, float x3, float y3, int argb) {
      triangleFill(graphics, x1, y1, x2, y2, x3, y3, argb, true);
   }

   public static void hexGrid(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, float size, int argb) {
      hexRuns(x1, y1, x2, y2, size, argb).draw(graphics);
   }

   public static void roundedRect(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int radius, int topArgb, int bottomArgb) {
      int height = y2 - y1;
      if (height > 0 && x2 > x1) {
         radius = Math.min(radius, Math.min(height / 2, (x2 - x1) / 2));

         for (int y = y1; y < y2; y++) {
            int fromEdge = Math.min(y - y1, y2 - 1 - y);
            int inset = fromEdge >= radius ? 0 : radius - (int)Math.round(Math.sqrt(radius * radius - (radius - 1 - fromEdge) * (radius - 1 - fromEdge)));
            int color = lerpColor(topArgb, bottomArgb, (float)(y - y1) / Math.max(1, height - 1));
            target(graphics).run(x1 + inset, y, x2 - inset, color);
         }
      }
   }

   public static void roundedRect(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int radius, int argb) {
      roundedRect(graphics, x1, y1, x2, y2, radius, argb, argb);
   }

   public static void card(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int radius, int borderArgb, int topArgb, int bottomArgb) {
      roundedRect(graphics, x1, y1, x2, y2, radius, borderArgb);
      roundedRect(graphics, x1 + 1, y1 + 1, x2 - 1, y2 - 1, Math.max(1, radius - 1), topArgb, bottomArgb);
   }

   public static int chanceColor(float chance) {
      float t = Math.min(1.0F, (float)Math.sqrt(Math.max(0.0F, chance)));
      int r = (int)(232.0F + -156.0F * t);
      int g = (int)(59.0F + 158.0F * t);
      int b = (int)(59.0F + 41.0F * t);
      return 0xFF000000 | r << 16 | g << 8 | b;
   }

   public static int lerpColor(int from, int to, float t) {
      if (from == to) {
         return from;
      }

      t = Math.max(0.0F, Math.min(1.0F, t));
      int a = lerpChannel(from >>> 24, to >>> 24, t);
      int r = lerpChannel(from >> 16 & 0xFF, to >> 16 & 0xFF, t);
      int g = lerpChannel(from >> 8 & 0xFF, to >> 8 & 0xFF, t);
      int b = lerpChannel(from & 0xFF, to & 0xFF, t);
      return a << 24 | r << 16 | g << 8 | b;
   }

   private static int lerpChannel(int from, int to, float t) {
      return (int)(from + (to - from) * t) & 0xFF;
   }

   public static void cached(GuiGraphicsExtractor graphics, String slot, Object key, int x, int y, int width, int height, Runnable painter) {
      if (width > 0 && height > 0) {
         WheelRenderer.Baked baked = SLOTS.get(slot);
         if (baked == null || !baked.key.equals(key) || baked.width != width || baked.height != height) {
            if (baked != null) {
               baked.close();
            }

            baked = bake(slot, key, x, y, width, height, painter);
            SLOTS.put(slot, baked);
         }

         baked.draw(graphics, x, y);
      } else {
         painter.run();
      }
   }

   private static WheelRenderer.Baked bake(String slot, Object key, int originX, int originY, int width, int height, Runnable painter) {
      int[] pixels = new int[width * height];
      WheelRenderer.Sink previous = capture;
      capture = (x1, runY, x2, argbx) -> {
         int row = runY - originY;
         if (row >= 0 && row < height) {
            int from = Math.max(x1 - originX, 0);
            int to = Math.min(x2 - originX, width);

            for (int px = from; px < to; px++) {
               int at = row * width + px;
               pixels[at] = over(argbx, pixels[at]);
            }
         }
      };

      try {
         painter.run();
      } finally {
         capture = previous;
      }

      WheelRenderer.Baked baked;
      try (NativeImage image = new NativeImage(width, height, false)) {
         for (int row = 0; row < height; row++) {
            for (int px = 0; px < width; px++) {
               int argb = pixels[row * width + px];
               image.setPixelABGR(px, row, argb & -16711936 | argb >> 16 & 0xFF | (argb & 0xFF) << 16);
            }
         }

         TextureResources texture = TextureResources.from2dImage(() -> "upgrader/" + slot, image);
         baked = new WheelRenderer.Baked(key, width, height, texture, "baked/" + slot);
         Minecraft.getInstance().getTextureManager().registerProvider(baked.id, new ExternalTextureProvider(texture));
      }

      return baked;
   }

   private static int over(int src, int dst) {
      int sa = src >>> 24;
      if (sa == 0) {
         return dst;
      }

      if (sa == 255) {
         return src;
      }

      int da = dst >>> 24;
      int outA = sa + da * (255 - sa) / 255;
      if (outA == 0) {
         return 0;
      }

      int r = (channel(src, 16) * sa + channel(dst, 16) * da * (255 - sa) / 255) / outA;
      int g = (channel(src, 8) * sa + channel(dst, 8) * da * (255 - sa) / 255) / outA;
      int b = (channel(src, 0) * sa + channel(dst, 0) * da * (255 - sa) / 255) / outA;
      return outA << 24 | r << 16 | g << 8 | b;
   }

   private static int channel(int argb, int shift) {
      return argb >> shift & 0xFF;
   }

   private static void rows(WheelRenderer.Sink sink, int minX, int minY, int maxX, int maxY, WheelRenderer.Sampler sampler) {
      for (int y = minY; y < maxY; y++) {
         int runStart = -1;
         int runColor = 0;

         for (int x = minX; x <= maxX; x++) {
            int color = x < maxX ? sampler.at(x, y) : 0;
            if (color != 0 && runStart < 0) {
               runStart = x;
               runColor = color;
            } else if (runStart >= 0 && color != runColor) {
               sink.run(runStart, y, x, runColor);
               runStart = color != 0 ? x : -1;
               runColor = color;
            }
         }
      }
   }

   private static WheelRenderer.Sink target(GuiGraphicsExtractor graphics) {
      return capture != null ? capture : (x1, y, x2, argb) -> graphics.fill(x1, y, x2, y + 1, argb);
   }

   public static void rect(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int argb) {
      if (capture == null) {
         graphics.fill(x1, y1, x2, y2, argb);
      } else {
         for (int y = y1; y < y2; y++) {
            capture.run(x1, y, x2, argb);
         }
      }
   }

   private static WheelRenderer.Sampler hard(WheelRenderer.Mask mask, WheelRenderer.Shade shade) {
      return (x, y) -> mask.test(x + 0.5F, y + 0.5F) ? shade.at(x + 0.5F, y + 0.5F) : 0;
   }

   private static WheelRenderer.Sampler soft(WheelRenderer.Mask mask, WheelRenderer.Shade shade) {
      return (x, y) -> {
         int hits = 0;

         for (int sy = 0; sy < 4; sy++) {
            float py = y + (sy + 0.5F) / 4.0F;

            for (int sx = 0; sx < 4; sx++) {
               if (mask.test(x + (sx + 0.5F) / 4.0F, py)) {
                  hits++;
               }
            }
         }

         if (hits == 0) {
            return 0;
         }

         int argb = shade.at(x + 0.5F, y + 0.5F);
         int alpha = (argb >>> 24) * hits / 16;
         return alpha == 0 ? 0 : alpha << 24 | argb & 16777215;
      };
   }

   private static float bearing(float dx, float dy) {
      float deg = (float)Math.toDegrees(Math.atan2(dx, -dy));
      return deg < 0.0F ? deg + 360.0F : deg;
   }

   private static void arcFill(
      GuiGraphicsExtractor graphics,
      float cx,
      float cy,
      float innerRadius,
      float outerRadius,
      float startDeg,
      float sweepDeg,
      int fromArgb,
      int toArgb,
      boolean smooth
   ) {
      float inner2 = innerRadius * innerRadius;
      float outer2 = outerRadius * outerRadius;
      boolean full = sweepDeg >= 360.0F;
      float sweep = sweepDeg;
      float wrapped = startDeg % 360.0F;
      float start = wrapped < 0.0F ? wrapped + 360.0F : wrapped;
      WheelRenderer.Mask mask = (px, py) -> {
         float dx = px - cx;
         float dy = py - cy;
         float d2 = dx * dx + dy * dy;
         if (d2 < inner2 || d2 > outer2) {
            return false;
         }

         if (full) {
            return true;
         }

         float delta = bearing(dx, dy) - start;
         if (delta < 0.0F) {
            delta += 360.0F;
         }

         return delta <= sweep;
      };
      WheelRenderer.Shade shade = (px, py) -> {
         if (fromArgb == toArgb) {
            return fromArgb;
         }

         float delta = bearing(px - cx, py - cy) - start;
         if (delta < 0.0F) {
            delta += 360.0F;
         }

         return lerpColor(fromArgb, toArgb, sweep <= 0.0F ? 0.0F : delta / sweep);
      };
      float[] box = full
         ? new float[]{cx - outerRadius, cy - outerRadius, cx + outerRadius, cy + outerRadius}
         : sectorBounds(cx, cy, innerRadius, outerRadius, start, sweep);
      rows(
         target(graphics),
         Math.round(box[0]) - 1,
         Math.round(box[1]) - 1,
         Math.round(box[2]) + 1,
         Math.round(box[3]) + 1,
         smooth ? soft(mask, shade) : hard(mask, shade)
      );
   }

   private static float[] sectorBounds(float cx, float cy, float innerRadius, float outerRadius, float startDeg, float sweepDeg) {
      float minX = Float.MAX_VALUE;
      float minY = Float.MAX_VALUE;
      float maxX = -Float.MAX_VALUE;
      float maxY = -Float.MAX_VALUE;

      for (int edge = 0; edge < 2; edge++) {
         double angle = Math.toRadians(startDeg + (edge == 0 ? 0.0F : sweepDeg));
         float sin = (float)Math.sin(angle);
         float cos = (float)Math.cos(angle);

         for (int ring = 0; ring < 2; ring++) {
            float radius = ring == 0 ? innerRadius : outerRadius;
            float x = cx + sin * radius;
            float y = cy - cos * radius;
            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
            minY = Math.min(minY, y);
            maxY = Math.max(maxY, y);
         }
      }

      for (int quarter = 0; quarter < 4; quarter++) {
         float deg = quarter * 90.0F;
         float delta = deg - startDeg;
         if (delta < 0.0F) {
            delta += 360.0F;
         }

         if (!(delta > sweepDeg)) {
            double angle = Math.toRadians(deg);
            float x = cx + (float)Math.sin(angle) * outerRadius;
            float y = cy - (float)Math.cos(angle) * outerRadius;
            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
            minY = Math.min(minY, y);
            maxY = Math.max(maxY, y);
         }
      }

      return new float[]{minX, minY, maxX, maxY};
   }

   private static void quadRuns(WheelRenderer.Sink sink, float[] xs, float[] ys, int argb, boolean smooth) {
      float minX = Math.min(Math.min(xs[0], xs[1]), Math.min(xs[2], xs[3]));
      float maxX = Math.max(Math.max(xs[0], xs[1]), Math.max(xs[2], xs[3]));
      float minY = Math.min(Math.min(ys[0], ys[1]), Math.min(ys[2], ys[3]));
      float maxY = Math.max(Math.max(ys[0], ys[1]), Math.max(ys[2], ys[3]));
      WheelRenderer.Mask mask = (px, py) -> {
         boolean neg = false;
         boolean pos = false;

         for (int i = 0; i < 4; i++) {
            int j = i + 1 & 3;
            float cross = (xs[j] - xs[i]) * (py - ys[i]) - (ys[j] - ys[i]) * (px - xs[i]);
            if (cross < -1.0E-4F) {
               neg = true;
            }

            if (cross > 1.0E-4F) {
               pos = true;
            }

            if (neg && pos) {
               return false;
            }
         }

         return true;
      };
      WheelRenderer.Shade shade = (px, py) -> argb;
      rows(
         sink, (int)Math.floor(minX), (int)Math.floor(minY), (int)Math.ceil(maxX) + 1, (int)Math.ceil(maxY) + 1, smooth ? soft(mask, shade) : hard(mask, shade)
      );
   }

   private static void quadFill(GuiGraphicsExtractor graphics, float[] xs, float[] ys, int argb, boolean smooth) {
      quadRuns(target(graphics), xs, ys, argb, smooth);
   }

   private static void triangleFill(GuiGraphicsExtractor graphics, float x1, float y1, float x2, float y2, float x3, float y3, int argb, boolean smooth) {
      quadFill(graphics, new float[]{x1, x2, x3, x3}, new float[]{y1, y2, y3, y3}, argb, smooth);
   }

   private static void segmentRuns(WheelRenderer.Sink sink, float x1, float y1, float x2, float y2, float halfWidth, int argb) {
      float dx = x2 - x1;
      float dy = y2 - y1;
      float length = (float)Math.sqrt(dx * dx + dy * dy);
      if (!(length < 1.0E-4F)) {
         float nx = -dy / length * halfWidth;
         float ny = dx / length * halfWidth;
         quadRuns(sink, new float[]{x1 + nx, x2 + nx, x2 - nx, x1 - nx}, new float[]{y1 + ny, y2 + ny, y2 - ny, y1 - ny}, argb, false);
      }
   }

   private static WheelRenderer.HexRuns hexRuns(int x1, int y1, int x2, int y2, float size, int argb) {
      for (WheelRenderer.HexRuns cached : HEX_CACHE) {
         if (cached.holds(x1, y1, x2, y2, size, argb)) {
            return cached;
         }
      }

      WheelRenderer.HexRuns target = HEX_CACHE[hexSlot];
      hexSlot = (hexSlot + 1) % HEX_CACHE.length;
      target.x1 = x1;
      target.y1 = y1;
      target.x2 = x2;
      target.y2 = y2;
      target.size = size;
      target.argb = argb;
      target.runs = merge(collectHex(x1, y1, x2, y2, size, argb));
      return target;
   }

   private static long[] collectHex(int x1, int y1, int x2, int y2, float size, int argb) {
      long[][] packed = new long[][]{new long[4096]};
      int[] count = new int[]{0};
      WheelRenderer.Sink sink = (runX1, y, runX2, colour) -> {
         int from = Math.max(runX1, x1);
         int to = Math.min(runX2, x2);
         if (from < to && y >= y1 && y < y2) {
            if (count[0] == packed[0].length) {
               packed[0] = Arrays.copyOf(packed[0], count[0] * 2);
            }

            packed[0][count[0]++] = (long)(y + 32768) << 40 | (long)(from + 32768) << 20 | to + 32768;
         }
      };
      float stepX = size * 1.5F;
      float stepY = (float)(Math.sqrt(3.0) * size);
      int cols = (int)Math.ceil((x2 - x1) / stepX) + 2;
      int rows = (int)Math.ceil((y2 - y1) / stepY) + 2;

      for (int col = -1; col < cols; col++) {
         for (int row = -1; row < rows; row++) {
            float cx = x1 + col * stepX;
            float cy = y1 + row * stepY + (col % 2 == 0 ? 0.0F : stepY * 0.5F);

            for (int edge = 0; edge < 6; edge++) {
               double a1 = Math.toRadians(60.0 * edge);
               double a2 = Math.toRadians(60.0 * (edge + 1));
               segmentRuns(
                  sink,
                  cx + (float)Math.cos(a1) * size,
                  cy + (float)Math.sin(a1) * size,
                  cx + (float)Math.cos(a2) * size,
                  cy + (float)Math.sin(a2) * size,
                  0.5F,
                  argb
               );
            }
         }
      }

      long[] all = Arrays.copyOf(packed[0], count[0]);
      Arrays.sort(all);
      return all;
   }

   private static int[] merge(long[] sorted) {
      int[] out = new int[sorted.length * 3];
      int count = 0;

      for (long entry : sorted) {
         int y = (int)(entry >>> 40) - 32768;
         int from = (int)(entry >>> 20 & 1048575L) - 32768;
         int to = (int)(entry & 1048575L) - 32768;
         if (count > 0 && out[count - 2] == y && from <= out[count - 1]) {
            out[count - 1] = Math.max(out[count - 1], to);
         } else {
            out[count++] = from;
            out[count++] = y;
            out[count++] = to;
         }
      }

      return Arrays.copyOf(out, count);
   }

   private WheelRenderer() {
   }

   private static final class Baked {
      private final Object key;
      private final int width;
      private final int height;
      private final Identifier id;
      private final TextureResources texture;

      Baked(Object key, int width, int height, TextureResources texture, String path) {
         this.key = key;
         this.width = width;
         this.height = height;
         this.id = Identifier.fromNamespaceAndPath("upgrader", path);
         this.texture = texture;
      }

      void draw(GuiGraphicsExtractor graphics, int x, int y) {
         graphics.blit(GuiPipeline.TEXTURED, this.id, x, y, 0.0F, 0.0F, this.width, this.height, this.width, this.height);
      }

      void close() {
         Minecraft.getInstance().getTextureManager().release(this.id);
         this.texture.close();
      }
   }

   private static final class HexRuns {
      private int x1;
      private int y1;
      private int x2;
      private int y2;
      private int argb;
      private float size;
      private int[] runs = new int[0];

      boolean holds(int x1, int y1, int x2, int y2, float size, int argb) {
         return this.runs.length > 0 && this.x1 == x1 && this.y1 == y1 && this.x2 == x2 && this.y2 == y2 && this.size == size && this.argb == argb;
      }

      void draw(GuiGraphicsExtractor graphics) {
         for (int i = 0; i < this.runs.length; i += 3) {
            WheelRenderer.target(graphics).run(this.runs[i], this.runs[i + 1], this.runs[i + 2], this.argb);
         }
      }
   }

   private interface Mask {
      boolean test(float var1, float var2);
   }

   private interface Sampler {
      int at(int var1, int var2);
   }

   private interface Shade {
      int at(float var1, float var2);
   }

   private interface Sink {
      void run(int var1, int var2, int var3, int var4);
   }
}
