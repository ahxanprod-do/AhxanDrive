package com.example.engine

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Packed GL vertex buffer holding triangles with position(3), normal(3), color(4) = 10 floats per vertex.
 */
class GlMesh(val buffer: FloatBuffer, val vertexCount: Int)

class MeshBuilder {
    private val data = FloatArray(16384)
    private var size = 0

    private fun ensureCapacity(extra: Int) {
        if (size + extra > data.size) {
            var newSize = data.size * 2
            while (newSize < size + extra) newSize *= 2
            val bigger = FloatArray(newSize)
            System.arraycopy(data, 0, bigger, 0, size)
            // Cannot swap val array directly, handled by wrapper
        }
    }

    private var dynData = ArrayList<Float>(1024)

    fun reset() {
        dynData.clear()
    }

    private fun pushVert(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float, a: Float
    ) {
        dynData.add(x); dynData.add(y); dynData.add(z)
        dynData.add(nx); dynData.add(ny); dynData.add(nz)
        dynData.add(r); dynData.add(g); dynData.add(b); dynData.add(a)
    }

    fun addTri(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        nx: Float, ny: Float, nz: Float,
        color: Int, alpha: Float = 1f
    ) {
        val r = ((color ushr 16) and 0xFF) / 255f
        val g = ((color ushr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f
        pushVert(x1, y1, z1, nx, ny, nz, r, g, b, alpha)
        pushVert(x2, y2, z2, nx, ny, nz, r, g, b, alpha)
        pushVert(x3, y3, z3, nx, ny, nz, r, g, b, alpha)
    }

    fun addQuad(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        nx: Float, ny: Float, nz: Float,
        color: Int, alpha: Float = 1f
    ) {
        addTri(x1, y1, z1, x2, y2, z2, x3, y3, z3, nx, ny, nz, color, alpha)
        addTri(x1, y1, z1, x3, y3, z3, x4, y4, z4, nx, ny, nz, color, alpha)
    }

    fun addBox(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, color: Int, alpha: Float = 1f) {
        val hx = sx * 0.5f
        val hy = sy * 0.5f
        val hz = sz * 0.5f
        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz
        // Front (+Z)
        addQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0f, 0f, 1f, color, alpha)
        // Back (-Z)
        addQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0f, 0f, -1f, color, alpha)
        // Right (+X)
        addQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1f, 0f, 0f, color, alpha)
        // Left (-X)
        addQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1f, 0f, 0f, color, alpha)
        // Top (+Y)
        addQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0f, 1f, 0f, color, alpha)
        // Bottom (-Y)
        addQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0f, -1f, 0f, color, alpha)
    }

    /** Wheel/cylinder oriented along the X-axis (axle). */
    fun addCylinderX(cx: Float, cy: Float, cz: Float, radius: Float, width: Float, segments: Int, color: Int) {
        val hw = width * 0.5f
        val step = (2.0 * PI) / segments
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val y0 = cy + (cos(a0) * radius).toFloat()
            val z0 = cz + (sin(a0) * radius).toFloat()
            val y1 = cy + (cos(a1) * radius).toFloat()
            val z1 = cz + (sin(a1) * radius).toFloat()
            val ny = ((cos(a0) + cos(a1)) * 0.5).toFloat()
            val nz = ((sin(a0) + sin(a1)) * 0.5).toFloat()
            // Side tread
            addQuad(cx - hw, y0, z0, cx + hw, y0, z0, cx + hw, y1, z1, cx - hw, y1, z1, 0f, ny, nz, color)
            // Outer caps
            addTri(cx + hw, cy, cz, cx + hw, y0, z0, cx + hw, y1, z1, 1f, 0f, 0f, color)
            addTri(cx - hw, cy, cz, cx - hw, y1, z1, cx - hw, y0, z0, -1f, 0f, 0f, color)
        }
    }

    /** Vertical cylinder / pole / tree trunk. */
    fun addCylinderY(cx: Float, baseY: Float, cz: Float, radius: Float, height: Float, segments: Int, color: Int) {
        val topY = baseY + height
        val step = (2.0 * PI) / segments
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val x0 = cx + (cos(a0) * radius).toFloat()
            val z0 = cz + (sin(a0) * radius).toFloat()
            val x1 = cx + (cos(a1) * radius).toFloat()
            val z1 = cz + (sin(a1) * radius).toFloat()
            val nx = ((cos(a0) + cos(a1)) * 0.5).toFloat()
            val nz = ((sin(a0) + sin(a1)) * 0.5).toFloat()
            addQuad(x0, baseY, z0, x1, baseY, z1, x1, topY, z1, x0, topY, z0, nx, 0f, nz, color)
            addTri(cx, topY, cz, x0, topY, z0, x1, topY, z1, 0f, 1f, 0f, color)
        }
    }

    /** Horizontal disc on XZ plane (showroom turntable / hubcap / ring base). */
    fun addDiscY(cx: Float, y: Float, cz: Float, radius: Float, segments: Int, color: Int, alpha: Float = 1f) {
        val step = (2.0 * PI) / segments
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            addTri(
                cx, y, cz,
                cx + (cos(a0) * radius).toFloat(), y, cz + (sin(a0) * radius).toFloat(),
                cx + (cos(a1) * radius).toFloat(), y, cz + (sin(a1) * radius).toFloat(),
                0f, 1f, 0f, color, alpha
            )
        }
    }

    /** Horizontal hollow ring on XZ plane (checkpoints, studio light ring). */
    fun addRingY(cx: Float, y: Float, cz: Float, innerR: Float, outerR: Float, segments: Int, color: Int, alpha: Float = 1f) {
        val step = (2.0 * PI) / segments
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0).toFloat(); val s0 = sin(a0).toFloat()
            val c1 = cos(a1).toFloat(); val s1 = sin(a1).toFloat()
            addQuad(
                cx + c0 * innerR, y, cz + s0 * innerR,
                cx + c0 * outerR, y, cz + s0 * outerR,
                cx + c1 * outerR, y, cz + s1 * outerR,
                cx + c1 * innerR, y, cz + s1 * innerR,
                0f, 1f, 0f, color, alpha
            )
        }
    }

    /** Steering wheel rim ring in XY plane (faces driver along Z). */
    fun addTorusZ(cx: Float, cy: Float, cz: Float, majorR: Float, tubeR: Float, segments: Int, color: Int, flatBottom: Boolean = false) {
        val step = (2.0 * PI) / segments
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0).toFloat(); var s0 = sin(a0).toFloat()
            val c1 = cos(a1).toFloat(); var s1 = sin(a1).toFloat()
            if (flatBottom) {
                if (s0 < -0.78f) s0 = -0.78f
                if (s1 < -0.78f) s1 = -0.78f
            }
            val x0i = cx + c0 * (majorR - tubeR); val y0i = cy + s0 * (majorR - tubeR)
            val x0o = cx + c0 * (majorR + tubeR); val y0o = cy + s0 * (majorR + tubeR)
            val x1o = cx + c1 * (majorR + tubeR); val y1o = cy + s1 * (majorR + tubeR)
            val x1i = cx + c1 * (majorR - tubeR); val y1i = cy + s1 * (majorR - tubeR)
            // Front & back faces of rim
            addQuad(x0i, y0i, cz + tubeR, x0o, y0o, cz + tubeR, x1o, y1o, cz + tubeR, x1i, y1i, cz + tubeR, 0f, 0f, 1f, color)
            addQuad(x0o, y0o, cz - tubeR, x0i, y0i, cz - tubeR, x1i, y1i, cz - tubeR, x1o, y1o, cz - tubeR, 0f, 0f, -1f, color)
            // Outer & inner rim edges
            addQuad(x0o, y0o, cz - tubeR, x0o, y0o, cz + tubeR, x1o, y1o, cz + tubeR, x1o, y1o, cz - tubeR, c0, s0, 0f, color)
            addQuad(x0i, y0i, cz + tubeR, x0i, y0i, cz - tubeR, x1i, y1i, cz - tubeR, x1i, y1i, cz + tubeR, -c0, -s0, 0f, color)
        }
    }

    fun build(): GlMesh {
        val arr = FloatArray(dynData.size)
        for (i in dynData.indices) arr[i] = dynData[i]
        val bb = ByteBuffer.allocateDirect(arr.size * 4).order(ByteOrder.nativeOrder())
        val fb = bb.asFloatBuffer()
        fb.put(arr)
        fb.position(0)
        return GlMesh(fb, arr.size / 10)
    }
}
