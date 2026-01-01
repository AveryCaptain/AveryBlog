package net.avery.averyblog.vo;
import lombok.Data;
import java.time.LocalDateTime;
@Data
public class HotArticleVO {
    private Integer articleId;
    private String Title;
    private Integer viewCount;
    private LocalDateTime publishTime;
}

