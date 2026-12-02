// [LOG-OPT]
#include "logging.h"

#include <android/log.h>

#include <atomic>
#include <cctype>
#include <cstdlib>

namespace {

constexpr int kLogOff = 5;
constexpr int kLogUninitialized = -1;

std::atomic<int> g_level{kLogUninitialized};

bool equals_ignore_case(const char* value, const char* expected) {
    if (!value || !expected) return false;
    while (*value && *expected) {
        if (std::tolower(static_cast<unsigned char>(*value)) !=
            std::tolower(static_cast<unsigned char>(*expected))) {
            return false;
        }
        ++value;
        ++expected;
    }
    return *value == '\0' && *expected == '\0';
}

int parse_level(const char* value) {
    if (!value) return WINLATOR_LOG_INFO;
    if (equals_ignore_case(value, "trace")) return WINLATOR_LOG_TRACE;
    if (equals_ignore_case(value, "debug")) return WINLATOR_LOG_DEBUG;
    if (equals_ignore_case(value, "info")) return WINLATOR_LOG_INFO;
    if (equals_ignore_case(value, "warn")) return WINLATOR_LOG_WARN;
    if (equals_ignore_case(value, "warning")) return WINLATOR_LOG_WARN;
    if (equals_ignore_case(value, "error")) return WINLATOR_LOG_ERROR;
    if (equals_ignore_case(value, "off")) return kLogOff;
    return WINLATOR_LOG_INFO;
}

void ensure_initialized() {
    int level = g_level.load(std::memory_order_acquire);
    if (level >= 0) return;
    const char* env = std::getenv("WINLATOR_LOG_LEVEL");
    if (!env) env = std::getenv("WINLAGEN_LOG_LEVEL");
    const int parsed = parse_level(env);
    g_level.compare_exchange_strong(level, parsed, std::memory_order_acq_rel);
}

int android_priority(WinlatorLogLevel level) {
    switch (level) {
        case WINLATOR_LOG_TRACE:
            return ANDROID_LOG_VERBOSE;
        case WINLATOR_LOG_DEBUG:
            return ANDROID_LOG_DEBUG;
        case WINLATOR_LOG_WARN:
            return ANDROID_LOG_WARN;
        case WINLATOR_LOG_ERROR:
            return ANDROID_LOG_ERROR;
        case WINLATOR_LOG_INFO:
        default:
            return ANDROID_LOG_INFO;
    }
}

}

extern "C" int winlator_log_enabled(WinlatorLogLevel level) {
    ensure_initialized();
    return static_cast<int>(level) >= g_level.load(std::memory_order_relaxed);
}

extern "C" void winlator_log_set_level(WinlatorLogLevel level) {
    int value = static_cast<int>(level);
    if (value < WINLATOR_LOG_TRACE) value = WINLATOR_LOG_TRACE;
    if (value > WINLATOR_LOG_ERROR) value = WINLATOR_LOG_ERROR;
    g_level.store(value, std::memory_order_release);
}

extern "C" void winlator_log_write(WinlatorLogLevel level, const char* tag, const char* fmt, ...) {
    if (!fmt) return;
    ensure_initialized();
    va_list args;
    va_start(args, fmt);
    __android_log_vprint(android_priority(level), tag ? tag : "Winlator", fmt, args);
    va_end(args);
}
