package com.rental.service;

import com.google.zxing.*;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;

@Service
public class BarcodeService {

    /** Simple QR or Code128 without HRI */
    public byte[] toPng(String text, String format, int width) {
        try {
            BarcodeFormat bf = "QR".equalsIgnoreCase(format) ? BarcodeFormat.QR_CODE : BarcodeFormat.CODE_128;
            int h = (bf == BarcodeFormat.QR_CODE) ? width : Math.max(240, (int)(width * 0.22));
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.CHARACTER_SET, StandardCharsets.UTF_8.name());
            hints.put(EncodeHintType.MARGIN, 1);
            BitMatrix m = new MultiFormatWriter().encode(text, bf, width, h, hints);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(m, "png", bos);
            return bos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to render barcode", e);
        }
    }

    /**
     * CODE-128 with Human Readable Interpretation (HRI) under the bars.
     * - payload: data encoded in bars (e.g., your /scan/... URL)
     * - hri: text printed under bars (e.g., your generated unique code)
     */
    public byte[] toCode128PngWithText(String payload,
                                       int width,
                                       int barHeight,
                                       int fontSize,
                                       String hri,
                                       int margin) {
        try {
            final int outerMargin = Math.max(0, margin);
            final int barsWidth = Math.max(1, width - (outerMargin * 2));
            if (barsWidth <= 0) {
                throw new IllegalArgumentException("Width too small for requested margin");
            }

            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.CHARACTER_SET, StandardCharsets.UTF_8.name());
            hints.put(EncodeHintType.MARGIN, 0); // we draw margins ourselves

            BitMatrix matrix = new MultiFormatWriter().encode(
                    payload, BarcodeFormat.CODE_128, barsWidth, barHeight, hints);

            java.awt.image.BufferedImage barsImg =
                    com.google.zxing.client.j2se.MatrixToImageWriter.toBufferedImage(matrix);

            // HRI
            String text = (hri == null) ? "" : hri.trim();
            int textHeight = 0;
            java.awt.Font font = null;
            java.awt.FontMetrics fm = null;

            if (!text.isEmpty()) {
                try {
                    font = new java.awt.Font("SansSerif", java.awt.Font.PLAIN, Math.max(10, fontSize));
                    java.awt.image.BufferedImage scratch =
                            new java.awt.image.BufferedImage(1, 1, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                    java.awt.Graphics2D gScratch = scratch.createGraphics();
                    gScratch.setFont(font);
                    fm = gScratch.getFontMetrics();
                    textHeight = fm.getAscent() + fm.getDescent();
                    gScratch.dispose();
                } catch (Throwable t) {
                    // If headless JVM can’t init fonts, skip HRI but don’t fail
                    text = "";
                    textHeight = 0;
                    font = null;
                    fm = null;
                }
            }

            int totalHeight = outerMargin + barHeight + (text.isEmpty() ? 0 : textHeight) + outerMargin;

            java.awt.image.BufferedImage out =
                    new java.awt.image.BufferedImage(width, totalHeight, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D g = out.createGraphics();

            g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_OFF);
            g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            // background
            g.setColor(java.awt.Color.WHITE);
            g.fillRect(0, 0, width, totalHeight);

            // bars
            int barsX = outerMargin;
            int barsY = outerMargin;
            g.drawImage(barsImg, barsX, barsY, null);

            // HRI centered
            if (!text.isEmpty() && font != null && fm != null) {
                g.setFont(font);
                g.setColor(java.awt.Color.BLACK);
                int textWidth = fm.stringWidth(text);
                int textX = Math.max(outerMargin, (width - textWidth) / 2);
                int baselineY = barsY + barHeight + fm.getAscent();
                g.drawString(text, textX, baselineY);
            }

            g.dispose();

            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            javax.imageio.ImageIO.write(out, "png", bos);
            return bos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Failed to render CODE-128 with HRI", e);
        }
    }

    /** Optional helper: decode back to text */
    public java.util.Optional<String> decodeBarcode(byte[] imageBytes) {
        try {
            var is = new java.io.ByteArrayInputStream(imageBytes);
            var img = javax.imageio.ImageIO.read(is);
            if (img == null) return java.util.Optional.empty();
            var source = new com.google.zxing.client.j2se.BufferedImageLuminanceSource(img);
            var bitmap = new com.google.zxing.BinaryBitmap(new com.google.zxing.common.HybridBinarizer(source));
            Result res = new MultiFormatReader().decode(bitmap);
            return java.util.Optional.ofNullable(res.getText());
        } catch (Exception e) {
            return java.util.Optional.empty();
        }
    }
}


//==================================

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
//    
//    
//}