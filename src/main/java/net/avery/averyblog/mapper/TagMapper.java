package net.avery.averyblog.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import net.avery.averyblog.entity.Tag;
import net.avery.averyblog.vo.TagsVO;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;
@Mapper
public interface TagMapper extends BaseMapper<Tag> {
    List<TagsVO> selectTagsByArticleId(Integer id) ;
}

