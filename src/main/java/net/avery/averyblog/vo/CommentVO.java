package net.avery.averyblog.vo;
import lombok.Data;
import java.time.LocalDateTime;
@Data
public class CommentVO {
    private Integer commentId;
    private String content;
    private LocalDateTime publishDate;
    private Integer likeCount;
    private boolean isApproved;
}

