package ua.sumdu.bookcatalog.web.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.StringJoiner;

/**
 * Лаб 10: журнал викликів CommentService.delete(..) — параметри, час виконання й помилки.
 * Бізнес-код сервісу про це нічого не знає: Spring обгортає бін проксі, і порада @Around
 * виконується навколо кожного виклику методу через цей проксі.
 * <p>
 * Перевантажень delete кілька (delete(bookId, commentId, createdAt, actor), delete(bookId, commentId, actor),
 * delete(commentId, actor)), тому ідентифікатори беруться за іменами параметрів (компіляція з -parameters),
 * а не за позицією.
 */
@Aspect
@Component
@Order(1)   // зовнішній відносно ServiceTimingAspect
public class CommentServiceLoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(CommentServiceLoggingAspect.class);

    @Around("execution(* ua.sumdu.bookcatalog.core.service.CommentService.delete(..))")
    public Object logDeleteCall(ProceedingJoinPoint pjp) throws Throwable {
        long start = System.nanoTime();
        String ids = ids(pjp);
        log.info("Calling CommentService.delete({})", ids);
        try {
            Object result = pjp.proceed();
            log.info("CommentService.delete({}) finished in {} ms", ids, millis(start));
            return result;
        } catch (Exception ex) {
            log.warn("CommentService.delete({}) failed in {} ms: {}: {}", ids, millis(start),
                    ex.getClass().getSimpleName(), ex.getMessage());
            throw ex;   // важливо: виняток не ковтаємо — його обробить GlobalApiExceptionHandler
        }
    }

    /** "bookId=1, commentId=2" — лише ідентифікатори, без тексту й облікових даних. */
    private static String ids(ProceedingJoinPoint pjp) {
        String[] names = ((MethodSignature) pjp.getSignature()).getParameterNames();
        Object[] args = pjp.getArgs();
        StringJoiner j = new StringJoiner(", ");
        for (int i = 0; i < args.length; i++) {
            if (names != null && (names[i].equals("bookId") || names[i].equals("commentId"))) {
                j.add(names[i] + "=" + args[i]);
            }
        }
        return j.toString();
    }

    private static long millis(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }
}
