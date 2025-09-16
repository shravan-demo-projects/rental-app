package com.rental.serviceimpl;

import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.CannedAccessControlList;
import com.amazonaws.services.s3.model.ObjectMetadata;
import com.amazonaws.services.s3.model.PutObjectRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class S3Service {

    private static final Logger logger = LoggerFactory.getLogger(S3Service.class);

    @Value("${aws.s3.bucket.name}")
    private String bucketName;

    @Value("${image.base.url}")
    private String imageBaseUrl;

    @Value("${about.us.image.base.url}")
    private String aboutUsImageBaseUrl;

    @Value("${barcode.image.base.url:}")
    private String barcodeImageBaseUrl;

    @Value("${delivery.proof.image.base.url:}")
    private String deliveryProofImageBaseUrl;

    @Value("${spring.profiles.active:}")
    private String activeProfile;

    // Local disk paths for different folders
    private static final String LOCAL_PRODUCT_IMAGES_DIR = "C:/uploads/product-images/";
    private static final String LOCAL_ABOUT_US_DIR = "C:/uploads/about-us-images/";
    private static final String LOCAL_BARCODES_DIR = "C:/uploads/barcodes/";
    private static final String LOCAL_DELIVERY_PROOFS_DIR = "C:/uploads/delivery-proofs/";

    private final AmazonS3 s3Client;

    public S3Service(AmazonS3 s3Client) {
        this.s3Client = s3Client;
    }

    public String uploadFile(MultipartFile file, String folder) throws IOException {
        String originalFilename = file.getOriginalFilename();
        String fileExtension = getFileExtension(originalFilename);
        String fileName = UUID.randomUUID().toString() + (fileExtension.isEmpty() ? "" : "." + fileExtension);

        if ("local".equalsIgnoreCase(activeProfile)) {
            switch (folder) {
                case "about-us-images" -> {
                    ensureDir(LOCAL_ABOUT_US_DIR);
                    Files.copy(file.getInputStream(), Paths.get(LOCAL_ABOUT_US_DIR + fileName), StandardCopyOption.REPLACE_EXISTING);
                    logger.info("File saved locally: {}{}", LOCAL_ABOUT_US_DIR, fileName);
                    return aboutUsImageBaseUrl + fileName;
                }
                case "product-images" -> {
                    ensureDir(LOCAL_PRODUCT_IMAGES_DIR);
                    Files.copy(file.getInputStream(), Paths.get(LOCAL_PRODUCT_IMAGES_DIR + fileName), StandardCopyOption.REPLACE_EXISTING);
                    logger.info("File saved locally: {}{}", LOCAL_PRODUCT_IMAGES_DIR, fileName);
                    return imageBaseUrl + fileName;
                }
                case "barcodes" -> {
                    ensureDir(LOCAL_BARCODES_DIR);
                    Files.copy(file.getInputStream(), Paths.get(LOCAL_BARCODES_DIR + fileName), StandardCopyOption.REPLACE_EXISTING);
                    logger.info("File saved locally: {}{}", LOCAL_BARCODES_DIR, fileName);
                    return barcodeImageBaseUrl + fileName;
                }
                case "delivery-proofs" -> {
                    ensureDir(LOCAL_DELIVERY_PROOFS_DIR);
                    Files.copy(file.getInputStream(), Paths.get(LOCAL_DELIVERY_PROOFS_DIR + fileName), StandardCopyOption.REPLACE_EXISTING);
                    logger.info("File saved locally: {}{}", LOCAL_DELIVERY_PROOFS_DIR, fileName);
                    return deliveryProofImageBaseUrl + fileName;
                }
            }
        }
        String keyName = folder + "/" + fileName;
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentLength(file.getSize());
        metadata.setContentType(file.getContentType());

        try {
            PutObjectRequest putObjectRequest = new PutObjectRequest(bucketName, keyName, file.getInputStream(), metadata)
                    .withCannedAcl(CannedAccessControlList.PublicRead);

            s3Client.putObject(putObjectRequest);
            logger.info("File uploaded successfully to S3: {}", keyName);

            return urlForFolder(folder, keyName);
        } catch (IOException e) {
            logger.error("Failed to upload file to S3: {}", keyName, e);
            throw e;
        }
    }

    public String uploadBytes(byte[] bytes, String folder, String contentType, String filenameHint) {
        String safeName = (filenameHint == null || filenameHint.isBlank())
                ? UUID.randomUUID().toString() + ".bin"
                : filenameHint;

        if ("local".equalsIgnoreCase(activeProfile)) {
            try {
                Path outPath;
                String baseUrl;
                switch (folder) {
                    case "barcodes" -> {
                        ensureDir(LOCAL_BARCODES_DIR);
                        outPath = Paths.get(LOCAL_BARCODES_DIR + safeName);
                        baseUrl = barcodeImageBaseUrl;
                    }
                    case "delivery-proofs" -> {
                        ensureDir(LOCAL_DELIVERY_PROOFS_DIR);
                        outPath = Paths.get(LOCAL_DELIVERY_PROOFS_DIR + safeName);
                        baseUrl = deliveryProofImageBaseUrl;
                    }
                    case "product-images" -> {
                        ensureDir(LOCAL_PRODUCT_IMAGES_DIR);
                        outPath = Paths.get(LOCAL_PRODUCT_IMAGES_DIR + safeName);
                        baseUrl = imageBaseUrl;
                    }
                    case "about-us-images" -> {
                        ensureDir(LOCAL_ABOUT_US_DIR);
                        outPath = Paths.get(LOCAL_ABOUT_US_DIR + safeName);
                        baseUrl = aboutUsImageBaseUrl;
                    }
                    default -> {
                        ensureDir(LOCAL_BARCODES_DIR);
                        outPath = Paths.get(LOCAL_BARCODES_DIR + safeName);
                        baseUrl = barcodeImageBaseUrl;
                    }
                }
                Files.write(outPath, bytes);
                logger.info("Bytes saved locally: {}", outPath);
                return baseUrl + outPath.getFileName();
            } catch (IOException e) {
                logger.error("Local uploadBytes failed", e);
                throw new RuntimeException("Local uploadBytes failed", e);
            }
        }

        String keyName = folder + "/" + safeName;
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentLength(bytes.length);
        if (contentType != null && !contentType.isBlank()) {
            metadata.setContentType(contentType);
        }

        try (ByteArrayInputStream bais = new ByteArrayInputStream(bytes)) {
            PutObjectRequest putObjectRequest = new PutObjectRequest(bucketName, keyName, bais, metadata)
                    .withCannedAcl(CannedAccessControlList.PublicRead);
            s3Client.putObject(putObjectRequest);
            logger.info("Bytes uploaded successfully to S3: {}", keyName);
            return urlForFolder(folder, keyName);
        } catch (IOException e) {
            logger.error("Failed to upload bytes to S3: {}", keyName, e);
            throw new RuntimeException("S3 upload failed", e);
        }
    }

    public void deleteFile(String fileUrl) {
        try {
            String keyName = fileUrl.substring(fileUrl.indexOf(".com/") + 5);
            s3Client.deleteObject(bucketName, keyName);
            logger.info("File deleted successfully from S3: {}", keyName);
        } catch (Exception e) {
            logger.error("Failed to delete file from S3: {}", fileUrl, e);
        }
    }

    private String getFileExtension(String filename) {
        if (filename == null) return "";
        int dotIndex = filename.lastIndexOf('.');
        return (dotIndex == -1) ? "" : filename.substring(dotIndex + 1);
    }

    private String urlForFolder(String folder, String keyName) {
        if ("product-images".equals(folder) && notBlank(imageBaseUrl)) {
            return imageBaseUrl + keyName.substring("product-images/".length());
        } else if ("about-us-images".equals(folder) && notBlank(aboutUsImageBaseUrl)) {
            return aboutUsImageBaseUrl + keyName.substring("about-us-images/".length());
        } else if ("barcodes".equals(folder) && notBlank(barcodeImageBaseUrl)) {
            return barcodeImageBaseUrl + keyName.substring("barcodes/".length());
        } else if ("delivery-proofs".equals(folder) && notBlank(deliveryProofImageBaseUrl)) {
            return deliveryProofImageBaseUrl + keyName.substring("delivery-proofs/".length());
        }
        return s3Client.getUrl(bucketName, keyName).toString();
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    private static void ensureDir(String dir) throws IOException {
        Files.createDirectories(Paths.get(dir));
    }
}


//================================

//package com.rental.serviceimpl;
//
//import com.amazonaws.services.s3.AmazonS3;
//import com.amazonaws.services.s3.model.CannedAccessControlList;
//import com.amazonaws.services.s3.model.ObjectMetadata;
//import com.amazonaws.services.s3.model.PutObjectRequest;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.stereotype.Service;
//import org.springframework.web.multipart.MultipartFile;
//import java.io.ByteArrayInputStream;
//import java.io.IOException;
//import java.nio.file.Files;
//import java.nio.file.Paths;
//import java.nio.file.StandardCopyOption;
//import java.util.UUID;
//
//@Service
//public class S3Service {
//
//    private static final Logger logger = LoggerFactory.getLogger(S3Service.class);
//
//    @Value("${aws.s3.bucket.name}")
//    private String bucketName;
//
//    @Value("${image.base.url}")
//    private String imageBaseUrl;
//
//    @Value("${about.us.image.base.url}")
//    private String aboutUsImageBaseUrl;
//
//    @Value("${barcode.image.base.url:}")
//    private String barcodeImageBaseUrl;
//
//    @Value("${delivery.proof.image.base.url:}")
//    private String deliveryProofImageBaseUrl;
//
//    @Value("${spring.profiles.active:}")
//    private String activeProfile;
//
//    // Local disk paths for different folders
//    private static final String LOCAL_PRODUCT_IMAGES_DIR   = "C:/uploads/product-images/";
//    private static final String LOCAL_ABOUT_US_DIR         = "C:/uploads/about-us-images/";
//    private static final String LOCAL_BARCODES_DIR         = "C:/uploads/barcodes/";
//    private static final String LOCAL_DELIVERY_PROOFS_DIR  = "C:/uploads/delivery-proofs/";
//
//    private final AmazonS3 s3Client;
//
//    public S3Service(AmazonS3 s3Client) {
//        this.s3Client = s3Client;
//    }
//
//    public String uploadFile(MultipartFile file, String folder) throws IOException {
//        String originalFilename = file.getOriginalFilename();
//        String fileExtension = getFileExtension(originalFilename);
//        String fileName = UUID.randomUUID().toString() + (fileExtension.isEmpty() ? "" : "." + fileExtension);
//
//        // LOCAL DISK
//        if ("local".equalsIgnoreCase(activeProfile)) {
//            if ("about-us-images".equals(folder)) {
//                Files.createDirectories(Paths.get(LOCAL_ABOUT_US_DIR));
//                Files.copy(file.getInputStream(), Paths.get(LOCAL_ABOUT_US_DIR + fileName), StandardCopyOption.REPLACE_EXISTING);
//                logger.info("File saved locally: {}{}", LOCAL_ABOUT_US_DIR, fileName);
//                return aboutUsImageBaseUrl + fileName;
//            } else if ("product-images".equals(folder)) {
//                Files.createDirectories(Paths.get(LOCAL_PRODUCT_IMAGES_DIR));
//                Files.copy(file.getInputStream(), Paths.get(LOCAL_PRODUCT_IMAGES_DIR + fileName), StandardCopyOption.REPLACE_EXISTING);
//                logger.info("File saved locally: {}{}", LOCAL_PRODUCT_IMAGES_DIR, fileName);
//                return imageBaseUrl + fileName;
//            } else if ("barcodes".equals(folder)) {
//                Files.createDirectories(Paths.get(LOCAL_BARCODES_DIR));
//                Files.copy(file.getInputStream(), Paths.get(LOCAL_BARCODES_DIR + fileName), StandardCopyOption.REPLACE_EXISTING);
//                logger.info("File saved locally: {}{}", LOCAL_BARCODES_DIR, fileName);
//                return barcodeImageBaseUrl + fileName;
//            } else if ("delivery-proofs".equals(folder)) {
//                Files.createDirectories(Paths.get(LOCAL_DELIVERY_PROOFS_DIR));
//                Files.copy(file.getInputStream(), Paths.get(LOCAL_DELIVERY_PROOFS_DIR + fileName), StandardCopyOption.REPLACE_EXISTING);
//                logger.info("File saved locally: {}{}", LOCAL_DELIVERY_PROOFS_DIR, fileName);
//                return deliveryProofImageBaseUrl + fileName;
//            }
//        }
//
//        // S3 (default)
//        String keyName = folder + "/" + fileName;
//        ObjectMetadata metadata = new ObjectMetadata();
//        metadata.setContentLength(file.getSize());
//        metadata.setContentType(file.getContentType());
//
//        try {
//            PutObjectRequest putObjectRequest = new PutObjectRequest(bucketName, keyName, file.getInputStream(), metadata)
//                    .withCannedAcl(CannedAccessControlList.PublicRead);
//            s3Client.putObject(putObjectRequest);
//            logger.info("File uploaded successfully to S3: {}", keyName);
//            return urlForFolder(folder, keyName);
//        } catch (IOException e) {
//            logger.error("Failed to upload file to S3: {}", keyName, e);
//            throw e;
//        }
//    }
//
//    // UPDATED: respects local profile & folders for raw bytes
//    public String uploadBytes(byte[] bytes, String folder, String contentType, String filenameHint) {
//        String safeName = (filenameHint == null || filenameHint.isBlank())
//                ? UUID.randomUUID().toString()
//                : filenameHint;
//
//        // LOCAL
//        if ("local".equalsIgnoreCase(activeProfile)) {
//            try {
//                if ("product-images".equals(folder)) {
//                    Files.createDirectories(Paths.get(LOCAL_PRODUCT_IMAGES_DIR));
//                    Files.write(Paths.get(LOCAL_PRODUCT_IMAGES_DIR, safeName), bytes);
//                    return imageBaseUrl + safeName;
//                } else if ("about-us-images".equals(folder)) {
//                    Files.createDirectories(Paths.get(LOCAL_ABOUT_US_DIR));
//                    Files.write(Paths.get(LOCAL_ABOUT_US_DIR, safeName), bytes);
//                    return aboutUsImageBaseUrl + safeName;
//                } else if ("barcodes".equals(folder)) {
//                    Files.createDirectories(Paths.get(LOCAL_BARCODES_DIR));
//                    Files.write(Paths.get(LOCAL_BARCODES_DIR, safeName), bytes);
//                    return barcodeImageBaseUrl + safeName;
//                } else if ("delivery-proofs".equals(folder)) {
//                    Files.createDirectories(Paths.get(LOCAL_DELIVERY_PROOFS_DIR));
//                    Files.write(Paths.get(LOCAL_DELIVERY_PROOFS_DIR, safeName), bytes);
//                    return deliveryProofImageBaseUrl + safeName;
//                }
//            } catch (IOException e) {
//                throw new RuntimeException("Local write failed", e);
//            }
//        }
//
//        // S3
//        String keyName = folder + "/" + safeName;
//        ObjectMetadata metadata = new ObjectMetadata();
//        metadata.setContentLength(bytes.length);
//        if (contentType != null && !contentType.isBlank()) {
//            metadata.setContentType(contentType);
//        }
//
//        try (ByteArrayInputStream bais = new ByteArrayInputStream(bytes)) {
//            PutObjectRequest putObjectRequest = new PutObjectRequest(bucketName, keyName, bais, metadata)
//                    .withCannedAcl(CannedAccessControlList.PublicRead);
//            s3Client.putObject(putObjectRequest);
//            logger.info("Bytes uploaded successfully to S3: {}", keyName);
//            return urlForFolder(folder, keyName);
//        } catch (IOException e) {
//            logger.error("Failed to upload bytes to S3: {}", keyName, e);
//            throw new RuntimeException("S3 upload failed", e);
//        }
//    }
//
//    public void deleteFile(String fileUrl) {
//        try {
//            String keyName = fileUrl.substring(fileUrl.indexOf(".com/") + 5);
//            s3Client.deleteObject(bucketName, keyName);
//            logger.info("File deleted successfully from S3: {}", keyName);
//        } catch (Exception e) {
//            logger.error("Failed to delete file from S3: {}", fileUrl, e);
//        }
//    }
//
//    private String getFileExtension(String filename) {
//        if (filename == null) return "";
//        int dotIndex = filename.lastIndexOf('.');
//        return (dotIndex == -1) ? "" : filename.substring(dotIndex + 1);
//    }
//
//    private String urlForFolder(String folder, String keyName) {
//        if ("product-images".equals(folder) && notBlank(imageBaseUrl)) {
//            return imageBaseUrl + keyName.substring("product-images/".length());
//        } else if ("about-us-images".equals(folder) && notBlank(aboutUsImageBaseUrl)) {
//            return aboutUsImageBaseUrl + keyName.substring("about-us-images/".length());
//        } else if ("barcodes".equals(folder) && notBlank(barcodeImageBaseUrl)) {
//            return barcodeImageBaseUrl + keyName.substring("barcodes/".length());
//        } else if ("delivery-proofs".equals(folder) && notBlank(deliveryProofImageBaseUrl)) {
//            return deliveryProofImageBaseUrl + keyName.substring("delivery-proofs/".length());
//        }
//        return s3Client.getUrl(bucketName, keyName).toString();
//    }
//
//    private static boolean notBlank(String s) {
//        return s != null && !s.isBlank();
//    }
//}