package net.avery.averyblog.vo;
import lombok.Data;
import java.time.LocalDateTime;
@Data
public class RecommendArticleVO {
    private Integer articleId;
    private String title;
    private String coverImage;
    private Integer viewCount;
    private LocalDateTime publishDate;
}

