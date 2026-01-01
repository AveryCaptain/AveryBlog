package net.avery.averyblog.dto;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
@Data
public class ApproveCommentDTO {
    @NotBlank(message = "Status cannot be blank")
    private String status;
    private String reason;
}

