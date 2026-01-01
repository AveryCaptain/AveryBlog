package net.avery.averyblog.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import net.avery.averyblog.entity.ArticleTag;
import net.avery.averyblog.entity.Articles;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.data.repository.query.Param;
import java.util.List;
@Mapper
public interface ArticlesMapper extends BaseMapper<Articles> {
    List<ArticleTag> getArticleTagsByArticleId(Integer id);
    IPage<Articles> searchByKeywordWithSort(
            Page<Articles> page,
            @Param("keyword") String keyword,
            @Param("sortDirection") String sortDirection
    );
    List<Articles> getArticlesByRecommend(
            @Param("limit") Integer limit
    );
}

