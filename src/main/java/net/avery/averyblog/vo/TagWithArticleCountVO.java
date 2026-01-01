package net.avery.averyblog.vo;
import lombok.Data;
@Data
public class TagWithArticleCountVO {
    private Integer tagId;
    private String tagName;
    private Integer articleCount;
}

