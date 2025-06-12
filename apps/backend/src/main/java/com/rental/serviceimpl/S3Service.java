package com.rental.serviceimpl;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.CannedAccessControlList;
import com.amazonaws.services.s3.model.ObjectMetadata;
import com.amazonaws.services.s3.model.PutObjectRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@Service
public class S3Service {

    private static final Logger logger = LoggerFactory.getLogger(S3Service.class);

    @Autowired
    private AmazonS3 s3Client;

    @Value("${aws.s3.bucket.name}")
    private String bucketName;

    @Value("${image.base.url}")
    private String imageBaseUrl; // For product images and general images
    
    @Value("${about.us.image.base.url}")
    private String aboutUsImageBaseUrl; // For about-us-images specifically

    public String uploadFile(MultipartFile file, String folder) throws IOException {
        String originalFilename = file.getOriginalFilename();
        String fileExtension = getFileExtension(originalFilename);
        String fileName = UUID.randomUUID().toString() + "." + fileExtension;
        String keyName = folder + "/" + fileName; // e.g., "product-images/uuid.jpg" or "about-us-images/uuid.jpg"

        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentLength(file.getSize());
        metadata.setContentType(file.getContentType());

        try {
            PutObjectRequest putObjectRequest = new PutObjectRequest(bucketName, keyName, file.getInputStream(), metadata)
                    .withCannedAcl(CannedAccessControlList.PublicRead); // Makes the object publicly readable

            s3Client.putObject(putObjectRequest);
            logger.info("File uploaded successfully to S3: {}", keyName);

            // Construct the public URL for the uploaded file
            // You might want to use CloudFront URL here if integrated
            if ("product-images".equals(folder)) {
                return imageBaseUrl + keyName;
            } else if ("about-us-images".equals(folder)) {
                return aboutUsImageBaseUrl + keyName;
            }
            return s3Client.getUrl(bucketName, keyName).toString(); // Fallback
        } catch (IOException e) {
            logger.error("Failed to upload file to S3: {}", keyName, e);
            throw e;
        }
    }

    public void deleteFile(String fileUrl) {
        try {
            // Extract the key name from the URL
            // This assumes the URL format like: https://bucket.s3.region.amazonaws.com/folder/filename
            String keyName = fileUrl.substring(fileUrl.indexOf(".com/") + 5); 
            s3Client.deleteObject(bucketName, keyName);
            logger.info("File deleted successfully from S3: {}", keyName);
        } catch (Exception e) {
            logger.error("Failed to delete file from S3: {}", fileUrl, e);
        }
    }

    private String getFileExtension(String filename) {
        int dotIndex = filename.lastIndexOf('.');
        return (dotIndex == -1) ? "" : filename.substring(dotIndex + 1);
    }
}