package com.spacetec.diagnostic.models

import java.util.Date

data class TestPlan(
    val id: String,
    val name: String,
    val description: String,
    val category: String,
    val estimatedTime: Int, // in minutes
    val steps: List<TestStep>
)

data class TestStep(
    val id: String,
    val name: String,
    val description: String,
    val estimatedTime: Int // in minutes
)

data class TestStepResult(
    val stepId: String,
    val success: Boolean,
    val data: String,
    val timestamp: Date
)
