package net.avery.averyblog.vo;
import lombok.Data;
import java.util.List;
@Data
public class ArticlesVO {
    private List<ArticleVO> articleVOList;
    private Integer total;
    private Integer pageNum;
    private Integer pageSize;
}

