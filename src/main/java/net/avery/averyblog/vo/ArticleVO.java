package net.avery.averyblog.vo;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;
@Data
public class ArticleVO {
    private Integer articleId;
    private String title;
    private String summary;
    private String coverImage;
    private Integer viewCount;
    private Integer favoriteCount;
    private Integer likeCount;
    private Integer commentCount;
    private LocalDateTime publishDate;
    private LocalDateTime updateDate;
    private AuthorVO author;
    private CategoryVO category;
    private List<TagsVO> tagsVOList;
    private Integer articlesStatus;
}

