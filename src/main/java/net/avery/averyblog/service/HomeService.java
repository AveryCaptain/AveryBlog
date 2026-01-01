package net.avery.averyblog.service;
import jakarta.validation.Valid;
import net.avery.averyblog.dto.ArticlesDTO;
import net.avery.averyblog.dto.HotArticleDTO;
import net.avery.averyblog.dto.RecommendArticlesDTO;
import net.avery.averyblog.dto.SearchDTO;
import net.avery.averyblog.vo.*;
public interface HomeService {
    ArticlesVO getArticles(ArticlesDTO dto);
    SearchsVO getSearchs(@Valid SearchDTO dto);
    HotArticlesVO getHotArticles(@Valid HotArticleDTO dto);
    RecommendArticlesVO getRecommendArticles(@Valid RecommendArticlesDTO dto);
    TagsWithArticleCountVO getTags();
    CategoriesVO getCategories();
}
