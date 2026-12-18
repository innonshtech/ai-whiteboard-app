package com.avitrisphare.whiteboard.presentation.canvas

import androidx.compose.ui.geometry.Offset
import com.avitrisphare.whiteboard.domain.model.Stroke
import com.avitrisphare.whiteboard.domain.model.StrokeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

class ShapeDimensionsTest {

    @Test
    fun `rectangle dimensions calculate width and height correctly`() {
        val stroke = Stroke(
            strokeType = StrokeType.RECTANGLE,
            points = listOf(Offset(100f, 150f), Offset(420f, 390f)),
            showDimensions = true
        )
        val data = calculateShapeDimensions(stroke)
        assertNotNull(data)
        assertTrue(data is ShapeDimensionData.Rectangle)
        val rect = data as ShapeDimensionData.Rectangle
        assertEquals(320f, rect.width, 0.01f)
        assertEquals(240f, rect.height, 0.01f)
    }

    @Test
    fun `square dimensions calculate side length correctly`() {
        val stroke = Stroke(
            strokeType = StrokeType.SQUARE,
            points = listOf(Offset(50f, 50f), Offset(250f, 300f)),
            showDimensions = true
        )
        val data = calculateShapeDimensions(stroke)
        assertNotNull(data)
        assertTrue(data is ShapeDimensionData.Square)
        val sq = data as ShapeDimensionData.Square
        assertEquals(200f, sq.side, 0.01f)
    }

    @Test
    fun `circle dimensions calculate diameter and radius correctly`() {
        val stroke = Stroke(
            strokeType = StrokeType.CIRCLE,
            points = listOf(Offset(100f, 100f), Offset(300f, 300f)),
            showDimensions = true
        )
        val data = calculateShapeDimensions(stroke)
        assertNotNull(data)
        assertTrue(data is ShapeDimensionData.Circle)
        val circle = data as ShapeDimensionData.Circle
        assertEquals(200f, circle.diameter, 0.01f)
        assertEquals(100f, circle.radius, 0.01f)
    }

    @Test
    fun `ellipse dimensions calculate major and minor axis correctly`() {
        val stroke = Stroke(
            strokeType = StrokeType.ELLIPSE,
            points = listOf(Offset(0f, 0f), Offset(500f, 200f)),
            showDimensions = true
        )
        val data = calculateShapeDimensions(stroke)
        assertNotNull(data)
        assertTrue(data is ShapeDimensionData.Ellipse)
        val ellipse = data as ShapeDimensionData.Ellipse
        assertEquals(500f, ellipse.majorAxis, 0.01f)
        assertEquals(200f, ellipse.minorAxis, 0.01f)
        assertTrue(ellipse.isHorizontalMajor)
    }

    @Test
    fun `line dimensions calculate length accurately`() {
        val stroke = Stroke(
            strokeType = StrokeType.LINE,
            points = listOf(Offset(0f, 0f), Offset(300f, 400f)),
            showDimensions = true
        )
        val data = calculateShapeDimensions(stroke)
        assertNotNull(data)
        assertTrue(data is ShapeDimensionData.Line)
        val line = data as ShapeDimensionData.Line
        // 3-4-5 right triangle -> length = 500
        assertEquals(500f, line.length, 0.01f)
    }

    @Test
    fun `arrow dimensions calculate length and angle correctly`() {
        val stroke = Stroke(
            strokeType = StrokeType.ARROW,
            points = listOf(Offset(100f, 100f), Offset(100f, 250f)),
            showDimensions = true
        )
        val data = calculateShapeDimensions(stroke)
        assertNotNull(data)
        assertTrue(data is ShapeDimensionData.Arrow)
        val arrow = data as ShapeDimensionData.Arrow
        assertEquals(150f, arrow.length, 0.01f)
        assertEquals(90f, arrow.angleDeg, 0.5f)
    }

    @Test
    fun `angle ray dimensions calculate rays and right angle`() {
        val stroke = Stroke(
            strokeType = StrokeType.ANGLE_RAY,
            points = listOf(Offset(50f, 200f), Offset(250f, 100f)),
            showDimensions = true
        )
        val data = calculateShapeDimensions(stroke)
        assertNotNull(data)
        assertTrue(data is ShapeDimensionData.AngleRay)
        val ray = data as ShapeDimensionData.AngleRay
        assertEquals(100f, ray.length1, 0.01f)
        assertEquals(200f, ray.length2, 0.01f)
        assertEquals(90f, ray.angleDeg, 0.01f)
    }

    @Test
    fun `triangle dimensions calculate 3 side lengths and interior angles`() {
        // Standard 3-4-5 right triangle:
        // A = (0, 0), B = (0, 400), C = (300, 400)
        // Side AB = 400, Side BC = 300, Side CA = 500
        val stroke = Stroke(
            strokeType = StrokeType.TRIANGLE,
            points = listOf(Offset(0f, 0f), Offset(0f, 400f), Offset(300f, 400f)),
            showDimensions = true
        )
        val data = calculateShapeDimensions(stroke)
        assertNotNull(data)
        assertTrue(data is ShapeDimensionData.Triangle)
        val tri = data as ShapeDimensionData.Triangle

        assertEquals(300f, tri.sideA, 0.01f) // BC
        assertEquals(500f, tri.sideB, 0.01f) // CA
        assertEquals(400f, tri.sideC, 0.01f) // AB

        // Angle at B (between BA and BC) is 90 degrees
        assertEquals(90f, tri.angleB, 0.5f)
        // Sum of angles in a triangle is 180 degrees
        assertEquals(180f, tri.angleA + tri.angleB + tri.angleC, 1f)
    }

    @Test
    fun `getTriangleVertices converts 2 points to 3 vertices`() {
        val stroke = Stroke(
            strokeType = StrokeType.TRIANGLE,
            points = listOf(Offset(100f, 100f), Offset(300f, 400f))
        )
        val v = getTriangleVertices(stroke)
        assertEquals(3, v.size)
        // Apex is at top center (200, 100)
        assertEquals(200f, v[0].x, 0.01f)
        assertEquals(100f, v[0].y, 0.01f)
        // Bottom-right at (300, 400)
        assertEquals(300f, v[1].x, 0.01f)
        assertEquals(400f, v[1].y, 0.01f)
        // Bottom-left at (100, 400)
        assertEquals(100f, v[2].x, 0.01f)
        assertEquals(400f, v[2].y, 0.01f)
    }

    @Test
    fun `polygon dimensions calculate side and interior angle for pentagon`() {
        val stroke = Stroke(
            strokeType = StrokeType.PENTAGON,
            points = listOf(Offset(100f, 100f), Offset(300f, 300f)),
            showDimensions = true
        )
        val data = calculateShapeDimensions(stroke)
        assertNotNull(data)
        assertTrue(data is ShapeDimensionData.Polygon)
        val poly = data as ShapeDimensionData.Polygon
        assertEquals("Pentagon", poly.name)
        assertEquals(108f, poly.interiorAngleDeg, 0.01f)
        assertEquals(200f, poly.width, 0.01f)
        assertEquals(200f, poly.height, 0.01f)
    }

    @Test
    fun `polygon dimensions calculate hexagon side length and 120 degree angle`() {
        val stroke = Stroke(
            strokeType = StrokeType.HEXAGON,
            points = listOf(Offset(0f, 0f), Offset(200f, 200f)),
            showDimensions = true
        )
        val data = calculateShapeDimensions(stroke)
        assertNotNull(data)
        assertTrue(data is ShapeDimensionData.Polygon)
        val poly = data as ShapeDimensionData.Polygon
        assertEquals("Hexagon", poly.name)
        assertEquals(120f, poly.interiorAngleDeg, 0.01f)
        assertEquals(100f, poly.sideLength, 0.01f) // width / 2
    }

    @Test
    fun `polygon dimensions calculate diamond sides and angles`() {
        val stroke = Stroke(
            strokeType = StrokeType.DIAMOND,
            points = listOf(Offset(0f, 0f), Offset(100f, 100f)),
            showDimensions = true
        )
        val data = calculateShapeDimensions(stroke)
        assertNotNull(data)
        assertTrue(data is ShapeDimensionData.Polygon)
        val poly = data as ShapeDimensionData.Polygon
        assertEquals("Diamond", poly.name)
        assertEquals(90f, poly.interiorAngleDeg, 0.5f)
    }

    @Test
    fun `freeform shape dimensions calculate overall bounding width and height`() {
        val stroke = Stroke(
            strokeType = StrokeType.PEN,
            points = listOf(
                Offset(50f, 100f),
                Offset(75f, 130f),
                Offset(120f, 90f),
                Offset(250f, 220f)
            ),
            showDimensions = true
        )
        val data = calculateShapeDimensions(stroke)
        assertNotNull(data)
        assertTrue(data is ShapeDimensionData.Freeform)
        val freeform = data as ShapeDimensionData.Freeform
        assertEquals(200f, freeform.width, 0.01f) // 250 - 50
        assertEquals(130f, freeform.height, 0.01f) // 220 - 90
        assertTrue(freeform.pathLength > 0f)
    }

    @Test
    fun `solid 3D dimensions calculate cube side length`() {
        val stroke = Stroke(
            strokeType = StrokeType.CUBE,
            points = listOf(Offset(100f, 100f), Offset(350f, 350f)),
            showDimensions = true
        )
        val data = calculateShapeDimensions(stroke)
        assertNotNull(data)
        assertTrue(data is ShapeDimensionData.Solid3D)
        val solid = data as ShapeDimensionData.Solid3D
        assertEquals("Side: 250px", solid.primaryLabel)
    }

    @Test
    fun `solid 3D dimensions calculate cuboid width height depth`() {
        val stroke = Stroke(
            strokeType = StrokeType.CUBOID,
            points = listOf(Offset(100f, 100f), Offset(500f, 400f)),
            showDimensions = true
        )
        val data = calculateShapeDimensions(stroke)
        assertNotNull(data)
        assertTrue(data is ShapeDimensionData.Solid3D)
        val solid = data as ShapeDimensionData.Solid3D
        assertEquals("W: 300px", solid.primaryLabel) // 400 * 0.75 = 300
        assertEquals("H: 234px", solid.secondaryLabel) // 300 * 0.78 = 234
        assertNotNull(solid.depthLabel)
    }

    @Test
    fun `solid 3D dimensions calculate cylinder diameter and height`() {
        val stroke = Stroke(
            strokeType = StrokeType.CYLINDER,
            points = listOf(Offset(100f, 50f), Offset(300f, 450f)),
            showDimensions = true
        )
        val data = calculateShapeDimensions(stroke)
        assertNotNull(data)
        assertTrue(data is ShapeDimensionData.Solid3D)
        val solid = data as ShapeDimensionData.Solid3D
        assertEquals("Dia: 200px", solid.primaryLabel)
        assertEquals("H: 400px", solid.secondaryLabel)
        assertEquals("R: 100px", solid.depthLabel)
    }

    @Test
    fun `solid 3D dimensions calculate cone diameter and height`() {
        val stroke = Stroke(
            strokeType = StrokeType.CONE,
            points = listOf(Offset(100f, 50f), Offset(300f, 450f)),
            showDimensions = true
        )
        val data = calculateShapeDimensions(stroke)
        assertNotNull(data)
        assertTrue(data is ShapeDimensionData.Solid3D)
        val solid = data as ShapeDimensionData.Solid3D
        assertEquals("Dia: 200px", solid.primaryLabel)
        assertEquals("H: 400px", solid.secondaryLabel)
        assertEquals("R: 100px", solid.depthLabel)
    }

    @Test
    fun `solid 3D dimensions calculate pyramid base and height`() {
        val stroke = Stroke(
            strokeType = StrokeType.PYRAMID,
            points = listOf(Offset(100f, 100f), Offset(400f, 500f)),
            showDimensions = true
        )
        val data = calculateShapeDimensions(stroke)
        assertNotNull(data)
        assertTrue(data is ShapeDimensionData.Solid3D)
        val solid = data as ShapeDimensionData.Solid3D
        assertEquals("Base: 300px", solid.primaryLabel)
        assertEquals("H: 400px", solid.secondaryLabel)
    }

    @Test
    fun `solid 3D dimensions calculate prism base and height`() {
        val stroke = Stroke(
            strokeType = StrokeType.PRISM,
            points = listOf(Offset(50f, 50f), Offset(350f, 450f)),
            showDimensions = true
        )
        val data = calculateShapeDimensions(stroke)
        assertNotNull(data)
        assertTrue(data is ShapeDimensionData.Solid3D)
        val solid = data as ShapeDimensionData.Solid3D
        assertEquals("Base: 300px", solid.primaryLabel)
        assertEquals("H: 400px", solid.secondaryLabel)
    }

    @Test
    fun `solid 3D dimensions calculate sphere diameter and radius`() {
        val stroke = Stroke(
            strokeType = StrokeType.SPHERE,
            points = listOf(Offset(100f, 100f), Offset(360f, 360f)),
            showDimensions = true
        )
        val data = calculateShapeDimensions(stroke)
        assertNotNull(data)
        assertTrue(data is ShapeDimensionData.Solid3D)
        val solid = data as ShapeDimensionData.Solid3D
        assertEquals("Dia: 260px", solid.primaryLabel)
        assertEquals("R: 130px", solid.secondaryLabel)
    }
}
