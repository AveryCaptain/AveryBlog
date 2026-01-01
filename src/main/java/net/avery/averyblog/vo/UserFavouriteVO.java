package net.avery.averyblog.vo;
import lombok.Data;
import java.time.LocalDateTime;
@Data
public class UserFavouriteVO {
    private Integer articleId;
    private String title;
    private String summary;
    private String coverImage;
    private Integer viewCount;
    private LocalDateTime publishDate;
    private LocalDateTime favouriteDate;
}

