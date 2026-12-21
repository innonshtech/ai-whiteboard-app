package com.avitrisphare.whiteboard.data.remote

import com.google.gson.JsonObject
import com.google.gson.JsonParser

// ── Formula Solver: POST /api/v1/formula-solver/solve ──────────────────────
// Backed by avitrisphare.webapi's hybrid solver: deterministic math/chemistry engines where
// one exists, a direct Gemini solve (with full worked steps) otherwise — so nothing is refused
// for being an unfamiliar problem shape. See FormulaSolverApi.kt for the request side.

enum class FormulaSolverStatus { SOLVED, NEEDS_CLARIFICATION, UNSUPPORTED }

enum class FormulaSolverDomain { MATH, CHEMISTRY, UNKNOWN }

data class FormulaSolutionStep(
    val order: Int,
    val expression: String?,
    val explanation: String
)

data class FormulaGraphPoint(val x: Float, val y: Float?)

data class FormulaGraphSeries(
    val id: String,
    val label: String,
    val expression: String,
    val variable: String,
    val domainMin: Float,
    val domainMax: Float,
    val rangeMin: Float,
    val rangeMax: Float,
    val points: List<FormulaGraphPoint>
)

data class FormulaGraphData(
    val isGraphable: Boolean,
    val series: List<FormulaGraphSeries>
)

data class FormulaMathResult(
    val problemType: String,
    /** "ENGINE" (exact, deterministic) or "LLM" (no engine fit this problem shape). */
    val solvedBy: String,
    val finalAnswer: String,
    val formulas: List<String>,
    val graph: FormulaGraphData?,
    val notes: String?
)

data class FormulaChemistryComposition(
    val symbol: String,
    val name: String,
    val count: Float,
    val massPercent: Float
)

data class FormulaChemistryResult(
    val problemType: String,
    val finalAnswer: String,
    val balancedEquation: String?,
    val molarMass: Float?,
    val composition: List<FormulaChemistryComposition>,
    val notes: String?
)

data class FormulaSolveResult(
    val status: FormulaSolverStatus,
    val message: String?,
    val domain: FormulaSolverDomain,
    val recognizedInput: String,
    val recognitionConfidence: Float,
    val math: FormulaMathResult?,
    val chemistry: FormulaChemistryResult?,
    val steps: List<FormulaSolutionStep>,
    val generationId: String?
)

fun parseFormulaSolveResult(json: String): ApiCall<FormulaSolveResult> {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        val statusName = root.fsStr("status") ?: return ApiCall.Err("The server did not return a status")
        val status = try {
            FormulaSolverStatus.valueOf(statusName)
        } catch (_: IllegalArgumentException) {
            return ApiCall.Err("Unknown solver status from the server: $statusName")
        }
        val domain = try {
            FormulaSolverDomain.valueOf(root.fsStr("domain") ?: "UNKNOWN")
        } catch (_: IllegalArgumentException) {
            FormulaSolverDomain.UNKNOWN
        }

        val steps = root.getAsJsonArray("steps")?.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val s = el.asJsonObject
            FormulaSolutionStep(
                order = s.fsInt("order") ?: 0,
                expression = s.fsStr("expression"),
                explanation = s.fsStr("explanation") ?: return@mapNotNull null
            )
        }.orEmpty()

        val math = root.fsObj("math")?.let { m ->
            FormulaMathResult(
                problemType = m.fsStr("problemType").orEmpty(),
                solvedBy = m.fsStr("solvedBy") ?: "ENGINE",
                finalAnswer = m.fsStr("finalAnswer").orEmpty(),
                formulas = m.getAsJsonArray("formulas")
                    ?.mapNotNull { it.takeIf { v -> v.isJsonPrimitive }?.asString }
                    .orEmpty(),
                graph = m.fsObj("graph")?.let { g -> parseGraphData(g) },
                notes = m.fsStr("notes")
            )
        }

        val chemistry = root.fsObj("chemistry")?.let { c ->
            FormulaChemistryResult(
                problemType = c.fsStr("problemType").orEmpty(),
                finalAnswer = c.fsStr("finalAnswer").orEmpty(),
                balancedEquation = c.fsStr("balancedEquation"),
                molarMass = c.fsFloat("molarMass"),
                composition = c.getAsJsonArray("composition")?.mapNotNull { el ->
                    if (!el.isJsonObject) return@mapNotNull null
                    val e = el.asJsonObject
                    FormulaChemistryComposition(
                        symbol = e.fsStr("symbol") ?: return@mapNotNull null,
                        name = e.fsStr("name").orEmpty(),
                        count = e.fsFloat("count") ?: 0f,
                        massPercent = e.fsFloat("massPercent") ?: 0f
                    )
                }.orEmpty(),
                notes = c.fsStr("notes")
            )
        }

        ApiCall.Ok(
            FormulaSolveResult(
                status = status,
                message = root.fsStr("message"),
                domain = domain,
                recognizedInput = root.fsStr("recognizedInput").orEmpty(),
                recognitionConfidence = root.fsFloat("recognitionConfidence") ?: 0f,
                math = math,
                chemistry = chemistry,
                steps = steps,
                generationId = root.fsStr("generationId")
            )
        )
    } catch (_: Exception) {
        ApiCall.Err("Malformed formula solver response")
    }
}

private fun parseGraphPoints(seriesObj: JsonObject): List<FormulaGraphPoint> {
    return seriesObj.getAsJsonArray("points")?.mapNotNull { pointEl ->
        if (!pointEl.isJsonObject) return@mapNotNull null
        val p = pointEl.asJsonObject
        val x = p.fsFloat("x") ?: return@mapNotNull null
        FormulaGraphPoint(x = x, y = p.fsFloat("y"))
    }.orEmpty()
}

private fun parseGraphData(g: JsonObject): FormulaGraphData {
    val series = g.getAsJsonArray("series")?.mapNotNull { el ->
        if (!el.isJsonObject) return@mapNotNull null
        val s = el.asJsonObject
        val domainObj = s.fsObj("domain")
        val rangeObj = s.fsObj("range")
        val points = parseGraphPoints(s)
        FormulaGraphSeries(
            id = s.fsStr("id") ?: return@mapNotNull null,
            label = s.fsStr("label").orEmpty(),
            expression = s.fsStr("expression").orEmpty(),
            variable = s.fsStr("variable") ?: "x",
            domainMin = domainObj?.fsFloat("min") ?: -10f,
            domainMax = domainObj?.fsFloat("max") ?: 10f,
            rangeMin = rangeObj?.fsFloat("min") ?: -10f,
            rangeMax = rangeObj?.fsFloat("max") ?: 10f,
            points = points
        )
    }.orEmpty()
    return FormulaGraphData(
        isGraphable = g.get("isGraphable")?.takeIf { it.isJsonPrimitive }?.asBoolean ?: series.isNotEmpty(),
        series = series
    )
}

// ── Internal helpers (mirrors AiCanvasModels.kt's file-local JsonObject helpers) ───

private fun JsonObject.fsStr(name: String): String? {
    val value = get(name) ?: return null
    if (value.isJsonNull || !value.isJsonPrimitive) return null
    return value.asString
}

private fun JsonObject.fsInt(name: String): Int? {
    val value = get(name) ?: return null
    if (value.isJsonNull || !value.isJsonPrimitive) return null
    return try {
        value.asInt
    } catch (_: Exception) {
        null
    }
}

private fun JsonObject.fsFloat(name: String): Float? {
    val value = get(name) ?: return null
    if (value.isJsonNull || !value.isJsonPrimitive) return null
    return try {
        value.asFloat
    } catch (_: Exception) {
        null
    }
}

private fun JsonObject.fsObj(name: String): JsonObject? {
    val value = get(name) ?: return null
    if (value.isJsonNull || !value.isJsonObject) return null
    return value.asJsonObject
}
