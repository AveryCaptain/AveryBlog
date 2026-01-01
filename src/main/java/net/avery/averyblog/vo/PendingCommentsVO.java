package net.avery.averyblog.vo;
import lombok.Data;
import java.util.List;
@Data
public class PendingCommentsVO {
    List<PendingCommentVO> pendingCommentVOList;
    private Integer total;
    private Integer pageNum;
    private Integer pageSize;
}

