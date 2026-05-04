package com.heima.article.service.impl;

import com.alibaba.fastjson.JSON;
import com.heima.apis.wemedia.IWemediaClient;
import com.heima.article.mapper.ApArticleMapper;
import com.heima.article.service.HotArticleService;
import com.heima.common.constants.ArticleConstants;
import com.heima.common.redis.CacheService;
import com.heima.model.article.pojos.ApArticle;
import com.heima.model.article.vos.HotArticleVo;
import com.heima.model.common.dtos.ResponseResult;
import com.heima.model.wemedia.pojos.WmChannel;
import lombok.extern.slf4j.Slf4j;
import org.joda.time.DateTime;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
@Transactional
public class HotArticleServiceImpl implements HotArticleService {
    @Autowired
    private ApArticleMapper apArticleMapper;

    @Override
    public void computeHotArticle() {
        //1. 查询前五天的文章数据
        Date date = DateTime.now().minusDays(5).toDate();
        List<ApArticle> articleListByLast5days = apArticleMapper.findArticleListByLast5days(date);
        //2. 计算文章的分值
        List<HotArticleVo> hotArticleVos = computeHot5dayArticle(articleListByLast5days);
        //3. 为每个频道缓存30条分值较高的文章
        CacheChannelHotArticleToRedis(hotArticleVos);
    }

    /**
     * 计算热点文章
     *
     * @param articleListByLast5days
     */
    private List<HotArticleVo> computeHot5dayArticle(List<ApArticle> articleListByLast5days) {
        List<HotArticleVo> hotArticleVoList = new ArrayList<>();
        if (articleListByLast5days != null && articleListByLast5days.size() > 0) {
            for (ApArticle apArticle : articleListByLast5days) {
                HotArticleVo hotArticleVo = new HotArticleVo();
                BeanUtils.copyProperties(apArticle, hotArticleVo);
                Integer score = computeScore(apArticle);
                hotArticleVo.setScore(score);
                hotArticleVoList.add(hotArticleVo);
            }
        }
        return hotArticleVoList;
    }

    /**
     * 计算文章的分值
     *
     * @param apArticle
     * @return
     */
    private Integer computeScore(ApArticle apArticle) {
        Integer score = 0;
        //1. 文章的阅读数
        if (apArticle.getViews() != null) {
            score += apArticle.getViews() * ArticleConstants.HOT_ARTICLE_VIEW_WEIGHT;
        }
        //2. 文章的点赞数
        if (apArticle.getLikes() != null) {
            score += apArticle.getLikes() * ArticleConstants.HOT_ARTICLE_LIKE_WEIGHT;
        }
        //3. 文章的评论数
        if (apArticle.getComment() != null) {
            score += apArticle.getComment() * ArticleConstants.HOT_ARTICLE_COMMENT_WEIGHT;
        }
        //4. 文章的收藏数
        if (apArticle.getCollection() != null) {
            score += apArticle.getCollection() * ArticleConstants.HOT_ARTICLE_COLLECTION_WEIGHT;
        }
        return score;
    }

    @Autowired
    private IWemediaClient iWemediaClient;
    @Autowired
    private CacheService cacheService;

    /**
     * 为每个频道缓存30条分值较高的文章
     *
     * @param hotArticleVos
     */
    private void CacheChannelHotArticleToRedis(List<HotArticleVo> hotArticleVos) {
        //1. 查询所有的频道
        ResponseResult response = iWemediaClient.getChannels();
        if (response.getCode().equals(200)) {
            String channelJSON = JSON.toJSONString(response.getData());
            List<WmChannel> wmChannels = JSON.parseArray(channelJSON, WmChannel.class);
            //2. 检索出每个频道的文章
            if (wmChannels != null && wmChannels.size() > 0) {
                for (WmChannel wmChannel : wmChannels) {
                    List<HotArticleVo> sortedArticleOfChannel = hotArticleVos.stream()
                            .filter(hotArticleVo -> hotArticleVo.getChannelId().equals(wmChannel.getId()))
                            .sorted((a, b) -> b.getScore() - a.getScore()).limit(30)
                            .collect(Collectors.toList());
                    //3. 缓存到redis
                    cacheService.set(ArticleConstants.HOT_ARTICLE_FIRST_PAGE + wmChannel.getId(), JSON.toJSONString(sortedArticleOfChannel));
                }

            }
        }
        //4. 设置推荐文章
        List<HotArticleVo> hotArticleVoList = hotArticleVos.stream()
                .sorted((a, b) -> b.getScore() - a.getScore())
                .limit(30)
                .collect(Collectors.toList());
        cacheService.set(ArticleConstants.HOT_ARTICLE_FIRST_PAGE + ArticleConstants.DEFAULT_TAG, JSON.toJSONString(hotArticleVoList));
    }
}
