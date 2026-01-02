package net.avery.averyblog.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
@Data
public class CommentDTO {
    private Integer parentId;
    @NotBlank(message = "评论内容不能为空")
    @Size(min = 3, max = 500, message = "评论字数需要在3到500个字之间")
    private String content;
    private Boolean anonymous;
}

