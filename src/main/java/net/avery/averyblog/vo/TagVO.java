package net.avery.averyblog.vo;
import lombok.Data;
@Data
public class TagVO {
    private Integer tagId;
    private String tagName;
    private String slug;
    private Integer articleCount;
}

