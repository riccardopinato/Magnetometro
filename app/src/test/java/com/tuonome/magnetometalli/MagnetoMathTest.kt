package com.tuonome.magnetometalli

import org.junit.Assert.assertEquals
import org.junit.Test

class MagnetoMathTest {
    @Test fun vectorMagnitude() {
        assertEquals(13f, MagnetoMath.field(3f, 4f, 12f), 0.00001f)
    }
    @Test fun earthFieldAndReferenceAnomaly() {
        assertEquals(0f, MagnetoMath.anomaly(45f, null), 0.001f)
        assertEquals(9f, MagnetoMath.anomaly(54f, 45f), 0.001f)
        assertEquals(7f, MagnetoMath.anomaly(38f, 45f), 0.001f)
    }
    @Test fun gaussConversion() {
        assertEquals(0.45f, MagnetoMath.toGauss(45f), 0.00001f)
    }
}
