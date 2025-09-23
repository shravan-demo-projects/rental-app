package com.rental.service;

import com.google.zxing.*;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.GlobalHistogramBinarizer;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class BarcodeService {

    /**
     * Simple PNG generator.
     * @param text   contents to encode (required)
     * @param format "QR" or "CODE128" (case-insensitive; defaults to CODE_128)
     * @param width  image width in px
     */
    public byte[] toPng(String text, String format, int width) {
        return toPng(text, format, width, null, null);
    }

    /**
     * Advanced PNG generator with optional height and ZXing hints.
     */
    public byte[] toPng(String text, String format, int width, Integer height, Map<EncodeHintType, ?> extraHints) {
        try {
            if (text == null || text.isBlank()) throw new IllegalArgumentException("text is required");
            if (width <= 0) throw new IllegalArgumentException("width must be > 0");

            final boolean isQR = "QR".equalsIgnoreCase(format);
            final BarcodeFormat bf = isQR ? BarcodeFormat.QR_CODE : BarcodeFormat.CODE_128;

            final int h = (height != null && height > 0)
                    ? height
                    : (isQR ? width : Math.max(240, Math.round(width * 0.28f)));

            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.CHARACTER_SET, StandardCharsets.UTF_8.name());
            hints.put(EncodeHintType.MARGIN, 1); // thin quiet zone
            if (isQR) {
                hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
            }
            if (extraHints != null) hints.putAll(extraHints);

            BitMatrix matrix = new MultiFormatWriter().encode(text, bf, width, h, hints);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "png", bos);
            return bos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to render barcode", e);
        }
    }

    /**
     * Convenience QR generator with explicit EC level.
     */
    public byte[] toQrPng(String text, int width, ErrorCorrectionLevel ecLevel) {
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        if (ecLevel != null) hints.put(EncodeHintType.ERROR_CORRECTION, ecLevel);
        return toPng(text, "QR", width, null, hints);
    }

    /**
     * CODE-128 PNG with human readable text (HRI) under the bars.
     *
     * @param payload   data to encode as Code 128
     * @param width     target barcode width (bars area)
     * @param barHeight height of the bars (not including text)
     * @param fontSize  HRI font size in px
     * @param hri       text to print; if blank, uses payload
     * @param margin    outer white margin around the whole image
     */
    public byte[] toCode128PngWithText(String payload, int width, int barHeight, int fontSize,
                                       String hri, int margin) {
        try {
            if (payload == null || payload.isBlank()) throw new IllegalArgumentException("payload is required");
            if (width <= 0 || barHeight <= 0) throw new IllegalArgumentException("width and barHeight must be > 0");
            if (fontSize <= 0) fontSize = 14;
            if (margin < 0) margin = 0;

            // Encode bars
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.CHARACTER_SET, StandardCharsets.UTF_8.name());
            hints.put(EncodeHintType.MARGIN, Math.max(1, margin)); // quiet zone for the symbology
            BitMatrix matrix = new MultiFormatWriter()
                    .encode(payload, BarcodeFormat.CODE_128, width, barHeight, hints);
            BufferedImage bars = MatrixToImageWriter.toBufferedImage(matrix);

            // Text to render
            String text = (hri != null && !hri.isBlank()) ? hri : payload;

            // Measure text with a temporary graphics context (before creating final canvas)
            BufferedImage tmp = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
            Graphics2D gMeasure = tmp.createGraphics();
            gMeasure.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, fontSize));
            FontMetrics fm = gMeasure.getFontMetrics();
            int textHeight = fm.getAscent() + fm.getDescent();
            int textWidth  = fm.stringWidth(text);
            int textBaselineAscent = fm.getAscent();
            gMeasure.dispose();

            int gap = Math.max(6, margin);   // gap between bars and text
            int sidePad = Math.max(8, margin);

            // Ensure the canvas is wide enough for bars AND the HRI text
            int outW = Math.max(
                    Math.max(width + sidePad * 2, bars.getWidth() + sidePad * 2),
                    textWidth + sidePad * 2
            );
            int outH = margin + bars.getHeight() + gap + textHeight + margin;

            // Create final canvas
            BufferedImage out = new BufferedImage(outW, outH, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                // background
                g.setColor(Color.WHITE);
                g.fillRect(0, 0, outW, outH);

                // draw bars
                int barsX = (outW - bars.getWidth()) / 2;
                int barsY = margin;
                g.drawImage(bars, barsX, barsY, null);

                // draw text
                g.setColor(Color.BLACK);
                g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, fontSize));
                int drawTextWidth = g.getFontMetrics().stringWidth(text); // minor re-measure on final graphics
                int textX = (outW - drawTextWidth) / 2;
                int textY = barsY + bars.getHeight() + gap + textBaselineAscent;
                g.drawString(text, textX, textY);
            } finally {
                g.dispose();
            }

            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            ImageIO.write(out, "png", bos);
            return bos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to render Code128 with HRI", e);
        }
    }

    /**
     * Handy for embedding directly in HTML emails: &lt;img src="data:image/png;base64,..."&gt;
     */
    public String toDataUriPng(byte[] pngBytes) {
        if (pngBytes == null || pngBytes.length == 0) return "";
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(pngBytes);
    }

    /**
     * Robust decode with TRY_HARDER and a fallback binarizer.
     */
    public Optional<String> decodeBarcode(byte[] imageBytes) {
        if (imageBytes == null || imageBytes.length == 0) return Optional.empty();
        try {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(imageBytes));
            if (img == null) return Optional.empty();

            Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
            hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
            hints.put(DecodeHintType.CHARACTER_SET, StandardCharsets.UTF_8.name());
            hints.put(DecodeHintType.POSSIBLE_FORMATS, Arrays.asList(
                    BarcodeFormat.QR_CODE,
                    BarcodeFormat.CODE_128
            ));

            Result res = tryDecode(img, hints);
            return Optional.ofNullable(res != null ? res.getText() : null);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private Result tryDecode(BufferedImage img, Map<DecodeHintType, ?> hints) {
        MultiFormatReader reader = new MultiFormatReader();
        reader.setHints(hints);

        // Try Hybrid binarizer first
        try {
            var src = new BufferedImageLuminanceSource(img);
            var bitmap = new BinaryBitmap(new HybridBinarizer(src));
            return reader.decode(bitmap);
        } catch (Exception ignore) { }

        // Fallback: GlobalHistogram (helps with some images/lighting)
        try {
            var src = new BufferedImageLuminanceSource(img);
            var bitmap = new BinaryBitmap(new GlobalHistogramBinarizer(src));
            return reader.decode(bitmap);
        } catch (Exception ignore) { }

        return null;
    }
}



//===========================================

//package com.rental.service;
//
//import com.google.zxing.*;
//import com.google.zxing.client.j2se.MatrixToImageWriter;
//import com.google.zxing.common.BitMatrix;
//import org.springframework.stereotype.Service;
//import java.io.ByteArrayOutputStream;
//import java.nio.charset.StandardCharsets;
//import java.util.EnumMap;
//import java.util.Map;
//
//@Service
//public class BarcodeService {
//
//    public byte[] toPng(String text, String format, int width) {
//        try {
//            BarcodeFormat bf = "QR".equalsIgnoreCase(format) ? BarcodeFormat.QR_CODE : BarcodeFormat.CODE_128;
//            int h = (bf == BarcodeFormat.QR_CODE) ? width : Math.max(240, (int)(width * 0.22));
//            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
//            hints.put(EncodeHintType.CHARACTER_SET, StandardCharsets.UTF_8.name());
//            hints.put(EncodeHintType.MARGIN, 1);
//            BitMatrix m = new MultiFormatWriter().encode(text, bf, width, h, hints);
//            ByteArrayOutputStream bos = new ByteArrayOutputStream();
//            MatrixToImageWriter.writeToStream(m, "png", bos);
//            return bos.toByteArray();
//        } catch (Exception e) {
//            throw new RuntimeException("Failed to render barcode", e);
//        }
//    }
//    
//    public byte[] toCode128PngWithText(String payload, int width, int barHeight, int fontSize,
//                                       String hri, int margin) {
//        return toPng(payload, "CODE128", width);
//    }
//
//    public java.util.Optional<String> decodeBarcode(byte[] imageBytes) {
//        try {
//            var is = new java.io.ByteArrayInputStream(imageBytes);
//            var img = javax.imageio.ImageIO.read(is);
//            if (img == null) return java.util.Optional.empty();
//            var source = new com.google.zxing.client.j2se.BufferedImageLuminanceSource(img);
//            var bitmap = new com.google.zxing.BinaryBitmap(new com.google.zxing.common.HybridBinarizer(source));
//            Result res = new MultiFormatReader().decode(bitmap);
//            return java.util.Optional.ofNullable(res.getText());
//        } catch (Exception e) {
//            return java.util.Optional.empty();
//        }
//    }
//}