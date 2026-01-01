package net.avery.averyblog.vo;
import lombok.Data;
import java.time.LocalDateTime;
@Data
public class SearchVO {
    private Integer articleId;
    private String title;
    private String summary;
    private String coverImage;
    private Integer viewCount;
    private Integer favoriteCount;
    private Integer commentCount;
    private LocalDateTime punishDate;
    private AuthorVO author;
}

