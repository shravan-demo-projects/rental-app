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
    
    public byte[] toCode128PngWithText(String payload, int width, int barHeight, int fontSize,
                                       String hri, int margin) {
        return toPng(payload, "CODE128", width);
    }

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


//==============================================

//package com.rental.service;
//
//import com.google.zxing.*;
//import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
//import com.google.zxing.client.j2se.MatrixToImageWriter;
//import com.google.zxing.common.BitMatrix;
//import com.google.zxing.common.HybridBinarizer;
//import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
//import org.springframework.stereotype.Service;
//
//import javax.imageio.ImageIO;
//import java.awt.*;
//import java.awt.image.BufferedImage;
//import java.io.ByteArrayInputStream;
//import java.io.ByteArrayOutputStream;
//import java.io.IOException;
//import java.util.EnumMap;
//import java.util.Map;
//import java.util.Optional;
//
//@Service
//public class BarcodeService {
//
//    // ---------- Public API ----------
//
//    /** Create a PNG for CODE_128 without HRI text. */
//    public byte[] toCode128Png(String data, int width, int barHeight) {
//        try {
//            BitMatrix matrix = new MultiFormatWriter().encode(
//                    data, BarcodeFormat.CODE_128, width, barHeight, code128Hints());
//            return writePng(matrix);
//        } catch (WriterException | IOException e) {
//            throw new IllegalStateException("Failed to render CODE_128 barcode", e);
//        }
//    }
//
//    /** Create a PNG for QR without HRI text. */
//    public byte[] toQrPng(String data, int size) {
//        try {
//            BitMatrix matrix = new MultiFormatWriter().encode(
//                    data, BarcodeFormat.QR_CODE, size, size, qrHints());
//            return writePng(matrix);
//        } catch (WriterException | IOException e) {
//            throw new IllegalStateException("Failed to render QR code", e);
//        }
//    }
//
//    /** Convenience: format in {"QR","CODE128"}; size is width for CODE128, square for QR. */
//    public byte[] toPng(String data, String format, int size) {
//        if (format == null || format.equalsIgnoreCase("CODE128")) {
//            int width = Math.max(600, size);
//            int barHeight = Math.max(220, (int) (width * 0.22));
//            return toCode128Png(data, width, barHeight);
//        }
//        if ("QR".equalsIgnoreCase(format)) {
//            int s = Math.max(300, size);
//            return toQrPng(data, s);
//        }
//        throw new IllegalArgumentException("Unsupported format: " + format);
//    }
//
//    /**
//     * Code-128 with a single line of HRI (text) centered under the bars.
//     * Pass a non-sensitive HRI (e.g., "Scan to proceed") to avoid exposing real data.
//     */
//    public byte[] toCode128PngWithText(String data, int width, int barHeight, int fontSize,
//                                       String hriText, int quietZonePx) {
//        try {
//            Map<EncodeHintType, Object> hints = code128Hints();
//            hints.put(EncodeHintType.MARGIN, quietZonePx);
//
//            BitMatrix matrix = new MultiFormatWriter().encode(
//                    data, BarcodeFormat.CODE_128, width, barHeight, hints);
//
//            BufferedImage bars = MatrixToImageWriter.toBufferedImage(matrix);
//
//            int textArea = (hriText == null || hriText.isBlank()) ? 0 : (fontSize + 18);
//            int topPad = 10;
//            int gap = textArea > 0 ? 10 : 0;
//            int totalHeight = topPad + barHeight + gap + textArea;
//
//            BufferedImage out = new BufferedImage(width, totalHeight, BufferedImage.TYPE_INT_RGB);
//            Graphics2D g = out.createGraphics();
//            g.setColor(Color.WHITE);
//            g.fillRect(0, 0, width, totalHeight);
//
//            // draw bars
//            g.drawImage(bars, 0, topPad, null);
//
//            // draw text (masked or generic)
//            if (textArea > 0) {
//                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
//                g.setFont(new Font("SansSerif", Font.PLAIN, fontSize));
//                g.setColor(Color.BLACK);
//
//                String text = hriText;
//                FontMetrics fm = g.getFontMetrics();
//                int tx = Math.max(0, (width - fm.stringWidth(text)) / 2);
//                int ty = topPad + barHeight + gap + ((textArea - fm.getHeight()) / 2) + fm.getAscent();
//                g.drawString(text, tx, ty);
//            }
//            g.dispose();
//
//            ByteArrayOutputStream baos = new ByteArrayOutputStream();
//            ImageIO.write(out, "PNG", baos);
//            return baos.toByteArray();
//        } catch (Exception e) {
//            throw new IllegalStateException("Failed to render CODE_128 with text", e);
//        }
//    }
//
//    /** Try to decode a QR or linear barcode from raw bytes. */
//    public Optional<String> decodeBarcode(byte[] imageBytes) {
//        try (ByteArrayInputStream in = new ByteArrayInputStream(imageBytes)) {
//            BufferedImage img = ImageIO.read(in);
//            if (img == null) return Optional.empty();
//
//            LuminanceSource source = new BufferedImageLuminanceSource(img);
//            BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(source));
//
//            Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
//            hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
//            hints.put(DecodeHintType.POSSIBLE_FORMATS, java.util.List.of(
//                    BarcodeFormat.QR_CODE,
//                    BarcodeFormat.CODE_128,
//                    BarcodeFormat.CODE_39,
//                    BarcodeFormat.EAN_13,
//                    BarcodeFormat.EAN_8,
//                    BarcodeFormat.UPC_A,
//                    BarcodeFormat.UPC_E
//            ));
//
//            Result r = new MultiFormatReader().decode(bitmap, hints);
//            return Optional.ofNullable(r.getText());
//        } catch (Exception e) {
//            return Optional.empty();
//        }
//    }
//
//    // ---------- Internals ----------
//
//    private Map<EncodeHintType, Object> code128Hints() {
//        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
//        hints.put(EncodeHintType.MARGIN, 2); // quiet zone
//        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
//        return hints;
//    }
//
//    private Map<EncodeHintType, Object> qrHints() {
//        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
//        hints.put(EncodeHintType.MARGIN, 1);
//        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
//        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
//        return hints;
//    }
//
//    private byte[] writePng(BitMatrix matrix) throws IOException {
//        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
//            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
//            return out.toByteArray();
//        }
//    }
//}