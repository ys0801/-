package com.heima.search.service.impl;

import com.heima.model.common.dtos.ResponseResult;
import com.heima.model.common.enums.AppHttpCodeEnum;
import com.heima.model.search.dtos.HistorySearchDto;
import com.heima.model.search.pojos.ApUserSearch;
import com.heima.model.user.pojos.ApUser;
import com.heima.search.service.ApUserSearchService;
import com.heima.utils.common.AppThreadLocalUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

@Service
@Slf4j
public class ApUserSearchServiceImpl implements ApUserSearchService {

    @Autowired
    private MongoTemplate mongoTemplate;

    @Override
    @Async
    public void insert(String keyword, Integer userId) {
        // 1. 查询用户搜索历史记录
        Query query = Query.query(Criteria.where("userId").is(userId).and("keyword").is(keyword));
        ApUserSearch apUserSearch = mongoTemplate.findOne(query, ApUserSearch.class);

        // 2. 存在则更新时间
        if (apUserSearch != null) {
            // 推荐使用 updateFirst 仅更新时间字段，性能更好
            Update update = Update.update("createdTime", new Date());
            mongoTemplate.updateFirst(query, update, ApUserSearch.class);
            return;
        }

        // 3. 不存在则判断历史记录数量
        long count = mongoTemplate.count(Query.query(Criteria.where("userId").is(userId)), ApUserSearch.class);

        //如果记录数超过或等于10条，删除最早的一条
        if (count >= 10) {
            Query queryOldest = Query.query(Criteria.where("userId").is(userId))
                    .with(Sort.by(Sort.Direction.ASC, "createdTime")) // 明确指定排序方向
                    .limit(1);
            ApUserSearch oldestRecord = mongoTemplate.findOne(queryOldest, ApUserSearch.class);
            // 增加非空判断，防止并发问题
            if (oldestRecord != null) {
                mongoTemplate.remove(oldestRecord);
            }
        }
        // 无论是否执行了删除操作，都要插入新记录
        ApUserSearch newSearch = new ApUserSearch();
        newSearch.setUserId(userId);
        newSearch.setKeyword(keyword);
        newSearch.setCreatedTime(new Date());
        mongoTemplate.save(newSearch);
    }

    @Override
    public ResponseResult load() {
        //1. 获取当前用户
        ApUser user = AppThreadLocalUtil.getUser();
        if (user == null) {
            return ResponseResult.errorResult(400, "请先登录");
        }
        //2. 查询用户搜索历史记录
        Query query = Query.query(Criteria.where("userId").is(user.getId()))
                .with(Sort.by(Sort.Order.desc("createdTime")));
        List<ApUserSearch> apUserSearches = mongoTemplate.find(query, ApUserSearch.class);
        return ResponseResult.okResult(apUserSearches);

    }

    @Override
    public ResponseResult deleteHistorySearch(HistorySearchDto historySearchDto) {
        //1. 获取当前用户
        ApUser user = AppThreadLocalUtil.getUser();
        if (user == null) {
            return ResponseResult.errorResult(400, "请先登录");
        }
        //2. 删除用户搜索历史记录
        Query query = Query.query(Criteria.where("userId").is(user.getId())
                .and("id").is(historySearchDto.getId()));
        mongoTemplate.remove(query, ApUserSearch.class);
        return ResponseResult.okResult(AppHttpCodeEnum.SUCCESS);
    }


}

