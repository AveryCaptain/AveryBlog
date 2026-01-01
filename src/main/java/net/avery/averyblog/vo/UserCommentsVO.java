package net.avery.averyblog.vo;
import lombok.Data;
import java.util.List;
@Data
public class UserCommentsVO {
    private List<UserCommentVO> userComment;
    private Integer total;
    private Integer pageNum;
    private Integer pageSize;
}

