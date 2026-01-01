package net.avery.averyblog.service;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import net.avery.averyblog.dto.ArticleCommentDTO;
import net.avery.averyblog.dto.CommentDTO;
import net.avery.averyblog.dto.PublishArticleDTO;
import net.avery.averyblog.vo.*;
public interface ArticleService {
    ArticleDetailVO getArticleDetail(Integer articleId);
    LikeVO likeArticle(Integer articleId, Integer userId);
    LikeVO unlikeArticle(Integer articleId, Integer userId);
    FavouriteVO favouriteArticle(Integer articleId, Integer userId);
    FavouriteVO unFavouriteArticle(Integer articleId, Integer userId);
    CommentVO commentArticle(Integer articleId, Integer userId, @Valid CommentDTO commentDTO);
    LikeVO likeComment(Integer commentId, Integer userId);
    LikeVO unlikeComment(Integer commentId, Integer userId);
    CommentsVO getArticleComments(@NotNull(message = "文章ID不能为空") Integer articleId, @Valid ArticleCommentDTO articleCommentDTO);
    PublishArticleVO publishArticle(Integer userId, @Valid PublishArticleDTO dto);
    PublishArticleVO saveDraft(Integer userId, @Valid PublishArticleDTO dto);
    ArticlesVO getUserArticles(Integer userId, @Valid net.avery.averyblog.dto.ArticlesDTO dto);
    PublishArticleDTO getUserArticleDetail(Integer userId, Integer articleId);
    void updateArticle(Integer userId, Integer articleId, @Valid PublishArticleDTO dto);
    void updateArticleCover(Integer articleId, String coverImage);
    void deleteArticle(Integer userId, Integer articleId);
}
