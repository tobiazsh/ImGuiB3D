package dev.tobiazsh.imguib3d.client.texture;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Objects;

public class TextureUtilTests {

    @Test
    public void testColorAveraging() {
        int halfTransparentBlue = 0x0000FF80;
        int halfTransparentRed  = 0xFF000080;

        int expected = 0x80008080;
        int result = TextureUtil.averageColor(halfTransparentBlue, halfTransparentRed, 0.5);

        Assertions.assertEquals(expected, result);
    }

    @Test
    public void testDownscale() {
        BufferedImage image;
        try (InputStream is = Objects.requireNonNull(getClass().getResourceAsStream("/tearing_ocean_sunset.png"))) {
            image = ImageIO.read(is);
        } catch (IOException e) {
            throw new RuntimeException("Failed to run downscale test. Could not non-downscaled load image.", e);
        }
        int widthIn = image.getWidth(); // Pixels
        int heightIn = image.getHeight(); // Pixels

        byte[] rgbaIn = new byte[widthIn * heightIn * 4];

        int i = 0;
        for (int y = 0; y < heightIn; y++) {
            for (int x = 0; x < widthIn; x++) {
                int argb = image.getRGB(x, y);
                rgbaIn[i++] = (byte) (argb >> 16); // R
                rgbaIn[i++] = (byte) (argb >> 8);  // G
                rgbaIn[i++] = (byte) argb;         // B
                rgbaIn[i++] = (byte) (argb >> 24); // A
            }
        }

        BufferedImage expectedImage;
        try (InputStream is = Objects.requireNonNull(getClass().getResourceAsStream("/tearing_ocean_sunset_downscaled.png"))) {
            expectedImage = ImageIO.read(is);
        } catch (IOException e) {
            throw new RuntimeException("Failed to run downscale test. Could not downscaled load image.", e);
        }
        int widthOut = expectedImage.getWidth();
        int heightOut = expectedImage.getHeight();

        byte[] rgbaOut = new byte[widthOut * heightOut * 4];

        int j = 0;
        for (int y = 0; y < heightOut; y++) {
            for (int x = 0; x < widthOut; x++) {
                int argb = expectedImage.getRGB(x, y);
                rgbaOut[j++] = (byte) (argb >> 16); // R
                rgbaOut[j++] = (byte) (argb >> 8);  // G
                rgbaOut[j++] = (byte) argb;         // B
                rgbaOut[j++] = (byte) (argb >> 24); // A
            }
        }

        ByteBuffer downscaled = TextureUtil.downscale(
                ByteBuffer.wrap(rgbaIn),
                widthIn, heightIn,
                widthOut, heightOut
        );

        ByteBuffer result = downscaled.duplicate();
        byte[] output = new byte[result.remaining()];
        result.get(output);

        Assertions.assertEquals(Arrays.toString(rgbaOut), Arrays.toString(output));
    }

    @Test
    public void testHalve() {
        BufferedImage image;
        try (InputStream is = Objects.requireNonNull(getClass().getResourceAsStream("/tearing_ocean_sunset.png"))) {
            image = ImageIO.read(is);
        } catch (IOException e) {
            throw new RuntimeException("Failed to run downscale test. Could not non-downscaled load image.", e);
        }
        int widthIn = image.getWidth(); // Pixels
        int heightIn = image.getHeight(); // Pixels

        byte[] rgbaIn = new byte[widthIn * heightIn * 4];

        int i = 0;
        for (int y = 0; y < heightIn; y++) {
            for (int x = 0; x < widthIn; x++) {
                int argb = image.getRGB(x, y);
                rgbaIn[i++] = (byte) (argb >> 16); // R
                rgbaIn[i++] = (byte) (argb >> 8);  // G
                rgbaIn[i++] = (byte) argb;         // B
                rgbaIn[i++] = (byte) (argb >> 24); // A
            }
        }

        BufferedImage expectedImage;
        try (InputStream is = Objects.requireNonNull(getClass().getResourceAsStream("/tearing_ocean_sunset_downscaled.png"))) {
            expectedImage = ImageIO.read(is);
        } catch (IOException e) {
            throw new RuntimeException("Failed to run downscale test. Could not downscaled load image.", e);
        }
        int widthOut = expectedImage.getWidth();
        int heightOut = expectedImage.getHeight();

        byte[] rgbaOut = new byte[widthOut * heightOut * 4];

        int j = 0;
        for (int y = 0; y < heightOut; y++) {
            for (int x = 0; x < widthOut; x++) {
                int argb = expectedImage.getRGB(x, y);
                rgbaOut[j++] = (byte) (argb >> 16); // R
                rgbaOut[j++] = (byte) (argb >> 8);  // G
                rgbaOut[j++] = (byte) argb;         // B
                rgbaOut[j++] = (byte) (argb >> 24); // A
            }
        }

        ByteBuffer downscaled = TextureUtil.halve(
                ByteBuffer.wrap(rgbaIn),
                widthIn, heightIn
        );

        ByteBuffer result = downscaled.duplicate();
        byte[] output = new byte[result.remaining()];
        result.get(output);

        Assertions.assertEquals(Arrays.toString(rgbaOut), Arrays.toString(output));
    }
}
