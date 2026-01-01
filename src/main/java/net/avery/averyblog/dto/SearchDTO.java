package net.avery.averyblog.dto;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
@Data
public class SearchDTO {
    @NotBlank(message = "搜索关键词不能为空")
    private String keyword;
    @NotBlank(message = "搜索类型不能为空")
    private String searchType;
    @NotNull(message = "页数不能为空")
    @Min(value = 1,message = "页数不能小于1")
    private Integer pageNum = 1;
    @NotNull(message = "每页数量不能为空")
    @Min(value = 1,message = "每页数量不能小于1")
    @Max(value = 100,message = "每页数量不能大于100")
    private Integer pageSize = 10;
    private String sortBy;
    private String sortOrder;
}

