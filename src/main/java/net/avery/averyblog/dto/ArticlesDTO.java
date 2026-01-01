package net.avery.averyblog.dto;
import lombok.Data;
@Data
public class ArticlesDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 10;
    private String sortBy;
    private String sortOrder;
    private Integer categoryId;
    private Integer tagId;
    private String nickname;
    private Integer status;
}

