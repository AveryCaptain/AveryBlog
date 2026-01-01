package net.avery.averyblog.service.impl;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.metadata.OrderItem;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import net.avery.averyblog.dto.*;
import net.avery.averyblog.entity.*;
import net.avery.averyblog.exception.BusinessException;
import net.avery.averyblog.mapper.CommentMapper;
import net.avery.averyblog.mapper.FeedbackMapper;
import net.avery.averyblog.mapper.UserMapper;
import net.avery.averyblog.mapper.UserSettingMapper;
import net.avery.averyblog.mapper.ArticlesMapper;
import net.avery.averyblog.mapper.ArticleCollectMapper;
import net.avery.averyblog.security.CustomUserDetails;
import net.avery.averyblog.service.MinioStorageService;
import net.avery.averyblog.service.RedisService;
import net.avery.averyblog.service.UserService;
import net.avery.averyblog.vo.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
@Service
public class UserServiceImpl implements UserService {
    @Autowired
    UserMapper userMapper;
    @Autowired
    private RedisService redisService;
    @Autowired
    private UserSettingMapper userSettingMapper;
    @Autowired
    private MinioStorageService minioStorageService;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private FeedbackMapper feedbackMapper;
    @Autowired
    private CommentMapper commentMapper;
    @Autowired
    private ArticlesMapper articlesMapper;
    @Autowired
    private ArticleCollectMapper articleCollectMapper;
    @Override
    @Transactional
    public ProfileVO getProfile(Integer userId) {
        ProfileVO profile = new ProfileVO();
        profile.setUserId(userId);
        User user = userMapper.selectById(userId);
        if(user == null){
            throw new BusinessException(404, "用户不存在");
        }
        profile.setUsername(user.getUsername());
        profile.setNickname(user.getNickname());
        if (user.getAvatar() != null) {
            try {
                String presignedUrl = minioStorageService.getPresignedUrl(user.getAvatar());
                profile.setAvatar(presignedUrl);
            } catch (Exception e) {
                profile.setAvatar(user.getAvatar());
            }
        }
        profile.setCreateTime(user.getCreateAt());
        SettingVO setting = new SettingVO();
        UserSetting userSetting = redisService.getObject("user:setting:" + userId, UserSetting.class);
        if (userSetting == null) {
            LambdaQueryWrapper<UserSetting> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(UserSetting::getUser_id, userId);
            userSetting = userSettingMapper.selectOne(queryWrapper);
            if(userSetting != null){
                redisService.setObject("user:setting:" + userId, userSetting, 1, TimeUnit.HOURS);
            }
            else{
                userSetting = new UserSetting();
                userSetting.setTheme("light");
                userSetting.setLanguage("zh-CN");
                userSetting.setReceive_comment_notifications(0);
                userSetting.setUser_id(userId);
                userSetting.setUpdateAt(LocalDateTime.now());
                userSettingMapper.insert(userSetting);
                redisService.setObject("user:setting:" + userId, userSetting, 1,TimeUnit.HOURS);
            }
        }
        setting.setTheme(userSetting.getTheme());
        setting.setLanguage(userSetting.getLanguage());
        setting.setReceiveEmailNotify(Objects.equals(userSetting.getReceive_comment_notifications(), Integer.valueOf(1)));
        profile.setSetting(setting);
        return profile;
    }
    @Override
    @Transactional
    public UpdateProfileVO updateProfile(Integer userId, UpdateProfileDTO dto) {
        UpdateProfileVO profile = new UpdateProfileVO();
        User user = userMapper.selectById(userId);
        if(user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        user.setNickname(dto.getNickname());
        user.setNicknameStatus(1);
        userMapper.updateById(user);
        profile.setNickname(user.getNickname());
        return profile;
    }
    @Override
    @Transactional
    public AvatarVO updateAvatar(Integer userId, MultipartFile file) {
        AvatarVO avatarVO = new AvatarVO();
        String ObjectName;
        try{
            ObjectName = minioStorageService.uploadFile(file, userId.longValue(), MinioStorageService.FileType.USER_AVATAR, null);
            String presignedUrl = minioStorageService.getPresignedUrl(ObjectName);
            avatarVO.setAvatar(presignedUrl);
            avatarVO.setApproved(false);
        } catch (Exception e) {
            throw new BusinessException(500, "文件上传或处理失�? " + e.getMessage());
        }
        User user = userMapper.selectById(userId);
        user.setAvatar(ObjectName);
        user.setAvatarStatus(1);
        user.setUpdateAt(LocalDateTime.now());
        userMapper.updateById(user);
        redisService.delete("user:profile:" + userId);
        redisService.delete("auth:avatar:" + userId);
        redisService.delete("user:avatarVO:" + userId);
        return avatarVO;
    }
    @Override
    public void passwordUpdate(CustomUserDetails user, PasswordDTO dto) {
        boolean pass = passwordEncoder.matches(dto.getOldPassword(), user.getPassword());
        if(!pass){
            throw new BusinessException( 400, "旧密码错误，请重试");
        }
        User dbUser = userMapper.selectById(user.getUserId());
        dbUser.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        dbUser.setUpdateAt(LocalDateTime.now());
        userMapper.updateById(dbUser);
    }
    @Override
    public void updateSecurityQuestion(CustomUserDetails user, SecurityQuestionDTO dto) {
        boolean pass = passwordEncoder.matches(dto.getPassword(), user.getPassword());
        if(!pass){
            throw new BusinessException( 400, "密码错误，请重试");
        }
        User dbUser = userMapper.selectById(user.getUserId());
        dbUser.setQuestion(dto.getQuestion());
        dbUser.setAnswer(passwordEncoder.encode(dto.getAnswer()));
        dbUser.setUpdateAt(LocalDateTime.now());
        userMapper.updateById(dbUser);
    }
    @Override
    public SettingVO getSettingVO(Integer userId) {
        LambdaQueryWrapper<UserSetting> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserSetting::getUser_id, userId);
        UserSetting settings = userSettingMapper.selectOne(queryWrapper);
        SettingVO settingVO = new SettingVO();
        if(settings != null){
            settingVO.setTheme(settings.getTheme());
            settingVO.setLanguage(settings.getLanguage());
            settingVO.setReceiveEmailNotify(Objects.equals(settings.getReceive_comment_notifications(), Integer.valueOf(1)));
        }
        else{
            settingVO.setTheme("light");
            settingVO.setLanguage("zh-CN");
            settingVO.setReceiveEmailNotify(false);
        }
        return settingVO;
    }
    @Override
    public void updateSettings(Integer userId, SettingDTO dto) {
        LambdaQueryWrapper<UserSetting> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserSetting::getUser_id, userId);
        UserSetting settings = userSettingMapper.selectOne(queryWrapper);
        if(settings != null){
            settings.setUpdateAt(LocalDateTime.now());
            settings.setTheme(dto.getTheme());
            settings.setLanguage(dto.getLanguage());
            if(dto.getReceiveEmailNotify() != null) {
                settings.setReceive_comment_notifications(dto.getReceiveEmailNotify() ? 1 : 0);
            }
        }
        else{
            throw new BusinessException( 404, "用户设置不存在");
        }
        userSettingMapper.updateById(settings);
        redisService.delete("user:setting:" + userId);
    }
    @Override
    public FeedbackVO submitFeedback(Integer userId, FeedbackDTO dto) {
        Feedback feedback = new Feedback();
        FeedbackVO feedbackVO = new FeedbackVO();
        feedback.setUserId(userId);
        feedback.setType(dto.getType());
        String title = dto.getFeedbackTitle() != null && !dto.getFeedbackTitle().isBlank() ? dto.getFeedbackTitle() : (dto.getType() + "反馈");
        feedback.setTitle(title);
        feedback.setContent(dto.getContent());
        feedback.setContactInfo(dto.getContactInfo());
        feedback.setStatus(0);
        feedback.setAdminReply(null);
        feedback.setCreatedAt(LocalDateTime.now());
        feedback.setUpdatedAt(LocalDateTime.now());
        feedbackMapper.insert(feedback);
        feedbackVO.setFeedbackId(feedback.getId());
        feedbackVO.setFeedbackTitle(title);
        feedbackVO.setFeedbackContent(dto.getContent());
        return feedbackVO;
    }
    @Override
    public UserCommentsVO getUserComments(Integer userId, UserCommentsDTO dto) {
        UserCommentsVO userCommentsVO = new UserCommentsVO();
        List<UserCommentVO> userCommentVO = new ArrayList<>();
        LambdaQueryWrapper<Comment> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Comment::getUserId, userId);
        if (dto.getStatus() != null) {
            queryWrapper.eq(Comment::getStatus, dto.getStatus());
        }
        Integer pageNum = dto.getPageNum() == null ? 1 : dto.getPageNum();
        Integer pageSize = dto.getPageSize() == null ? 20 : dto.getPageSize();
        Page<Comment> page = new Page<>(pageNum, pageSize);
        page.addOrder(OrderItem.desc("created_at"));
        IPage<Comment> commentIPage = commentMapper.selectPage(page, queryWrapper);
        List<Comment> comments = commentIPage.getRecords();
        if (comments == null || comments.isEmpty()) {
            userCommentsVO.setUserComment(userCommentVO);
            userCommentsVO.setTotal((int) commentIPage.getTotal());
            userCommentsVO.setPageNum(pageNum);
            userCommentsVO.setPageSize(pageSize);
            return userCommentsVO;
        }
        List<Integer> articleIds = comments.stream().map(Comment::getArticleId).distinct().toList();
        Map<Integer, Articles> cachedArticles = new HashMap<>();
        List<Integer> idsToFetchFromDb = new ArrayList<>();
        for (Integer id : articleIds) {
            Articles a = redisService.getObject("article" + id, Articles.class);
            if (a != null) cachedArticles.put(id, a);
            else idsToFetchFromDb.add(id);
        }
        if (!idsToFetchFromDb.isEmpty()) {
            for (Integer id : idsToFetchFromDb) {
                Articles article = articlesMapper.selectById(id);
                if (article != null) {
                    cachedArticles.put(id, article);
                    redisService.setObject("article" + id, article, 15, TimeUnit.MINUTES);
                }
            }
        }
        for (Comment comment : comments) {
            UserCommentVO commentVO = new UserCommentVO();
            commentVO.setCommentId(comment.getId());
            commentVO.setContent(comment.getContent());
            commentVO.setPublishDate(comment.getCreatedAt());
            commentVO.setLikeCount(comment.getLikeCount() == null ? 0 : comment.getLikeCount());
            Articles article = cachedArticles.get(comment.getArticleId());
            ArticleSimpleVO articleForResponse = new ArticleSimpleVO();
            if (article != null) {
                articleForResponse.setArticleId(article.getId());
                articleForResponse.setTitle(article.getTitle());
                articleForResponse.setUrl("/article/" + article.getId());
            } else {
                articleForResponse.setArticleId(comment.getArticleId());
            }
            commentVO.setArticle(articleForResponse);
            commentVO.setApproved(comment.getStatus() != null && comment.getStatus() == 1);
            commentVO.setStatus(comment.getStatus());
            userCommentVO.add(commentVO);
        }
        userCommentsVO.setUserComment(userCommentVO);
        userCommentsVO.setTotal((int) commentIPage.getTotal());
        userCommentsVO.setPageNum(pageNum);
        userCommentsVO.setPageSize(pageSize);
        return userCommentsVO;
    }
    @Override
    public UserFavouritesVO getUserFavorites(Integer userId, UserFavoritesDTO dto) {
        UserFavouritesVO vo = new UserFavouritesVO();
        List<UserFavouriteVO> list = new ArrayList<>();
        Integer pageNum = dto.getPageNum() == null ? 1 : dto.getPageNum();
        Integer pageSize = dto.getPageSize() == null ? 20 : dto.getPageSize();
        Page<ArticleCollect> page = new Page<>(pageNum, pageSize);
        page.addOrder(OrderItem.desc("created_at"));
        LambdaQueryWrapper<ArticleCollect> collectQuery = new LambdaQueryWrapper<>();
        collectQuery.eq(ArticleCollect::getUserId, userId);
        IPage<ArticleCollect> collectPage = articleCollectMapper.selectPage(page, collectQuery);
        List<ArticleCollect> collects = collectPage.getRecords();
        if (collects == null || collects.isEmpty()) {
            vo.setUserFavourite(list);
            vo.setTotal((int) collectPage.getTotal());
            vo.setPageNum(pageNum);
            vo.setPageSize(pageSize);
            return vo;
        }
        List<Integer> articleIds = collects.stream().map(ArticleCollect::getArticleId).distinct().toList();
        Map<Integer, Articles> cachedArticles = new HashMap<>();
        List<Integer> idsToFetch = new ArrayList<>();
        for (Integer id : articleIds) {
            Articles a = redisService.getObject("article" + id, Articles.class);
            if (a != null) cachedArticles.put(id, a);
            else idsToFetch.add(id);
        }
        if (!idsToFetch.isEmpty()) {
            List<Articles> fetched = articlesMapper.selectBatchIds(idsToFetch);
            if (fetched != null) {
                for (Articles art : fetched) {
                    if (art != null) {
                        cachedArticles.put(art.getId(), art);
                        redisService.setObject("article" + art.getId(), art, 15, TimeUnit.MINUTES);
                    }
                }
            }
        }
        for (ArticleCollect collect : collects) {
            UserFavouriteVO fav = new UserFavouriteVO();
            Integer aid = collect.getArticleId();
            Articles article = cachedArticles.get(aid);
            fav.setArticleId(aid);
            if (article != null) {
                fav.setTitle(article.getTitle());
                fav.setSummary(article.getSummary());
                if (article.getCoverImage() != null) {
                    try {
                        String presignedUrl = minioStorageService.getPresignedUrl(article.getCoverImage());
                        fav.setCoverImage(presignedUrl);
                    } catch (Exception e) {
                        fav.setCoverImage(article.getCoverImage());
                    }
                }
                fav.setViewCount(article.getViewCount());
                fav.setPublishDate(article.getPublishedAt());
            }
            fav.setFavouriteDate(collect.getCreatedAt());
            list.add(fav);
        }
        vo.setUserFavourite(list);
        vo.setTotal((int) collectPage.getTotal());
        vo.setPageNum(pageNum);
        vo.setPageSize(pageSize);
        return vo;
    }
    @Override
    @Transactional
    public void destroyAccount(Integer userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        Integer currentStatus = user.getDeleteStatus() == null ? 0 : user.getDeleteStatus();
        if (currentStatus == 1) {
            throw new BusinessException(400, "账号已申请注销，正在等待删除");
        }
        if (currentStatus == 2) {
            throw new BusinessException(400, "账号已被删除");
        }
        user.setDeleteStatus(1);
        user.setDeleteTime(LocalDateTime.now());
        user.setDeleteAt(LocalDateTime.now());
        user.setUpdateAt(LocalDateTime.now());
        userMapper.updateById(user);
        try {
            redisService.delete("user:profile:" + userId);
            redisService.delete("user:setting:" + userId);
        } catch (Exception ignored) {
        }
    }
}
