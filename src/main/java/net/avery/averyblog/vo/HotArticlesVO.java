package net.avery.averyblog.vo;
import lombok.Data;
import java.util.ArrayList;
import java.util.List;
@Data
public class HotArticlesVO {
    private List<HotArticleVO> hotArticleVOList = new ArrayList<>();
}

