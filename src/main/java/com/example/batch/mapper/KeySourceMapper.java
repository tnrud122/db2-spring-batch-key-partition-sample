package com.example.batch.mapper;

import java.util.List;
import java.util.Map;

public interface KeySourceMapper {
    List<String> selectWhKeysByBatchTime(Map<String, Object> params);
}
