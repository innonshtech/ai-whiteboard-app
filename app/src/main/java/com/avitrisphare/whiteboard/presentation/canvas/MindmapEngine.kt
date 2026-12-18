package com.avitrisphare.whiteboard.presentation.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path as ComposePath
import com.avitrisphare.whiteboard.data.remote.AiDiagramPart
import com.avitrisphare.whiteboard.data.remote.AiDiagramShape
import com.avitrisphare.whiteboard.data.remote.AiMindMapNode
import com.avitrisphare.whiteboard.data.remote.AiMindMapType
import com.avitrisphare.whiteboard.domain.model.Stroke
import com.avitrisphare.whiteboard.domain.model.StrokeType
import java.util.UUID
import kotlin.math.abs

object MindmapEngine {

    val PALETTE_PURPLE = 0xFF8B5CF6.toInt()
    val PALETTE_CYAN = 0xFF06B6D4.toInt()
    val PALETTE_BLUE = 0xFF3B82F6.toInt()
    val PALETTE_PINK = 0xFFEC4899.toInt()
    val PALETTE_ORANGE = 0xFFF97316.toInt()
    val PALETTE_YELLOW = 0xFFEAB308.toInt()
    val PALETTE_GREEN = 0xFF10B981.toInt()
    val PALETTE_RED = 0xFFEF4444.toInt()
    val PALETTE_DARK = 0xFF1E293B.toInt()
    val PALETTE_LIGHT_FILL = 0xFFF8FAFC.toInt()

    fun generateTemplate(
        kind: MindmapTemplateKind,
        center: Offset
    ): List<Stroke> {
        return when (kind) {
            MindmapTemplateKind.BLANK -> generateBlank(center)
            MindmapTemplateKind.BILATERAL_ORTHOGONAL -> generateBilateralOrthogonal(center)
            MindmapTemplateKind.RIGHT_ORGANIC -> generateRightOrganic(center)
            MindmapTemplateKind.BILATERAL_CURVED -> generateBilateralCurved(center)
            MindmapTemplateKind.RIGHT_ORTHOGONAL -> generateRightOrthogonal(center)
            MindmapTemplateKind.DOWNWARD_ORG -> generateDownwardOrg(center)
            MindmapTemplateKind.DUAL_BRACKET -> generateDualBracket(center)
            MindmapTemplateKind.DOWNWARD_CURVED -> generateDownwardCurved(center)
        }
    }

    private fun createNode(
        topLeft: Offset,
        width: Float = 160f,
        height: Float = 64f,
        borderColor: Int = PALETTE_DARK,
        fillColor: Int = PALETTE_LIGHT_FILL,
        text: String = "",
        role: String = "node",
        cornerRadius: Float = 16f
    ): Stroke {
        val bottomRight = Offset(topLeft.x + width, topLeft.y + height)
        return Stroke(
            points = listOf(topLeft, bottomRight),
            colorValue = borderColor,
            fillColor = fillColor,
            strokeWidth = 3f,
            strokeType = StrokeType.ROUND_RECT,
            cornerRadius = cornerRadius,
            stickerKind = "mindmap:$role",
            text = text
        )
    }

    private fun createConnector(
        fromNode: Stroke,
        toNode: Stroke,
        color: Int = PALETTE_CYAN,
        wireStyle: String = "orthogonal"
    ): Stroke {
        val (p1, p2) = calculateAnchors(fromNode.bounds, toNode.bounds)
        return Stroke(
            points = listOf(p1, p2),
            colorValue = color,
            strokeWidth = 3.5f,
            strokeType = StrokeType.CONNECTOR,
            linkFromId = fromNode.id,
            linkToId = toNode.id,
            stickerKind = wireStyle
        )
    }

    private val AI_NODE_PALETTE = listOf(
        PALETTE_ORANGE, PALETTE_BLUE, PALETTE_GREEN, PALETTE_PURPLE,
        PALETTE_PINK, PALETTE_CYAN, PALETTE_YELLOW, PALETTE_RED
    )

    private fun aiNodeColor(colorKey: String?, branchIndex: Int): Int = when (colorKey?.uppercase()) {
        "PURPLE" -> PALETTE_PURPLE
        "CYAN" -> PALETTE_CYAN
        "BLUE" -> PALETTE_BLUE
        "PINK" -> PALETTE_PINK
        "ORANGE" -> PALETTE_ORANGE
        "YELLOW" -> PALETTE_YELLOW
        "GREEN" -> PALETTE_GREEN
        "RED" -> PALETTE_RED
        else -> AI_NODE_PALETTE[branchIndex.mod(AI_NODE_PALETTE.size)]
    }

    private fun aiNodeWidth(label: String): Float = (label.length * 8f + 56f).coerceIn(150f, 260f)

    /**
     * Converts a Gemini-generated node list (AiCanvasApi) into editable board strokes. Positions
     * are placeholders — the caller (CanvasViewModel.createAiMindMap) runs [layoutTree] (tree
     * types) or a dedicated timeline layout afterward to arrange them for real.
     */
    fun generateFromAiNodes(nodes: List<AiMindMapNode>, type: AiMindMapType, center: Offset): List<Stroke> {
        if (nodes.isEmpty()) return emptyList()
        return when (type) {
            AiMindMapType.TIMELINE -> generateAiTimeline(nodes, center)
            AiMindMapType.FLOWCHART -> generateAiFlowchart(nodes, center)
            AiMindMapType.MIND_MAP, AiMindMapType.CONCEPT_MAP -> generateAiTree(nodes, center)
        }
    }

    private fun generateAiTree(nodes: List<AiMindMapNode>, center: Offset): List<Stroke> {
        val rootAi = nodes.firstOrNull { it.parentId == null } ?: nodes.first()
        val byId = nodes.associateBy { it.id }
        val topLevelIds = nodes.filter { it.parentId == rootAi.id }.sortedBy { it.order }.map { it.id }

        fun topLevelAncestorId(node: AiMindMapNode): String {
            var current = node
            while (true) {
                val parentId = current.parentId ?: return current.id
                if (parentId == rootAi.id) return current.id
                current = byId[parentId] ?: return current.id
            }
        }

        val nodeStrokes = linkedMapOf<String, Stroke>()
        nodes.forEach { ai ->
            val isRoot = ai.id == rootAi.id
            val branchIndex = if (isRoot) 0 else topLevelIds.indexOf(topLevelAncestorId(ai)).coerceAtLeast(0)
            val color = aiNodeColor(ai.colorKey, branchIndex)
            val width = aiNodeWidth(ai.label)
            val topLeft = Offset(center.x - width / 2f, center.y - 32f)
            nodeStrokes[ai.id] = Stroke(
                id = ai.id,
                points = listOf(topLeft, Offset(topLeft.x + width, topLeft.y + 64f)),
                colorValue = if (isRoot) PALETTE_DARK else color,
                fillColor = PALETTE_LIGHT_FILL,
                strokeWidth = 3f,
                strokeType = StrokeType.ROUND_RECT,
                cornerRadius = 16f,
                stickerKind = if (isRoot) "mindmap:root" else "mindmap:branch",
                text = ai.label
            )
        }

        val connectors = nodes.mapNotNull { ai ->
            val parentId = ai.parentId ?: return@mapNotNull null
            val from = nodeStrokes[parentId] ?: return@mapNotNull null
            val to = nodeStrokes[ai.id] ?: return@mapNotNull null
            val connector = createConnector(from, to, color = to.colorValue, wireStyle = "curved")
            if (ai.relationshipLabel.isNullOrBlank()) connector else connector.copy(text = ai.relationshipLabel)
        }
        return nodeStrokes.values.toList() + connectors
    }

    private fun generateAiFlowchart(nodes: List<AiMindMapNode>, center: Offset): List<Stroke> {
        val ordered = nodes.sortedBy { it.order }
        val boxWidth = 320f
        val boxHeight = 100f
        val nodeStrokes = linkedMapOf<String, Stroke>()
        ordered.forEachIndexed { index, ai ->
            val topLeft = Offset(center.x - boxWidth / 2f, center.y + index * (boxHeight + 10f))
            nodeStrokes[ai.id] = Stroke(
                id = ai.id,
                points = listOf(topLeft, Offset(topLeft.x + boxWidth, topLeft.y + boxHeight)),
                colorValue = PALETTE_DARK,
                strokeWidth = 3f,
                strokeType = StrokeType.ROUND_RECT,
                cornerRadius = 16f,
                stickerKind = "flow:process",
                text = ai.label
            )
        }
        val connectors = (1 until ordered.size).mapNotNull { i ->
            val from = nodeStrokes[ordered[i - 1].id] ?: return@mapNotNull null
            val to = nodeStrokes[ordered[i].id] ?: return@mapNotNull null
            Stroke(
                points = listOf(from.bounds.center, to.bounds.center),
                colorValue = PALETTE_CYAN,
                strokeWidth = 3.5f,
                strokeType = StrokeType.CONNECTOR,
                linkFromId = from.id,
                linkToId = to.id,
                stickerKind = "orthogonal-arrow"
            )
        }
        return nodeStrokes.values.toList() + connectors
    }

    private fun generateAiTimeline(nodes: List<AiMindMapNode>, center: Offset): List<Stroke> {
        val ordered = nodes.sortedBy { it.order }
        val spacing = 260f
        val cardWidth = 200f
        val cardHeight = 76f
        val stemLength = 70f
        val totalWidth = spacing * (ordered.size - 1).coerceAtLeast(0)
        val startX = center.x - totalWidth / 2f

        val spine = Stroke(
            points = listOf(Offset(startX, center.y), Offset(startX + totalWidth, center.y)),
            colorValue = 0xFFCBD5E1.toInt(),
            strokeWidth = 4f,
            strokeType = StrokeType.LINE
        )

        val strokes = mutableListOf<Stroke>(spine)
        ordered.forEachIndexed { index, ai ->
            val x = startX + spacing * index
            val above = index % 2 == 0
            val color = aiNodeColor(ai.colorKey, index)
            val markerCenter = Offset(x, center.y)

            strokes += Stroke(
                points = listOf(
                    Offset(markerCenter.x - 8f, markerCenter.y - 8f),
                    Offset(markerCenter.x + 8f, markerCenter.y + 8f)
                ),
                colorValue = color,
                fillColor = color,
                strokeWidth = 2f,
                strokeType = StrokeType.ELLIPSE
            )

            val cardTop = if (above) markerCenter.y - stemLength - cardHeight else markerCenter.y + stemLength
            strokes += Stroke(
                points = listOf(markerCenter, Offset(x, if (above) cardTop + cardHeight else cardTop)),
                colorValue = color,
                strokeWidth = 2.5f,
                strokeType = StrokeType.LINE
            )

            val label = listOfNotNull(ai.date?.takeIf { it.isNotBlank() }, ai.label).joinToString("\n")
            strokes += Stroke(
                id = ai.id,
                points = listOf(
                    Offset(x - cardWidth / 2f, cardTop),
                    Offset(x + cardWidth / 2f, cardTop + cardHeight)
                ),
                colorValue = color,
                fillColor = PALETTE_LIGHT_FILL,
                strokeWidth = 3f,
                strokeType = StrokeType.ROUND_RECT,
                cornerRadius = 14f,
                stickerKind = "mindmap:timeline",
                text = label
            )
        }
        return strokes
    }

    private fun lightenColor(color: Int, factor: Float): Int {
        val r = (color shr 16) and 0xFF
        val g = (color shr 8) and 0xFF
        val b = color and 0xFF
        val lr = (r + (255 - r) * factor).toInt().coerceIn(0, 255)
        val lg = (g + (255 - g) * factor).toInt().coerceIn(0, 255)
        val lb = (b + (255 - b) * factor).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (lr shl 16) or (lg shl 8) or lb
    }

    private fun diagramShapeStrokeType(shape: AiDiagramShape): StrokeType = when (shape) {
        AiDiagramShape.ELLIPSE -> StrokeType.ELLIPSE
        AiDiagramShape.RECTANGLE -> StrokeType.RECTANGLE
        AiDiagramShape.ROUND_RECT -> StrokeType.ROUND_RECT
        AiDiagramShape.CIRCLE -> StrokeType.CIRCLE
        AiDiagramShape.TRIANGLE -> StrokeType.TRIANGLE
    }

    /**
     * Converts a Gemini-generated labeled diagram (AiCanvasApi) into editable board strokes: one
     * shape per part (plain colored shapes — already draggable/recolorable/resizable via the
     * board's normal shape editing, no mindmap-specific toolbar needed), plus an outside text
     * label and a straight leader line (a real CONNECTOR, so it follows either end when dragged)
     * for each. Labels stack down the left or right side depending on which half of the diagram
     * their part sits in, mirroring a typical textbook labeled diagram.
     */
    fun generateFromAiDiagram(parts: List<AiDiagramPart>, center: Offset): List<Stroke> {
        if (parts.isEmpty()) return emptyList()

        val diagramSize = 460f
        val originX = center.x - diagramSize / 2f
        val originY = center.y - diagramSize / 2f
        fun toWorld(v: Float) = v / 1000f * diagramSize

        data class Built(val part: AiDiagramPart, val shapeStroke: Stroke)

        val built = parts.mapIndexed { index, part ->
            val left = originX + toWorld(part.x)
            val top = originY + toWorld(part.y)
            val width = toWorld(part.width).coerceAtLeast(16f)
            val height = toWorld(part.height).coerceAtLeast(16f)
            val borderColor = aiNodeColor(part.colorKey, index)
            val fillColor = lightenColor(borderColor, 0.82f)
            val shapeStroke = Stroke(
                id = part.id,
                points = listOf(Offset(left, top), Offset(left + width, top + height)),
                colorValue = borderColor,
                fillColor = fillColor,
                strokeWidth = 3f,
                strokeType = diagramShapeStrokeType(part.shape),
                cornerRadius = if (part.shape == AiDiagramShape.ROUND_RECT) 16f else 0f,
                stickerKind = "diagram:part"
            )
            Built(part, shapeStroke)
        }

        val diagramCenterX = originX + diagramSize / 2f
        val leftSide = built.filter { it.shapeStroke.bounds.center.x < diagramCenterX }
            .sortedBy { it.shapeStroke.bounds.center.y }
        val rightSide = built.filter { it.shapeStroke.bounds.center.x >= diagramCenterX }
            .sortedBy { it.shapeStroke.bounds.center.y }

        val labelWidth = 170f
        val labelHeight = 40f
        val labelGap = 60f
        val labelSpacing = 56f

        fun layoutSide(side: List<Built>, onLeft: Boolean): List<Stroke> {
            if (side.isEmpty()) return emptyList()
            val totalHeight = labelSpacing * (side.size - 1)
            var y = center.y - totalHeight / 2f
            val result = mutableListOf<Stroke>()
            side.forEach { item ->
                val labelX = if (onLeft) originX - labelGap - labelWidth else originX + diagramSize + labelGap
                val labelId = "${item.part.id}_label"
                val labelStroke = Stroke(
                    id = labelId,
                    points = listOf(Offset(labelX, y - labelHeight / 2f)),
                    colorValue = PALETTE_DARK,
                    strokeWidth = 18f,
                    strokeType = StrokeType.TEXT,
                    text = item.part.label,
                    stickerKind = "diagram:label"
                )
                val anchorX = if (onLeft) item.shapeStroke.bounds.left else item.shapeStroke.bounds.right
                val leader = Stroke(
                    points = listOf(Offset(anchorX, item.shapeStroke.bounds.center.y), Offset(labelX, y)),
                    colorValue = 0xFF94A3B8.toInt(),
                    strokeWidth = 2.5f,
                    strokeType = StrokeType.CONNECTOR,
                    linkFromId = item.shapeStroke.id,
                    linkToId = labelId,
                    stickerKind = "straight"
                )
                result += labelStroke
                result += leader
                y += labelSpacing
            }
            return result
        }

        val labelsAndLeaders = layoutSide(leftSide, onLeft = true) + layoutSide(rightSide, onLeft = false)
        return built.map { it.shapeStroke } + labelsAndLeaders
    }

    fun calculateBoundaryIntersection(rect: Rect, target: Offset): Offset {
        val c = rect.center
        val dx = target.x - c.x
        val dy = target.y - c.y
        if (dx == 0f && dy == 0f) return c
        val halfW = (rect.width / 2f).coerceAtLeast(1f)
        val halfH = (rect.height / 2f).coerceAtLeast(1f)
        val scaleX = if (dx != 0f) halfW / kotlin.math.abs(dx) else Float.MAX_VALUE
        val scaleY = if (dy != 0f) halfH / kotlin.math.abs(dy) else Float.MAX_VALUE
        val scale = minOf(scaleX, scaleY)
        return Offset(c.x + dx * scale, c.y + dy * scale)
    }

    fun calculateStraightAnchors(from: Rect, to: Rect): Pair<Offset, Offset> {
        val p1 = calculateBoundaryIntersection(from, to.center)
        val p2 = calculateBoundaryIntersection(to, from.center)
        return p1 to p2
    }

    fun lineIntersectsSegment(p1: Offset, p2: Offset, q1: Offset, q2: Offset): Boolean {
        fun ccw(a: Offset, b: Offset, c: Offset): Boolean {
            return (c.y - a.y) * (b.x - a.x) > (b.y - a.y) * (c.x - a.x)
        }
        return (ccw(p1, q1, q2) != ccw(p2, q1, q2)) && (ccw(p1, p2, q1) != ccw(p1, p2, q2))
    }

    fun lineIntersectsRect(p1: Offset, p2: Offset, rect: Rect): Boolean {
        val insetRect = if (rect.width > 6f && rect.height > 6f) rect.deflate(1.5f) else rect
        if (insetRect.contains(p1) || insetRect.contains(p2)) return true
        val tl = insetRect.topLeft
        val tr = insetRect.topRight
        val bl = insetRect.bottomLeft
        val br = insetRect.bottomRight
        return lineIntersectsSegment(p1, p2, tl, tr) ||
            lineIntersectsSegment(p1, p2, tr, br) ||
            lineIntersectsSegment(p1, p2, br, bl) ||
            lineIntersectsSegment(p1, p2, bl, tl)
    }

    fun curveIntersectsRect(p1: Offset, p2: Offset, rect: Rect): Boolean {
        if (lineIntersectsRect(p1, p2, rect)) return true
        val cp = calculateCurvedControlPoints(p1, p2)
        val insetRect = if (rect.width > 6f && rect.height > 6f) rect.deflate(1.5f) else rect
        var prev = p1
        for (step in 1..10) {
            val t = step / 10f
            val u = 1f - t
            val currX = u * u * u * p1.x + 3f * u * u * t * cp.cx1 + 3f * u * t * t * cp.cx2 + t * t * t * p2.x
            val currY = u * u * u * p1.y + 3f * u * u * t * cp.cy1 + 3f * u * t * t * cp.cy2 + t * t * t * p2.y
            val curr = Offset(currX, currY)
            if (lineIntersectsRect(prev, curr, insetRect) || insetRect.contains(curr)) return true
            prev = curr
        }
        return false
    }

    fun orthogonalIntersectsRect(p1: Offset, p2: Offset, isHorizontal: Boolean, laneOffset: Float, rect: Rect): Boolean {
        if (isHorizontal) {
            val midX = (p1.x + p2.x) / 2f + laneOffset
            val pMid1 = Offset(midX, p1.y)
            val pMid2 = Offset(midX, p2.y)
            return lineIntersectsRect(p1, pMid1, rect) ||
                lineIntersectsRect(pMid1, pMid2, rect) ||
                lineIntersectsRect(pMid2, p2, rect)
        } else {
            val midY = (p1.y + p2.y) / 2f + laneOffset
            val pMid1 = Offset(p1.x, midY)
            val pMid2 = Offset(p2.x, midY)
            return lineIntersectsRect(p1, pMid1, rect) ||
                lineIntersectsRect(pMid1, pMid2, rect) ||
                lineIntersectsRect(pMid2, p2, rect)
        }
    }

    /**
     * Calculates a collision-free route between [from] and [to] avoiding [obstacles]
     * and applying [laneOffset] to prevent overlapping existing parallel lines.
     */
    fun calculateCollisionFreeRoute(
        from: Rect,
        to: Rect,
        obstacles: List<Rect> = emptyList(),
        wireStyle: String = "orthogonal",
        laneOffset: Float = 0f
    ): List<Offset> {
        val fc = from.center
        val tc = to.center
        val isHorizontal = abs(tc.x - fc.x) >= abs(tc.y - fc.y)

        val corridor = Rect(
            minOf(from.left, to.left) - 10f,
            minOf(from.top, to.top) - 10f,
            maxOf(from.right, to.right) + 10f,
            maxOf(from.bottom, to.bottom) + 10f
        )
        val blockingObstacles = obstacles.filter { obs ->
            obs != from && obs != to && obs.overlaps(corridor)
        }

        val directAnchors = if (wireStyle == "straight") calculateStraightAnchors(from, to) else calculateAnchors(from, to)
        val directP1 = directAnchors.first
        val directP2 = directAnchors.second

        if (blockingObstacles.isEmpty()) {
            if (wireStyle == "straight" || wireStyle == "curved") {
                return listOf(directP1, directP2)
            }
            return if (isHorizontal) {
                val midX = (directP1.x + directP2.x) / 2f + laneOffset
                val pMid1 = Offset(midX, directP1.y)
                val pMid2 = Offset(midX, directP2.y)
                if (abs(pMid1.y - pMid2.y) < 2f && abs(directP1.x - directP2.x) < 2f) listOf(directP1, directP2)
                else listOf(directP1, pMid1, pMid2, directP2)
            } else {
                val midY = (directP1.y + directP2.y) / 2f + laneOffset
                val pMid1 = Offset(directP1.x, midY)
                val pMid2 = Offset(directP2.x, midY)
                if (abs(pMid1.x - pMid2.x) < 2f && abs(directP1.y - directP2.y) < 2f) listOf(directP1, directP2)
                else listOf(directP1, pMid1, pMid2, directP2)
            }
        }

        val collides = when (wireStyle) {
            "straight" -> blockingObstacles.any { obs -> lineIntersectsRect(directP1, directP2, obs) }
            "curved" -> blockingObstacles.any { obs -> curveIntersectsRect(directP1, directP2, obs) }
            else -> blockingObstacles.any { obs -> orthogonalIntersectsRect(directP1, directP2, isHorizontal, laneOffset, obs) }
        }

        if (!collides) {
            if (wireStyle == "straight" || wireStyle == "curved") {
                return listOf(directP1, directP2)
            }
            return if (isHorizontal) {
                val midX = (directP1.x + directP2.x) / 2f + laneOffset
                val pMid1 = Offset(midX, directP1.y)
                val pMid2 = Offset(midX, directP2.y)
                listOf(directP1, pMid1, pMid2, directP2)
            } else {
                val midY = (directP1.y + directP2.y) / 2f + laneOffset
                val pMid1 = Offset(directP1.x, midY)
                val pMid2 = Offset(directP2.x, midY)
                listOf(directP1, pMid1, pMid2, directP2)
            }
        }

        // Bypass / detour around intervening obstacles
        val margin = 32f + abs(laneOffset)
        if (isHorizontal) {
            val topBypass = (blockingObstacles.minOfOrNull { it.top } ?: minOf(from.top, to.top)) - margin
            val bottomBypass = (blockingObstacles.maxOfOrNull { it.bottom } ?: maxOf(from.bottom, to.bottom)) + margin

            val midY = (fc.y + tc.y) / 2f
            val bypassY = if (abs(topBypass - midY) <= abs(bottomBypass - midY)) topBypass else bottomBypass

            val startAnchor = calculateBoundaryIntersection(from, Offset(fc.x, bypassY))
            val endAnchor = calculateBoundaryIntersection(to, Offset(tc.x, bypassY))
            if (wireStyle == "curved") {
                val bypassMid = Offset((startAnchor.x + endAnchor.x) / 2f, bypassY)
                return listOf(startAnchor, bypassMid, endAnchor)
            }
            val c1 = Offset(startAnchor.x, bypassY)
            val c2 = Offset(endAnchor.x, bypassY)
            return listOf(startAnchor, c1, c2, endAnchor)
        } else {
            val leftBypass = (blockingObstacles.minOfOrNull { it.left } ?: minOf(from.left, to.left)) - margin
            val rightBypass = (blockingObstacles.maxOfOrNull { it.right } ?: maxOf(from.right, to.right)) + margin

            val midX = (fc.x + tc.x) / 2f
            val bypassX = if (abs(leftBypass - midX) <= abs(rightBypass - midX)) leftBypass else rightBypass

            val startAnchor = calculateBoundaryIntersection(from, Offset(bypassX, fc.y))
            val endAnchor = calculateBoundaryIntersection(to, Offset(bypassX, tc.y))
            if (wireStyle == "curved") {
                val bypassMid = Offset(bypassX, (startAnchor.y + endAnchor.y) / 2f)
                return listOf(startAnchor, bypassMid, endAnchor)
            }
            val c1 = Offset(bypassX, startAnchor.y)
            val c2 = Offset(bypassX, endAnchor.y)
            return listOf(startAnchor, c1, c2, endAnchor)
        }
    }

    fun calculateAnchors(from: Rect, to: Rect): Pair<Offset, Offset> {
        val fc = from.center
        val tc = to.center
        return if (abs(tc.x - fc.x) >= abs(tc.y - fc.y)) {
            // Horizontal connection
            if (tc.x >= fc.x) {
                Offset(from.right, fc.y) to Offset(to.left, tc.y)
            } else {
                Offset(from.left, fc.y) to Offset(to.right, tc.y)
            }
        } else {
            // Vertical connection
            if (tc.y >= fc.y) {
                Offset(fc.x, from.bottom) to Offset(tc.x, to.top)
            } else {
                Offset(fc.x, from.top) to Offset(tc.x, to.bottom)
            }
        }
    }

    // 1. Blank Template
    private fun generateBlank(center: Offset): List<Stroke> {
        val root = createNode(
            topLeft = Offset(center.x - 90f, center.y - 40f),
            width = 180f,
            height = 80f,
            borderColor = PALETTE_DARK,
            fillColor = PALETTE_LIGHT_FILL,
            text = "",
            role = "root",
            cornerRadius = 18f
        )
        return listOf(root)
    }

    // 2. Bilateral Orthogonal (Exact match to Image 2!)
    private fun generateBilateralOrthogonal(center: Offset): List<Stroke> {
        val strokes = mutableListOf<Stroke>()
        val root = createNode(
            topLeft = Offset(center.x - 90f, center.y - 40f),
            width = 180f,
            height = 80f,
            borderColor = PALETTE_DARK,
            fillColor = PALETTE_LIGHT_FILL,
            text = "Main Topic",
            role = "root",
            cornerRadius = 18f
        )
        strokes.add(root)

        // Left 4 branches: Purple, Cyan, Blue, Pink
        val leftColors = listOf(PALETTE_PURPLE, PALETTE_CYAN, PALETTE_BLUE, PALETTE_PINK)
        val leftYOffsets = listOf(-160f, -55f, 55f, 160f)
        val leftX = center.x - 380f

        leftColors.forEachIndexed { i, color ->
            val node = createNode(
                topLeft = Offset(leftX, center.y + leftYOffsets[i] - 32f),
                width = 150f,
                height = 64f,
                borderColor = color,
                fillColor = PALETTE_LIGHT_FILL,
                text = "",
                cornerRadius = 16f
            )
            val connector = createConnector(root, node, color = color, wireStyle = "orthogonal")
            strokes.add(connector)
            strokes.add(node)
        }

        // Right 4 branches: Cyan, Orange, Orange, Cyan
        val rightColors = listOf(PALETTE_CYAN, PALETTE_ORANGE, PALETTE_ORANGE, PALETTE_CYAN)
        val rightYOffsets = listOf(-160f, -55f, 55f, 160f)
        val rightX = center.x + 230f

        rightColors.forEachIndexed { i, color ->
            val node = createNode(
                topLeft = Offset(rightX, center.y + rightYOffsets[i] - 32f),
                width = 150f,
                height = 64f,
                borderColor = color,
                fillColor = PALETTE_LIGHT_FILL,
                text = "",
                cornerRadius = 16f
            )
            val connector = createConnector(root, node, color = color, wireStyle = "orthogonal")
            strokes.add(connector)
            strokes.add(node)
        }

        return strokes
    }

    // 3. Rightward Organic Curved (Image 1, Card 2)
    private fun generateRightOrganic(center: Offset): List<Stroke> {
        val strokes = mutableListOf<Stroke>()
        val root = createNode(
            topLeft = Offset(center.x - 220f, center.y - 38f),
            width = 170f,
            height = 76f,
            borderColor = PALETTE_CYAN,
            fillColor = PALETTE_LIGHT_FILL,
            text = "Idea",
            role = "root",
            cornerRadius = 18f
        )
        strokes.add(root)

        val colors = listOf(PALETTE_YELLOW, PALETTE_BLUE, PALETTE_GREEN, PALETTE_RED)
        val yOffsets = listOf(-140f, -46f, 46f, 140f)
        val childX = center.x + 120f

        colors.forEachIndexed { i, color ->
            val node = createNode(
                topLeft = Offset(childX, center.y + yOffsets[i] - 30f),
                width = 150f,
                height = 60f,
                borderColor = color,
                fillColor = PALETTE_LIGHT_FILL,
                text = "",
                cornerRadius = 16f
            )
            val connector = createConnector(root, node, color = color, wireStyle = "curved")
            strokes.add(connector)
            strokes.add(node)
        }

        return strokes
    }

    // 4. Bilateral Curved
    private fun generateBilateralCurved(center: Offset): List<Stroke> {
        val strokes = mutableListOf<Stroke>()
        val root = createNode(
            topLeft = Offset(center.x - 85f, center.y - 36f),
            width = 170f,
            height = 72f,
            borderColor = PALETTE_GREEN,
            fillColor = PALETTE_LIGHT_FILL,
            text = "Concept",
            role = "root",
            cornerRadius = 18f
        )
        strokes.add(root)

        // Left 2 branches
        listOf(PALETTE_YELLOW to -80f, PALETTE_RED to 80f).forEach { (color, yOff) ->
            val node = createNode(
                topLeft = Offset(center.x - 300f, center.y + yOff - 30f),
                width = 140f,
                height = 60f,
                borderColor = color,
                fillColor = PALETTE_LIGHT_FILL,
                text = "",
                cornerRadius = 16f
            )
            strokes.add(createConnector(root, node, color, "curved"))
            strokes.add(node)
        }

        // Right 2 branches
        listOf(PALETTE_CYAN to -80f, PALETTE_ORANGE to 80f).forEach { (color, yOff) ->
            val node = createNode(
                topLeft = Offset(center.x + 160f, center.y + yOff - 30f),
                width = 140f,
                height = 60f,
                borderColor = color,
                fillColor = PALETTE_LIGHT_FILL,
                text = "",
                cornerRadius = 16f
            )
            strokes.add(createConnector(root, node, color, "curved"))
            strokes.add(node)
        }

        return strokes
    }

    // 5. Rightward Orthogonal Tree
    private fun generateRightOrthogonal(center: Offset): List<Stroke> {
        val strokes = mutableListOf<Stroke>()
        val root = createNode(
            topLeft = Offset(center.x - 220f, center.y - 38f),
            width = 170f,
            height = 76f,
            borderColor = PALETTE_BLUE,
            fillColor = PALETTE_LIGHT_FILL,
            text = "Project",
            role = "root",
            cornerRadius = 18f
        )
        strokes.add(root)

        val colors = listOf(PALETTE_YELLOW, PALETTE_BLUE, PALETTE_GREEN, PALETTE_RED)
        val yOffsets = listOf(-140f, -46f, 46f, 140f)
        val childX = center.x + 120f

        colors.forEachIndexed { i, color ->
            val node = createNode(
                topLeft = Offset(childX, center.y + yOffsets[i] - 30f),
                width = 150f,
                height = 60f,
                borderColor = color,
                fillColor = PALETTE_LIGHT_FILL,
                text = "",
                cornerRadius = 16f
            )
            val connector = createConnector(root, node, color = color, wireStyle = "orthogonal")
            strokes.add(connector)
            strokes.add(node)
        }

        return strokes
    }

    // 6. Downward Org Chart Hierarchy
    private fun generateDownwardOrg(center: Offset): List<Stroke> {
        val strokes = mutableListOf<Stroke>()
        val root = createNode(
            topLeft = Offset(center.x - 90f, center.y - 180f),
            width = 180f,
            height = 70f,
            borderColor = PALETTE_CYAN,
            fillColor = PALETTE_LIGHT_FILL,
            text = "Leader",
            role = "root",
            cornerRadius = 18f
        )
        strokes.add(root)

        val colColors = listOf(PALETTE_YELLOW, PALETTE_GREEN, PALETTE_BLUE, PALETTE_RED)
        val colXs = listOf(center.x - 360f, center.x - 120f, center.x + 120f, center.x + 360f)

        colColors.forEachIndexed { i, color ->
            val colX = colXs[i]
            val tier1 = createNode(
                topLeft = Offset(colX - 70f, center.y - 20f),
                width = 140f,
                height = 56f,
                borderColor = color,
                fillColor = PALETTE_LIGHT_FILL,
                text = "",
                cornerRadius = 14f
            )
            strokes.add(createConnector(root, tier1, color = color, wireStyle = "orthogonal"))
            strokes.add(tier1)

            val tier2 = createNode(
                topLeft = Offset(colX - 70f, center.y + 100f),
                width = 140f,
                height = 56f,
                borderColor = color,
                fillColor = PALETTE_LIGHT_FILL,
                text = "",
                cornerRadius = 14f
            )
            strokes.add(createConnector(tier1, tier2, color = color, wireStyle = "orthogonal"))
            strokes.add(tier2)
        }

        return strokes
    }

    // 7. Dual Bracket Tree
    private fun generateDualBracket(center: Offset): List<Stroke> {
        val strokes = mutableListOf<Stroke>()
        val root = createNode(
            topLeft = Offset(center.x - 85f, center.y - 36f),
            width = 170f,
            height = 72f,
            borderColor = PALETTE_BLUE,
            fillColor = PALETTE_LIGHT_FILL,
            text = "Category",
            role = "root",
            cornerRadius = 18f
        )
        strokes.add(root)

        // Left 3
        listOf(-90f, 0f, 90f).forEach { yOff ->
            val node = createNode(
                topLeft = Offset(center.x - 280f, center.y + yOff - 28f),
                width = 135f,
                height = 56f,
                borderColor = PALETTE_YELLOW,
                fillColor = PALETTE_LIGHT_FILL,
                text = "",
                cornerRadius = 14f
            )
            strokes.add(createConnector(root, node, PALETTE_YELLOW, "orthogonal"))
            strokes.add(node)
        }

        // Right 3
        listOf(-90f, 0f, 90f).forEach { yOff ->
            val node = createNode(
                topLeft = Offset(center.x + 145f, center.y + yOff - 28f),
                width = 135f,
                height = 56f,
                borderColor = PALETTE_BLUE,
                fillColor = PALETTE_LIGHT_FILL,
                text = "",
                cornerRadius = 14f
            )
            strokes.add(createConnector(root, node, PALETTE_BLUE, "orthogonal"))
            strokes.add(node)
        }

        return strokes
    }

    // 8. Downward Curved Radial
    private fun generateDownwardCurved(center: Offset): List<Stroke> {
        val strokes = mutableListOf<Stroke>()
        val root = createNode(
            topLeft = Offset(center.x - 90f, center.y - 180f),
            width = 180f,
            height = 70f,
            borderColor = PALETTE_CYAN,
            fillColor = PALETTE_LIGHT_FILL,
            text = "Overview",
            role = "root",
            cornerRadius = 18f
        )
        strokes.add(root)

        val colColors = listOf(PALETTE_YELLOW, PALETTE_GREEN, PALETTE_BLUE, PALETTE_RED)
        val colXs = listOf(center.x - 340f, center.x - 110f, center.x + 110f, center.x + 340f)

        colColors.forEachIndexed { i, color ->
            val node = createNode(
                topLeft = Offset(colXs[i] - 70f, center.y - 20f),
                width = 140f,
                height = 56f,
                borderColor = color,
                fillColor = PALETTE_LIGHT_FILL,
                text = "",
                cornerRadius = 14f
            )
            strokes.add(createConnector(root, node, color = color, wireStyle = "curved"))
            strokes.add(node)
        }

        return strokes
    }

    /**
     * Finds a position for a new box in the target direction that avoids overlapping any existing boxes.
     */
    fun findNonOverlappingPosition(
        initial: Offset,
        w: Float,
        h: Float,
        direction: String,
        existingBounds: List<Rect>,
        spacing: Float = 24f
    ): Offset {
        fun overlaps(pos: Offset): Boolean {
            val candRect = Rect(pos.x - spacing, pos.y - spacing, pos.x + w + spacing, pos.y + h + spacing)
            return existingBounds.any { eb ->
                candRect.left < eb.right && candRect.right > eb.left &&
                    candRect.top < eb.bottom && candRect.bottom > eb.top
            }
        }

        if (!overlaps(initial)) return initial

        val stepDir = when (direction.lowercase()) {
            "left" -> Offset(-(w + 40f), 0f)
            "right" -> Offset(w + 40f, 0f)
            "top" -> Offset(0f, -(h + 40f))
            "bottom" -> Offset(0f, h + 40f)
            else -> Offset(w + 40f, 0f)
        }

        val perpOffsets = when (direction.lowercase()) {
            "left", "right" -> listOf(Offset(0f, 85f), Offset(0f, -85f), Offset(0f, 170f), Offset(0f, -170f), Offset(0f, 255f), Offset(0f, -255f))
            else -> listOf(Offset(170f, 0f), Offset(-170f, 0f), Offset(340f, 0f), Offset(-340f, 0f), Offset(510f, 0f), Offset(-510f, 0f))
        }

        for (p in perpOffsets) {
            val testPos = initial + p
            if (!overlaps(testPos)) return testPos
        }

        for (step in 1..8) {
            val advanced = initial + Offset(stepDir.x * step, stepDir.y * step)
            if (!overlaps(advanced)) return advanced
            for (p in perpOffsets) {
                val testPos = advanced + p
                if (!overlaps(testPos)) return testPos
            }
        }
        return initial
    }

    /**
     * Creates a new connected branch in the given direction (Right, Left, Bottom, Top) without overlapping existing boxes.
     */
    fun createBranchInDirection(
        parent: Stroke,
        direction: String,
        branchIndex: Int,
        existingBounds: List<Rect> = emptyList(),
        wireStyle: String = "orthogonal"
    ): Pair<Stroke, Stroke> {
        val colors = listOf(PALETTE_PURPLE, PALETTE_CYAN, PALETTE_BLUE, PALETTE_PINK, PALETTE_ORANGE, PALETTE_GREEN)
        val color = colors[branchIndex % colors.size]

        val w = 150f
        val h = 60f
        val pb = parent.bounds

        // Alternate offset so consecutive branches in the same direction don't overlap
        val vOffset = if (branchIndex == 0) 0f else if (branchIndex % 2 == 1) ((branchIndex + 1) / 2) * 85f else -((branchIndex) / 2) * 85f
        val hOffset = if (branchIndex == 0) 0f else if (branchIndex % 2 == 1) ((branchIndex + 1) / 2) * 170f else -((branchIndex) / 2) * 170f

        val baseTopLeft = when (direction.lowercase()) {
            "left" -> Offset(pb.left - 130f - w, pb.top + vOffset)
            "bottom" -> Offset(pb.left + (pb.width - w) / 2f + hOffset, pb.bottom + 90f)
            "top" -> Offset(pb.left + (pb.width - w) / 2f + hOffset, pb.top - 90f - h)
            else -> Offset(pb.right + 130f, pb.top + vOffset) // "right" default
        }

        val allBounds = if (existingBounds.isEmpty()) listOf(pb) else (existingBounds + pb)
        val childTopLeft = findNonOverlappingPosition(baseTopLeft, w, h, direction, allBounds, spacing = 24f)

        val child = createNode(
            topLeft = childTopLeft,
            width = w,
            height = h,
            borderColor = color,
            fillColor = PALETTE_LIGHT_FILL,
            text = "",
            cornerRadius = 16f
        )

        val connector = createConnector(parent, child, color = color, wireStyle = wireStyle)
        return child to connector
    }

    /**
     * Calculates the stepped orthogonal Path for Compose Canvas
     */
    fun buildComposeOrthogonalPath(p1: Offset, p2: Offset): ComposePath {
        val path = ComposePath()
        path.moveTo(p1.x, p1.y)
        if (abs(p2.x - p1.x) >= abs(p2.y - p1.y)) {
            val midX = (p1.x + p2.x) / 2f
            path.lineTo(midX, p1.y)
            path.lineTo(midX, p2.y)
            path.lineTo(p2.x, p2.y)
        } else {
            val midY = (p1.y + p2.y) / 2f
            path.lineTo(p1.x, midY)
            path.lineTo(p2.x, midY)
            path.lineTo(p2.x, p2.y)
        }
        return path
    }

    data class CurvedControlPoints(
        val cx1: Float,
        val cy1: Float,
        val cx2: Float,
        val cy2: Float
    )

    fun calculateCurvedControlPoints(p1: Offset, p2: Offset): CurvedControlPoints {
        val dx = p2.x - p1.x
        val dy = p2.y - p1.y
        val isHorizontal = abs(dx) >= abs(dy)

        return if (isHorizontal) {
            val bow = if (abs(dy) < 8f) minOf(26f, abs(dx) * 0.16f) else 0f
            CurvedControlPoints(
                cx1 = p1.x + dx * 0.5f,
                cy1 = p1.y + bow,
                cx2 = p1.x + dx * 0.5f,
                cy2 = p2.y + bow
            )
        } else {
            val bow = if (abs(dx) < 8f) minOf(26f, abs(dy) * 0.16f) else 0f
            CurvedControlPoints(
                cx1 = p1.x + bow,
                cy1 = p1.y + dy * 0.5f,
                cx2 = p2.x + bow,
                cy2 = p1.y + dy * 0.5f
            )
        }
    }

    /**
     * Calculates the smooth cubic Bezier curved Path for Compose Canvas
     */
    fun buildComposeCurvedPath(p1: Offset, p2: Offset): ComposePath {
        val path = ComposePath()
        path.moveTo(p1.x, p1.y)
        val cp = calculateCurvedControlPoints(p1, p2)
        path.cubicTo(cp.cx1, cp.cy1, cp.cx2, cp.cy2, p2.x, p2.y)
        return path
    }

    /**
     * Calculates the stepped orthogonal Path for Android Native Canvas (BoardStageView)
     */
    fun buildNativeOrthogonalPath(p1: Offset, p2: Offset): android.graphics.Path {
        val path = android.graphics.Path()
        path.moveTo(p1.x, p1.y)
        if (abs(p2.x - p1.x) >= abs(p2.y - p1.y)) {
            val midX = (p1.x + p2.x) / 2f
            path.lineTo(midX, p1.y)
            path.lineTo(midX, p2.y)
            path.lineTo(p2.x, p2.y)
        } else {
            val midY = (p1.y + p2.y) / 2f
            path.lineTo(p1.x, midY)
            path.lineTo(p2.x, midY)
            path.lineTo(p2.x, p2.y)
        }
        return path
    }

    /**
     * Calculates the smooth cubic Bezier curved Path for Android Native Canvas (BoardStageView)
     */
    fun buildNativeCurvedPath(p1: Offset, p2: Offset): android.graphics.Path {
        val path = android.graphics.Path()
        path.moveTo(p1.x, p1.y)
        val cp = calculateCurvedControlPoints(p1, p2)
        path.cubicTo(cp.cx1, cp.cy1, cp.cx2, cp.cy2, p2.x, p2.y)
        return path
    }

    fun buildComposeOrthogonalPath(points: List<Offset>): ComposePath {
        if (points.size <= 2) return buildComposeOrthogonalPath(points.first(), points.last())
        val path = ComposePath()
        path.moveTo(points.first().x, points.first().y)
        for (i in 1 until points.size) {
            path.lineTo(points[i].x, points[i].y)
        }
        return path
    }

    fun buildComposeCurvedPath(points: List<Offset>): ComposePath {
        if (points.isEmpty()) return ComposePath()
        if (points.size <= 2) return buildComposeCurvedPath(points.first(), points.last())
        val path = ComposePath()
        path.moveTo(points.first().x, points.first().y)
        if (points.size == 3) {
            path.quadraticBezierTo(points[1].x, points[1].y, points[2].x, points[2].y)
            return path
        }
        val r = 16f
        for (i in 1 until points.size - 1) {
            val prev = points[i - 1]
            val curr = points[i]
            val next = points[i + 1]
            val dPrev = curr - prev
            val dNext = next - curr
            val lenPrev = dPrev.getDistance().coerceAtLeast(1f)
            val lenNext = dNext.getDistance().coerceAtLeast(1f)
            val cornerR = minOf(r, lenPrev / 2f, lenNext / 2f)
            val pBefore = curr - (dPrev / lenPrev) * cornerR
            val pAfter = curr + (dNext / lenNext) * cornerR
            path.lineTo(pBefore.x, pBefore.y)
            path.quadraticBezierTo(curr.x, curr.y, pAfter.x, pAfter.y)
        }
        path.lineTo(points.last().x, points.last().y)
        return path
    }

    fun buildNativeOrthogonalPath(points: List<Offset>): android.graphics.Path {
        if (points.size <= 2) return buildNativeOrthogonalPath(points.first(), points.last())
        val path = android.graphics.Path()
        path.moveTo(points.first().x, points.first().y)
        for (i in 1 until points.size) {
            path.lineTo(points[i].x, points[i].y)
        }
        return path
    }

    fun buildNativeCurvedPath(points: List<Offset>): android.graphics.Path {
        val path = android.graphics.Path()
        if (points.isEmpty()) return path
        if (points.size <= 2) return buildNativeCurvedPath(points.first(), points.last())
        path.moveTo(points.first().x, points.first().y)
        if (points.size == 3) {
            path.quadTo(points[1].x, points[1].y, points[2].x, points[2].y)
            return path
        }
        val r = 16f
        for (i in 1 until points.size - 1) {
            val prev = points[i - 1]
            val curr = points[i]
            val next = points[i + 1]
            val dPrev = curr - prev
            val dNext = next - curr
            val lenPrev = dPrev.getDistance().coerceAtLeast(1f)
            val lenNext = dNext.getDistance().coerceAtLeast(1f)
            val cornerR = minOf(r, lenPrev / 2f, lenNext / 2f)
            val pBefore = curr - (dPrev / lenPrev) * cornerR
            val pAfter = curr + (dNext / lenNext) * cornerR
            path.lineTo(pBefore.x, pBefore.y)
            path.quadTo(curr.x, curr.y, pAfter.x, pAfter.y)
        }
        path.lineTo(points.last().x, points.last().y)
        return path
    }

    /**
     * Auto-arranges a mind map tree connected to [targetNodeId] in either Horizontal or Vertical hierarchy.
     */
    fun layoutTree(
        targetNodeId: String,
        strokes: List<Stroke>,
        isHorizontal: Boolean
    ): List<Stroke> {
        val targetNode = strokes.firstOrNull { it.id == targetNodeId } ?: return strokes
        val nodeMap = strokes.filter { it.strokeType != StrokeType.CONNECTOR }.associateBy { it.id }.toMutableMap()
        val connectors = strokes.filter { it.strokeType == StrokeType.CONNECTOR }

        // Find root: trace back linkToId to linkFromId
        var rootId = targetNodeId
        val visited = mutableSetOf<String>()
        while (rootId !in visited) {
            visited.add(rootId)
            val parentConn = connectors.firstOrNull { it.linkToId == rootId }
            if (parentConn != null && parentConn.linkFromId in nodeMap) {
                rootId = parentConn.linkFromId
            } else {
                break
            }
        }
        val rootNode = nodeMap[rootId] ?: targetNode

        // Build adjacency from connectors
        val childrenMap = mutableMapOf<String, MutableList<String>>()
        connectors.forEach { c ->
            if (c.linkFromId in nodeMap && c.linkToId in nodeMap) {
                childrenMap.getOrPut(c.linkFromId) { mutableListOf() }.add(c.linkToId)
            }
        }

        // Calculate subtree heights and widths
        fun getSubtreeSpan(nodeId: String): Float {
            val children = childrenMap[nodeId] ?: emptyList()
            if (children.isEmpty()) {
                val n = nodeMap[nodeId] ?: return 80f
                return if (isHorizontal) n.bounds.height.coerceAtLeast(60f) else n.bounds.width.coerceAtLeast(140f)
            }
            val gap = if (isHorizontal) 24f else 30f
            return children.sumOf { getSubtreeSpan(it).toDouble() }.toFloat() + (children.size - 1) * gap
        }

        // Layout recursive
        fun layoutNode(nodeId: String, parentOffset: Offset) {
            val children = childrenMap[nodeId] ?: emptyList()
            if (children.isEmpty()) return

            val gap = if (isHorizontal) 24f else 30f
            val totalSpan = children.sumOf { getSubtreeSpan(it).toDouble() }.toFloat() + (children.size - 1) * gap
            var currentSpanOffset = -totalSpan / 2f

            children.forEach { childId ->
                val child = nodeMap[childId] ?: return@forEach
                val childWidth = child.bounds.width.coerceAtLeast(130f)
                val childHeight = child.bounds.height.coerceAtLeast(56f)
                val childSubtreeSpan = getSubtreeSpan(childId)
                val childCenterSpan = currentSpanOffset + childSubtreeSpan / 2f

                val newTopLeft = if (isHorizontal) {
                    val childX = parentOffset.x + (nodeMap[nodeId]?.bounds?.width ?: 160f) + 90f
                    val childY = parentOffset.y + childCenterSpan - childHeight / 2f
                    Offset(childX, childY)
                } else {
                    val childX = parentOffset.x + childCenterSpan - childWidth / 2f
                    val childY = parentOffset.y + (nodeMap[nodeId]?.bounds?.height ?: 64f) + 80f
                    Offset(childX, childY)
                }

                val movedChild = child.copy(
                    points = listOf(newTopLeft, Offset(newTopLeft.x + childWidth, newTopLeft.y + childHeight))
                )
                nodeMap[childId] = movedChild

                val childAnchor = if (isHorizontal) {
                    Offset(newTopLeft.x, newTopLeft.y + childHeight / 2f)
                } else {
                    Offset(newTopLeft.x + childWidth / 2f, newTopLeft.y)
                }
                layoutNode(childId, childAnchor)

                currentSpanOffset += childSubtreeSpan + gap
            }
        }

        val rootAnchor = if (isHorizontal) {
            Offset(rootNode.bounds.left, rootNode.bounds.center.y)
        } else {
            Offset(rootNode.bounds.center.x, rootNode.bounds.top)
        }
        layoutNode(rootId, rootAnchor)

        val obstacles = nodeMap.values.map { it.bounds }
        // Update all connector anchors with collision-free avoidance
        val updatedStrokes = strokes.map { stroke ->
            if (stroke.strokeType == StrokeType.CONNECTOR) {
                val from = nodeMap[stroke.linkFromId]
                val to = nodeMap[stroke.linkToId]
                if (from != null && to != null) {
                    val obs = obstacles.filter { it != from.bounds && it != to.bounds }
                    val newPoints = calculateCollisionFreeRoute(from.bounds, to.bounds, obs, stroke.stickerKind)
                    stroke.copy(points = newPoints)
                } else stroke
            } else {
                nodeMap[stroke.id] ?: stroke
            }
        }
        return updatedStrokes
    }

    /**
     * Calculates a non-overlapping center position for a newly created mind map template.
     * Prevents successive mind map templates from colliding with existing ones.
     */
    fun calculateNonOverlappingCenter(
        existingStrokes: List<Stroke>,
        requestedCenter: Offset,
        halfWidth: Float = 360f,
        halfHeight: Float = 220f,
        margin: Float = 60f,
        boundary: Rect? = null
    ): Offset {
        val existingBounds = existingStrokes.filter {
            it.stickerKind.startsWith("mindmap:") || it.stickerKind.startsWith("flow:") || it.strokeType == StrokeType.CONNECTOR
        }.map { it.bounds }

        fun isWithinBoundary(c: Offset): Boolean {
            if (boundary == null) return true
            return (c.x - halfWidth >= boundary.left &&
                    c.x + halfWidth <= boundary.right &&
                    c.y - halfHeight >= boundary.top &&
                    c.y + halfHeight <= boundary.bottom)
        }

        fun clampToBoundary(c: Offset): Offset {
            if (boundary == null) return c
            val minX = boundary.left + halfWidth
            val maxX = boundary.right - halfWidth
            val minY = boundary.top + halfHeight
            val maxY = boundary.bottom - halfHeight
            val cx = if (minX < maxX) c.x.coerceIn(minX, maxX) else (boundary.left + boundary.right) / 2f
            val cy = if (minY < maxY) c.y.coerceIn(minY, maxY) else (boundary.top + boundary.bottom) / 2f
            return Offset(cx, cy)
        }

        if (existingBounds.isEmpty()) return clampToBoundary(requestedCenter)

        fun collides(c: Offset): Boolean {
            val cand = Rect(
                c.x - halfWidth - margin,
                c.y - halfHeight - margin,
                c.x + halfWidth + margin,
                c.y + halfHeight + margin
            )
            return existingBounds.any { it.overlaps(cand) }
        }

        val clampedReq = clampToBoundary(requestedCenter)
        if (!collides(clampedReq) && isWithinBoundary(clampedReq)) return clampedReq

        // Try candidate positions strictly within screen/page boundary:
        val maxRight = existingBounds.maxOf { it.right }
        val minLeft = existingBounds.minOf { it.left }
        val maxBottom = existingBounds.maxOf { it.bottom }
        val minTop = existingBounds.minOf { it.top }

        val candidates = listOf(
            Offset(maxRight + margin + halfWidth, clampedReq.y), // Right
            Offset(clampedReq.x, maxBottom + margin + halfHeight), // Below
            Offset(minLeft - margin - halfWidth, clampedReq.y), // Left
            Offset(clampedReq.x, minTop - margin - halfHeight)  // Above
        )

        for (cand in candidates) {
            val clamped = clampToBoundary(cand)
            if (!collides(clamped) && isWithinBoundary(clamped)) {
                return clamped
            }
        }

        // Fallback: Return clamped to boundary to ensure it never goes off-screen
        return clampedReq
    }

    const val MIN_BOX_GAP = 16f

    fun rectsOverlapWithGap(r1: Rect, r2: Rect, gap: Float = MIN_BOX_GAP): Boolean {
        return r1.left < r2.right + gap &&
                r1.right + gap > r2.left &&
                r1.top < r2.bottom + gap &&
                r1.bottom + gap > r2.top
    }

    /**
     * Clamps a proposed movement delta for movingBoxes so they NEVER overlap other unselected mind map boxes,
     * and NEVER move outside the given screen/page boundary.
     */
    fun clampMovementDelta(
        movingBounds: List<Rect>,
        otherBounds: List<Rect>,
        delta: Offset,
        boundary: Rect? = null,
        gap: Float = MIN_BOX_GAP
    ): Offset {
        if (movingBounds.isEmpty() || delta == Offset.Zero) return delta
        var dx = delta.x
        var dy = delta.y

        // 1. Boundary clamping (keep all moving boxes strictly within screen/page boundary if specified)
        if (boundary != null) {
            for (m in movingBounds) {
                if (dx > 0f) {
                    val maxRight = boundary.right - m.right
                    dx = minOf(dx, maxRight.coerceAtLeast(0f))
                } else if (dx < 0f) {
                    val maxLeft = boundary.left - m.left
                    dx = maxOf(dx, maxLeft.coerceAtMost(0f))
                }
                if (dy > 0f) {
                    val maxBottom = boundary.bottom - m.bottom
                    dy = minOf(dy, maxBottom.coerceAtLeast(0f))
                } else if (dy < 0f) {
                    val maxTop = boundary.top - m.top
                    dy = maxOf(dy, maxTop.coerceAtMost(0f))
                }
            }
        }

        // 2. Collision clamping against all other unselected boxes (X-axis)
        if (dx != 0f) {
            for (m in movingBounds) {
                for (o in otherBounds) {
                    val yOverlap = (m.top < o.bottom && m.bottom > o.top)
                    if (yOverlap) {
                        if (dx > 0f && m.right <= o.left) {
                            val maxAllowed = (o.left - gap - m.right).coerceAtLeast(0f)
                            dx = minOf(dx, maxAllowed)
                        } else if (dx < 0f && m.left >= o.right) {
                            val maxAllowed = (o.right + gap - m.left).coerceAtMost(0f)
                            dx = maxOf(dx, maxAllowed)
                        }
                    }
                }
            }
        }

        // 3. Collision clamping against all other unselected boxes (Y-axis with new X position)
        if (dy != 0f) {
            for (m in movingBounds) {
                val mLeft = m.left + dx
                val mRight = m.right + dx
                for (o in otherBounds) {
                    val xOverlap = (mLeft < o.right && mRight > o.left)
                    if (xOverlap) {
                        if (dy > 0f && m.bottom <= o.top) {
                            val maxAllowed = (o.top - gap - m.bottom).coerceAtLeast(0f)
                            dy = minOf(dy, maxAllowed)
                        } else if (dy < 0f && m.top >= o.bottom) {
                            val maxAllowed = (o.bottom + gap - m.top).coerceAtMost(0f)
                            dy = maxOf(dy, maxAllowed)
                        }
                    }
                }
            }
        }

        // 4. Strict verification: Ensure proposed delta causes ZERO actual overlap and stays in boundary (if provided)
        for (m in movingBounds) {
            val moved = Rect(m.left + dx, m.top + dy, m.right + dx, m.bottom + dy)
            if (boundary != null) {
                if (moved.left < boundary.left || moved.right > boundary.right) dx = 0f
                if (moved.top < boundary.top || moved.bottom > boundary.bottom) dy = 0f
            }

            for (o in otherBounds) {
                if (moved.overlaps(o)) {
                    val movedX = Rect(m.left + dx, m.top, m.right + dx, m.bottom)
                    val movedY = Rect(m.left, m.top + dy, m.right, m.bottom + dy)
                    if (!otherBounds.any { movedX.overlaps(it) }) {
                        dy = 0f
                    } else if (!otherBounds.any { movedY.overlaps(it) }) {
                        dx = 0f
                    } else {
                        return Offset.Zero
                    }
                }
            }
        }

        return Offset(dx, dy)
    }

    /**
     * Clamps a proposed resized box so it does not overlap any other mind map box and does not exceed screen bounds.
     * If the resize would cause an overlap with another box, its size will not increase on that axis.
     */
    fun clampResizedBox(
        current: Rect,
        proposed: Rect,
        otherBounds: List<Rect>,
        boundary: Rect,
        gap: Float = MIN_BOX_GAP
    ): Rect {
        var left = maxOf(boundary.left, proposed.left)
        var top = maxOf(boundary.top, proposed.top)
        var right = minOf(boundary.right, proposed.right)
        var bottom = minOf(boundary.bottom, proposed.bottom)

        // Check against other boxes on each expanded side
        for (o in otherBounds) {
            val yOverlap = (top < o.bottom + gap && bottom + gap > o.top)
            val xOverlap = (left < o.right + gap && right + gap > o.left)

            // Right edge expanded
            if (right > current.right && yOverlap) {
                if (current.right <= o.left) {
                    val maxAllowed = o.left - gap
                    if (maxAllowed < current.right) {
                        right = current.right // cannot increase
                    } else {
                        right = minOf(right, maxAllowed)
                    }
                } else if (rectsOverlapWithGap(Rect(left, top, right, bottom), o, gap)) {
                    right = current.right
                }
            }
            // Left edge expanded
            if (left < current.left && yOverlap) {
                if (current.left >= o.right) {
                    val minAllowed = o.right + gap
                    if (minAllowed > current.left) {
                        left = current.left // cannot increase
                    } else {
                        left = maxOf(left, minAllowed)
                    }
                } else if (rectsOverlapWithGap(Rect(left, top, right, bottom), o, gap)) {
                    left = current.left
                }
            }
            // Bottom edge expanded
            if (bottom > current.bottom && xOverlap) {
                if (current.bottom <= o.top) {
                    val maxAllowed = o.top - gap
                    if (maxAllowed < current.bottom) {
                        bottom = current.bottom // cannot increase
                    } else {
                        bottom = minOf(bottom, maxAllowed)
                    }
                } else if (rectsOverlapWithGap(Rect(left, top, right, bottom), o, gap)) {
                    bottom = current.bottom
                }
            }
            // Top edge expanded
            if (top < current.top && xOverlap) {
                if (current.top >= o.bottom) {
                    val minAllowed = o.bottom + gap
                    if (minAllowed > current.top) {
                        top = current.top // cannot increase
                    } else {
                        top = maxOf(top, minAllowed)
                    }
                } else if (rectsOverlapWithGap(Rect(left, top, right, bottom), o, gap)) {
                    top = current.top
                }
            }
        }

        val result = Rect(left, top, maxOf(left + 40f, right), maxOf(top + 30f, bottom))
        // If the resulting rect still collides with ANY other box, refuse to increase size
        if (otherBounds.any { rectsOverlapWithGap(result, it, gap) }) {
            return current
        }
        return result
    }

    /**
     * Clamps proposed group scale factors (scaleX, scaleY) so that NONE of the scaled nodes
     * in the selected mind map overlap any other mind map's boxes (obstacles), and none exceed screen boundary.
     * Uses binary search between 1.0f (no scale change) and candidate scale to find the maximum
     * safe non-overlapping scale factor.
     */
    fun clampGroupScale(
        nodeBounds: List<Rect>,
        anchor: Offset,
        desiredScaleX: Float,
        desiredScaleY: Float,
        obstacles: List<Rect>,
        boundary: Rect,
        gap: Float = MIN_BOX_GAP
    ): Pair<Float, Float> {
        if (nodeBounds.isEmpty()) return desiredScaleX to desiredScaleY

        fun isValidScale(sx: Float, sy: Float): Boolean {
            for (node in nodeBounds) {
                val newLeft = anchor.x + (node.left - anchor.x) * sx
                val newRight = anchor.x + (node.right - anchor.x) * sx
                val newTop = anchor.y + (node.top - anchor.y) * sy
                val newBottom = anchor.y + (node.bottom - anchor.y) * sy

                val scaledRect = Rect(
                    minOf(newLeft, newRight),
                    minOf(newTop, newBottom),
                    maxOf(newLeft, newRight),
                    maxOf(newTop, newBottom)
                )

                if (scaledRect.left < boundary.left || scaledRect.right > boundary.right ||
                    scaledRect.top < boundary.top || scaledRect.bottom > boundary.bottom
                ) {
                    return false
                }

                for (obs in obstacles) {
                    if (rectsOverlapWithGap(scaledRect, obs, gap)) {
                        return false
                    }
                }
            }
            return true
        }

        var safeScaleX = desiredScaleX
        if (desiredScaleX > 1.0f) {
            if (!isValidScale(desiredScaleX, 1.0f)) {
                var low = 1.0f
                var high = desiredScaleX
                for (i in 0 until 12) {
                    val mid = (low + high) / 2f
                    if (isValidScale(mid, 1.0f)) {
                        low = mid
                    } else {
                        high = mid
                    }
                }
                safeScaleX = low
            }
        }

        var safeScaleY = desiredScaleY
        if (desiredScaleY > 1.0f) {
            if (!isValidScale(safeScaleX, desiredScaleY)) {
                var low = 1.0f
                var high = desiredScaleY
                for (i in 0 until 12) {
                    val mid = (low + high) / 2f
                    if (isValidScale(safeScaleX, mid)) {
                        low = mid
                    } else {
                        high = mid
                    }
                }
                safeScaleY = low
            }
        }

        if (!isValidScale(safeScaleX, safeScaleY)) {
            var low = 0.0f
            var high = 1.0f
            for (i in 0 until 12) {
                val mid = (low + high) / 2f
                val testX = 1.0f + (safeScaleX - 1.0f) * mid
                val testY = 1.0f + (safeScaleY - 1.0f) * mid
                if (isValidScale(testX, testY)) {
                    low = mid
                } else {
                    high = mid
                }
            }
            safeScaleX = 1.0f + (safeScaleX - 1.0f) * low
            safeScaleY = 1.0f + (safeScaleY - 1.0f) * low
        }

        return safeScaleX to safeScaleY
    }
}
