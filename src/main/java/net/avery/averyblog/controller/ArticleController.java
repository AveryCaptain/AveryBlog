package net.avery.averyblog.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import net.avery.averyblog.common.Result;
import net.avery.averyblog.dto.ArticleCommentDTO;
import net.avery.averyblog.dto.CommentDTO;
import net.avery.averyblog.exception.BusinessException;
import net.avery.averyblog.security.CustomUserDetails;
import net.avery.averyblog.service.ArticleService;
import net.avery.averyblog.service.RedisService;
import net.avery.averyblog.vo.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import java.util.concurrent.TimeUnit;


@RestController
@RequestMapping("/api/v1/article")
public class ArticleController {

    @Autowired
    private RedisService redisService;
    @Autowired
    private ArticleService articleService;


    @GetMapping("/detail/{articleId}")
    public Result<ArticleDetailVO> getArticleDetail(@PathVariable(name = "articleId")Integer articleId) {
        if(articleId<=0){
            throw new BusinessException(404,"未找到资源");
        }
        ArticleDetailVO articleDetailVO = null;
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails userDetails)) {
            articleDetailVO = redisService.getObject("article:detail:"+articleId, ArticleDetailVO.class);
        }
        else{
            articleDetailVO = redisService.getObject("article:detail:"+articleId+":"+userDetails.getUserId(), ArticleDetailVO.class);
        }
        if(articleDetailVO!=null){
            return Result.success(articleDetailVO);
        }
        articleDetailVO = articleService.getArticleDetail(articleId);
        return Result.success(articleDetailVO);
    }

    @PostMapping("/like/{articleId}")
    public Result<LikeVO> likeArticle(@PathVariable(name = "articleId")Integer articleId) {
        if(articleId<=0){
            throw new BusinessException(404,"未找到资源");
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails userDetails)) {
            throw new BusinessException(401,"请先登录");
        }
        LikeVO likeVO = articleService.likeArticle(articleId, userDetails.getUserId());
        return Result.success(likeVO);
    }

    @PostMapping("/unlike/{articleId}")
    public Result<LikeVO> unlikeArticle(@PathVariable(name = "articleId")Integer articleId) {
        if (articleId <= 0) {
            throw new BusinessException(404, "未找到资源");
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails userDetails)) {
            throw new BusinessException(401, "请先登录");
        }
        LikeVO likeVO = articleService.unlikeArticle(articleId, userDetails.getUserId());
        return Result.success(likeVO);
    }

    @PostMapping("/favorite/{articleId}")
    public Result<FavouriteVO> favouriteArticle(@PathVariable(name = "articleId")Integer articleId) {
        if(articleId<=0){
            throw new BusinessException(404,"未找到资源");
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails userDetails)) {
            throw new BusinessException(401,"请先登录");
        }
        FavouriteVO favouriteVO = articleService.favouriteArticle(articleId, userDetails.getUserId());
        return Result.success(favouriteVO);
    }

    @PostMapping("/unfavorite/{articleId}")
    public Result<FavouriteVO> unFavouriteArticle(@PathVariable(name = "articleId")Integer articleId) {
        if (articleId <= 0) {
            throw new BusinessException(404, "未找到资源");
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails userDetails)){
            throw new BusinessException(401, "请先登录");
        }
        FavouriteVO favouriteVO = articleService.unFavouriteArticle(articleId, userDetails.getUserId());
        return Result.success(favouriteVO);
    }
    @PostMapping("/comment/{articleId}")

    public Result<CommentVO> commentArticle(@PathVariable(name = "articleId")Integer articleId,
                                            @RequestBody @Valid CommentDTO commentDTO) {
        if(articleId<=0) {
            throw new BusinessException(404, "未找到资源");
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails userDetails))
        {
            throw new BusinessException(401, "请先登录");
        }
        CommentVO commentVO = articleService.commentArticle(articleId, userDetails.getUserId(), commentDTO);
        return Result.success(commentVO);
    }

    @PostMapping("/comment/like/{commentId}")
    public Result<LikeVO> likeComment(@PathVariable(name = "commentId")Integer commentId) {
        if(commentId<=0) {
            throw new BusinessException(404, "未找到资源");
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails userDetails))
        {
            throw new BusinessException(401, "请先登录");
        }
        LikeVO likeVO = articleService.likeComment(commentId, userDetails.getUserId());
        return Result.success(likeVO);
    }

    @PostMapping("/comment/unlike/{commentId}")
    public Result<LikeVO> unlikeComment(@PathVariable(name = "commentId")Integer commentId) {
        if(commentId<=0) {
            throw new BusinessException(404, "未找到资源");
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if(authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails userDetails)){
            throw new BusinessException(401,"请先登录");
        }
        LikeVO likeVO = articleService.unlikeComment(commentId, userDetails.getUserId());
        return Result.success(likeVO);
    }

    @GetMapping("/comments/{articleId}")
    public Result<CommentsVO> getArticleComments(@PathVariable @NotNull(message = "文章ID不能为空") Integer articleId,
                                                 @RequestParam(name = "pageNum", defaultValue = "1") Integer pageNum,
                                                 @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize) {
        ArticleCommentDTO articleCommentDTO = new ArticleCommentDTO();
        articleCommentDTO.setPageNum(pageNum);
        articleCommentDTO.setPageSize(pageSize);
        CommentsVO commentsVO = redisService.getObject("article:comments:" + articleId + ":" + 
                pageNum + ":" + pageSize, CommentsVO.class);
        if (commentsVO != null) {
            return Result.success(commentsVO);
        }
        commentsVO = articleService.getArticleComments(articleId, articleCommentDTO);
        redisService.setObject("article:comments:" + articleId + ":" + 
                pageNum + ":" + pageSize, commentsVO, 60, TimeUnit.SECONDS);
        return Result.success(commentsVO);
    }
}

