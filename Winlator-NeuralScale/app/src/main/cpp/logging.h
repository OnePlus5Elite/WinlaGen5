#pragma once
// [LOG-OPT]

#include <stdarg.h>

#ifdef __cplusplus
extern "C" {
#endif

typedef enum {
    WINLATOR_LOG_TRACE = 0,
    WINLATOR_LOG_DEBUG = 1,
    WINLATOR_LOG_INFO = 2,
    WINLATOR_LOG_WARN = 3,
    WINLATOR_LOG_ERROR = 4
} WinlatorLogLevel;

int winlator_log_enabled(WinlatorLogLevel level);
void winlator_log_set_level(WinlatorLogLevel level);
void winlator_log_write(WinlatorLogLevel level, const char* tag, const char* fmt, ...)
#if defined(__GNUC__) || defined(__clang__)
        __attribute__((format(printf, 3, 4)))
#endif
        ;

#ifdef __cplusplus
}
#endif

#define WLOG_TRACE(tag, ...) \
    do { if (winlator_log_enabled(WINLATOR_LOG_TRACE)) winlator_log_write(WINLATOR_LOG_TRACE, tag, __VA_ARGS__); } while (0)
#define WLOG_DEBUG(tag, ...) \
    do { if (winlator_log_enabled(WINLATOR_LOG_DEBUG)) winlator_log_write(WINLATOR_LOG_DEBUG, tag, __VA_ARGS__); } while (0)
#define WLOG_INFO(tag, ...) \
    do { if (winlator_log_enabled(WINLATOR_LOG_INFO)) winlator_log_write(WINLATOR_LOG_INFO, tag, __VA_ARGS__); } while (0)
#define WLOG_WARN(tag, ...) \
    do { if (winlator_log_enabled(WINLATOR_LOG_WARN)) winlator_log_write(WINLATOR_LOG_WARN, tag, __VA_ARGS__); } while (0)
#define WLOG_ERROR(tag, ...) \
    do { if (winlator_log_enabled(WINLATOR_LOG_ERROR)) winlator_log_write(WINLATOR_LOG_ERROR, tag, __VA_ARGS__); } while (0)

#if defined(NDEBUG) || defined(WINLAGEN_DISABLE_LOGS)
#undef WLOG_TRACE
#undef WLOG_DEBUG
#define WLOG_TRACE(...) ((void)0)
#define WLOG_DEBUG(...) ((void)0)
#endif
