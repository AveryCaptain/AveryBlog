package net.avery.averyblog.controller;

import jakarta.validation.Valid;
import net.avery.averyblog.common.Result;
import net.avery.averyblog.dto.ArticlesDTO;
import net.avery.averyblog.dto.HotArticleDTO;
import net.avery.averyblog.dto.RecommendArticlesDTO;
import net.avery.averyblog.dto.SearchDTO;
import net.avery.averyblog.service.HomeService;
import net.avery.averyblog.service.RedisService;
import net.avery.averyblog.vo.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.springframework.web.bind.annotation.RestController;
import java.util.Objects;


@RestController
@RequestMapping("/api/v1/home")
public class HomeController {

    @Autowired
    RedisService redisService;
    @Autowired
    HomeService homeService;


    @GetMapping("/articles")
    public Result<ArticlesVO> getArticles(@RequestParam(name = "pageNum", defaultValue = "1") Integer pageNum,
                                          @RequestParam(name = "pageSize", defaultValue = "3") Integer pageSize,
                                          @RequestParam(name = "sortBy", required = false) String sortBy,
                                          @RequestParam(name = "sortOrder", required = false) String sortOrder,
                                          @RequestParam(name = "categoryId", required = false) Integer categoryId,
                                          @RequestParam(name = "tagId", required = false) Integer tagId,
                                          @RequestParam(name = "nickname", required = false) String nickname) {
        ArticlesDTO dto = new ArticlesDTO();
        dto.setPageNum(pageNum);
        dto.setPageSize(pageSize);
        dto.setSortBy(sortBy);
        dto.setSortOrder(sortOrder);
        dto.setCategoryId(categoryId);
        dto.setTagId(tagId);
        dto.setNickname(nickname);
        String cacheKey = "articles:articlesVO:"
                + pageNum + ":" + pageSize + ":"
                + Objects.toString(sortBy, "null") + ":"
                + Objects.toString(sortOrder, "null") + ":"
                + Objects.toString(categoryId, "null") + ":"
                + Objects.toString(tagId, "null") + ":"
                + Objects.toString(nickname, "null");
        ArticlesVO articlesVO = redisService.getObject(cacheKey, ArticlesVO.class);
        if (articlesVO != null) {
            return Result.success(articlesVO);
        }
        articlesVO = homeService.getArticles(dto);
        redisService.setObject(cacheKey, articlesVO, 60, TimeUnit.SECONDS);
        return Result.success(articlesVO);
    }
    @GetMapping("/search")
    public Result<SearchsVO> getSearchs(@Valid SearchDTO dto){
        SearchsVO searchsVO = redisService.getObject("searchs:searchsVO"+":"
                +dto.getKeyword()+":"
                +dto.getSearchType()+":"
                +dto.getSortBy()+":"
                +dto.getSortOrder()+":"
                +dto.getPageNum().toString()+":"
                +dto.getPageSize().toString(), SearchsVO.class);
        if(searchsVO != null){
            return Result.success(searchsVO);
        }
        searchsVO= homeService.getSearchs(dto);
        redisService.setObject("searchs:searchsVO"+":"
                +dto.getKeyword()+":"
                +dto.getSearchType()+":"
                +dto.getSortBy()+":"
                +dto.getSortOrder()+":"
                +dto.getPageNum().toString()+":"
                +dto.getPageSize().toString(), searchsVO, 15, TimeUnit.SECONDS);
        return Result.success(searchsVO);
    }
    @GetMapping("/hot-articles")
    public Result<List<HotArticlesVO>> getHotArticles(@Valid HotArticleDTO dto){
        Integer limit = dto.getLimit();
        HotArticlesVO hotArticlesVO= redisService.getObject("hotArticles:hotArticlesVO"+":"
                +limit, HotArticlesVO.class );
        if(hotArticlesVO != null){
            return Result.success(List.of(hotArticlesVO));
        }
        hotArticlesVO = homeService.getHotArticles(dto);
        redisService.setObject("hotArticles:hotArticlesVO"+":"
                +limit, hotArticlesVO, 60, TimeUnit.SECONDS);
        return Result.success(List.of(hotArticlesVO));
    }
    @GetMapping("/recommend-articles")
    public Result<RecommendArticlesVO> getRecommendArticles(@Valid RecommendArticlesDTO dto){
        RecommendArticlesVO recommendArticlesVO = redisService.getObject("recommend:recommendArticlesVO"+":"
                +dto.getLimit(), RecommendArticlesVO.class);
        if(recommendArticlesVO != null){
            return Result.success(recommendArticlesVO);
        }
        recommendArticlesVO = homeService.getRecommendArticles(dto);
        redisService.setObject("recommend:recommendArticlesVO"+":"
                +dto.getLimit(), recommendArticlesVO, 60, TimeUnit.SECONDS);
        return Result.success(recommendArticlesVO);
    }
    @GetMapping("/tags")
    public Result<TagsWithArticleCountVO> getTags(){
        TagsWithArticleCountVO tagsVOWithArticleCount =
                redisService.getObject("blog:tags:list",
                        TagsWithArticleCountVO.class);
        if(tagsVOWithArticleCount != null){
            return Result.success(tagsVOWithArticleCount);
        }
        tagsVOWithArticleCount = homeService.getTags();
        redisService.setObject("blog:tags:list", tagsVOWithArticleCount, 3600, TimeUnit.SECONDS);
        return Result.success(tagsVOWithArticleCount);
    }
    @GetMapping("/categories")
    public Result<CategoriesVO> getCategories(){
        CategoriesVO categoriesVO = redisService.getObject("blog:categories:list", CategoriesVO.class);
        if (categoriesVO != null) {
            return Result.success(categoriesVO);
        }
        categoriesVO = homeService.getCategories();
        redisService.setObject("blog:categories:list", categoriesVO, 3600, TimeUnit.SECONDS);
        return Result.success(categoriesVO);
    }
}

