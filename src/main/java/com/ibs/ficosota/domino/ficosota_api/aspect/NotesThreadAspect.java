package com.ibs.ficosota.domino.ficosota_api.aspect;

import lotus.domino.NotesThread;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class NotesThreadAspect {

    private static final Logger logger = LoggerFactory.getLogger(NotesThreadAspect.class);

    @Around("execution(* com.ibs.ficosota.domino.ficosota_api.servlet.*.*(..))")
    public Object manageNotesThread(ProceedingJoinPoint joinPoint) throws Throwable {
        NotesThread.sinitThread(); // Initialize the NotesThread
        try {
            return joinPoint.proceed(); // Proceed with the actual method
        } catch (Exception e) {
            logger.error("Error in method {}: {}", joinPoint.getSignature(), e.getMessage());
            throw e; // Rethrow the exception after logging
        } finally {
            NotesThread.stermThread(); // Terminate the NotesThread
        }
    }
}