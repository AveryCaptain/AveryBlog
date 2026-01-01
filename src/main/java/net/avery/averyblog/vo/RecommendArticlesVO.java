package net.avery.averyblog.vo;
import lombok.Data;
import java.util.ArrayList;
import java.util.List;
@Data
public class RecommendArticlesVO {
    private List<RecommendArticleVO> recommendArticleVOList = new ArrayList<>();
}

