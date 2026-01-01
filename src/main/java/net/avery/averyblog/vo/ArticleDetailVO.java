package net.avery.averyblog.vo;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;
@Data
public class ArticleDetailVO {
    private Integer articleId;
    private String title;
    private String content;
    private String contentHtml;
    private String summary;
    private String coverImage;
    private Integer viewCount;
    private Integer favoriteCount;
    private Integer commentCount;
    private LocalDateTime publishDate;
    private LocalDateTime updateDate;
    private AuthorVO author;
    private CategoryVO category;
    private List<TagsVO> tags;
    private Boolean isLiked;
    private Boolean isFavorited;
}

