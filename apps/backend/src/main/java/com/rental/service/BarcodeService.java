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