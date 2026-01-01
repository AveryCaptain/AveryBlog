package net.avery.averyblog.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import net.avery.averyblog.common.Result;
import net.avery.averyblog.dto.AdminLoginDTO;
import net.avery.averyblog.dto.AdminLogoutDTO;
import net.avery.averyblog.dto.AdminRefreshTokenDTO;
import net.avery.averyblog.dto.ApproveCommentDTO;
import net.avery.averyblog.dto.ApproveReviewDTO;
import net.avery.averyblog.dto.PublishArticleDTO;
import net.avery.averyblog.dto.TagCreateDTO;
import net.avery.averyblog.dto.FeedbackHandleDTO;
import net.avery.averyblog.dto.UpdateArticleStatusDTO;
import net.avery.averyblog.dto.ApproveArticleDTO;
import net.avery.averyblog.service.AdminService;
import net.avery.averyblog.service.RedisService;
import net.avery.averyblog.util.IpUtils;
import net.avery.averyblog.vo.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.concurrent.TimeUnit;
import java.util.List;


@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    @Autowired
    AdminService adminService;
    @Autowired
    private RedisService redisService;


    @PostMapping("/login")
    public Result<AdminLoginVO> adminLogin(@RequestBody AdminLoginDTO dto, HttpServletRequest request) {
        String ip = IpUtils.getIpAddr(request);
        AdminLoginVO adminVO = adminService.adminLogin(dto,ip);
        return Result.success(adminVO);
    }

    @PostMapping("/logout")
    public Result<Void> logout(@RequestBody AdminLogoutDTO dto,
                               @RequestHeader(value = "Authorization") String authHeader)
    {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return Result.fail(401, "请先登录");
        }
        String accessToken = authHeader.substring(7).trim();
        if (accessToken.isEmpty()) {
            return Result.fail(401, "请先登录");
        }
        adminService.adminLogout(dto, accessToken);
        return Result.success();
    }

    @PostMapping("/refresh")
    public Result<AdminRefreshTokenVO> refresh(@RequestBody AdminRefreshTokenDTO dto) {
        if (dto.getRefreshToken() == null || dto.getRefreshToken().isBlank()) {
            return Result.fail(400, "缺少 refreshToken 参数");
        }
        return Result.success(adminService.refresh(dto.getRefreshToken()));
    }

    @GetMapping("/comments/pending")
    public Result<PendingCommentsVO> getPendingComments(Integer pageNum, Integer pageSize) {
        PendingCommentsVO vo = redisService.getObject("PendingCommentsVO"+":"+pageNum+":"+pageSize, PendingCommentsVO.class);
        if(vo != null) {
            return Result.success(vo);
        }
        vo = adminService.getPendingComments(pageNum, pageSize);
        redisService.setObject("PendingCommentsVO"+":"+pageNum+":"+pageSize, vo, 15, TimeUnit.MINUTES);
        return Result.success(vo);
    }

    @GetMapping("/avatars/pending")
    public Result<PendingAvatarsVO> getPendingAvatars(Integer pageNum, Integer pageSize) {
        PendingAvatarsVO vo = redisService.getObject("PendingAvatarsVO"+":"+pageNum+":"+pageSize, PendingAvatarsVO.class);
        if (vo != null) return Result.success(vo);
        vo = adminService.getPendingAvatars(pageNum, pageSize);
        redisService.setObject("PendingAvatarsVO"+":"+pageNum+":"+pageSize, vo, 15, TimeUnit.MINUTES);
        return Result.success(vo);
    }

    @PutMapping("/avatars/approve/{reviewId}")
    public Result<Void> approveAvatar(@PathVariable Integer reviewId, @RequestBody @Valid ApproveReviewDTO dto) {
        adminService.approveAvatar(reviewId, dto);
        return Result.success();
    }

    @GetMapping("/nicknames/pending")
    public Result<PendingNicknamesVO> getPendingNicknames(Integer pageNum, Integer pageSize) {
        PendingNicknamesVO vo = redisService.getObject("PendingNicknamesVO"+":"+pageNum+":"+pageSize, PendingNicknamesVO.class);
        if (vo != null) return Result.success(vo);
        vo = adminService.getPendingNicknames(pageNum, pageSize);
        redisService.setObject("PendingNicknamesVO"+":"+pageNum+":"+pageSize, vo, 15, TimeUnit.MINUTES);
        return Result.success(vo);
    }

    @PutMapping("/nicknames/approve/{reviewId}")
    public Result<Void> approveNickname(@PathVariable Integer reviewId, @RequestBody @Valid ApproveReviewDTO dto) {
        adminService.approveNickname(reviewId, dto);
        return Result.success();
    }

    @PutMapping("/comments/approve/{commentId}")
    public Result<Void> approveComment(@PathVariable Integer commentId,@RequestBody @Valid ApproveCommentDTO dto) {
        adminService.approveComment(commentId, dto);
        return Result.success();
    }

    @GetMapping("/articles")
    public Result<ArticlesVO> getAdminArticles(Integer pageNum, Integer pageSize, String status, String keyword, Integer authorId) {
        String cacheKey = "AdminArticlesVO" + ":" + (pageNum == null ? 1 : pageNum) + ":" + (pageSize == null ? 10 : pageSize) + ":" + (status == null ? "" : status) + ":" + (keyword == null ? "" : keyword) + ":" + (authorId == null ? "" : authorId);
        ArticlesVO vo = redisService.getObject(cacheKey, ArticlesVO.class);
        if (vo != null) return Result.success(vo);
        vo = adminService.getAdminArticles(pageNum, pageSize, status, keyword, authorId);
        redisService.setObject(cacheKey, vo, 15, TimeUnit.MINUTES);
        return Result.success(vo);
    }

    @GetMapping("/articles/pending-review")
    public Result<net.avery.averyblog.vo.ArticlesVO> getPendingReviewArticles(Integer pageNum, Integer pageSize, String keyword, Integer authorId) {
        String cacheKey = "PendingReviewArticlesVO" + ":" + (pageNum == null ? 1 : pageNum) + ":" + (pageSize == null ? 10 : pageSize) + ":" + (keyword == null ? "" : keyword) + ":" + (authorId == null ? "" : authorId);
        net.avery.averyblog.vo.ArticlesVO vo = redisService.getObject(cacheKey, net.avery.averyblog.vo.ArticlesVO.class);
        if (vo != null) return Result.success(vo);
        vo = adminService.getPendingReviewArticles(pageNum, pageSize, keyword, authorId);
        redisService.setObject(cacheKey, vo, 15, TimeUnit.MINUTES);
        return Result.success(vo);
    }

    @GetMapping("/articles/{articleId}")
    public Result<PublishArticleDTO> getAdminArticleDetail(@PathVariable Integer articleId) {
        PublishArticleDTO dto = adminService.getAdminArticleDetail(articleId);
        return Result.success(dto);
    }

    @PutMapping("/articles/status/{articleId}")
    public Result<Void> updateArticleStatus(@PathVariable Integer articleId, @RequestBody UpdateArticleStatusDTO dto) {
        adminService.updateArticleStatus(articleId, dto.getStatus());
        return Result.success();
    }

    @PutMapping("/articles/approve/{articleId}")
    public Result<Void> approveArticle(@PathVariable Integer articleId, @RequestBody ApproveArticleDTO dto) {
        adminService.approveArticle(articleId, dto.getArticlesStatus(), dto.getReviewReason());
        return Result.success();
    }

    @PutMapping("/articles/{articleId}")
    public Result<Void> updateArticleByAdmin(@PathVariable Integer articleId, @RequestBody @Valid PublishArticleDTO dto) {
        adminService.updateArticleByAdmin(articleId, dto);
        return Result.success();
    }

    @GetMapping("/feedback")
    public Result<FeedbacksVO> getFeedbacks(Integer pageNum, Integer pageSize, String type, Integer status) {
        FeedbacksVO vo = adminService.getFeedbacks(pageNum, pageSize, type, status);
        return Result.success(vo);
    }

    @PutMapping("/feedback/{feedbackId}")
    public Result<Void> handleFeedback(@PathVariable Integer feedbackId, @RequestBody FeedbackHandleDTO dto) {
        adminService.handleFeedback(feedbackId, dto.getStatus(), dto.getReply());
        return Result.success();
    }

    @PostMapping("/tags")
    public Result<TagVO> createTag(@RequestBody TagCreateDTO dto) {
        TagVO tag = adminService.createTag(dto.getTagName(), dto.getSlug());
        return Result.success(tag);
    }

    @DeleteMapping("/tags/{tagId}")
    public Result<Void> deleteTag(@PathVariable Integer tagId) {
        adminService.deleteTag(tagId);
        return Result.success();
    }

    @GetMapping("/tags")
    public Result<List<TagVO>> getAdminTags() {
        return Result.success(adminService.getAdminTags());
    }

    @PostMapping("/categories")
    public Result<CategoryVO> createCategory(@RequestBody CategoryVO dto) {
        CategoryVO created = adminService.createCategory(dto);
        return Result.success(created);
    }
    @PutMapping("/categories/{categoryId}")
    public Result<Void> updateCategory(@PathVariable Integer categoryId, @RequestBody CategoryVO dto) {
        adminService.updateCategory(categoryId, dto);
        return Result.success();
    }
    @DeleteMapping("/categories/{categoryId}")
    public Result<Void> deleteCategory(@PathVariable Integer categoryId) {
        adminService.deleteCategory(categoryId);
        return Result.success();
    }
    @GetMapping("/categories")
    public Result<List<CategoryVO>> getAdminCategories() {
        return Result.success(adminService.getAdminCategories());
    }

    @GetMapping("/stats")
    public Result<StatsVO> getStats() {
        StatsVO statsVO = redisService.getObject("admin:stats", StatsVO.class);
        if (statsVO != null) {
            return Result.success(statsVO);
        }
        statsVO = adminService.getStats();
        redisService.setObject("admin:stats", statsVO, 5, TimeUnit.MINUTES);
        return Result.success(statsVO);
    }
}
