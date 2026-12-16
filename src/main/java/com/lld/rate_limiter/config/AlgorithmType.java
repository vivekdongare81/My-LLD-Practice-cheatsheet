package com.lld.rate_limiter.config;

public enum AlgorithmType {
  TOKEN_BUCKET,
  FIXED_WINDOW,
  SLIDING_WINDOW_LOG,
  SLIDING_WINDOW_COUNTER
}
