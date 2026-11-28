package org.example.ainovelplatform.task;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.ainovelplatform.service.ViewCountService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ViewCountFlushTask {

    private final ViewCountService viewCountService;

    @Scheduled(fixedRate = 300_000)
    public void flush() {
        try {
            viewCountService.flushToDatabase();
        } catch (Exception e) {
            log.error("阅读量落库失败", e);
        }
    }
}
