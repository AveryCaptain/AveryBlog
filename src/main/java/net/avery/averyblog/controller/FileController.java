package net.avery.averyblog.controller;

import net.avery.averyblog.common.Result;
import net.avery.averyblog.exception.BusinessException;
import net.avery.averyblog.security.CustomUserDetails;
import net.avery.averyblog.service.MinioStorageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.HashMap;
import java.util.Map;


@RestController
@RequestMapping("/api/v1/file")
public class FileController {

    @Autowired
    private MinioStorageService minioStorageService;


    @PostMapping("/upload")
    public Result<Map<String, String>> uploadFile(@RequestParam("file") MultipartFile file,
                                                  @RequestParam(value = "fileType", defaultValue = "USER_AVATAR") String fileTypeStr,
                                                  @RequestParam(value = "articleId", required = false) Integer articleId) {
        if (file.isEmpty()) {
            throw new BusinessException(400, "上传文件不能为空");
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails user)) {
            throw new BusinessException(401, "请先登录");
        }
        try {
            MinioStorageService.FileType fileType = MinioStorageService.FileType.valueOf(fileTypeStr.toUpperCase());
            if (articleId != null && fileType == MinioStorageService.FileType.USER_AVATAR) {
                fileType = MinioStorageService.FileType.ARTICLE_CONTENT;
            }
            String objectName = minioStorageService.uploadFile(file, user.getUserId().longValue(), fileType, articleId);
            String presignedUrl = minioStorageService.getPresignedUrl(objectName);
            Map<String, String> result = new HashMap<>();
            result.put("objectName", objectName);
            result.put("url", presignedUrl);
            return Result.success(result);
        } catch (Exception e) {
            throw new BusinessException(500, "文件上传失败: " + e.getMessage());
        }
    }
}

