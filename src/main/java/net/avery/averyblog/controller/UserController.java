package net.avery.averyblog.controller;

import jakarta.validation.Valid;
import net.avery.averyblog.common.Result;
import net.avery.averyblog.dto.*;
import net.avery.averyblog.exception.BusinessException;
import net.avery.averyblog.security.CustomUserDetails;
import net.avery.averyblog.service.RedisService;
import net.avery.averyblog.service.UserService;
import net.avery.averyblog.vo.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.MediaType;
import net.avery.averyblog.service.MinioStorageService;
import static java.util.concurrent.TimeUnit.HOURS;


@RestController
@RequestMapping("/api/v1/user")
public class UserController {

    @Autowired
    private RedisService redisService;
    @Autowired
    private UserService userService;
    @Autowired
    private net.avery.averyblog.service.ArticleService articleService;
    @Autowired
    private MinioStorageService minioStorageService;


    @GetMapping("/profile")
    public Result<ProfileVO> profile() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if(auth == null || !(auth.getPrincipal() instanceof CustomUserDetails)) {
            throw new BusinessException(401, "请先登录");
        }
        CustomUserDetails user = (CustomUserDetails) auth.getPrincipal();
        Integer userId = user.getUserId();
        ProfileVO profileVO = redisService.getObject("user:profile:" + userId, ProfileVO.class);
        if(profileVO != null) {
            return Result.success(profileVO);
        }
        profileVO = userService.getProfile(userId);
        redisService.setObject("user:profile:" + userId, profileVO, 1, HOURS);
        return Result.success(profileVO);
    }

    @PutMapping("/profile")
    public Result<UpdateProfileVO> updateProfile(@RequestBody UpdateProfileDTO dto) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if(auth == null || !(auth.getPrincipal() instanceof CustomUserDetails)) {
            throw new BusinessException(401, "请先登录");
        }
        CustomUserDetails user = (CustomUserDetails) auth.getPrincipal();
        Integer userId = user.getUserId();
        UpdateProfileVO updateProfileVO = userService.updateProfile(userId, dto);
        redisService.delete("user:profile:" + userId);
        return Result.success(updateProfileVO);
    }

    @PostMapping("/avatar")
    public Result<AvatarVO> updateAvatar(@RequestParam("avatar") MultipartFile file){
        if (file.isEmpty()) {
            return Result.fail(400, "文件不能为空");
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails user)) {
            throw new BusinessException(401, "请先登录");
        }
        Integer userId = user.getUserId();
        AvatarVO avatarVO = userService.updateAvatar(userId, file);
        return Result.success(avatarVO);
    }

    @PutMapping("/password")
    public Result<Void> updateUser(@Valid PasswordDTO dto) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if(auth == null || !(auth.getPrincipal() instanceof CustomUserDetails user)) {
            throw new BusinessException(401, "请先登录");
        }
        userService.passwordUpdate(user, dto);
        return Result.success("密码修改成功");
    }

    @PutMapping("/security-question")
    public Result<Void> updateSecurityQuestion(@RequestBody @Valid SecurityQuestionDTO dto) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if(auth == null || !(auth.getPrincipal() instanceof CustomUserDetails user)) {
            throw new BusinessException(401, "请先登录");
        }
        userService.updateSecurityQuestion(user, dto);
        return Result.success("安全问题修改成功");
    }

    @GetMapping("/settings")
    public Result<SettingVO> getSettings() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if(auth == null || !(auth.getPrincipal() instanceof CustomUserDetails user)) {
            throw new BusinessException(401, "请先登录");
        }
        SettingVO settingVO= redisService.getObject("SettingVO:" + user.getUserId(), SettingVO.class);
        if(settingVO != null) {
            return Result.success(settingVO);
        }
        settingVO = userService.getSettingVO(user.getUserId());
        redisService.setObject("SettingVO:" + user.getUserId(), settingVO, 1, HOURS);
        return Result.success(settingVO);
    }

    @PutMapping("/settings")
    public Result<Void> updateSettings(@RequestBody @Valid SettingDTO dto) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if(auth == null || !(auth.getPrincipal() instanceof CustomUserDetails user)) {
            throw new BusinessException(401, "请先登录");
        }
        userService.updateSettings(user.getUserId(), dto);
        redisService.delete("SettingVO:" + user.getUserId());
        return Result.success("设置更新成功");
    }

    @PostMapping("/feedback")
    public Result<FeedbackVO> submitFeedback(@RequestBody @Valid FeedbackDTO dto){
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if(auth == null || !(auth.getPrincipal() instanceof CustomUserDetails user)) {
            throw new BusinessException(401, "请先登录");
        }
        FeedbackVO feedbackVO = userService.submitFeedback(user.getUserId(), dto);
        return Result.success(feedbackVO);
    }

    @PostMapping("/articles/publish")
    public Result<PublishArticleVO> publishArticle(@RequestBody @Valid net.avery.averyblog.dto.PublishArticleDTO dto) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails user)) {
            throw new BusinessException(401, "请先登录");
        }
        PublishArticleVO vo = articleService.publishArticle(user.getUserId(), dto);
        return Result.success(vo);
    }

    @PostMapping(value = "/articles/publish", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<PublishArticleVO> publishArticleMultipart(@RequestPart("dto") @Valid PublishArticleDTO dto,
                                                            @RequestPart(value = "coverFile", required = false) MultipartFile coverFile) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails user)) {
            throw new BusinessException(401, "请先登录");
        }
        Integer userId = user.getUserId();
        String coverImage = null;
        PublishArticleVO vo = articleService.publishArticle(userId, dto);
        Integer articleId = vo.getArticleId();
        if (coverFile != null && !coverFile.isEmpty()) {
            try {
                coverImage = minioStorageService.uploadFile(coverFile, userId.longValue(), MinioStorageService.FileType.ARTICLE_COVER, articleId);
                articleService.updateArticleCover(articleId, coverImage);
            } catch (Exception e) {
                throw new BusinessException(500, "封面上传失败: " + e.getMessage());
            }
        }
        return Result.success(vo);
    }

    @PostMapping("/articles/draft")
    public Result<PublishArticleVO> saveDraft(@RequestBody @Valid PublishArticleDTO dto) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails user)) {
            throw new BusinessException(401, "请先登录");
        }
        PublishArticleVO vo = articleService.saveDraft(user.getUserId(), dto);
        return Result.success(vo);
    }

    @GetMapping("/comments")
    public Result<UserCommentsVO> getUserComments(@Valid UserCommentsDTO dto){
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if(auth == null || !(auth.getPrincipal() instanceof CustomUserDetails user)) {
            throw new BusinessException(401, "请先登录");
        }
        UserCommentsVO userCommentsVO = userService.getUserComments(user.getUserId(), dto);
        return Result.success(userCommentsVO);
    }

    @GetMapping("/favorites")
    public Result<UserFavouritesVO> getUserFavorites(@Valid UserFavoritesDTO dto){
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if(auth == null || !(auth.getPrincipal() instanceof CustomUserDetails user)) {
            throw new BusinessException(401, "请先登录");
        }
        UserFavouritesVO userFavoritesVO = userService.getUserFavorites(user.getUserId(), dto);
        return Result.success(userFavoritesVO);
    }

    @GetMapping("/articles")
    public Result<ArticlesVO> getUserArticles(@Valid net.avery.averyblog.dto.ArticlesDTO dto) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails)) {
            throw new BusinessException(401, "请先登录");
        }
        CustomUserDetails user = (CustomUserDetails) auth.getPrincipal();
        ArticlesVO vo = articleService.getUserArticles(user.getUserId(), dto);
        return Result.success(vo);
    }

    @GetMapping("/articles/{articleId}")
    public Result<PublishArticleDTO> getUserArticleDetail(@PathVariable Integer articleId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails user)) {
            throw new BusinessException(401, "请先登录");
        }
        PublishArticleDTO dto = articleService.getUserArticleDetail(user.getUserId(), articleId);
        return Result.success(dto);
    }

    @PutMapping("/articles/{articleId}")
    public Result<Void> updateArticle(@PathVariable Integer articleId, @RequestBody @Valid PublishArticleDTO dto) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails user)) {
            throw new BusinessException(401, "请先登录");
        }
        articleService.updateArticle(user.getUserId(), articleId, dto);
        redisService.delete("article" + articleId);
        return Result.success("文章更新成功");
    }

    @DeleteMapping("/articles/{articleId}")
    public Result<Void> deleteArticle(@PathVariable Integer articleId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails user)) {
            throw new BusinessException(401, "请先登录");
        }
        articleService.deleteArticle(user.getUserId(), articleId);
        redisService.delete("article" + articleId);
        return Result.success("文章删除成功");
    }

    @PostMapping("/destroy")
    public Result<Void> destroyAccount() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails user)) {
            throw new BusinessException(401, "请先登录");
        }
        userService.destroyAccount(user.getUserId());
        return Result.success("账号已申请注销，将在30天后彻底删除");
    }
}

