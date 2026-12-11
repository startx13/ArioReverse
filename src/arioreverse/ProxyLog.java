/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package arioreverse;

import java.time.format.DateTimeFormatter;

/**
 *
 * @author leo
 */
public class ProxyLog 
{
    public static enum LogLevel {
        TRACE,
        DEBUG,
        INFO,
        WARNING,
        ERROR,
        FATAL,
        OFF
    }
    
    private static final DateTimeFormatter formatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
    
    private static final boolean[][] optMatrix = {
    // TRACE  DEBUG  INFO   WARN   ERROR  FATAL  OFF
    {  true,  true,  true,  true,  true,  true,  false }, // TRACE
    { false,  true,  true,  true,  true,  true,  false }, // DEBUG
    { false, false,  true,  true,  true,  true,  false }, // INFO
    { false, false, false,  true,  true,  true,  false }, // WARNING
    { false, false, false, false,  true,  true,  false }, // ERROR
    { false, false, false, false, false,  true,  false }, // FATAL
    { false, false, false, false, false, false,  false }  // OFF
    };
    
    
    private static LogLevel level = LogLevel.INFO;
    
    public static void setLogLevel(LogLevel level)
    {
        ProxyLog.level = level;
    }
    
    public static LogLevel getLogLevel()
    {
        return ProxyLog.level;
    }
    
    public static void logMsg(String msg, LogLevel lvl) {
        if (shouldPrint(lvl)) {
            System.out.println(
                "[" + java.time.LocalDateTime.now().format(formatter) + "] "
                + "[" + lvl + "] " + msg
            );
        }
    }
    
    
    private static boolean shouldPrint(LogLevel lvl)
    {
        if (optMatrix[level.ordinal()][lvl.ordinal()]) {
            return true;
        }
        return false;
    }
}
