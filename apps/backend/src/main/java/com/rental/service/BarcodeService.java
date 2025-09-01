package com.rental.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.oned.Code128Writer;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream; import java.io.IOException;

@Service
public class BarcodeService {
    public byte[] toPng(String code, String format, int size) {
        try {
            BitMatrix matrix;
            if ("QR".equalsIgnoreCase(format)) {
                matrix = new QRCodeWriter().encode(code, BarcodeFormat.QR_CODE, size, size);
            } else {
                matrix = new Code128Writer().encode(code, BarcodeFormat.CODE_128, size, (int)(size*0.35));
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", baos);
            return baos.toByteArray();
        } catch (WriterException | IOException e) {
            throw new RuntimeException("Failed to render barcode", e);
        }
    }
}
