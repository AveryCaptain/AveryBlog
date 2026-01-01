package net.avery.averyblog.dto;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
@Data
public class ApproveReviewDTO {
    @NotBlank
    private String status;
    private String reason;
}

