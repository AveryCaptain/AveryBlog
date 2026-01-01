package net.avery.averyblog.vo;
import lombok.Data;
import java.util.List;
@Data
public class FeedbacksVO {
    private List<FeedbackVO> feedbackVOList;
    private Integer total;
    private Integer pageNum;
    private Integer pageSize;
}

