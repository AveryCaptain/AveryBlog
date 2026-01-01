package net.avery.averyblog.dto;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
@Data
public class ArticleCommentDTO {
    @Min(value = 1, message = "页码不能小于1")
    @NotNull(message = "页码不能为空")
    private Integer PageNum = 1;
    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 100, message = "每页数量不能大于100")
    @NotNull(message = "每页数量不能为空")
    private Integer PageSize = 20;
    @NotBlank(message = "排序方式不能为空")
    private String sortBy;
    @NotBlank(message = "排序顺序不能为空")
    private String orderBy;
}

