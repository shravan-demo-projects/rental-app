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

    // Generic Code128 encoder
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

    // Code128 with human-readable text strip (single line) underneath
    public byte[] toCode128PngWithText(String payload, int width, int barHeight, int fontSize,
                                       String hri, int margin) {
        // For simplicity, use the same renderer as toPng for bars
        // (Most clients display the URL above/below; the scanner reads the bars).
        // If you already had a custom HRI compositor, keep using it. This stub returns
        // a plain Code128 (no extra white strip).
        return toPng(payload, "CODE128", width);
    }

    // Attempt to decode barcodes from image bytes (used by your image-first endpoints)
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


//===============================

//package com.rental.service;
//
//import com.google.zxing.*;
//import com.google.zxing.client.j2se.*;
//import com.google.zxing.common.BitMatrix;
//import com.google.zxing.common.HybridBinarizer;
//import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
//import org.springframework.stereotype.Service;
//
//import javax.imageio.ImageIO;
//import java.awt.image.BufferedImage;
//import java.io.*;
//import java.util.EnumMap;
//import java.util.Map;
//import java.util.Optional;
//
//@Service
//public class BarcodeService {
//
//    // --- PUBLIC API ---------------------------------------------------------
//
//    /** Create a PNG for CODE_128 with NO human-readable text below. */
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
//    /** Create a PNG for QR with NO human-readable text below. */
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
//    // --- INTERNALS ----------------------------------------------------------
//
//    private Map<EncodeHintType, Object> code128Hints() {
//        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
//        hints.put(EncodeHintType.MARGIN, 2); // quiet zone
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



//=================================================

//package com.rental.service;
//
//import com.google.zxing.*;
//import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
//import com.google.zxing.client.j2se.MatrixToImageWriter;
//import com.google.zxing.common.BitMatrix;
//import com.google.zxing.common.HybridBinarizer;
//import com.google.zxing.oned.Code128Reader;
//import com.google.zxing.oned.Code128Writer;
//import org.springframework.stereotype.Service;
//
//import javax.imageio.ImageIO;
//import java.awt.*;
//import java.awt.font.LineBreakMeasurer;
//import java.awt.font.TextAttribute;
//import java.awt.image.BufferedImage;
//import java.io.ByteArrayInputStream;
//import java.io.ByteArrayOutputStream;
//import java.util.Hashtable;
//import java.util.Map;
//import java.util.Optional;
//
///**
// * BarcodeService: Code-128 only (no QR). HRI (text) is supported under bars.
// */
//@Service
//public class BarcodeService {
//
//    /** Render a Code-128 barcode PNG. "format" is ignored (kept for backward compatibility). */
//    public byte[] toPng(String code, String format, int size) {
//        try {
//            Map<EncodeHintType,Object> hints = new Hashtable<>();
//            hints.put(EncodeHintType.MARGIN, 30); // larger quiet zone
//            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
//
//            int width = size;
//            int height = (int)(size * 0.35);
//            BitMatrix matrix = new Code128Writer().encode(code, BarcodeFormat.CODE_128, width, height, hints);
//
//            ByteArrayOutputStream baos = new ByteArrayOutputStream();
//            MatrixToImageWriter.writeToStream(matrix, "PNG", baos);
//            return baos.toByteArray();
//        } catch (Exception e) {
//            throw new RuntimeException("Failed to render barcode", e);
//        }
//    }
//
//    /** Default email/print (HRI under bars). */
//    public byte[] toCode128PngWithText(String data) {
//        return toCode128PngWithText(data, 900, 260, 26, null, 2);
//    }
//
//    public byte[] toCode128PngWithText(String data, int width, int barHeight, int fontSize) {
//        return toCode128PngWithText(data, width, barHeight, fontSize, null, 2);
//    }
//
//    /** HRI override (wrapped) for long strings; for codes keep hriOverride = grouped code. */
//    public byte[] toCode128PngWithText(String data, int width, int barHeight, int fontSize,
//                                       String hriOverride, int wrapLines) {
//        try {
//            Map<EncodeHintType,Object> hints = new Hashtable<>();
//            hints.put(EncodeHintType.MARGIN, 30);
//            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
//
//            BitMatrix matrix = new Code128Writer().encode(data, BarcodeFormat.CODE_128, width, barHeight, hints);
//            BufferedImage bars = MatrixToImageWriter.toBufferedImage(matrix);
//
//            String hri = (hriOverride != null ? hriOverride : data);
//            Font font = pickReadableFont(fontSize);
//
//            int sidePadding = 20;
//            int availableWidth = Math.max(10, width - sidePadding * 2);
//            int textBlockHeight = measureWrappedHeight(hri, font, availableWidth, wrapLines);
//
//            int topPadding = 10;
//            int gap = (textBlockHeight > 0 ? 10 : 0);
//            int bottomPadding = 14;
//            int totalHeight = topPadding + barHeight + gap + textBlockHeight + bottomPadding;
//
//            BufferedImage out = new BufferedImage(width, totalHeight, BufferedImage.TYPE_INT_RGB);
//            Graphics2D g = out.createGraphics();
//            g.setColor(Color.WHITE);
//            g.fillRect(0, 0, width, totalHeight);
//            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
//            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
//
//            g.drawImage(bars, 0, topPadding, null);
//
//            if (textBlockHeight > 0) {
//                g.setFont(font);
//                g.setColor(Color.BLACK);
//                int x = sidePadding;
//                int y = topPadding + barHeight + gap;
//                drawWrappedCentered(g, hri, font, x, y, availableWidth, wrapLines, width);
//            }
//
//            g.dispose();
//
//            ByteArrayOutputStream baos = new ByteArrayOutputStream();
//            ImageIO.write(out, "PNG", baos);
//            return baos.toByteArray();
//        } catch (Exception e) {
//            throw new RuntimeException("Failed to render Code128 with text", e);
//        }
//    }
//
//    /** Decode CODE_128 from image bytes. */
//    public Optional<String> decodeBarcode(byte[] imageBytes) {
//        try {
//            BufferedImage img = ImageIO.read(new ByteArrayInputStream(imageBytes));
//            if (img == null) return Optional.empty();
//            LuminanceSource source = new BufferedImageLuminanceSource(img);
//            BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(source));
//
//            Map<DecodeHintType,Object> hints = new Hashtable<>();
//            hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
//            hints.put(DecodeHintType.POSSIBLE_FORMATS, java.util.List.of(BarcodeFormat.CODE_128));
//
//            Result result;
//            try {
//                result = new Code128Reader().decode(bitmap, hints);
//            } catch (NotFoundException nf) {
//                result = new MultiFormatReader().decode(bitmap, hints);
//            }
//            if (result == null) return Optional.empty();
//            return Optional.ofNullable(result.getText());
//        } catch (Exception e) {
//            return Optional.empty();
//        }
//    }
//
//    // ---- helpers ----
//    private static Font pickReadableFont(int size) {
//        String[] preferred = { "Arial", "Helvetica", "SansSerif", "Courier New", "Monospaced" };
//        for (String name : preferred) {
//            Font f = new Font(name, Font.PLAIN, size);
//            if (f.getFamily() != null) return f;
//        }
//        return new Font("SansSerif", Font.PLAIN, size);
//    }
//    private static int measureWrappedHeight(String text, Font font, int maxWidth, int maxLines) {
//        if (text == null || text.isBlank()) return 0;
//        BufferedImage tmp = new BufferedImage(1,1,BufferedImage.TYPE_INT_ARGB);
//        Graphics2D g2 = tmp.createGraphics();
//        g2.setFont(font);
//        var as = new java.text.AttributedString(text);
//        as.addAttribute(TextAttribute.FONT, font);
//        LineBreakMeasurer m = new LineBreakMeasurer(as.getIterator(), g2.getFontRenderContext());
//        int lines = 0; float y = 0;
//        while (m.getPosition() < text.length() && lines < maxLines) {
//            var tl = m.nextLayout(maxWidth);
//            if (tl == null) break;
//            y += tl.getAscent() + tl.getDescent() + tl.getLeading();
//            lines++;
//        }
//        g2.dispose();
//        return (int)Math.ceil(y);
//    }
//    private static void drawWrappedCentered(Graphics2D g, String text, Font font, int x, int y,
//                                            int maxWidth, int maxLines, int fullWidth) {
//        var as = new java.text.AttributedString(text);
//        as.addAttribute(TextAttribute.FONT, font);
//        LineBreakMeasurer m = new LineBreakMeasurer(as.getIterator(), g.getFontRenderContext());
//        int lines = 0; float drawY = y;
//        while (m.getPosition() < text.length() && lines < maxLines) {
//            var tl = m.nextLayout(maxWidth);
//            if (tl == null) break;
//            float w = tl.getAdvance();
//            float drawX = Math.max(x, (fullWidth - w) / 2f);
//            drawY += tl.getAscent();
//            tl.draw(g, drawX, drawY);
//            drawY += tl.getDescent() + tl.getLeading();
//            lines++;
//        }
//    }
//}


//===========================================================

//package com.rental.service;
//
//import com.google.zxing.*;
//import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
//import com.google.zxing.client.j2se.MatrixToImageWriter;
//import com.google.zxing.common.BitMatrix;
//import com.google.zxing.common.HybridBinarizer;
//import com.google.zxing.oned.Code128Reader;
//import com.google.zxing.oned.Code128Writer;
//import com.google.zxing.qrcode.QRCodeWriter;
//import org.springframework.stereotype.Service;
//
//import javax.imageio.ImageIO;
//import java.awt.*;
//import java.awt.font.LineBreakMeasurer;
//import java.awt.font.TextAttribute;
//import java.awt.image.BufferedImage;
//import java.io.ByteArrayInputStream;
//import java.io.ByteArrayOutputStream;
//import java.util.Hashtable;
//import java.util.Map;
//import java.util.Optional;
//
//@Service
//public class BarcodeService {
//
//    public byte[] toPng(String code, String format, int size) {
//        try {
//            BitMatrix matrix;
//            if ("QR".equalsIgnoreCase(format)) {
//                matrix = new QRCodeWriter().encode(code, BarcodeFormat.QR_CODE, size, size);
//            } else {
//                Map<EncodeHintType,Object> hints = new Hashtable<>();
//                hints.put(EncodeHintType.MARGIN, 30); // bigger quiet zone
//                matrix = new Code128Writer().encode(code, BarcodeFormat.CODE_128, size, (int)(size*0.35), hints);
//            }
//            ByteArrayOutputStream baos = new ByteArrayOutputStream();
//            MatrixToImageWriter.writeToStream(matrix, "PNG", baos);
//            return baos.toByteArray();
//        } catch (Exception e) {
//            throw new RuntimeException("Failed to render barcode", e);
//        }
//    }
//
//    /** Default email/print (HRI under bars). */
//    public byte[] toCode128PngWithText(String data) {
//        return toCode128PngWithText(data, 900, 260, 26, null, 2);
//    }
//
//    public byte[] toCode128PngWithText(String data, int width, int barHeight, int fontSize) {
//        return toCode128PngWithText(data, width, barHeight, fontSize, null, 2);
//    }
//
//    /** HRI override (wrapped) for long URLs. */
//    public byte[] toCode128PngWithText(String data, int width, int barHeight, int fontSize,
//                                       String hriOverride, int wrapLines) {
//        try {
//            Map<EncodeHintType,Object> hints = new Hashtable<>();
//            hints.put(EncodeHintType.MARGIN, 30); // generous quiet zone
//            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
//
//            BitMatrix matrix = new Code128Writer().encode(data, BarcodeFormat.CODE_128, width, barHeight, hints);
//            BufferedImage bars = MatrixToImageWriter.toBufferedImage(matrix);
//
//            String hri = (hriOverride != null ? hriOverride : data);
//            Font font = pickReadableFont(fontSize);
//
//            int sidePadding = 20;
//            int availableWidth = Math.max(10, width - sidePadding * 2);
//            int textBlockHeight = measureWrappedHeight(hri, font, availableWidth, wrapLines);
//
//            int topPadding = 10;
//            int gap = (textBlockHeight > 0 ? 10 : 0);
//            int bottomPadding = 14;
//            int totalHeight = topPadding + barHeight + gap + textBlockHeight + bottomPadding;
//
//            BufferedImage out = new BufferedImage(width, totalHeight, BufferedImage.TYPE_INT_RGB);
//            Graphics2D g = out.createGraphics();
//            g.setColor(Color.WHITE);
//            g.fillRect(0, 0, width, totalHeight);
//            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
//            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
//
//            g.drawImage(bars, 0, topPadding, null);
//
//            if (textBlockHeight > 0) {
//                g.setFont(font);
//                g.setColor(Color.BLACK);
//                int x = sidePadding;
//                int y = topPadding + barHeight + gap;
//                drawWrappedCentered(g, hri, font, x, y, availableWidth, wrapLines, width);
//            }
//
//            g.dispose();
//
//            ByteArrayOutputStream baos = new ByteArrayOutputStream();
//            ImageIO.write(out, "PNG", baos);
//            return baos.toByteArray();
//        } catch (Exception e) {
//            throw new RuntimeException("Failed to render Code128 with text", e);
//        }
//    }
//
//    /** Decode CODE_128 from image bytes. */
//    public Optional<String> decodeBarcode(byte[] imageBytes) {
//        try {
//            BufferedImage img = ImageIO.read(new ByteArrayInputStream(imageBytes));
//            if (img == null) return Optional.empty();
//            LuminanceSource source = new BufferedImageLuminanceSource(img);
//            BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(source));
//
//            Map<DecodeHintType,Object> hints = new Hashtable<>();
//            hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
//            hints.put(DecodeHintType.POSSIBLE_FORMATS, java.util.List.of(BarcodeFormat.CODE_128));
//
//            Result result;
//            try {
//                result = new Code128Reader().decode(bitmap, hints);
//            } catch (NotFoundException nf) {
//                result = new MultiFormatReader().decode(bitmap, hints);
//            }
//            if (result == null) return Optional.empty();
//            return Optional.ofNullable(result.getText());
//        } catch (Exception e) {
//            return Optional.empty();
//        }
//    }
//
//    // ---- helpers ----
//    private static Font pickReadableFont(int size) {
//        String[] preferred = { "Arial", "Helvetica", "SansSerif", "Courier New", "Monospaced" };
//        for (String name : preferred) {
//            Font f = new Font(name, Font.PLAIN, size);
//            if (f.getFamily() != null) return f;
//        }
//        return new Font("SansSerif", Font.PLAIN, size);
//    }
//    private static int measureWrappedHeight(String text, Font font, int maxWidth, int maxLines) {
//        if (text == null || text.isBlank()) return 0;
//        BufferedImage tmp = new BufferedImage(1,1,BufferedImage.TYPE_INT_ARGB);
//        Graphics2D g2 = tmp.createGraphics();
//        g2.setFont(font);
//        var as = new java.text.AttributedString(text);
//        as.addAttribute(TextAttribute.FONT, font);
//        LineBreakMeasurer m = new LineBreakMeasurer(as.getIterator(), g2.getFontRenderContext());
//        int lines = 0; float y = 0;
//        while (m.getPosition() < text.length() && lines < maxLines) {
//            var tl = m.nextLayout(maxWidth);
//            if (tl == null) break;
//            y += tl.getAscent() + tl.getDescent() + tl.getLeading();
//            lines++;
//        }
//        g2.dispose();
//        return (int)Math.ceil(y);
//    }
//    private static void drawWrappedCentered(Graphics2D g, String text, Font font, int x, int y,
//                                            int maxWidth, int maxLines, int fullWidth) {
//        var as = new java.text.AttributedString(text);
//        as.addAttribute(TextAttribute.FONT, font);
//        LineBreakMeasurer m = new LineBreakMeasurer(as.getIterator(), g.getFontRenderContext());
//        int lines = 0; float drawY = y;
//        while (m.getPosition() < text.length() && lines < maxLines) {
//            var tl = m.nextLayout(maxWidth);
//            if (tl == null) break;
//            float w = tl.getAdvance();
//            float drawX = Math.max(x, (fullWidth - w) / 2f);
//            drawY += tl.getAscent();
//            tl.draw(g, drawX, drawY);
//            drawY += tl.getDescent() + tl.getLeading();
//            lines++;
//        }
//    }
//}



//====================================================

//package com.rental.service;
//
//import com.google.zxing.*;
//import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
//import com.google.zxing.client.j2se.MatrixToImageWriter;
//import com.google.zxing.common.BitMatrix;
//import com.google.zxing.common.HybridBinarizer;
//import com.google.zxing.oned.Code128Reader;
//import com.google.zxing.oned.Code128Writer;
//import com.google.zxing.qrcode.QRCodeWriter;
//import org.springframework.stereotype.Service;
//
//import javax.imageio.ImageIO;
//import java.awt.*;
//import java.awt.font.LineBreakMeasurer;
//import java.awt.font.TextAttribute;
//import java.awt.image.BufferedImage;
//import java.io.ByteArrayInputStream;
//import java.io.ByteArrayOutputStream;
//import java.util.Hashtable;
//import java.util.Map;
//import java.util.Optional;
//
//@Service
//public class BarcodeService {
//
//    /**
//     * Backward-compatible generator: CODE128 (no HRI) or QR.
//     */
//    public byte[] toPng(String code, String format, int size) {
//        try {
//            BitMatrix matrix;
//            if ("QR".equalsIgnoreCase(format)) {
//                matrix = new QRCodeWriter().encode(code, BarcodeFormat.QR_CODE, size, size);
//            } else {
//                matrix = new Code128Writer().encode(code, BarcodeFormat.CODE_128, size, (int) (size * 0.35));
//            }
//            ByteArrayOutputStream baos = new ByteArrayOutputStream();
//            MatrixToImageWriter.writeToStream(matrix, "PNG", baos);
//            return baos.toByteArray();
//        } catch (Exception e) {
//            throw new RuntimeException("Failed to render barcode", e);
//        }
//    }
//
//    /**
//     * Convenience default for emails/print (with HRI under bars).
//     * width=600, barHeight=160, fontSize=24, 1 line (no wrapping), HRI = data.
//     */
//    public byte[] toCode128PngWithText(String data) {
//        return toCode128PngWithText(data, 600, 160, 24, /*hriOverride*/ null, /*wrapLines*/ 1);
//    }
//
//    /**
//     * Convenience overload printing single-line HRI (no wrapping).
//     */
//    public byte[] toCode128PngWithText(String data, int width, int barHeight, int fontSize) {
//        return toCode128PngWithText(data, width, barHeight, fontSize, /*hriOverride*/ null, /*wrapLines*/ 1);
//    }
//
//    /**
//     * Render a Code-128 barcode with human-readable text (HRI) under the bars.
//     * hriOverride: if non-null, this exact string is printed under the bars (useful for full URLs).
//     * wrapLines: number of lines to wrap HRI into (2–3 helps long URLs).
//     */
//    public byte[] toCode128PngWithText(String data, int width, int barHeight, int fontSize,
//                                       String hriOverride, int wrapLines) {
//        try {
//            // Bars
//            BitMatrix matrix = new Code128Writer().encode(data, BarcodeFormat.CODE_128, width, barHeight);
//            BufferedImage bars = MatrixToImageWriter.toBufferedImage(matrix);
//
//            // HRI
//            String hri = (hriOverride != null ? hriOverride : data);
//            Font font = pickReadableFont(fontSize);
//
//            int sidePadding = 10;
//            int availableWidth = Math.max(10, width - sidePadding * 2);
//            int textBlockHeight = measureWrappedHeight(hri, font, availableWidth, wrapLines);
//
//            int topPadding = 10;
//            int gap = (textBlockHeight > 0 ? 6 : 0);
//            int bottomPadding = 10;
//            int totalHeight = topPadding + barHeight + gap + textBlockHeight + bottomPadding;
//
//            BufferedImage out = new BufferedImage(width, totalHeight, BufferedImage.TYPE_INT_RGB);
//            Graphics2D g = out.createGraphics();
//            g.setColor(Color.WHITE);
//            g.fillRect(0, 0, width, totalHeight);
//            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
//            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
//
//            // Draw bars
//            g.drawImage(bars, 0, topPadding, null);
//
//            // Draw HRI (wrapped & centered)
//            if (textBlockHeight > 0) {
//                g.setFont(font);
//                g.setColor(Color.BLACK);
//                int x = sidePadding;
//                int y = topPadding + barHeight + gap;
//                drawWrappedCentered(g, hri, font, x, y, availableWidth, wrapLines, width);
//            }
//
//            g.dispose();
//
//            ByteArrayOutputStream baos = new ByteArrayOutputStream();
//            ImageIO.write(out, "PNG", baos);
//            return baos.toByteArray();
//        } catch (Exception e) {
//            throw new RuntimeException("Failed to render Code128 with text", e);
//        }
//    }
//
//    /**
//     * Decode a CODE_128 barcode from image bytes (PNG/JPEG).
//     */
//    public Optional<String> decodeBarcode(byte[] imageBytes) {
//        try {
//            BufferedImage img = ImageIO.read(new ByteArrayInputStream(imageBytes));
//            if (img == null) return Optional.empty();
//
//            LuminanceSource source = new BufferedImageLuminanceSource(img);
//            BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(source));
//
//            Map<DecodeHintType, Object> hints = new Hashtable<>();
//            hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
//            hints.put(DecodeHintType.POSSIBLE_FORMATS, java.util.List.of(BarcodeFormat.CODE_128));
//
//            Result result;
//            try {
//                result = new Code128Reader().decode(bitmap, hints); // fast path
//            } catch (NotFoundException nf) {
//                result = new MultiFormatReader().decode(bitmap, hints); // fallback
//            }
//            if (result == null) return Optional.empty();
//            return Optional.ofNullable(result.getText());
//        } catch (Exception e) {
//            return Optional.empty();
//        }
//    }
//
//    // ---------- helpers ----------
//
//    private static Font pickReadableFont(int size) {
//        String[] preferred = { "Arial", "Helvetica", "SansSerif", "Courier New", "Monospaced" };
//        for (String name : preferred) {
//            Font f = new Font(name, Font.PLAIN, size);
//            if (f.getFamily() != null) return f;
//        }
//        return new Font("SansSerif", Font.PLAIN, size);
//    }
//
//    private static int measureWrappedHeight(String text, Font font, int maxWidth, int maxLines) {
//        if (text == null || text.isBlank()) return 0;
//        BufferedImage tmp = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
//        Graphics2D g2 = tmp.createGraphics();
//        g2.setFont(font);
//
//        var as = new java.text.AttributedString(text);
//        as.addAttribute(TextAttribute.FONT, font);
//        LineBreakMeasurer measurer = new LineBreakMeasurer(as.getIterator(), g2.getFontRenderContext());
//
//        int lines = 0;
//        float y = 0;
//        while (measurer.getPosition() < text.length() && lines < maxLines) {
//            var tl = measurer.nextLayout(maxWidth);
//            if (tl == null) break;
//            y += tl.getAscent() + tl.getDescent() + tl.getLeading();
//            lines++;
//        }
//        g2.dispose();
//        return (int) Math.ceil(y);
//    }
//
//    private static void drawWrappedCentered(Graphics2D g, String text, Font font, int x, int y,
//                                            int maxWidth, int maxLines, int fullWidth) {
//        var as = new java.text.AttributedString(text);
//        as.addAttribute(TextAttribute.FONT, font);
//        LineBreakMeasurer measurer = new LineBreakMeasurer(as.getIterator(), g.getFontRenderContext());
//
//        int lines = 0;
//        float drawY = y;
//        while (measurer.getPosition() < text.length() && lines < maxLines) {
//            var tl = measurer.nextLayout(maxWidth);
//            if (tl == null) break;
//            float lineWidth = tl.getAdvance();
//            float drawX = Math.max(x, (fullWidth - lineWidth) / 2f);
//            drawY += tl.getAscent();
//            tl.draw(g, drawX, drawY);
//            drawY += tl.getDescent() + tl.getLeading();
//            lines++;
//        }
//    }
//}




//====================================================

//package com.rental.service;
//
//import com.google.zxing.*;
//import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
//import com.google.zxing.client.j2se.MatrixToImageWriter;
//import com.google.zxing.common.BitMatrix;
//import com.google.zxing.common.HybridBinarizer;
//import com.google.zxing.oned.Code128Writer;
//import com.google.zxing.qrcode.QRCodeWriter;
//import org.springframework.stereotype.Service;
//
//import javax.imageio.ImageIO;
//import java.awt.*;
//import java.awt.font.LineMetrics;
//import java.awt.image.BufferedImage;
//import java.io.ByteArrayInputStream;
//import java.io.ByteArrayOutputStream;
//import java.io.IOException;
//import java.util.*;
//
//@Service
//public class BarcodeService {
//
//    /**
//     * Backward compatible method.
//     * NOTE: This does NOT print human-readable text for CODE128.
//     */
//    public byte[] toPng(String code, String format, int size) {
//        try {
//            BitMatrix matrix;
//            if ("QR".equalsIgnoreCase(format)) {
//                matrix = new QRCodeWriter().encode(code, BarcodeFormat.QR_CODE, size, size);
//            } else {
//                matrix = new Code128Writer().encode(code, BarcodeFormat.CODE_128, size, (int) (size * 0.35));
//            }
//            ByteArrayOutputStream baos = new ByteArrayOutputStream();
//            MatrixToImageWriter.writeToStream(matrix, "PNG", baos);
//            return baos.toByteArray();
//        } catch (WriterException | IOException e) {
//            throw new RuntimeException("Failed to render barcode", e);
//        }
//    }
//
//    /**
//     * Render a Code-128 barcode WITH human-readable text (HRI) under the bars.
//     * @param code        data to encode (we encode the FULL URL, no truncation)
//     * @param width       overall image width
//     * @param barHeight   height of bar region
//     * @param fontSize    font size for HRI text
//     * @param hriOverride text to draw under the bars (usually the SAME as code)
//     * @param quietZone   left/right quiet zone modules (recommended >= 2)
//     */
//    public byte[] toCode128PngWithText(String code,
//                                       int width,
//                                       int barHeight,
//                                       int fontSize,
//                                       String hriOverride,
//                                       int quietZone) {
//        try {
//            // 1) Generate bars
//            Code128Writer writer = new Code128Writer();
//            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
//            if (quietZone > 0) hints.put(EncodeHintType.MARGIN, quietZone);
//            BitMatrix matrix = writer.encode(code, BarcodeFormat.CODE_128, width, barHeight, hints);
//            BufferedImage bars = MatrixToImageWriter.toBufferedImage(matrix);
//
//            // 2) Compose a taller image: bars + gap + HRI text + padding
//            String text = (hriOverride != null && !hriOverride.isBlank()) ? hriOverride : code;
//            int topPadding = 10;
//            int gap = 6;
//            int bottomPadding = 10;
//
//            // Measure text height using a throwaway graphics
//            BufferedImage tmp = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
//            Graphics2D tg = tmp.createGraphics();
//            Font font = pickReadableFont(fontSize);
//            tg.setFont(font);
//            // Use ascent + descent for reliable height
//            FontMetrics fmTmp = tg.getFontMetrics();
//            LineMetrics lm = font.getLineMetrics(text, tg.getFontRenderContext());
//            int textHeight = Math.max(fmTmp.getHeight(), (int)Math.ceil(lm.getAscent() + lm.getDescent()));
//            tg.dispose();
//
//            int totalHeight = topPadding + barHeight + gap + textHeight + bottomPadding;
//            BufferedImage out = new BufferedImage(width, totalHeight, BufferedImage.TYPE_INT_RGB);
//            Graphics2D g = out.createGraphics();
//
//            // White background
//            g.setColor(Color.WHITE);
//            g.fillRect(0, 0, width, totalHeight);
//
//            // Draw bars
//            g.drawImage(bars, 0, topPadding, null);
//
//            // Draw HRI text centered (FULL string, no ellipsis)
//            g.setFont(font);
//            g.setColor(Color.BLACK);
//            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
//            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
//
//            FontMetrics fm = g.getFontMetrics();
//            int textWidth = fm.stringWidth(text);
//            int textX = Math.max(0, (width - textWidth) / 2);
//            int textY = topPadding + barHeight + gap + fm.getAscent();
//            g.drawString(text, textX, textY);
//
//            g.dispose();
//
//            ByteArrayOutputStream baos = new ByteArrayOutputStream();
//            ImageIO.write(out, "PNG", baos);
//            return baos.toByteArray();
//        } catch (Exception e) {
//            throw new RuntimeException("Failed to render Code128 with text", e);
//        }
//    }
//
//    /** Convenience with defaults */
//    public byte[] toCode128PngWithText(String code) {
//        return toCode128PngWithText(code, 600, 180, 22, code, 2);
//    }
//
//    /** Pick a readable, common font stack. */
//    private static Font pickReadableFont(int size) {
//        String[] preferred = new String[] { "Arial", "Helvetica", "SansSerif", "Courier New", "Monospaced" };
//        for (String name : preferred) {
//            try {
//                Font f = new Font(name, Font.PLAIN, size);
//                if (f != null) return f;
//            } catch (Exception ignore) {}
//        }
//        return new Font("SansSerif", Font.PLAIN, size);
//    }
//
//    /**
//     * Decode a barcode from image bytes. Tries multiple rotations and hints.
//     */
//    public Optional<String> decodeBarcode(byte[] imageBytes) {
//        if (imageBytes == null || imageBytes.length == 0) return Optional.empty();
//        try {
//            BufferedImage img = ImageIO.read(new ByteArrayInputStream(imageBytes));
//            if (img == null) return Optional.empty();
//
//            // Try 0°, 90°, 180°, 270°
//            int[] angles = new int[] {0, 90, 180, 270};
//            for (int a : angles) {
//                BufferedImage candidate = (a == 0) ? img : rotate(img, a);
//                String decoded = tryDecode(candidate);
//                if (decoded != null && !decoded.isBlank()) {
//                    return Optional.of(decoded.trim());
//                }
//            }
//        } catch (Exception ignore) {}
//        return Optional.empty();
//    }
//
//    private String tryDecode(BufferedImage src) {
//        try {
//            LuminanceSource ls = new BufferedImageLuminanceSource(src);
//            BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(ls));
//
//            MultiFormatReader reader = new MultiFormatReader();
//            Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
//            hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
//            // Prefer Code-128 but allow others if needed
//            hints.put(DecodeHintType.POSSIBLE_FORMATS, Arrays.asList(
//                    BarcodeFormat.CODE_128,
//                    BarcodeFormat.CODE_39,
//                    BarcodeFormat.EAN_13,
//                    BarcodeFormat.EAN_8,
//                    BarcodeFormat.UPC_A,
//                    BarcodeFormat.UPC_E,
//                    BarcodeFormat.ITF
//            ));
//
//            Result r = reader.decode(bitmap, hints);
//            return (r != null ? r.getText() : null);
//        } catch (NotFoundException nf) {
//            return null;
//        } catch (Exception ex) {
//            return null;
//        }
//    }
//
//    private static BufferedImage rotate(BufferedImage img, int angle) {
//        int w = img.getWidth();
//        int h = img.getHeight();
//        double theta = Math.toRadians(angle);
//        int newW = (angle == 180) ? w : h;
//        int newH = (angle == 180) ? h : w;
//
//        BufferedImage out = new BufferedImage(newW, newH, img.getType() == 0 ? BufferedImage.TYPE_INT_ARGB : img.getType());
//        Graphics2D g2 = out.createGraphics();
//        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
//        switch (angle) {
//            case 90 -> {
//                g2.translate(newW, 0);
//                g2.rotate(theta);
//            }
//            case 180 -> {
//                g2.translate(newW, newH);
//                g2.rotate(theta);
//            }
//            case 270 -> {
//                g2.translate(0, newH);
//                g2.rotate(theta);
//            }
//            default -> { /* no-op */ }
//        }
//        g2.drawImage(img, 0, 0, null);
//        g2.dispose();
//        return out;
//    }
//}


//========================================

//package com.rental.service;
//
//import com.google.zxing.BarcodeFormat;
//import com.google.zxing.BinaryBitmap;
//import com.google.zxing.DecodeHintType;
//import com.google.zxing.MultiFormatReader;
//import com.google.zxing.NotFoundException;
//import com.google.zxing.Result;
//import com.google.zxing.WriterException;
//import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
//import com.google.zxing.client.j2se.MatrixToImageWriter;
//import com.google.zxing.common.BitMatrix;
//import com.google.zxing.common.HybridBinarizer;
//import com.google.zxing.oned.Code128Writer;
//import com.google.zxing.qrcode.QRCodeWriter;
//import org.springframework.stereotype.Service;
//
//import javax.imageio.ImageIO;
//import java.awt.*;
//import java.awt.image.BufferedImage;
//import java.io.ByteArrayInputStream;
//import java.io.ByteArrayOutputStream;
//import java.io.IOException;
//import java.util.*;
//import java.util.List;
//
//@Service
//public class BarcodeService {
//
//    /** Backward compatible (kept). */
//    public byte[] toPng(String code, String format, int size) {
//        try {
//            BitMatrix matrix;
//            if ("QR".equalsIgnoreCase(format)) {
//                matrix = new QRCodeWriter().encode(code, com.google.zxing.BarcodeFormat.QR_CODE, size, size);
//            } else {
//                matrix = new Code128Writer().encode(code, BarcodeFormat.CODE_128, size, (int) (size * 0.35));
//            }
//            ByteArrayOutputStream baos = new ByteArrayOutputStream();
//            MatrixToImageWriter.writeToStream(matrix, "PNG", baos);
//            return baos.toByteArray();
//        } catch (WriterException | IOException e) {
//            throw new RuntimeException("Failed to render barcode", e);
//        }
//    }
//
//    /** Convenience: 600×160 bars, auto-fit HRI (full data). */
//    public byte[] toCode128PngWithText(String data) {
//        return toCode128PngWithText(data, 600, 160, 24, null, 2);
//    }
//
//    /**
//     * Render Code-128 with auto-fit HRI text (wrap and/or middle-ellipsize).
//     *
//     * @param data        full data encoded in bars (e.g., http://.../r/scan/{token})
//     * @param width       image width (900–1200 is better for long URLs)
//     * @param barHeight   height of bar region (e.g., 150–220)
//     * @param fontSize    starting font size; will shrink if needed (min 12)
//     * @param hriOverride if non-null, show this under bars (bars still encode full data)
//     * @param maxLines    max HRI lines (1 or 2 recommended)
//     */
//    public byte[] toCode128PngWithText(String data, int width, int barHeight, int fontSize,
//                                       String hriOverride, int maxLines) {
//        try {
//            // 1) Generate bars
//            BitMatrix matrix = new Code128Writer().encode(data, BarcodeFormat.CODE_128, width, barHeight);
//            BufferedImage bars = MatrixToImageWriter.toBufferedImage(matrix);
//
//            // 2) HRI to show (human readable)
//            String hri = (hriOverride != null && !hriOverride.isBlank()) ? hriOverride : data;
//
//            // 3) Layout constants
//            int leftRightPadding = 10;
//            int topPadding = 10;
//            int gap = 6;
//            int bottomPadding = 12;
//            int availableWidth = width - (leftRightPadding * 2);
//
//            // 4) Try fonts and wrapping until HRI fits
//            int tryFont = Math.max(14, Math.min(fontSize, 28)); // keep readable
//            Font drawFont = pickReadableFont(tryFont);
//            List<String> lines = new ArrayList<>();
//            FontMetrics fmRef = null;
//
//            while (true) {
//                Font fontCandidate = pickReadableFont(tryFont);
//
//                BufferedImage tmp = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
//                Graphics2D g2 = tmp.createGraphics();
//                g2.setFont(fontCandidate);
//                FontMetrics fmLocal = g2.getFontMetrics();
//                List<String> wrapped = wrapHri(hri, fmLocal, availableWidth, maxLines);
//                boolean tooWide = false;
//                for (String s : wrapped) {
//                    if (fmLocal.stringWidth(s) > availableWidth) {
//                        tooWide = true;
//                        break;
//                    }
//                }
//                g2.dispose();
//
//                // accept current candidate
//                drawFont = fontCandidate;
//                lines = wrapped;
//                fmRef = fmLocal;
//
//                if (!tooWide) break;
//                if (tryFont <= 12) break; // stop shrinking further
//                tryFont--;
//            }
//
//            int textBlockHeight = (lines.isEmpty() ? 0 : fmRef.getAscent() * lines.size());
//            int totalHeight = topPadding + barHeight + (lines.isEmpty() ? 0 : (gap + textBlockHeight)) + bottomPadding;
//
//            // 5) Compose final image
//            BufferedImage out = new BufferedImage(width, totalHeight, BufferedImage.TYPE_INT_RGB);
//            Graphics2D g = out.createGraphics();
//
//            // background
//            g.setColor(Color.WHITE);
//            g.fillRect(0, 0, width, totalHeight);
//
//            // bars
//            g.drawImage(bars, 0, topPadding, null);
//
//            // HRI
//            if (!lines.isEmpty()) {
//                g.setFont(drawFont);
//                g.setColor(Color.BLACK);
//                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
//                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
//                int y = topPadding + barHeight + gap + fmRef.getAscent();
//                for (String line : lines) {
//                    int w = fmRef.stringWidth(line);
//                    int x = Math.max(leftRightPadding, (width - w) / 2);
//                    g.drawString(line, x, y);
//                    y += fmRef.getAscent();
//                }
//            }
//
//            g.dispose();
//            ByteArrayOutputStream baos = new ByteArrayOutputStream();
//            ImageIO.write(out, "PNG", baos);
//            return baos.toByteArray();
//
//        } catch (Exception e) {
//            throw new RuntimeException("Failed to render Code128 with text", e);
//        }
//    }
//
//    /** Decode a (Code-128, etc.) barcode image into its text. */
//    public String decodeBarcode(byte[] imageBytes) {
//        try {
//            BufferedImage img = ImageIO.read(new ByteArrayInputStream(imageBytes));
//            if (img == null) {
//                throw new IllegalArgumentException("Unsupported or empty image");
//            }
//            BufferedImageLuminanceSource source = new BufferedImageLuminanceSource(img);
//            BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(source));
//
//            Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
//            hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
//            // Prefer common US linear formats; MultiFormatReader will fall back gracefully.
//            hints.put(DecodeHintType.POSSIBLE_FORMATS, Arrays.asList(
//                    BarcodeFormat.CODE_128,
//                    BarcodeFormat.CODE_39,
//                    BarcodeFormat.ITF,
//                    BarcodeFormat.EAN_13,
//                    BarcodeFormat.UPC_A
//            ));
//
//            Result result = new MultiFormatReader().decode(bitmap, hints);
//            return result.getText();
//        } catch (NotFoundException nf) {
//            throw new IllegalArgumentException("No barcode detected in image");
//        } catch (IOException io) {
//            throw new RuntimeException("Failed to read image for decoding", io);
//        }
//    }
//
//    // ---------- helpers ----------
//
//    /** Pick a readable, common font stack (US). */
//    private static Font pickReadableFont(int size) {
//        String[] preferred = new String[]{"Arial", "Helvetica", "SansSerif", "Courier New", "Monospaced"};
//        for (String name : preferred) {
//            Font f = new Font(name, Font.PLAIN, size);
//            if (f.getFamily() != null) return f;
//        }
//        return new Font("SansSerif", Font.PLAIN, size);
//    }
//
//    /** Wrap HRI to <= maxLines using friendly breakpoints; ellipsize if still long. */
//    private static List<String> wrapHri(String s, FontMetrics fm, int maxWidth, int maxLines) {
//        List<String> out = new ArrayList<>();
//        if (s == null || s.isBlank()) return out;
//        String text = s.trim();
//
//        // If single line fits or only one line allowed
//        if (fm.stringWidth(text) <= maxWidth || maxLines <= 1) {
//            out.add(fitOrEllipsize(text, fm, maxWidth));
//            return out;
//        }
//
//        // Try to split into two lines at a friendly breakpoint near middle
//        int mid = text.length() / 2;
//        int split = findSplitIndex(text, mid);
//        if (split > 0) {
//            String left = text.substring(0, split);
//            String right = text.substring(split);
//            left = fitOrEllipsize(left, fm, maxWidth);
//            right = fitOrEllipsize(right, fm, maxWidth);
//            out.add(left);
//            out.add(right);
//            if (out.size() > maxLines) {
//                out = out.subList(0, maxLines);
//            }
//            return out;
//        }
//
//        // Fallback: hard wrap
//        String current = "";
//        for (int i = 0; i < text.length(); i++) {
//            String next = current + text.charAt(i);
//            if (fm.stringWidth(next) > maxWidth) {
//                out.add(current);
//                current = String.valueOf(text.charAt(i));
//                if (out.size() == maxLines - 1) break;
//            } else {
//                current = next;
//            }
//        }
//        if (!current.isEmpty() && out.size() < maxLines) out.add(fitOrEllipsize(current, fm, maxWidth));
//        return out;
//    }
//
//    /** Find split point on nice characters around the middle. */
//    private static int findSplitIndex(String s, int around) {
//        if (s == null || s.isEmpty()) return -1;
//        String breaks = "/&=?-._";
//        for (int delta = 0; delta < Math.min(around, s.length() - around); delta++) {
//            int left = around - delta;
//            int right = around + delta;
//            if (left > 0 && breaks.indexOf(s.charAt(left)) >= 0) return left;
//            if (right < s.length() && breaks.indexOf(s.charAt(right)) >= 0) return right + 1;
//        }
//        return -1;
//    }
//
//    /** Ellipsize the middle until the string fits within maxWidth. */
//    private static String fitOrEllipsize(String s, FontMetrics fm, int maxWidth) {
//        if (fm.stringWidth(s) <= maxWidth) return s;
//        String ell = "…";
//        int head = Math.max(6, s.length() / 3);
//        int tail = Math.max(6, s.length() / 3);
//        String candidate = s.substring(0, head) + ell + s.substring(s.length() - tail);
//        if (fm.stringWidth(candidate) <= maxWidth) return candidate;
//
//        while (head > 4 && tail > 4) {
//            head--;
//            candidate = s.substring(0, head) + ell + s.substring(s.length() - tail);
//            if (fm.stringWidth(candidate) <= maxWidth) return candidate;
//            tail--;
//        }
//
//        // last resort
//        int approxChars = Math.max(1, maxWidth / Math.max(1, fm.charWidth('W')));
//        return s.substring(0, Math.min(s.length(), approxChars)) + ell;
//    }
//}

//=====================================

//package com.rental.service;
//
//import com.google.zxing.BarcodeFormat;
//import com.google.zxing.MultiFormatReader;
//import com.google.zxing.Result;
//import com.google.zxing.WriterException;
//import com.google.zxing.common.BitMatrix;
//import com.google.zxing.DecodeHintType;
//import com.google.zxing.client.j2se.MatrixToImageWriter;
//import com.google.zxing.oned.Code128Writer;
//import com.google.zxing.qrcode.QRCodeWriter;
//import com.google.zxing.common.HybridBinarizer;
//import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
//
//import org.springframework.stereotype.Service;
//
//import javax.imageio.ImageIO;
//import java.awt.*;
//import java.awt.image.BufferedImage;
//import java.io.ByteArrayInputStream;
//import java.io.ByteArrayOutputStream;
//import java.io.IOException;
//import java.util.*;
//
///**
// * Barcode generation + decoding utilities.
// */
//@Service
//public class BarcodeService {
//
//    /**
//     * Backward compatible generator (kept).
//     * NOTE: No human-readable text under bars for CODE128.
//     */
//    public byte[] toPng(String code, String format, int size) {
//        try {
//            BitMatrix matrix;
//            if ("QR".equalsIgnoreCase(format)) {
//                matrix = new QRCodeWriter().encode(code, BarcodeFormat.QR_CODE, size, size);
//            } else {
//                matrix = new Code128Writer().encode(code, BarcodeFormat.CODE_128, size, (int) (size * 0.35));
//            }
//            ByteArrayOutputStream baos = new ByteArrayOutputStream();
//            MatrixToImageWriter.writeToStream(matrix, "PNG", baos);
//            return baos.toByteArray();
//        } catch (WriterException | IOException e) {
//            throw new RuntimeException("Failed to render barcode", e);
//        }
//    }
//
//    /**
//     * Proper Code-128 with HRI (human-readable text).
//     * width=600, barHeight=160, fontSize=24
//     */
//    public byte[] toCode128PngWithText(String code) {
//        return toCode128PngWithText(code, 600, 160, 24);
//    }
//
//    public byte[] toCode128PngWithText(String code, int width, int barHeight, int fontSize) {
//        try {
//            BitMatrix matrix = new Code128Writer().encode(code, BarcodeFormat.CODE_128, width, barHeight);
//            BufferedImage bars = MatrixToImageWriter.toBufferedImage(matrix);
//
//            int topPadding = 10, gap = 6, bottomPadding = 10;
//
//            BufferedImage tmp = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
//            Graphics2D tg = tmp.createGraphics();
//            Font font = pickReadableFont(fontSize);
//            tg.setFont(font);
//            FontMetrics fm = tg.getFontMetrics();
//            int textHeight = fm.getAscent();
//            tg.dispose();
//
//            int totalHeight = topPadding + barHeight + gap + textHeight + bottomPadding;
//            BufferedImage out = new BufferedImage(width, totalHeight, BufferedImage.TYPE_INT_RGB);
//            Graphics2D g = out.createGraphics();
//            g.setColor(Color.WHITE);
//            g.fillRect(0, 0, width, totalHeight);
//
//            g.drawImage(bars, 0, topPadding, null);
//
//            g.setFont(font);
//            g.setColor(Color.BLACK);
//            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
//            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
//            int textWidth = g.getFontMetrics().stringWidth(code);
//            int textX = Math.max(0, (width - textWidth) / 2);
//            int textY = topPadding + barHeight + gap + g.getFontMetrics().getAscent();
//            g.drawString(code, textX, textY);
//            g.dispose();
//
//            ByteArrayOutputStream baos = new ByteArrayOutputStream();
//            ImageIO.write(out, "PNG", baos);
//            return baos.toByteArray();
//        } catch (Exception e) {
//            throw new RuntimeException("Failed to render Code128 with text", e);
//        }
//    }
//
//    private static Font pickReadableFont(int size) {
//        String[] preferred = new String[] { "Arial", "Helvetica", "SansSerif", "Courier New", "Monospaced" };
//        for (String name : preferred) {
//            Font f = new Font(name, Font.PLAIN, size);
//            if (f.getFamily() != null) return f;
//        }
//        return new Font("SansSerif", Font.PLAIN, size);
//    }
//
//    // ------------------------------------------------------------------------
//    // NEW: decode barcode data from image bytes (Code128, others, QR fallback)
//    // ------------------------------------------------------------------------
//    public Optional<String> decodeBarcode(byte[] imageBytes) {
//        if (imageBytes == null || imageBytes.length == 0) return Optional.empty();
//        try (ByteArrayInputStream in = new ByteArrayInputStream(imageBytes)) {
//            BufferedImage img = ImageIO.read(in);
//            if (img == null) return Optional.empty();
//
//            var source = new BufferedImageLuminanceSource(img);
//            var bitmap = new com.google.zxing.BinaryBitmap(new HybridBinarizer(source));
//
//            Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
//            hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
//            hints.put(DecodeHintType.POSSIBLE_FORMATS, Arrays.asList(
//                    BarcodeFormat.CODE_128, BarcodeFormat.CODE_39,
//                    BarcodeFormat.EAN_13, BarcodeFormat.EAN_8,
//                    BarcodeFormat.UPC_A, BarcodeFormat.QR_CODE
//            ));
//
//            Result result = new MultiFormatReader().decode(bitmap, hints);
//            return Optional.ofNullable(result.getText());
//        } catch (Exception ignore) {
//            return Optional.empty();
//        }
//    }
//}


//==============================================

//package com.rental.service;
//
//import com.google.zxing.BarcodeFormat;
//import com.google.zxing.WriterException;
//import com.google.zxing.common.BitMatrix;
//import com.google.zxing.oned.Code128Writer;
//import com.google.zxing.qrcode.QRCodeWriter;
//import com.google.zxing.client.j2se.MatrixToImageWriter;
//import org.springframework.stereotype.Service;
//
//import java.awt.*;
//import java.awt.image.BufferedImage;
//import java.io.ByteArrayOutputStream;
//import java.io.IOException;
//import javax.imageio.ImageIO;
//
//@Service
//public class BarcodeService {
//
//    /**
//     * Backward compatible method (kept exactly as you had).
//     * NOTE: This does NOT print human-readable text for CODE128.
//     */
//    public byte[] toPng(String code, String format, int size) {
//        try {
//            BitMatrix matrix;
//            if ("QR".equalsIgnoreCase(format)) {
//                matrix = new QRCodeWriter().encode(code, BarcodeFormat.QR_CODE, size, size);
//            } else {
//                matrix = new Code128Writer().encode(code, BarcodeFormat.CODE_128, size, (int) (size * 0.35));
//            }
//            ByteArrayOutputStream baos = new ByteArrayOutputStream();
//            MatrixToImageWriter.writeToStream(matrix, "PNG", baos);
//            return baos.toByteArray();
//        } catch (WriterException | IOException e) {
//            throw new RuntimeException("Failed to render barcode", e);
//        }
//    }
//
//    /**
//     * NEW: Render a proper Code-128 barcode WITH human-readable text (HRI) under the bars.
//     * This is what you should use for emails and printing in the US.
//     *
//     * @param code the data to encode
//     * @param width overall image width (e.g., 600)
//     * @param barHeight bar region height (e.g., 160)
//     * @param fontSize point size for the HRI text (e.g., 22~26)
//     */
//    public byte[] toCode128PngWithText(String code, int width, int barHeight, int fontSize) {
//        try {
//            // 1) Generate the bars
//            BitMatrix matrix = new Code128Writer().encode(code, BarcodeFormat.CODE_128, width, barHeight);
//            BufferedImage bars = MatrixToImageWriter.toBufferedImage(matrix);
//
//            // 2) Compose a taller image: bars + gap + HRI text + padding
//            int topPadding = 10;
//            int gap = 6;
//            int bottomPadding = 10;
//
//            // Prepare graphics to measure text
//            BufferedImage tmp = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
//            Graphics2D tg = tmp.createGraphics();
//            Font font = pickReadableFont(fontSize);
//            tg.setFont(font);
//            FontMetrics fm = tg.getFontMetrics();
//            int textHeight = fm.getAscent(); // baseline ascent is what we need to fit
//            tg.dispose();
//
//            int totalHeight = topPadding + barHeight + gap + textHeight + bottomPadding;
//
//            BufferedImage out = new BufferedImage(width, totalHeight, BufferedImage.TYPE_INT_RGB);
//            Graphics2D g = out.createGraphics();
//            // White background
//            g.setColor(Color.WHITE);
//            g.fillRect(0, 0, width, totalHeight);
//
//            // Draw bars
//            g.drawImage(bars, 0, topPadding, null);
//
//            // Draw HRI text centered
//            g.setFont(font);
//            g.setColor(Color.BLACK);
//            // enable quality text rendering
//            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
//            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
//
//            FontMetrics metrics = g.getFontMetrics();
//            int textWidth = metrics.stringWidth(code);
//            int textX = Math.max(0, (width - textWidth) / 2);
//            int textY = topPadding + barHeight + gap + metrics.getAscent();
//            g.drawString(code, textX, textY);
//
//            g.dispose();
//
//            ByteArrayOutputStream baos = new ByteArrayOutputStream();
//            ImageIO.write(out, "PNG", baos);
//            return baos.toByteArray();
//        } catch (Exception e) {
//            throw new RuntimeException("Failed to render Code128 with text", e);
//        }
//    }
//
//    /**
//     * Convenience overload with sensible defaults for email/print.
//     * width=600, barHeight=160, fontSize=24
//     */
//    public byte[] toCode128PngWithText(String code) {
//        return toCode128PngWithText(code, 600, 160, 24);
//    }
//
//    /** Pick a readable, common font stack. */
//    private static Font pickReadableFont(int size) {
//        // US deployments often use Arial/Helvetica; fall back to a monospaced font if missing.
//        String[] preferred = new String[] { "Arial", "Helvetica", "SansSerif", "Courier New", "Monospaced" };
//        for (String name : preferred) {
//            Font f = new Font(name, Font.PLAIN, size);
//            if (f.getFamily() != null) return f;
//        }
//        return new Font("SansSerif", Font.PLAIN, size);
//    }
//}
//
//
//
////================================
//
////package com.rental.service;
////
////import com.google.zxing.BarcodeFormat;
////import com.google.zxing.WriterException;
////import com.google.zxing.common.BitMatrix;
////import com.google.zxing.oned.Code128Writer;
////import com.google.zxing.qrcode.QRCodeWriter;
////import com.google.zxing.client.j2se.MatrixToImageWriter;
////import org.springframework.stereotype.Service;
////import java.io.ByteArrayOutputStream; import java.io.IOException;
////
////@Service
////public class BarcodeService {
////    public byte[] toPng(String code, String format, int size) {
////        try {
////            BitMatrix matrix;
////            if ("QR".equalsIgnoreCase(format)) {
////                matrix = new QRCodeWriter().encode(code, BarcodeFormat.QR_CODE, size, size);
////            } else {
////                matrix = new Code128Writer().encode(code, BarcodeFormat.CODE_128, size, (int)(size*0.35));
////            }
////            ByteArrayOutputStream baos = new ByteArrayOutputStream();
////            MatrixToImageWriter.writeToStream(matrix, "PNG", baos);
////            return baos.toByteArray();
////        } catch (WriterException | IOException e) {
////            throw new RuntimeException("Failed to render barcode", e);
////        }
////    }
////}
