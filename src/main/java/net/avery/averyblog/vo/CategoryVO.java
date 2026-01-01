package net.avery.averyblog.vo;
import lombok.Data;
@Data
public class CategoryVO {
    private Integer categoryId;
    private String categoryName;
    private String slug;
    private Integer parentId;
    private Integer sortOrder;
    private Integer articleCount;
    private Integer status;
}

