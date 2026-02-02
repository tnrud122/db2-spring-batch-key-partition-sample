package com.example.batch.mapper;

import com.example.batch.domain.BaseRow;

import java.util.List;
import java.util.Map;

public interface BaseDataMapper {
    List<BaseRow> selectByWhKeyPaged(Map<String, Object> params);
}
