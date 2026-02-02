package com.example.batch.job;

import org.springframework.batch.core.partition.support.Partitioner;
import org.springframework.batch.item.ExecutionContext;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WhKeyListPartitioner implements Partitioner {

    private final List<String> whKeys;

    public WhKeyListPartitioner(List<String> whKeys) {
        this.whKeys = whKeys;
    }

    @Override
    public Map<String, ExecutionContext> partition(int gridSize) {
        Map<String, ExecutionContext> map = new HashMap<>();
        for (int i = 0; i < whKeys.size(); i++) {
            ExecutionContext ctx = new ExecutionContext();
            ctx.putString("whKey", whKeys.get(i));
            map.put("partition-" + i, ctx);
        }
        return map;
    }
}
