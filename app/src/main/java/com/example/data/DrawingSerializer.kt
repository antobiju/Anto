package com.example.data

import android.graphics.PointF
import org.json.JSONArray
import org.json.JSONObject

data class DrawingStroke(
    val points: List<PointF>,
    val colorHex: String,
    val brushWidth: Float
)

object DrawingSerializer {
    private val strokeCache = java.util.Collections.synchronizedMap(
        object : java.util.LinkedHashMap<String, List<DrawingStroke>>(128, 0.75f, true) {
            override fun removeEldestEntry(eldest: Map.Entry<String, List<DrawingStroke>>?): Boolean {
                return size > 256
            }
        }
    )

    fun serializeStrokes(strokes: List<DrawingStroke>): String {
        try {
            val jsonArray = JSONArray()
            for (stroke in strokes) {
                val strokeObj = JSONObject()
                strokeObj.put("color", stroke.colorHex)
                strokeObj.put("width", stroke.brushWidth.toDouble())
                
                val pointsArray = JSONArray()
                for (point in stroke.points) {
                    val pObj = JSONObject()
                    pObj.put("x", point.x.toDouble())
                    pObj.put("y", point.y.toDouble())
                    pointsArray.put(pObj)
                }
                strokeObj.put("points", pointsArray)
                jsonArray.put(strokeObj)
            }
            return jsonArray.toString()
        } catch (e: Exception) {
            return ""
        }
    }

    fun deserializeStrokes(jsonStr: String): List<DrawingStroke> {
        if (jsonStr.isEmpty()) return emptyList()
        val cached = strokeCache[jsonStr]
        if (cached != null) return cached
        
        val strokes = mutableListOf<DrawingStroke>()
        try {
            val jsonArray = JSONArray(jsonStr)
            for (i in 0 until jsonArray.length()) {
                val strokeObj = jsonArray.getJSONObject(i)
                val colorHex = strokeObj.getString("color")
                val width = strokeObj.getDouble("width").toFloat()
                
                val pointsArray = strokeObj.getJSONArray("points")
                val points = mutableListOf<PointF>()
                for (j in 0 until pointsArray.length()) {
                    val pObj = pointsArray.getJSONObject(j)
                    val x = pObj.getDouble("x").toFloat()
                    val y = pObj.getDouble("y").toFloat()
                    points.add(PointF(x, y))
                }
                strokes.add(DrawingStroke(points, colorHex, width))
            }
            strokeCache[jsonStr] = strokes
        } catch (e: Exception) {
            // Return what we extracted so far or empty
        }
        return strokes
    }
}
