package net.avery.averyblog.service;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import net.avery.averyblog.dto.AdminLoginDTO;
import net.avery.averyblog.dto.AdminLogoutDTO;
import net.avery.averyblog.dto.ApproveCommentDTO;
import net.avery.averyblog.dto.ApproveReviewDTO;
import net.avery.averyblog.vo.*;
import net.avery.averyblog.dto.PublishArticleDTO;

import java.util.List;

public interface AdminService {
    AdminLoginVO adminLogin(AdminLoginDTO dto,String ip);
    void adminLogout(AdminLogoutDTO dto, String accessToken);
    AdminRefreshTokenVO refresh(String refreshToken);
    PendingCommentsVO getPendingComments(Integer pageNum, Integer pageSize);
    PendingAvatarsVO getPendingAvatars(Integer pageNum, Integer pageSize);
    PendingNicknamesVO getPendingNicknames(Integer pageNum, Integer pageSize);
    void approveComment(Integer commentId, @Valid ApproveCommentDTO dto);
    void approveAvatar(Integer reviewId, @Valid ApproveReviewDTO dto);
    void approveNickname(Integer reviewId, @Valid ApproveReviewDTO dto);
    ArticlesVO getAdminArticles(Integer pageNum, Integer pageSize, String status, String keyword, Integer authorId);
    ArticlesVO getPendingReviewArticles(Integer pageNum, Integer pageSize, String keyword, Integer authorId);
    void updateArticleStatus(Integer articleId, @NotNull Integer status);
    void updateArticleByAdmin(Integer articleId, @Valid PublishArticleDTO dto);
    void approveArticle(Integer articleId, Integer articlesStatus, String reviewReason);
    PublishArticleDTO getAdminArticleDetail(Integer articleId);
    FeedbacksVO getFeedbacks(Integer pageNum, Integer pageSize, String type, Integer status);
    void handleFeedback(Integer feedbackId, Integer status, String reply);
    TagVO createTag(String tagName, String slug);
    void deleteTag(Integer tagId);
    List<TagVO> getAdminTags();
    CategoryVO createCategory(CategoryVO dto);
    void updateCategory(Integer categoryId, CategoryVO dto);
    void deleteCategory(Integer categoryId);
    List<CategoryVO> getAdminCategories();
    StatsVO getStats();
}
