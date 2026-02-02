package com.example.batch.domain;

import java.time.LocalDateTime;

public record BaseRow(String whKey, String pk1, String pk2, String payload, LocalDateTime createdAt) {}
