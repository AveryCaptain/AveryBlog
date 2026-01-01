package net.avery.averyblog.vo;
import lombok.Data;
import java.time.LocalDateTime;
@Data
public class PendingCommentVO {
    private Integer commentId;
    private String content;
    private LocalDateTime publishDate;
    private AuthorVO user;
    private ArticleTitleVO articleTitle;
}

