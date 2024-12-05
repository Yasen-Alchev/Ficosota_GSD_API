package com.ibs.ficosota.domino.ficosota_api.aspect;

import com.ibs.ficosota.domino.ficosota_api.exception.ConcurrentRequestException;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;

import java.util.Set;

@Aspect
@Slf4j
@Component
public class DominoServiceLockAspect {

    private final Set<String> activeRequests = Collections.synchronizedSet(new HashSet<>());

    @Around("(execution(* com.ibs.ficosota.domino.ficosota_api.service.*.*(..)) || " +
            "@annotation(com.ibs.ficosota.domino.ficosota_api.aspect.annotation.HandleDominoService)) && " +
            "!@annotation(com.ibs.ficosota.domino.ficosota_api.aspect.annotation.SkipServiceAspectLock)")
    public Object aroundServiceMethod(ProceedingJoinPoint joinPoint) throws Throwable {
        String requestKey = generateRequestKey(joinPoint);

        if (!activeRequests.add(requestKey)) {
            log.warn("Duplicate request rejected: {} (already being processed)", requestKey);
            throw new ConcurrentRequestException("This request is already being processed");
        }

        try {
            return joinPoint.proceed();
        } finally {
            activeRequests.remove(requestKey);
            log.debug("Removed request from active set: {}", requestKey);
        }
    }

    private String generateRequestKey(ProceedingJoinPoint joinPoint) {
        return joinPoint.getSignature().getName() +
                Arrays.toString(joinPoint.getArgs()) +
                getClientIdentifier();
    }

    private String getClientIdentifier() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attrs != null ? attrs.getRequest().getRemoteAddr() : "default";
    }
}
