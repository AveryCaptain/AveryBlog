package net.avery.averyblog.service.impl;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.metadata.OrderItem;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import net.avery.averyblog.dto.ArticlesDTO;
import net.avery.averyblog.dto.HotArticleDTO;
import net.avery.averyblog.dto.RecommendArticlesDTO;
import net.avery.averyblog.dto.SearchDTO;
import net.avery.averyblog.entity.Articles;
import net.avery.averyblog.entity.Category;
import net.avery.averyblog.entity.Tag;
import net.avery.averyblog.entity.User;
import net.avery.averyblog.exception.BusinessException;
import net.avery.averyblog.mapper.ArticlesMapper;
import net.avery.averyblog.mapper.CategoryMapper;
import net.avery.averyblog.mapper.TagMapper;
import net.avery.averyblog.mapper.UserMapper;
import net.avery.averyblog.service.HomeService;
import net.avery.averyblog.service.MinioStorageService;
import net.avery.averyblog.service.RedisService;
import net.avery.averyblog.vo.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.*;
import java.util.stream.Collectors;
@Service
public class HomeServiceImpl implements HomeService {
    private static final Logger logger = LoggerFactory.getLogger(HomeServiceImpl.class);
    @Autowired
    ArticlesMapper articlesMapper;
    @Autowired
    UserMapper userMapper;
    @Autowired
    CategoryMapper categoryMapper;
    @Autowired
    TagMapper tagMapper;
    @Autowired
    private RedisService redisService;
    @Autowired
    private MinioStorageService minioStorageService;
    @Override
    public ArticlesVO getArticles(ArticlesDTO dto) {
        Page<Articles> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        LambdaQueryWrapper<Articles> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Articles::getStatus,1);
        queryWrapper.eq(Articles::getDeleted,0);
        queryWrapper.eq(Articles::getArticlesStatus,2);
        if (dto.getNickname() != null && !dto.getNickname().isBlank()) {
            LambdaQueryWrapper<User> userQ = new LambdaQueryWrapper<>();
            userQ.eq(User::getNickname, dto.getNickname());
            List<User> matchedUsers = userMapper.selectList(userQ);
            if (matchedUsers == null || matchedUsers.isEmpty()) {
                ArticlesVO emptyVo = new ArticlesVO();
                emptyVo.setArticleVOList(Collections.emptyList());
                emptyVo.setTotal(0);
                emptyVo.setPageNum(dto.getPageNum());
                emptyVo.setPageSize(dto.getPageSize());
                return emptyVo;
            }
            Set<Integer> authorIdsFromNickname = matchedUsers.stream().map(User::getId).collect(Collectors.toSet());
            queryWrapper.in(Articles::getAuthorId, authorIdsFromNickname);
        }
        String sortByColumn = mapSortByToColumn(dto.getSortBy());
        if (sortByColumn == null) {
            sortByColumn = "published_at";
        }
        logger.debug("getArticles: sortBy='{}' mappedTo='{}' sortOrder='{}'", dto.getSortBy(), sortByColumn, dto.getSortOrder());
        if(Objects.equals(dto.getSortOrder(), "desc")) {
            page.addOrder(OrderItem.desc(sortByColumn));
        } else {
            page.addOrder(OrderItem.asc(sortByColumn));
        }
        if(dto.getCategoryId() != null) {
            queryWrapper.eq(Articles::getCategoryId, dto.getCategoryId());
        }
        if(dto.getTagId() != null) {
            queryWrapper.inSql(Articles::getId,
                "SELECT article_id FROM avery_article_tag WHERE tag_id = " + dto.getTagId());
        }
        Page<Articles> result = articlesMapper.selectPage(page, queryWrapper);
        ArticlesVO articlesvo = new ArticlesVO();
        articlesvo.setTotal((int)result.getTotal());
        articlesvo.setPageNum((int)result.getCurrent());
        articlesvo.setPageSize((int)result.getSize());
        Set<Integer> authorIds = result.getRecords().stream()
                .map(Articles::getAuthorId)
                .collect(Collectors.toSet());
        Map<Integer, User> userMap = new HashMap<>();
        if (!authorIds.isEmpty()) {
            userMap = userMapper.selectBatchIds(new ArrayList<>(authorIds)).stream()
                    .collect(Collectors.toMap(User::getId, u -> u));
        }
        Map<Integer,String> cacheAvatarMap = redisService.getAvatarCacheBatch(authorIds);
        Set<Integer> missingAvatarIds = authorIds.stream()
                .filter(id -> !cacheAvatarMap.containsKey(id))
                .collect(Collectors.toSet());
        Map<Integer,String> dbAvatarMap = new HashMap<>();
        if(!missingAvatarIds.isEmpty()){
            dbAvatarMap = userMapper.selectBatchIds(missingAvatarIds).stream()
                    .collect(Collectors.toMap(User::getId, User::getAvatar));
            redisService.setAvatarCacheBatch(dbAvatarMap);
        }
        Map<Integer,String> finalAvatarCacheMap = new HashMap<>(cacheAvatarMap);
        finalAvatarCacheMap.putAll(dbAvatarMap);
        Map<Integer, String> finalUserCacheMap = new HashMap<>();
        if (userMap != null && !userMap.isEmpty()) {
            userMap.forEach((k, v) -> finalUserCacheMap.put(k, v.getNickname()));
        }
        Set<Integer> categoryIds = result.getRecords().stream()
                .map(Articles::getCategoryId)
                .collect(Collectors.toSet());
        Map<Integer,String> cacheCategoryMap = redisService.getCategoryCacheBatch(categoryIds);
        Set<Integer> missingCategoryIds = categoryIds.stream()
                .filter(id -> !cacheCategoryMap.containsKey(id))
                .collect(Collectors.toSet());
        Map<Integer,String> dbCategoryMap = new HashMap<>();
        if(!missingCategoryIds.isEmpty()){
            dbCategoryMap = categoryMapper.selectBatchIds(missingCategoryIds).stream()
                    .collect(Collectors.toMap(Category::getId, Category::getName));
            redisService.setCategoryCacheBatch(dbCategoryMap);
        }
        Map<Integer,String> finalCategoryCacheMap = new HashMap<>(cacheCategoryMap);
        finalCategoryCacheMap.putAll(dbCategoryMap);
        Set<Integer> articleIds = result.getRecords().stream().map(Articles::getId).collect(Collectors.toSet());
        Map<Integer, List<TagsVO>> tagsMap = redisService.getArticleTagsCacheBatch(articleIds);
        List<ArticleVO> articleVOList = new ArrayList<>();
        for (Articles article : result.getRecords()) {
            ArticleVO articleVO = new ArticleVO();
            AuthorVO authorVO = new AuthorVO();
            CategoryVO categoryVO = new CategoryVO();
            articleVO.setArticleId(article.getId());
            articleVO.setTitle(article.getTitle());
            articleVO.setSummary(article.getSummary());
            if (article.getCoverImage() != null) {
                try {
                    String presignedUrl = minioStorageService.getPresignedUrl(article.getCoverImage());
                    articleVO.setCoverImage(presignedUrl);
                } catch (Exception e) {
                    articleVO.setCoverImage(article.getCoverImage());
                }
            }
            articleVO.setViewCount(article.getViewCount());
            articleVO.setFavoriteCount(article.getLikeCount());
            articleVO.setLikeCount(article.getLikeCount());
            articleVO.setCommentCount(article.getCommentCount());
            articleVO.setPublishDate(article.getPublishedAt());
            List<TagsVO> cachedTags = tagsMap.getOrDefault(article.getId(), Collections.emptyList());
            if (!cachedTags.isEmpty()) {
                articleVO.setTagsVOList(cachedTags);
            } else {
                List<TagsVO> dbTags = tagMapper.selectTagsByArticleId(article.getId());
                articleVO.setTagsVOList(dbTags);
                redisService.setArticleTagsCache(article.getId(), dbTags);
            }
            User u = userMap.get(article.getAuthorId());
            authorVO.setUserId(article.getAuthorId());
            if (u != null) {
                authorVO.setUsername(u.getUsername());
                authorVO.setNickname(u.getNickname());
            } else {
                authorVO.setNickname(finalUserCacheMap.get(article.getAuthorId()));
            }
            String avatarPath = finalAvatarCacheMap.get(article.getAuthorId());
            if (avatarPath != null) {
                try {
                    String presignedUrl = minioStorageService.getPresignedUrl(avatarPath);
                    authorVO.setAvatar(presignedUrl);
                } catch (Exception e) {
                    authorVO.setAvatar(avatarPath);
                }
            }
            articleVO.setAuthor(authorVO);
            categoryVO.setCategoryId(article.getCategoryId());
            categoryVO.setCategoryName(finalCategoryCacheMap.get(article.getCategoryId()));
            articleVO.setCategory(categoryVO);
            articleVOList.add(articleVO);
        }
        articlesvo.setArticleVOList(articleVOList);
        return articlesvo;
    }
    private String mapSortByToColumn(String sortBy) {
        if (sortBy == null) return null;
        switch (sortBy) {
            case "publishDate":
                return "published_at";
            case "createdAt":
            case "createAt":
                return "created_at";
            case "viewCount":
                return "view_count";
            case "likeCount":
                return "like_count";
            case "favoriteCount":
                return "like_count";
            case "collectCount":
                return "collect_count";
            case "commentCount":
                return "comment_count";
            case "id":
                return "id";
            default:
                return null;
        }
    }
    @Override
    public SearchsVO getSearchs(SearchDTO dto) {
        Page<Articles> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        if(Objects.equals(dto.getSortBy(),"relevance")){
            IPage<Articles> result = articlesMapper.searchByKeywordWithSort(page, dto.getKeyword(),dto.getSortOrder());
            return getSearchsVO(result);
        }
        else {
            LambdaQueryWrapper<Articles> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Articles::getStatus, 1);
            wrapper.eq(Articles::getDeleted, 0);
            wrapper.exists("SELECT 1 FROM avery_user u WHERE u.id = avery_article.author_id AND u.avatar_status = 2");
            if (Objects.equals(dto.getSearchType(), "title")) {
                wrapper.eq(Articles::getTitle, dto.getKeyword());
            }
            if (Objects.equals(dto.getSearchType(), "content")) {
                wrapper.like(Articles::getContent, dto.getKeyword());
            }
            if (Objects.equals(dto.getSearchType(), "all")) {
                wrapper.eq(Articles::getTitle, dto.getKeyword())
                        .or()
                        .like(Articles::getContent, dto.getKeyword());
            } else {
                throw new BusinessException(400, "Invalid search type");
            }
            String sortByColumn = mapSortByToColumn(dto.getSortBy());
            if (sortByColumn == null) sortByColumn = "published_at";
            if(Objects.equals(dto.getSortOrder(), "desc")) {
                page.addOrder(OrderItem.desc(sortByColumn));
            }
            else{
                page.addOrder(OrderItem.asc(sortByColumn));
            }
            Page<Articles> result = articlesMapper.selectPage(page, wrapper);
            return getSearchsVO(result);
        }
    }
    @Override
    public HotArticlesVO getHotArticles(HotArticleDTO dto) {
        HotArticlesVO hotArticlesVO = new HotArticlesVO();
        LambdaQueryWrapper<Articles> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Articles::getStatus, 1);
        wrapper.eq(Articles::getDeleted, 0);
        wrapper.eq(Articles::getArticlesStatus,2);
        wrapper.orderByDesc(Articles::getViewCount);
        List<Articles> hotArticles= articlesMapper.selectList(wrapper);
        for(Articles article : hotArticles){
            HotArticleVO hotArticleVO = new HotArticleVO();
            hotArticleVO.setArticleId(article.getId());
            hotArticleVO.setPublishTime(article.getPublishedAt());
            hotArticleVO.setTitle(article.getTitle());
            hotArticleVO.setViewCount(article.getViewCount());
            hotArticlesVO.getHotArticleVOList().add(hotArticleVO);
            if(hotArticlesVO.getHotArticleVOList().size() >= dto.getLimit()) {
                break;
            }
        }
        return hotArticlesVO;
    }
    @Override
    public RecommendArticlesVO getRecommendArticles(RecommendArticlesDTO dto) {
        RecommendArticlesVO recommendArticlesVO = new RecommendArticlesVO();
        List<Articles> RecommendArticles = articlesMapper.getArticlesByRecommend(dto.getLimit());
        for(Articles article : RecommendArticles){
            RecommendArticleVO recommendArticleVO = new RecommendArticleVO();
            recommendArticleVO.setArticleId(article.getId());
            recommendArticleVO.setTitle(article.getTitle());
            if (article.getCoverImage() != null) {
                try {
                    String presignedUrl = minioStorageService.getPresignedUrl(article.getCoverImage());
                    recommendArticleVO.setCoverImage(presignedUrl);
                } catch (Exception e) {
                    recommendArticleVO.setCoverImage(article.getCoverImage());
                }
            }
            recommendArticleVO.setViewCount(article.getViewCount());
            recommendArticleVO.setPublishDate(article.getPublishedAt());
            recommendArticlesVO.getRecommendArticleVOList().add(recommendArticleVO);
            if(recommendArticlesVO.getRecommendArticleVOList().size() >= dto.getLimit()) {
                break;
            }
        }
        return recommendArticlesVO;
    }
    @Override
    public TagsWithArticleCountVO getTags() {
        TagsWithArticleCountVO tagsWithArticleCountVO = new TagsWithArticleCountVO();
        TagWithArticleCountVO tagWithArticleCountVO = new TagWithArticleCountVO();
        LambdaQueryWrapper<Tag> wrapper = new LambdaQueryWrapper<>();
        List<Tag> tagList = tagMapper.selectList(wrapper);
        for(Tag tag : tagList){
            tagWithArticleCountVO.setTagId(tag.getId());
            tagWithArticleCountVO.setTagName(tag.getName());
            tagWithArticleCountVO.setArticleCount(tag.getArticleCount());
            tagsWithArticleCountVO.getTagVOWithArticleCountList().add(tagWithArticleCountVO);
        }
        return tagsWithArticleCountVO;
    }
    @Override
    public CategoriesVO getCategories() {
        CategoriesVO categoriesVO = new CategoriesVO();
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();
        List<Category> categoryList = categoryMapper.selectList(wrapper);
        for(Category category : categoryList){
            CategoryVO categoryVO = new CategoryVO();
            categoryVO.setCategoryId(category.getId());
            categoryVO.setCategoryName(category.getName());
            categoryVO.setSlug(category.getSlug());
            categoryVO.setParentId(category.getParentId());
            categoryVO.setSortOrder(category.getSortOrder());
            categoryVO.setStatus(category.getStatus());
            categoryVO.setArticleCount(category.getArticleCount());
            categoriesVO.getCategoryVOList().add(categoryVO);
        }
        return categoriesVO;
    }
    private SearchsVO getSearchsVO(IPage<Articles> result) {
        SearchsVO searchsVO = new SearchsVO();
        List<SearchVO> searchVOList = new ArrayList<>();
        Set<Integer> authorIds = result.getRecords().stream()
                .map(Articles::getAuthorId)
                .collect(Collectors.toSet());
        Map<Integer, User> userMap = new HashMap<>();
        if (!authorIds.isEmpty()) {
            userMap = userMapper.selectBatchIds(new ArrayList<>(authorIds)).stream()
                    .collect(Collectors.toMap(User::getId, u -> u));
        }
        Map<Integer,String> finalUserCacheMap = new HashMap<>();
        userMap.forEach((k,v) -> finalUserCacheMap.put(k, v.getNickname()));
        for (Articles article : result.getRecords()) {
            SearchVO searchVO = new SearchVO();
            AuthorVO authorVO = new AuthorVO();
            searchVO.setArticleId(article.getId());
            searchVO.setTitle(article.getTitle());
            searchVO.setSummary(article.getSummary());
            if (article.getCoverImage() != null) {
                try {
                    String presignedUrl = minioStorageService.getPresignedUrl(article.getCoverImage());
                    searchVO.setCoverImage(presignedUrl);
                } catch (Exception e) {
                    searchVO.setCoverImage(article.getCoverImage());
                }
            }
            searchVO.setViewCount(article.getViewCount());
            searchVO.setFavoriteCount(article.getLikeCount());
            searchVO.setCommentCount(article.getCommentCount());
            searchVO.setPunishDate(article.getPublishedAt());
            authorVO.setUserId(article.getAuthorId());
            User u = userMap.get(article.getAuthorId());
            if (u != null) {
                authorVO.setNickname(u.getNickname());
                authorVO.setUsername(u.getUsername());
            } else {
                authorVO.setNickname(finalUserCacheMap.get(article.getAuthorId()));
            }
             searchVO.setAuthor(authorVO);
             searchVOList.add(searchVO);
         }
        searchsVO.setSearchVOList(searchVOList);
        searchsVO.setTotal((int) result.getTotal());
        searchsVO.setPageNum((int) result.getCurrent());
        searchsVO.setPageSize((int) result.getSize());
        return searchsVO;
    }
}
