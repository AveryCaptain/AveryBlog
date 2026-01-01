package net.avery.averyblog.service.impl;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import net.avery.averyblog.dto.ArticleCommentDTO;
import net.avery.averyblog.dto.CommentDTO;
import net.avery.averyblog.dto.PublishArticleDTO;
import net.avery.averyblog.entity.*;
import net.avery.averyblog.exception.BusinessException;
import net.avery.averyblog.mapper.*;
import net.avery.averyblog.security.CustomUserDetails;
import net.avery.averyblog.service.ArticleService;
import net.avery.averyblog.service.MinioStorageService;
import net.avery.averyblog.service.RedisService;
import net.avery.averyblog.vo.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.transaction.annotation.Transactional;
import com.vladsch.flexmark.html.HtmlRenderer;
import com.vladsch.flexmark.parser.Parser;
import com.vladsch.flexmark.util.data.MutableDataSet;
import org.springframework.dao.DuplicateKeyException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.net.URL;
@Service
public class ArticleServiceImpl implements ArticleService {
    private static final Logger log = LoggerFactory.getLogger(ArticleServiceImpl.class);
    private static final ConcurrentHashMap<String, Object> LIKE_LOCKS = new ConcurrentHashMap<>();
    @Autowired
    private RedisService redisService;
    @Autowired
    private MinioStorageService minioStorageService;
    @Autowired
    private ArticleLikeMapper articleLikeMapper;
    @Autowired
    private ArticleCollectMapper articleCollectMapper;
    @Autowired
    private ArticlesMapper articlesMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private CategoryMapper categoryMapper;
    @Autowired
    private ArticleTagMapper articleTagMapper;
    @Autowired
    private TagMapper tagMapper;
    @Autowired
    private CommentMapper commentMapper;
    @Autowired
    private CommentLikeMapper commentLikeMapper;
    @Override
    public ArticleDetailVO getArticleDetail(Integer articleId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        ArticleDetailVO articleDetailVO = new ArticleDetailVO();
        boolean isLiked  = false;
        boolean isLikedCatched = false;
        boolean isFavorited = false;
        boolean isFavoritedCatched = false;
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof CustomUserDetails customUserDetails) {
            if (redisService.get("isLiked:" + customUserDetails.getUserId() + ":" + articleId) != null) {
                isLiked = redisService.get("isLiked:" + customUserDetails.getUserId() + ":" + articleId).equals("true");
                isLikedCatched = true;
            }
            if (redisService.get("isFavorited:" + customUserDetails.getUserId() + ":" + articleId) != null) {
                isFavorited = redisService.get("isFavorited:" + customUserDetails.getUserId() + ":" + articleId).equals("true");
                isFavoritedCatched = true;
            }
            if (!isLikedCatched) {
                LambdaQueryWrapper<ArticleLike> queryWrapper = new LambdaQueryWrapper<>();
                queryWrapper.eq(ArticleLike::getArticleId, articleId)
                        .eq(ArticleLike::getUserId, customUserDetails.getUserId());
                isLiked = articleLikeMapper.selectOne(queryWrapper) != null;
                redisService.set("isLiked:" + customUserDetails.getUserId() + ":" + articleId, String.valueOf(isLiked), 15, TimeUnit.SECONDS);
            }
            if (!isFavoritedCatched) {
                LambdaQueryWrapper<ArticleCollect> queryWrapper = new LambdaQueryWrapper<>();
                queryWrapper.eq(ArticleCollect::getArticleId, articleId)
                        .eq(ArticleCollect::getUserId, customUserDetails.getUserId());
                isFavorited = articleCollectMapper.selectOne(queryWrapper) != null;
                redisService.set("isFavorited:" + customUserDetails.getUserId() + ":" + articleId, String.valueOf(isFavorited), 15, TimeUnit.SECONDS);
            }
            articleDetailVO.setIsLiked(isLiked);
            articleDetailVO.setIsFavorited(isFavorited);
        }
        articleDetailVO.setArticleId(articleId);
        Articles article = redisService.getObject("article" + articleId.toString(), Articles.class);
        if (article == null) {
            article = articlesMapper.selectById(articleId);
            if (article == null) {
                throw new BusinessException("文章不存在或已删除");
            }
            redisService.setObject("article" + articleId, article, 15, TimeUnit.MINUTES);
        }
        AuthorVO author = new AuthorVO();
        User user = userMapper.selectById(article.getAuthorId());
        author.setUserId(user.getId());
        author.setUsername(user.getUsername());
        author.setNickname(user.getNickname());
        if (user.getAvatar() != null) {
            try {
                author.setAvatar(minioStorageService.getPresignedUrl(user.getAvatar()));
            } catch (Exception e) {
                log.error("生成作者头像预签名URL失败: {}", e.getMessage());
                author.setAvatar(user.getAvatar());
            }
        }
        articleDetailVO.setAuthor(author);
        articleDetailVO.setTitle(article.getTitle());
        articleDetailVO.setContent(article.getContent());
        String contentHtml = "";
        try {
            String processedContent = article.getContent();
            Pattern pattern = Pattern.compile("!\\[(.*?)\\]\\((.*?)\\)");
            Matcher matcher = pattern.matcher(processedContent);
            StringBuilder sb = new StringBuilder();
            int lastMatchEnd = 0;
            while (matcher.find()) {
                sb.append(processedContent.substring(lastMatchEnd, matcher.start()));
                String altText = matcher.group(1);
                String imageUrl = matcher.group(2);
                if (imageUrl.contains("minio") || imageUrl.contains("122.51.89.31:9000")) {
                    try {
                        URL url = new URL(imageUrl);
                        String path = url.getPath();
                        if (path.startsWith("/")) {
                            path = path.substring(1);
                        }
                        if (path.startsWith("avery-blog/")) {
                            path = path.substring("avery-blog/".length());
                        }
                        String presignedUrl = minioStorageService.getPresignedUrl(path);
                        sb.append(String.format("![%s](%s)", altText, presignedUrl));
                    } catch (Exception e) {
                        sb.append(matcher.group(0));
                        log.error("更新图片URL失败: {}", e.getMessage());
                    }
                } else {
                    sb.append(matcher.group(0));
                }
                lastMatchEnd = matcher.end();
            }
            sb.append(processedContent.substring(lastMatchEnd));
            MutableDataSet options = new MutableDataSet();
            Parser parser = Parser.builder(options).build();
            HtmlRenderer renderer = HtmlRenderer.builder(options).build();
            contentHtml = renderer.render(parser.parse(sb.toString()));
            article.setContentHtml(contentHtml);
            redisService.setObject("article" + articleId, article, 15, TimeUnit.MINUTES);
        } catch (Exception ex) {
            System.err.println("flexmark 转换 Markdown 到 HTML 失败: " + ex.getMessage());
            contentHtml = article.getContentHtml();
        }
        articleDetailVO.setContentHtml(contentHtml);
        articleDetailVO.setSummary(article.getSummary());
        try {
            if (article.getCoverImage() != null) {
                articleDetailVO.setCoverImage(minioStorageService.getPresignedUrl(article.getCoverImage()));
            }
        } catch (Exception e) {
            log.error("生成文章封面预签名URL失败: {}", e.getMessage());
            articleDetailVO.setCoverImage(article.getCoverImage());
        }
        articleDetailVO.setFavoriteCount(article.getCollectCount());
        articleDetailVO.setCommentCount(article.getCommentCount());
        articleDetailVO.setPublishDate(article.getPublishedAt());
        articleDetailVO.setUpdateDate(article.getUpdatedAt());
        CategoryVO category = new CategoryVO();
        category.setCategoryId(article.getCategoryId());
        String categoryName = redisService.get("categoryName:" + article.getCategoryId());
        if (categoryName == null) {
            var cat = categoryMapper.selectById(category.getCategoryId());
            categoryName = cat != null ? cat.getName() : null;
            if (categoryName != null) {
                redisService.set("categoryName:" + article.getCategoryId(), categoryName, 60, TimeUnit.MINUTES);
            }
        }
        category.setCategoryName(categoryName);
        articleDetailVO.setCategory(category);
        List<TagsVO> articleTagsVOList = redisService.getArticleTagsCache(articleId);
        if (articleTagsVOList == null || articleTagsVOList.isEmpty()) {
            articleTagsVOList = new ArrayList<>();
            List<ArticleTag> articleTags = articleTagMapper.selectList(new LambdaQueryWrapper<ArticleTag>().eq(ArticleTag::getArticleId,articleId));
            for(ArticleTag articleTag:articleTags){
                TagsVO tagVO = new TagsVO();
                tagVO.setTagId(articleTag.getTagId());
                String tagName = redisService.get("tagName:" + articleTag.getTagId());
                if(tagName == null){
                    tagName = tagMapper.selectById(articleTag.getTagId()).getName();
                    redisService.set("tagName:" + articleTag.getTagId(), tagName, 60, TimeUnit.MINUTES);
                }
                tagVO.setTagName(tagName);
                articleTagsVOList.add(tagVO);
            }
            redisService.setArticleTagsCache(articleId,articleTagsVOList);
        }
        articleDetailVO.setTags(articleTagsVOList);
        try {
            articlesMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<Articles>()
                    .setSql("view_count = ifnull(view_count,0) + 1")
                    .eq("id", articleId)
            );
            Articles latest = articlesMapper.selectById(articleId);
            if (latest != null) {
                try {
                    redisService.setObject("article" + articleId, latest, 15, TimeUnit.MINUTES);
                } catch (Exception e) {
                    log.warn("刷新 article 缓存失败", e);
                }
                articleDetailVO.setViewCount(latest.getViewCount() == null ? 0 : latest.getViewCount());
            } else {
                articleDetailVO.setViewCount(article.getViewCount() == null ? 0 : article.getViewCount());
            }
        } catch (Exception e) {
            log.warn("更新文章浏览数失败", e);
            articleDetailVO.setViewCount(article.getViewCount() == null ? 0 : article.getViewCount());
        }
        return articleDetailVO;
    }
    @Override
    @Transactional
    public LikeVO likeArticle(Integer articleId, Integer userId) {
        ArticleLike articleLike = new ArticleLike();
        LikeVO likeVO = new LikeVO();
        Articles article = redisService.getObject("article" + articleId.toString(), Articles.class);
        if (article == null) {
            article = articlesMapper.selectById(articleId);
            if (article == null) {
                throw new BusinessException(404, "文章不存在");
            }
            redisService.setObject("article" + articleId, article, 15, TimeUnit.MINUTES);
        }
        boolean isLiked;
        String isLikedStr = redisService.get("isLiked:" + userId + ":" + articleId);
        if (isLikedStr != null) {
            isLiked = isLikedStr.equals("true");
        } else {
            LambdaQueryWrapper<ArticleLike> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(ArticleLike::getArticleId, articleId)
                    .eq(ArticleLike::getUserId, userId);
            isLiked = articleLikeMapper.selectOne(queryWrapper) != null;
        }
        if (isLiked) {
            throw new BusinessException("您已点赞该文章，无需重复点赞");
        }
        articleLike.setArticleId(articleId);
        articleLike.setUserId(userId);
        articleLike.setCreatedAt(LocalDateTime.now());
        try {
            articleLikeMapper.insert(articleLike);
            Articles fresh = articlesMapper.selectById(articleId);
            if (fresh == null) {
                throw new BusinessException(404, "文章不存在");
            }
            Integer old = fresh.getLikeCount() == null ? 0 : fresh.getLikeCount();
            fresh.setLikeCount(old + 1);
            articlesMapper.updateById(fresh);
            Articles latest = articlesMapper.selectById(articleId);
            redisService.setObject("article" + articleId, latest, 15, TimeUnit.MINUTES);
            likeVO.setLikeCount(latest.getLikeCount() == null ? 0 : latest.getLikeCount());
            likeVO.setLikeStatus(true);
            redisService.set("isLiked:" + userId + ":" + articleId, String.valueOf(true), 15, TimeUnit.SECONDS);
            return likeVO;
        } catch (DuplicateKeyException dex) {
            Articles latest = articlesMapper.selectById(articleId);
            int currentCount = latest != null ? (latest.getLikeCount() == null ? 0 : latest.getLikeCount()) : 0;
            likeVO.setLikeCount(currentCount);
            likeVO.setLikeStatus(true);
            if (latest != null) {
                redisService.setObject("article" + articleId, latest, 15, TimeUnit.MINUTES);
            }
            redisService.set("isLiked:" + userId + ":" + articleId, String.valueOf(true), 15, TimeUnit.SECONDS);
            return likeVO;
        }
    }
    @Override
    @Transactional
    public LikeVO unlikeArticle(Integer articleId, Integer userId) {
        LikeVO likeVO = new LikeVO();
        Articles article = redisService.getObject("article" + articleId.toString(), Articles.class);
        if (article == null) {
            article = articlesMapper.selectById(articleId);
            if (article == null) {
                throw new BusinessException(404, "文章不存在");
            }
            redisService.setObject("article" + articleId, article, 15, TimeUnit.MINUTES);
        }
        boolean isLiked;
        String isLikedStr = redisService.get("isLiked:" + userId + ":" + articleId);
        if (isLikedStr != null) {
            isLiked = isLikedStr.equals("true");
        } else {
            LambdaQueryWrapper<ArticleLike> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(ArticleLike::getArticleId, articleId)
                    .eq(ArticleLike::getUserId, userId);
            isLiked = articleLikeMapper.selectOne(queryWrapper) != null;
        }
        if (!isLiked) {
            throw new BusinessException("您已取消点赞该文章，无需重复取消点赞");
        }
        articleLikeMapper.delete(new LambdaQueryWrapper<ArticleLike>()
                .eq(ArticleLike::getArticleId, articleId)
                .eq(ArticleLike::getUserId, userId));
        Articles fresh = articlesMapper.selectById(articleId);
        if (fresh == null) {
            throw new BusinessException(404, "文章不存在");
        }
        Integer old = fresh.getLikeCount() == null ? 0 : fresh.getLikeCount();
        fresh.setLikeCount(Math.max(0, old - 1));
        articlesMapper.updateById(fresh);
        Articles latest = articlesMapper.selectById(articleId);
        redisService.setObject("article" + articleId, latest, 15, TimeUnit.MINUTES);
        likeVO.setLikeCount(latest.getLikeCount() == null ? 0 : latest.getLikeCount());
        likeVO.setLikeStatus(false);
        redisService.set("isLiked:" + userId + ":" + articleId, String.valueOf(false), 15, TimeUnit.SECONDS);
        return likeVO;
    }
    @Override
    @Transactional
    public FavouriteVO favouriteArticle(Integer articleId, Integer userId) {
        ArticleCollect articleCollect = new ArticleCollect();
        FavouriteVO favouriteVO = new FavouriteVO();
        Articles article = redisService.getObject("article" + articleId.toString(), Articles.class);
        if (article == null) {
            article = articlesMapper.selectById(articleId);
            if (article == null) {
                throw new BusinessException(404, "文章不存在");
            }
            redisService.setObject("article" + articleId, article, 15, TimeUnit.MINUTES);
        }
        boolean isFavourite;
        String isFavouriteStr = redisService.get("isFavorited:" + userId + ":" + articleId);
        if (isFavouriteStr != null) {
            isFavourite = isFavouriteStr.equals("true");
        } else {
            LambdaQueryWrapper<ArticleCollect> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(ArticleCollect::getArticleId, articleId)
                    .eq(ArticleCollect::getUserId, userId);
            isFavourite = articleCollectMapper.selectOne(queryWrapper) != null;
        }
        if (isFavourite) {
            throw new BusinessException("您收藏该文章，无需重复收藏");
        }
        articleCollect.setArticleId(articleId);
        articleCollect.setUserId(userId);
        articleCollect.setCreatedAt(LocalDateTime.now());
        articleCollectMapper.insert(articleCollect);
        Articles fresh = articlesMapper.selectById(articleId);
        if (fresh == null) {
            throw new BusinessException(404, "文章不存在");
        }
        Integer oldCollect = fresh.getCollectCount() == null ? 0 : fresh.getCollectCount();
        fresh.setCollectCount(oldCollect + 1);
        articlesMapper.updateById(fresh);
        Articles latest = articlesMapper.selectById(articleId);
        redisService.setObject("article" + articleId, latest, 15, TimeUnit.MINUTES);
        favouriteVO.setFavouriteCount(latest.getCollectCount() == null ? 0 : latest.getCollectCount());
        favouriteVO.setFavouriteStatus(true);
        redisService.set("isFavorited:" + userId + ":" + articleId, String.valueOf(true), 15, TimeUnit.SECONDS);
        return favouriteVO;
    }
    @Override
    @Transactional
    public FavouriteVO unFavouriteArticle(Integer articleId, Integer userId) {
        FavouriteVO favouriteVO = new FavouriteVO();
        Articles article = redisService.getObject("article" + articleId.toString(), Articles.class);
        if (article == null) {
            article = articlesMapper.selectById(articleId);
            if (article == null) {
                throw new BusinessException(404, "文章不存在");
            }
            redisService.setObject("article" + articleId, article, 15, TimeUnit.MINUTES);
        }
        boolean isFavourite;
        String isFavouriteStr = redisService.get("isFavorited:" + userId + ":" + articleId);
        if (isFavouriteStr != null) {
            isFavourite = isFavouriteStr.equals("true");
        } else {
            LambdaQueryWrapper<ArticleCollect> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(ArticleCollect::getArticleId, articleId)
                    .eq(ArticleCollect::getUserId, userId);
            isFavourite = articleCollectMapper.selectOne(queryWrapper) != null;
        }
        if (!isFavourite) {
            throw new BusinessException("您已取消收藏该文章，无需重复取消收藏");
        }
        articleCollectMapper.delete(new LambdaQueryWrapper<ArticleCollect>()
                .eq(ArticleCollect::getArticleId, articleId)
                .eq(ArticleCollect::getUserId, userId));
        Articles fresh = articlesMapper.selectById(articleId);
        if (fresh == null) {
            throw new BusinessException(404, "文章不存在");
        }
        Integer oldCollect = fresh.getCollectCount() == null ? 0 : fresh.getCollectCount();
        fresh.setCollectCount(Math.max(0, oldCollect - 1));
        articlesMapper.updateById(fresh);
        Articles latest = articlesMapper.selectById(articleId);
        redisService.setObject("article" + articleId, latest, 15, TimeUnit.MINUTES);
        favouriteVO.setFavouriteCount(latest.getCollectCount() == null ? 0 : latest.getCollectCount());
        favouriteVO.setFavouriteStatus(false);
        redisService.set("isFavorited:" + userId + ":" + articleId, String.valueOf(false), 15, TimeUnit.SECONDS);
        return favouriteVO;
    }
    @Override
    @Transactional
    public CommentVO commentArticle(Integer articleId, Integer userId, CommentDTO commentDTO) {
        CommentVO commentVO = new CommentVO();
        Comment comment = new Comment();
        Articles article = redisService.getObject("article"+articleId.toString(), Articles.class);
        if(article==null){
            article = articlesMapper.selectById(articleId);
            redisService.setObject("article"+articleId,article,15, TimeUnit.MINUTES);
        }
        comment.setArticleId(articleId);
        comment.setUserId(userId);
        comment.setParentId(commentDTO.getParentId());
        comment.setContent(commentDTO.getContent());
        comment.setCreatedAt(LocalDateTime.now());
        comment.setLikeCount(0);
        comment.setStatus(0);
        comment.setUpdatedAt(LocalDateTime.now());
        comment.setDeleted(0);
        commentMapper.insert(comment);
        try {
            redisService.setObject("comment:" + articleId + ":" + userId + ":" + comment.getParentId(), comment, 15, TimeUnit.MINUTES);
            redisService.setObject("comment" + comment.getId(), comment, 15, TimeUnit.MINUTES);
            redisService.setObject("comment:" + comment.getId(), comment, 15, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.warn("写入评论缓存失败", e);
        }
        commentVO.setContent(comment.getContent());
        commentVO.setLikeCount(comment.getLikeCount());
        commentVO.setPublishDate(comment.getCreatedAt());
        commentVO.setCommentId(comment.getId());
        commentVO.setApproved(false);
        try {
            redisService.setObject("commentVO:" + articleId + ":" + userId + ":" + comment.getParentId(), commentVO, 15, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.warn("写入 commentVO 缓存失败", e);
        }
        return commentVO;
    }
    @Override
    @Transactional
    public PublishArticleVO publishArticle(Integer userId, PublishArticleDTO dto) {
        if (categoryMapper.selectById(dto.getCategoryId()) == null) {
            throw new BusinessException(400, "分类不存在");
        }
        Articles article = new Articles();
        article.setTitle(dto.getTitle());
        article.setContent(dto.getContent());
        String contentHtml = "";
        if (dto.getContent() != null && !dto.getContent().isBlank()) {
            try {
                MutableDataSet options = new MutableDataSet();
                Parser parser = Parser.builder(options).build();
                HtmlRenderer renderer = HtmlRenderer.builder(options).build();
                contentHtml = renderer.render(parser.parse(dto.getContent()));
            } catch (Exception ex) {
                log.error("flexmark 转换 Markdown 到 HTML 失败: {}", ex.getMessage());
                contentHtml = "";
            }
        }
        article.setContentHtml(contentHtml);
        if (dto.getSummary() == null || dto.getSummary().isBlank()) {
            String plain = dto.getContent();
            String summary = plain.length() > 200 ? plain.substring(0, 200) : plain;
            article.setSummary(summary);
        } else {
            article.setSummary(dto.getSummary());
        }
        article.setCoverImage(dto.getCoverImage());
        article.setAuthorId(userId);
        article.setCategoryId(dto.getCategoryId());
        article.setViewCount(0);
        article.setLikeCount(0);
        article.setCollectCount(0);
        article.setCommentCount(0);
        article.setStatus(dto.getIsPublic() ? 1 : 0);
        article.setIsTop(0);
        article.setDeleted(0);
        article.setArticlesStatus(dto.getIsPublic() ? 1 : 0);
        article.setCreatedAt(LocalDateTime.now());
        article.setUpdatedAt(LocalDateTime.now());
        if (dto.getIsPublic()) {
            article.setPublishedAt(LocalDateTime.now());
        }
        articlesMapper.insert(article);
        if (dto.getTagIds() != null && !dto.getTagIds().isEmpty()) {
            for (Integer tagId : dto.getTagIds()) {
                ArticleTag articleTag = new ArticleTag();
                articleTag.setArticleId(article.getId());
                articleTag.setTagId(tagId);
                articleTag.setCreatedAt(LocalDateTime.now());
                articleTagMapper.insert(articleTag);
            }
        }
        try {
            redisService.deleteByPattern("articles*");
            redisService.deleteByPattern("hotArticles*");
            redisService.deleteByPattern("recommendArticles*");
            redisService.deleteByPattern("tags*");
            redisService.deleteByPattern("categories*");
        } catch (Exception e) {
            log.error("清理文章相关缓存失败", e);
        }
        PublishArticleVO vo = new PublishArticleVO();
        vo.setArticleId(article.getId());
        return vo;
    }
    @Override
    @Transactional
    public PublishArticleVO saveDraft(Integer userId, PublishArticleDTO dto) {
        if (categoryMapper.selectById(dto.getCategoryId()) == null) {
            throw new BusinessException(400, "分类不存在");
        }
        Articles article = new Articles();
        article.setTitle(dto.getTitle());
        article.setContent(dto.getContent());
        String contentHtml = "";
        if (dto.getContent() != null && !dto.getContent().isBlank()) {
            try {
                MutableDataSet options = new MutableDataSet();
                Parser parser = Parser.builder(options).build();
                HtmlRenderer renderer = HtmlRenderer.builder(options).build();
                contentHtml = renderer.render(parser.parse(dto.getContent()));
            } catch (Exception ex) {
                log.error("flexmark 转换 Markdown 到 HTML 失败: {}", ex.getMessage());
                contentHtml = "";
            }
        }
        article.setContentHtml(contentHtml);
        if (dto.getSummary() == null || dto.getSummary().isBlank()) {
            String plain = dto.getContent() == null ? "" : dto.getContent();
            String summary = plain.length() > 200 ? plain.substring(0, 200) : plain;
            article.setSummary(summary);
        } else {
            article.setSummary(dto.getSummary());
        }
        article.setCoverImage(dto.getCoverImage());
        article.setAuthorId(userId);
        article.setCategoryId(dto.getCategoryId());
        article.setViewCount(0);
        article.setLikeCount(0);
        article.setCollectCount(0);
        article.setCommentCount(0);
        article.setStatus(0);
        article.setDeleted(0);
        article.setArticlesStatus(0);
        article.setCreatedAt(LocalDateTime.now());
        article.setUpdatedAt(LocalDateTime.now());
        log.info("插入文章前的article对象: {}", article);
        int insertResult = articlesMapper.insert(article);
        log.info("插入文章的结果 {}", insertResult);
        log.info("插入文章后的article对象: {}", article);
        log.info("插入文章后的article.getId(): {}", article.getId());
        if (dto.getTagIds() != null && !dto.getTagIds().isEmpty()) {
            for (Integer tagId : dto.getTagIds()) {
                ArticleTag articleTag = new ArticleTag();
                articleTag.setArticleId(article.getId());
                articleTag.setTagId(tagId);
                articleTag.setCreatedAt(LocalDateTime.now());
                articleTagMapper.insert(articleTag);
            }
        }
        try {
            redisService.deleteByPattern("articles*");
            redisService.deleteByPattern("hotArticles*");
            redisService.deleteByPattern("recommendArticles*");
            redisService.deleteByPattern("tags*");
            redisService.deleteByPattern("categories*");
        } catch (Exception e) {
            log.error("清理文章相关缓存失败", e);
        }
        PublishArticleVO vo = new PublishArticleVO();
        vo.setArticleId(article.getId());
        return vo;
    }
    @Override
    @Transactional
    public LikeVO likeComment(Integer commentId, Integer userId) {
        CommentLike commentLike = new CommentLike();
        LikeVO likeVO = new LikeVO();
        Comment comment = redisService.getObject("comment"+commentId.toString(), Comment.class);
        if(comment==null){
            comment = commentMapper.selectById(commentId);
            if (comment == null) {
                throw new BusinessException(404, "评论不存在");
            }
            redisService.setObject("comment"+commentId,comment,15, TimeUnit.MINUTES);
        }
        String lockKey = "commentLikeLock:" + userId + ":" + commentId;
        Object lock = LIKE_LOCKS.computeIfAbsent(lockKey, k -> new Object());
        synchronized (lock) {
            try {
                boolean isLiked;
                String isLikedStr = redisService.get("isCommentLiked:" + userId + ":" + commentId);
                if(isLikedStr!=null) {
                    isLiked = isLikedStr.equals("true");
                }
                else{
                    LambdaQueryWrapper<CommentLike> queryWrapper = new LambdaQueryWrapper<>();
                    queryWrapper.eq(CommentLike::getCommentId, commentId)
                            .eq(CommentLike::getUserId, userId);
                    isLiked = commentLikeMapper.selectOne(queryWrapper) != null;
                }
                if(isLiked) {
                    throw new BusinessException("您已点赞该评论，无需重复点赞");
                }
                commentLike.setCommentId(commentId);
                commentLike.setUserId(userId);
                commentLike.setCreateAt(LocalDateTime.now());
                commentLikeMapper.insert(commentLike);
                commentMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<Comment>()
                        .setSql("like_count = ifnull(like_count,0) + 1")
                        .eq("id", commentId)
                );
                Comment fresh = commentMapper.selectById(commentId);
                int currentCount = fresh != null ? (fresh.getLikeCount() == null ? 0 : fresh.getLikeCount()) : 0;
                likeVO.setLikeCount(currentCount);
                likeVO.setLikeStatus(true);
                redisService.setObject("comment"+commentId, fresh,15, TimeUnit.MINUTES);
                redisService.set("isCommentLiked:" + userId + ":" + commentId, String.valueOf(true), 60, TimeUnit.SECONDS);
                try {
                    redisService.deleteByPattern("article:comments:" + comment.getArticleId() + ":*");
                } catch (Exception e) {
                    log.warn("清理 article comments 缓存失败", e);
                }
                return likeVO;
            } catch (DuplicateKeyException dex) {
                Comment fresh = commentMapper.selectById(commentId);
                int currentCount = fresh != null ? (fresh.getLikeCount() == null ? 0 : fresh.getLikeCount()) : 0;
                likeVO.setLikeCount(currentCount);
                likeVO.setLikeStatus(true);
                redisService.set("isCommentLiked:" + userId + ":" + commentId, String.valueOf(true), 60, TimeUnit.SECONDS);
                return likeVO;
            } finally {
                LIKE_LOCKS.remove(lockKey);
            }
        }
    }
    @Override
    @Transactional
    public LikeVO unlikeComment(Integer commentId, Integer userId){
        LikeVO likeVO = new LikeVO();
        Comment comment = redisService.getObject("comment"+commentId.toString(), Comment.class);
        if(comment==null){
            comment = commentMapper.selectById(commentId);
            if (comment == null) {
                throw new BusinessException(404, "评论不存在");
            }
            redisService.setObject("comment"+commentId,comment,15, TimeUnit.MINUTES);
        }
        String lockKey = "commentLikeLock:" + userId + ":" + commentId;
        Object lock = LIKE_LOCKS.computeIfAbsent(lockKey, k -> new Object());
        synchronized (lock) {
            try {
                boolean isLiked;
                String isLikedStr = redisService.get("isCommentLiked:" + userId + ":" + commentId);
                if(isLikedStr!=null) {
                    isLiked = isLikedStr.equals("true");
                }
                else{
                    LambdaQueryWrapper<CommentLike> queryWrapper = new LambdaQueryWrapper<>();
                    queryWrapper.eq(CommentLike::getCommentId, commentId)
                            .eq(CommentLike::getUserId, userId);
                    isLiked = commentLikeMapper.selectOne(queryWrapper) != null;
                }
                if(!isLiked) {
                    throw new BusinessException("您已取消点赞该评论，无需重复取消点赞");
                }
                commentLikeMapper.delete(new LambdaQueryWrapper<CommentLike>()
                        .eq(CommentLike::getCommentId, commentId)
                        .eq(CommentLike::getUserId, userId));
                commentMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<Comment>()
                        .setSql("like_count = ifnull(like_count,0) - 1")
                        .eq("id", commentId)
                );
                Comment fresh = commentMapper.selectById(commentId);
                int currentCount = fresh != null ? (fresh.getLikeCount() == null ? 0 : fresh.getLikeCount()) : 0;
                likeVO.setLikeCount(currentCount);
                likeVO.setLikeStatus(false);
                redisService.setObject("comment"+commentId, fresh,15, TimeUnit.MINUTES);
                redisService.set("isCommentLiked:" + userId + ":" + commentId, String.valueOf(false), 60, TimeUnit.SECONDS);
                try {
                    redisService.deleteByPattern("article:comments:" + comment.getArticleId() + ":*");
                } catch (Exception e) {
                    log.warn("清理 article comments 缓存失败", e);
                }
                return likeVO;
            } finally {
                LIKE_LOCKS.remove(lockKey);
            }
        }
    }
    @Override
    public CommentsVO getArticleComments(Integer articleId, ArticleCommentDTO articleCommentDTO) {
        Articles article = redisService.getObject("article"+articleId, Articles.class);
        if (article == null) {
            article = articlesMapper.selectById(articleId);
            if (article == null) {
                throw new BusinessException("文章不存在或已删除");
            }
            redisService.setObject("article"+articleId, article, 15, TimeUnit.MINUTES);
        }
        int pageNum = (articleCommentDTO != null && articleCommentDTO.getPageNum() != null)
                ? articleCommentDTO.getPageNum() : 1;
        int pageSize = (articleCommentDTO != null && articleCommentDTO.getPageSize() != null)
                ? articleCommentDTO.getPageSize() : 20;
        String sortBy = (articleCommentDTO != null && articleCommentDTO.getSortBy() != null)
                ? articleCommentDTO.getSortBy() : "time";
        String orderBy = (articleCommentDTO != null && articleCommentDTO.getOrderBy() != null)
                ? articleCommentDTO.getOrderBy() : "desc";
        boolean asc = "asc".equalsIgnoreCase(orderBy);
        LambdaQueryWrapper<Comment> topWrapper = new LambdaQueryWrapper<Comment>()
                .eq(Comment::getArticleId, articleId)
                .eq(Comment::getStatus, 1)
                .and(w -> w.isNull(Comment::getParentId).or().eq(Comment::getParentId, 0));
        if ("like".equalsIgnoreCase(sortBy) || "likeCount".equalsIgnoreCase(sortBy)) {
            topWrapper.orderBy(true, asc, Comment::getLikeCount)
                    .orderBy(true, asc, Comment::getCreatedAt);
        } else {
            topWrapper.orderBy(true, asc, Comment::getCreatedAt);
        }
        Page<Comment> page = new Page<>(pageNum, pageSize);
        Page<Comment> topPage = commentMapper.selectPage(page, topWrapper);
        List<Comment> topComments = topPage.getRecords();
        List<Comment> childComments = Collections.emptyList();
        if (!topComments.isEmpty()) {
            List<Integer> topIds = topComments.stream().map(Comment::getId).toList();
            childComments = commentMapper.selectList(new LambdaQueryWrapper<Comment>()
                    .in(Comment::getParentId, topIds)
                    .eq(Comment::getStatus, 1)
                    .orderByAsc(Comment::getCreatedAt));
        }
        List<Comment> all = new ArrayList<>();
        all.addAll(topComments);
        all.addAll(childComments);
        Set<Integer> userIds = all.stream()
                .map(Comment::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Integer, String> usernameMap = redisService.getUserCacheBatch(userIds);
        Set<Integer> missingUserIds = userIds.stream()
                .filter(id -> !usernameMap.containsKey(id))
                .collect(Collectors.toSet());
        Map<Integer, String> dbUserMap = new HashMap<>();
        if (!missingUserIds.isEmpty()) {
            dbUserMap = userMapper.selectBatchIds(missingUserIds).stream()
                    .collect(Collectors.toMap(User::getId, User::getUsername));
            redisService.setUserCacheBatch(dbUserMap);
        }
        Map<Integer, String> finalUserMap = new HashMap<>(usernameMap);
        finalUserMap.putAll(dbUserMap);
        Map<Integer, String> avatarMap = redisService.getAvatarCacheBatch(userIds);
        Set<Integer> missingAvatarIds = userIds.stream()
                .filter(id -> !avatarMap.containsKey(id))
                .collect(Collectors.toSet());
        Map<Integer, String> dbAvatarMap = new HashMap<>();
        if (!missingAvatarIds.isEmpty()) {
            dbAvatarMap = userMapper.selectBatchIds(missingAvatarIds).stream()
                    .collect(Collectors.toMap(User::getId, User::getAvatar));
            redisService.setAvatarCacheBatch(dbAvatarMap);
        }
        Map<Integer, String> finalAvatarMap = new HashMap<>(avatarMap);
        finalAvatarMap.putAll(dbAvatarMap);
        Integer currentUserId = null;
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof CustomUserDetails cud) {
            currentUserId = cud.getUserId();
        }
        Map<Integer, List<Comment>> childGroup = childComments.stream()
                .collect(Collectors.groupingBy(c -> Optional.ofNullable(c.getParentId()).orElse(0)));
        List<CommentDetailsVO> records = new ArrayList<>();
        for (Comment top : topComments) {
            CommentDetailsVO topVO = toCommentDetailsVO(top, finalUserMap, finalAvatarMap, childGroup, currentUserId);
            records.add(topVO);
        }
        CommentsVO result = new CommentsVO();
        result.setCommentDetailsVOList(records);
        result.setTotal((int) topPage.getTotal());
        result.setPageNum((int) topPage.getCurrent());
        result.setPageSize((int) topPage.getSize());
        return result;
    }
    private CommentDetailsVO toCommentDetailsVO(Comment comment,
                                                Map<Integer, String> finalUserMap,
                                                Map<Integer, String> finalAvatarMap,
                                                Map<Integer, List<Comment>> childGroup,
                                                Integer currentUserId) {
        CommentDetailsVO vo = new CommentDetailsVO();
        vo.setCommentId(comment.getId());
        vo.setContent(comment.getContent());
        vo.setPublishDate(comment.getCreatedAt());
        vo.setLikeCount(comment.getLikeCount());
        AuthorVO userVO = new AuthorVO();
        userVO.setUserId(comment.getUserId());
        userVO.setUsername(finalUserMap.get(comment.getUserId()));
        String avatarPath = finalAvatarMap.get(comment.getUserId());
        if (avatarPath != null) {
            try {
                userVO.setAvatar(minioStorageService.getPresignedUrl(avatarPath));
            } catch (Exception e) {
                log.error("生成评论用户头像预签名URL失败: {}", e.getMessage());
                userVO.setAvatar(avatarPath);
            }
        }
        vo.setUser(userVO);
        if (currentUserId != null) {
            String likedKey = "isCommentLiked:" + currentUserId + ":" + comment.getId();
            String likedStr = redisService.get(likedKey);
            if (likedStr != null) {
                vo.setIsLiked("true".equals(likedStr));
            } else {
                boolean liked = commentLikeMapper.selectOne(new LambdaQueryWrapper<CommentLike>()
                        .eq(CommentLike::getCommentId, comment.getId())
                        .eq(CommentLike::getUserId, currentUserId)) != null;
                vo.setIsLiked(liked);
                redisService.set(likedKey, String.valueOf(liked), 15, TimeUnit.SECONDS);
            }
        } else {
            vo.setIsLiked(false);
        }
        List<Comment> children = childGroup.getOrDefault(comment.getId(), Collections.emptyList());
        if (!children.isEmpty()) {
            List<CommentDetailsVO> childVOs = new ArrayList<>();
            for (Comment child : children) {
                childVOs.add(toCommentDetailsVO(child, finalUserMap, finalAvatarMap, childGroup, currentUserId));
            }
            vo.setChildren(childVOs);
        } else {
            vo.setChildren(Collections.emptyList());
        }
        return vo;
    }
    @Override
    public ArticlesVO getUserArticles(Integer userId, net.avery.averyblog.dto.ArticlesDTO dto) {
        int pageNum = (dto != null && dto.getPageNum() != null) ? dto.getPageNum() : 1;
        int pageSize = (dto != null && dto.getPageSize() != null) ? dto.getPageSize() : 10;
        Integer status = dto != null ? dto.getStatus() : null;
        Integer categoryId = dto != null ? dto.getCategoryId() : null;
        Page<Articles> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Articles> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Articles::getAuthorId, userId)
                .eq(Articles::getDeleted, 0);
        if (status != null) {
            wrapper.eq(Articles::getStatus, status);
        }
        if (categoryId != null) {
            wrapper.eq(Articles::getCategoryId, categoryId);
        }
        wrapper.orderByDesc(Articles::getUpdatedAt);
        Page<Articles> articlePage = articlesMapper.selectPage(page, wrapper);
        List<ArticleVO> list = new ArrayList<>();
        for (Articles a : articlePage.getRecords()) {
            ArticleVO item = new ArticleVO();
            item.setArticleId(a.getId());
            item.setTitle(a.getTitle());
            item.setSummary(a.getSummary());
            item.setCoverImage(a.getCoverImage());
            item.setViewCount(a.getViewCount());
            item.setCommentCount(a.getCommentCount());
            item.setFavoriteCount(a.getCollectCount());
            item.setLikeCount(a.getLikeCount());
            item.setPublishDate(a.getPublishedAt());
            item.setUpdateDate(a.getUpdatedAt());
            item.setArticlesStatus(a.getArticlesStatus());
            list.add(item);
        }
        ArticlesVO vo = new ArticlesVO();
        vo.setArticleVOList(list);
        vo.setTotal((int) articlePage.getTotal());
        vo.setPageNum((int) articlePage.getCurrent());
        vo.setPageSize((int) articlePage.getSize());
        return vo;
    }
    @Override
    public PublishArticleDTO getUserArticleDetail(Integer userId, Integer articleId) {
        Articles article = articlesMapper.selectById(articleId);
        if (article == null || article.getDeleted() != null && article.getDeleted() == 1) {
            throw new BusinessException(404, "文章不存在");
        }
        if (!userId.equals(article.getAuthorId())) {
            throw new BusinessException(403, "无权访问该文章");
        }
        PublishArticleDTO dto = new PublishArticleDTO();
        dto.setTitle(article.getTitle());
        dto.setContent(article.getContent());
        dto.setSummary(article.getSummary());
        dto.setCoverImage(article.getCoverImage());
        dto.setCategoryId(article.getCategoryId());
        dto.setIsPublic(article.getStatus() != null && article.getStatus() == 1);
        dto.setTagIds(articleTagMapper.selectList(new LambdaQueryWrapper<ArticleTag>().eq(ArticleTag::getArticleId, articleId))
                .stream().map(ArticleTag::getTagId).collect(Collectors.toList()));
        return dto;
    }
    @Override
    @Transactional
    public void updateArticleCover(Integer articleId, String coverImage) {
        Articles article = articlesMapper.selectById(articleId);
        if (article == null || article.getDeleted() != null && article.getDeleted() == 1) {
            throw new BusinessException(404, "文章不存在");
        }
        article.setCoverImage(coverImage);
        article.setUpdatedAt(LocalDateTime.now());
        articlesMapper.updateById(article);
        try {
            redisService.deleteByPattern("article" + articleId);
            redisService.deleteByPattern("articles*" + articleId);
        } catch (Exception e) {
            log.error("清理文章相关缓存失败", e);
        }
    }
    @Override
    @Transactional
    public void updateArticle(Integer userId, Integer articleId, PublishArticleDTO dto) {
        Articles article = articlesMapper.selectById(articleId);
        if (article == null || article.getDeleted() != null && article.getDeleted() == 1) {
            throw new BusinessException(404, "文章不存在");
        }
        if (!userId.equals(article.getAuthorId())) {
            throw new BusinessException(403, "无权修改该文章");
        }
        article.setTitle(dto.getTitle());
        article.setContent(dto.getContent());
        article.setSummary(dto.getSummary() == null || dto.getSummary().isBlank() ?
                (dto.getContent() == null ? "" : dto.getContent().substring(0, Math.min(200, dto.getContent().length()))) : dto.getSummary());
        article.setCoverImage(dto.getCoverImage());
        article.setCategoryId(dto.getCategoryId());
        article.setStatus(dto.getIsPublic() ? 1 : 0);
        article.setUpdatedAt(LocalDateTime.now());
        if (dto.getIsPublic() && (article.getPublishedAt() == null)) {
            article.setPublishedAt(LocalDateTime.now());
        }
        articlesMapper.updateById(article);
        articleTagMapper.delete(new LambdaQueryWrapper<ArticleTag>().eq(ArticleTag::getArticleId, articleId));
        if (dto.getTagIds() != null && !dto.getTagIds().isEmpty()) {
            for (Integer tagId : dto.getTagIds()) {
                ArticleTag articleTag = new ArticleTag();
                articleTag.setArticleId(articleId);
                articleTag.setTagId(tagId);
                articleTag.setCreatedAt(LocalDateTime.now());
                articleTagMapper.insert(articleTag);
            }
        }
        try {
            redisService.deleteByPattern("article" + articleId);
            redisService.deleteByPattern("articles*");
            redisService.deleteByPattern("hotArticles*");
            redisService.deleteByPattern("recommendArticles*");
            redisService.deleteByPattern("tags*");
            redisService.deleteByPattern("categories*");
        } catch (Exception e) {
            log.error("清理文章相关缓存失败", e);
        }
    }
    @Override
    @Transactional
    public void deleteArticle(Integer userId, Integer articleId) {
        log.info("开始删除文章： articleId={}, userId={}", articleId, userId);
        Articles article = articlesMapper.selectById(articleId);
        log.info("查询到文章： article={}", article);
        if (article == null || article.getDeleted() != null && article.getDeleted() == 1) {
            throw new BusinessException(404, "文章不存在");
        }
        if (!userId.equals(article.getAuthorId())) {
            throw new BusinessException(403, "无权删除该文章");
        }
        UpdateWrapper<Articles> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", articleId)
                     .set("deleted", 1)
                     .set("deleted_at", LocalDateTime.now());
        int result = articlesMapper.update(null, updateWrapper);
        log.info("执行update结果: result={}", result);
        try {
            redisService.deleteByPattern("article" + articleId);
            redisService.deleteByPattern("articles*");
            redisService.deleteByPattern("hotArticles*");
            redisService.deleteByPattern("recommendArticles*");
            redisService.deleteByPattern("tags*");
            redisService.deleteByPattern("categories*");
        } catch (Exception e) {
            log.error("清理文章相关缓存失败", e);
        }
    }
}
