package net.avery.averyblog.vo;
import lombok.Data;
import java.util.List;
@Data
public class CommentsVO {
    List<CommentDetailsVO> commentDetailsVOList;
    private Integer total;
    private Integer pageNum;
    private Integer pageSize;
}

