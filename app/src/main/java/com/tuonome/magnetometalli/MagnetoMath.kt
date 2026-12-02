package com.tuonome.magnetometalli

import kotlin.math.abs
import kotlin.math.sqrt

object MagnetoMath {
    fun field(x: Float, y: Float, z: Float): Float = sqrt(x * x + y * y + z * z)
    fun anomaly(field: Float, baseline: Float?): Float =
        if (baseline == null) 0f else abs(field - baseline)
    fun toGauss(fieldMicroTesla: Float): Float = fieldMicroTesla * 0.01f
}
