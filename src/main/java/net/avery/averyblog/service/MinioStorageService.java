package net.avery.averyblog.service;
import io.minio.*;
import io.minio.http.Method;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
@Service
public class MinioStorageService {
    private final MinioClient minioClient;
    @Value("${minio.bucketName}")
    private String bucketName;
    public MinioStorageService(MinioClient minioClient) {
        this.minioClient = minioClient;
    }
    public enum FileType {
        USER_AVATAR,
        ADMIN_AVATAR,
        ARTICLE_CONTENT,
        ARTICLE_COVER
    }
    public String uploadFile(MultipartFile file, Long userId, FileType fileType, Integer articleId) throws Exception {
        String fileExtension = file.getOriginalFilename().substring(file.getOriginalFilename().lastIndexOf("."));
        String randomFileName = UUID.randomUUID().toString() + fileExtension;
        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        String objectName = "";
        switch (fileType) {
            case USER_AVATAR:
                objectName = String.format("user-avatar/%d/%s/%s", userId, datePath, randomFileName);
                break;
            case ADMIN_AVATAR:
                objectName = String.format("admin-avatar/%d/%s/%s", userId, datePath, randomFileName);
                break;
            case ARTICLE_CONTENT:
                if (articleId == null) {
                    throw new IllegalArgumentException("文章内容图片需要提供articleId");
                }
                objectName = String.format("articles/content/%d/%s/%s", articleId, datePath, randomFileName);
                break;
            case ARTICLE_COVER:
                if (articleId == null) {
                    throw new IllegalArgumentException("文章封面图片需要提供articleId");
                }
                objectName = String.format("articles/cover/%d/%s/%s", articleId, datePath, randomFileName);
                break;
        }
        boolean found = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
        if (!found) {
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
        }
        minioClient.putObject(
                PutObjectArgs.builder()
                        .bucket(bucketName)
                        .object(objectName)
                        .stream(file.getInputStream(), file.getSize(), -1)
                        .contentType(file.getContentType())
                        .build()
        );
        return objectName;
    }
    public String getPresignedUrl(String objectNameOrUrl) throws Exception {
        String objectName;
        if (objectNameOrUrl.startsWith("http://") || objectNameOrUrl.startsWith("https://")) {
            java.net.URL url = new java.net.URL(objectNameOrUrl);
            String path = url.getPath();
            if (path.startsWith("/")) {
                path = path.substring(1);
            }
            if (path.startsWith(bucketName + "/")) {
                path = path.substring((bucketName + "/").length());
            }
            objectName = path;
        } else {
            objectName = objectNameOrUrl;
        }
        return minioClient.getPresignedObjectUrl(
                GetPresignedObjectUrlArgs.builder()
                        .method(Method.GET)
                        .bucket(bucketName)
                        .object(objectName)
                        .expiry(5, TimeUnit.MINUTES)
                        .build()
        );
    }
}
