package com.wagyu.intruder.payload;

import java.util.List;

public interface PayloadProcessor {
    String process(String payload);
    List<String> processBatch(List<String> payloads);
}
