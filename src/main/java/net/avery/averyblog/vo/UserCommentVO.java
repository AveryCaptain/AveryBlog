package net.avery.averyblog.vo;
import lombok.Data;
import java.time.LocalDateTime;
@Data
public class UserCommentVO {
    private Integer commentId;
    private String content;
    private LocalDateTime publishDate;
    private Integer likeCount;
    private ArticleSimpleVO article;
    private boolean isApproved;
    private Integer status;
}

