package ua.sumdu.bookcatalog.web.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Лаб 10 (+20 %): час виконання всіх методів сервісного шару core.
 * Поінткат охоплює пакет ua.sumdu.bookcatalog.core.service і його підпакети.
 * Повільні виклики (понад slow-threshold) позначаються рівнем WARN.
 */
@Aspect
@Component
@Order(2)
public class ServiceTimingAspect {

    private static final Logger log = LoggerFactory.getLogger(ServiceTimingAspect.class);
    private static final long SLOW_MS = 500;

    @Around("execution(* ua.sumdu.bookcatalog.core.service..*(..))")
    public Object measure(ProceedingJoinPoint pjp) throws Throwable {
        long start = System.nanoTime();
        String method = pjp.getSignature().getDeclaringType().getSimpleName() + "." + pjp.getSignature().getName();
        boolean ok = false;
        try {
            Object result = pjp.proceed();
            ok = true;
            return result;
        } finally {
            double ms = (System.nanoTime() - start) / 1_000_000.0;
            String outcome = ok ? "ok" : "exception";
            if (ms > SLOW_MS) {
                log.warn("SLOW {}(..) took {} ms [{}]", method, String.format("%.1f", ms), outcome);
            } else {
                log.info("{}(..) took {} ms [{}]", method, String.format("%.1f", ms), outcome);
            }
        }
    }
}
