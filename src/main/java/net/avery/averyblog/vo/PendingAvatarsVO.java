package net.avery.averyblog.vo;
import lombok.Data;
import java.util.List;
@Data
public class PendingAvatarsVO {
    private List<PendingAvatarVO> pendingAvatarVOList;
    private Integer total;
    private Integer pageNum;
    private Integer pageSize;
}

