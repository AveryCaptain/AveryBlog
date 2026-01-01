package net.avery.averyblog.dto;
import lombok.Data;
@Data
public class FeedbackDTO {
    private String type;//反馈类型
    private String feedbackTitle;//反馈标题
    private String content;
    private String contactInfo;//联系信息
    private boolean anonymous;//是否匿名
}

