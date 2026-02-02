package com.example.batch.mapper;

import com.example.batch.domain.TargetRow;

public interface TargetDataMapper {
    int deleteByWhKey(String whKey);
    int upsert(TargetRow row);
}
