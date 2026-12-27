package dev.tobiazsh.imguib3d.client.texture;

import java.nio.ByteBuffer;

class TextureUtil {

    /**
     * Downscales an image to the desired width/height.<br>
     * Pixels must be in the format 0xRRGGBBAA (aka. RGBA).
     *
     * @param src Source buffer of the image.
     * @param srcW Source width of the image.
     * @param srcH Source height of the image.
     * @param dstW Destination width of the new image.
     * @param dstH Destination height of the new image.
     *
     * @return A newly allocated direct buffer using {@link ByteBuffer#allocateDirect(int)} containing
     * the destination image. The byte buffer is already flipped.
     */
    public static ByteBuffer downscale(
            ByteBuffer src, int srcW, int srcH,
            int dstW, int dstH
    ) {
        // HOW THE ALGORITHM WORKS:
        //
        // First, the scale of the destination image is calculated, relative to the
        // width and height of the source image. For example, a 5x5 image downscaled
        // to a 3x3 image has the scale 5/3, meaning the source image is 1.6666(periodically)
        // as larger as the destination image. Visually, a 3x3 grid is squeezed inside a 5x5
        // grid.
        //
        // Each destination pixel represents a rectangular area of the source image.
        // Since the dimensions may not divide evenly, the boundaries of these areas
        // can fall between source pixels.
        //
        // srcTop, srcBottom, srcLeft and srcRight describe the boundaries of the
        // source area represented by the current destination pixel.
        //
        // For each source pixel that overlaps this area, the horizontal and vertical
        // overlap are calculated. Multiplying both values gives the area contributed
        // by that source pixel, which is used as its weight.
        //
        // The total weight is the sum of the contributions of all source pixels
        // belonging to the current destination pixel. These weights are used to
        // calculate the weighted average color.

        src = src.duplicate(); // always BIG_ENDIAN

        if (dstW > srcW || dstH > srcH) {
            throw new IllegalArgumentException("Destination width is bigger than source width in downscale method!");
        }

        ByteBuffer dst = ByteBuffer.allocateDirect(
                Math.multiplyExact(Math.multiplyExact(dstW, dstH), Integer.BYTES)
        ).order(src.order());

        double scaleX = (double) srcW / dstW;
        double scaleY = (double) srcH / dstH;

        int srcPos = src.position();

        for (int dstY = 0; dstY < dstH; ++dstY) {
            double srcTop = (double) dstY * scaleY;
            double srcBottom = (double) (dstY + 1) * scaleY;

            for (int dstX = 0; dstX < dstW; ++dstX) {
                double srcLeft = (double) dstX * scaleX;
                double srcRight = (double) (dstX + 1) * scaleX;

                int averageColor = 0;
                double totalWeight = 0;

                // Math.min() = guard against rounding past the image edge
                for (int srcY = (int) srcTop; srcY < Math.min(srcH, Math.ceil(srcBottom)); ++srcY) {
                    double weightW = Math.min(srcBottom, srcY + 1) - Math.max(srcTop, srcY);

                    for (int srcX = (int) srcLeft; srcX < Math.min(srcW, Math.ceil(srcRight)); ++srcX) {
                        double weightH = Math.min(srcRight, srcX + 1) - Math.max(srcLeft, srcX);

                        double pixelWeight = weightH * weightW;

                        int pixelColor = src.getInt(
                                srcPos + (srcY * srcW + srcX) * Integer.BYTES
                        );

                        double newTotalWeight = totalWeight + pixelWeight;

                        averageColor = totalWeight == 0
                                ? pixelColor
                                : averageColor(averageColor, pixelColor, pixelWeight / newTotalWeight);

                        totalWeight = newTotalWeight;
                    }
                }

                dst.putInt(averageColor);
            }
        }

        return dst.flip();
    }

    /**
     * Halves the input image using bilinear downscaling. For example, if a 512x512 image is input,
     * a 256x256 will come out.
     *
     * @param src The source image as a ByteBuffer. Endianness doesn't matter, it is converted to BIG_ENDIAN anyway.
     *            Pixels must be formatted as RGBA (0xRRGGBBAA).
     * @param srcW The source width of the image.
     * @param srcH The source height of the image.
     *
     * @return A directly allocated ByteBuffer containing the image data.
     */
    public static ByteBuffer halve(
            ByteBuffer src, int srcW, int srcH
    ) {
        return downscale(src, srcW, srcH, Math.max(1, (int)(srcW * 0.5)), Math.max(1, (int)(srcH * 0.5)));
    }

    /**
     * Averages two colors of format RGBA (signed int) using a weight.
     *
     * @param a The first color.
     * @param b The second color.
     * @param weight The contribution of color b, in the range [0, 1].
     *               0.5 means "equal parts of both".
     *
     * @return The weighted average color.
     */
    public static int averageColor(int a, int b, double weight) {
        // COLOR:
        // 0xRRGGBBAA

        if (weight < 0.0 || weight > 1.0) {
            throw new IllegalArgumentException("Weight must be between 0 and 1 when averaging colors!");
        }

        int ra = a >>> 24;
        int ga = (a >>> 16) & 0xFF;
        int ba = (a >>> 8) & 0xFF;
        int aa = a & 0xFF;

        int rb = b >>> 24;
        int gb = (b >>> 16) & 0xFF;
        int bb = (b >>> 8) & 0xFF;
        int ab = b & 0xFF;

        // Alpha weighs less
        double alphaA = aa * (1.0 - weight);
        double alphaB = ab * weight;
        double colorWeight = alphaA + alphaB == 0 ? 0 : alphaB / (alphaA + alphaB);

        // "ro" = "red out"... had to do this because simply "r" would work for r and g but not for
        // a and b since they're already taken. A bit ugly, but functional... sorry!

        int ro = (int) Math.round(ra * (1.0 - colorWeight) + rb * colorWeight);
        int go = (int) Math.round(ga * (1.0 - colorWeight) + gb * colorWeight);
        int bo = (int) Math.round(ba * (1.0 - colorWeight) + bb * colorWeight);
        int ao = (int) Math.round(aa * (1.0 - weight) + ab * weight);

        return (ro << 24) | (go << 16) | (bo << 8) | ao;
    }
}
