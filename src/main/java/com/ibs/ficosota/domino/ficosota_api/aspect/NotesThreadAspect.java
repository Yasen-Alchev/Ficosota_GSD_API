package com.ibs.ficosota.domino.ficosota_api.aspect;

import lotus.domino.NotesThread;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Order(-1)  // Make it run before cache aspect (which is usually order 0)
public class NotesThreadAspect {
    private static final Logger logger = LoggerFactory.getLogger(NotesThreadAspect.class);
    private static final ThreadLocal<Integer> threadInitCount = new ThreadLocal<>();

    @Around("(execution(* com.ibs.ficosota.domino.ficosota_api.servlet.*.*(..))) && " +
            "!@annotation(com.ibs.ficosota.domino.ficosota_api.aspect.annotation.SkipNotesThread)")
    public Object manageNotesThread(ProceedingJoinPoint joinPoint) throws Throwable {
        String methodName = joinPoint.getSignature().getDeclaringTypeName() + "." +
                joinPoint.getSignature().getName();

        Integer initCount = threadInitCount.get();
        if (initCount == null) {
            initCount = 0;
        }

        boolean shouldInitialize = initCount == 0;

        if (shouldInitialize) {
            try {
                logger.debug("Initializing Notes thread for method: {}", methodName);
                NotesThread.sinitThread();
            } catch (Exception e) {
                logger.error("Failed to initialize Notes thread for {}: {}", methodName, e.getMessage());
                throw e;
            }
        }

        threadInitCount.set(initCount + 1);

        try {
            logger.trace("Executing method {} with thread init count: {}", methodName, initCount + 1);
            return joinPoint.proceed();
        } catch (Exception e) {
            logger.error("Error executing {} with Notes thread: {}", methodName, e.getMessage());
            throw e;
        } finally {
            int currentCount = threadInitCount.get();
            if (currentCount <= 1 && shouldInitialize) {
                try {
                    logger.debug("Terminating Notes thread for method: {}", methodName);
                    NotesThread.stermThread();
                } catch (Exception e) {
                    logger.error("Error terminating Notes thread for {}: {}", methodName, e.getMessage());
                } finally {
                    threadInitCount.remove();
                }
            } else {
                threadInitCount.set(currentCount - 1);
            }
        }
    }
}