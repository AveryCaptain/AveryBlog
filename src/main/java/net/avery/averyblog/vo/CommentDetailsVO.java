package net.avery.averyblog.vo;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;
@Data
public class CommentDetailsVO {
    private Integer commentId;
    private String content;
    private LocalDateTime publishDate;
    private Integer likeCount;
    private Boolean isLiked;
    private AuthorVO user;
    private List<CommentDetailsVO> children;
}

