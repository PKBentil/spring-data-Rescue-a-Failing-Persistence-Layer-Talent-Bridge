package com.talent.bridge.service;
import com.talent.bridge.config.CacheConfig;
import com.talent.bridge.event.DashboardFiguresChanged;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

// Clears the cached dashboard once a change has committed. Clearing it earlier would let another
// request read the old figures and cache them again. A rolled-back import clears nothing.
@Component
public class DashboardCacheEvictor {

    // beforeInvocation makes Spring wait for Redis to confirm; otherwise the clear may run in the
    // background, where a failure would go unnoticed.
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @CacheEvict(cacheNames = CacheConfig.DASHBOARD, key = DashboardService.CACHE_KEY, beforeInvocation = true)
    public void onFiguresChanged(DashboardFiguresChanged event) {
        // The annotation does the work.
    }
}
