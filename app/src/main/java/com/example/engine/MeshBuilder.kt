package com.example.engine

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Packed GL vertex buffer holding triangles with position(3), normal(3), color(4) = 10 floats per vertex.
 */
class GlMesh(val buffer: FloatBuffer, val vertexCount: Int)

class MeshBuilder {
    private var dynData = ArrayList<Float>(4096)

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

    fun addTriColor(
        x1: Float, y1: Float, z1: Float, c1: Int,
        x2: Float, y2: Float, z2: Float, c2: Int,
        x3: Float, y3: Float, z3: Float, c3: Int,
        nx: Float, ny: Float, nz: Float,
        alpha: Float = 1f
    ) {
        pushVert(x1, y1, z1, nx, ny, nz, ((c1 ushr 16) and 0xFF) / 255f, ((c1 ushr 8) and 0xFF) / 255f, (c1 and 0xFF) / 255f, alpha)
        pushVert(x2, y2, z2, nx, ny, nz, ((c2 ushr 16) and 0xFF) / 255f, ((c2 ushr 8) and 0xFF) / 255f, (c2 and 0xFF) / 255f, alpha)
        pushVert(x3, y3, z3, nx, ny, nz, ((c3 ushr 16) and 0xFF) / 255f, ((c3 ushr 8) and 0xFF) / 255f, (c3 and 0xFF) / 255f, alpha)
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

    /** Quad with auto-computed flat normal from cross product. */
    fun addQuadAutoNormal(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        color: Int, alpha: Float = 1f
    ) {
        val ux = x2 - x1; val uy = y2 - y1; val uz = z2 - z1
        val vx = x3 - x1; val vy = y3 - y1; val vz = z3 - z1
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val l = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= l; ny /= l; nz /= l
        addQuad(x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4, nx, ny, nz, color, alpha)
    }

    fun addBox(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, color: Int, alpha: Float = 1f) {
        val hx = sx * 0.5f
        val hy = sy * 0.5f
        val hz = sz * 0.5f
        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz
        addQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0f, 0f, 1f, color, alpha)
        addQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0f, 0f, -1f, color, alpha)
        addQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1f, 0f, 0f, color, alpha)
        addQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1f, 0f, 0f, color, alpha)
        addQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0f, 1f, 0f, color, alpha)
        addQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0f, -1f, 0f, color, alpha)
    }

    /**
     * Sculpted tapered automotive prism (trapezoid in both X and Z).
     * Allows sloped windshields, tapered hoods, fastback rooflines, and flared lower sills!
     */
    fun addFrustumBox(
        cx: Float, yBottom: Float, cz: Float,
        height: Float,
        botW: Float, botZFront: Float, botZBack: Float,
        topW: Float, topZFront: Float, topZBack: Float,
        color: Int, alpha: Float = 1f,
        topColor: Int = color
    ) {
        val y0 = yBottom
        val y1 = yBottom + height
        val bx0 = cx - botW * 0.5f; val bx1 = cx + botW * 0.5f
        val tx0 = cx - topW * 0.5f; val tx1 = cx + topW * 0.5f
        val bz0 = cz + botZBack; val bz1 = cz + botZFront
        val tz0 = cz + topZBack; val tz1 = cz + topZFront

        // Front (+Z) sloped
        addQuadAutoNormal(bx0, y0, bz1, bx1, y0, bz1, tx1, y1, tz1, tx0, y1, tz1, color, alpha)
        // Rear (-Z) sloped
        addQuadAutoNormal(bx1, y0, bz0, bx0, y0, bz0, tx0, y1, tz0, tx1, y1, tz0, color, alpha)
        // Right (+X) tapered
        addQuadAutoNormal(bx1, y0, bz1, bx1, y0, bz0, tx1, y1, tz0, tx1, y1, tz1, color, alpha)
        // Left (-X) tapered
        addQuadAutoNormal(bx0, y0, bz0, bx0, y0, bz1, tx0, y1, tz1, tx0, y1, tz0, color, alpha)
        // Top (+Y)
        addQuad(tx0, y1, tz1, tx1, y1, tz1, tx1, y1, tz0, tx0, y1, tz0, 0f, 1f, 0f, topColor, alpha)
        // Bottom (-Y)
        addQuad(bx0, y0, bz0, bx1, y0, bz0, bx1, y0, bz1, bx0, y0, bz1, 0f, -1f, 0f, color, alpha)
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
            addQuad(cx - hw, y0, z0, cx + hw, y0, z0, cx + hw, y1, z1, cx - hw, y1, z1, 0f, ny, nz, color)
            addTri(cx + hw, cy, cz, cx + hw, y0, z0, cx + hw, y1, z1, 1f, 0f, 0f, color)
            addTri(cx - hw, cy, cz, cx - hw, y1, z1, cx - hw, y0, z0, -1f, 0f, 0f, color)
        }
    }

    /** Hollow radial tire ring along X-axis so alloy spokes + brake rotors shine inside! */
    fun addHollowWheelRingX(cx: Float, cy: Float, cz: Float, innerR: Float, outerR: Float, width: Float, segments: Int, color: Int) {
        val hw = width * 0.5f
        val step = (2.0 * PI) / segments
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0).toFloat(); val s0 = sin(a0).toFloat()
            val c1 = cos(a1).toFloat(); val s1 = sin(a1).toFloat()
            val ny = (c0 + c1) * 0.5f
            val nz = (s0 + s1) * 0.5f
            // Outer tread
            addQuad(
                cx - hw, cy + c0 * outerR, cz + s0 * outerR,
                cx + hw, cy + c0 * outerR, cz + s0 * outerR,
                cx + hw, cy + c1 * outerR, cz + s1 * outerR,
                cx - hw, cy + c1 * outerR, cz + s1 * outerR,
                0f, ny, nz, color
            )
            // Sidewalls (+X and -X)
            addQuad(
                cx + hw, cy + c0 * innerR, cz + s0 * innerR,
                cx + hw, cy + c0 * outerR, cz + s0 * outerR,
                cx + hw, cy + c1 * outerR, cz + s1 * outerR,
                cx + hw, cy + c1 * innerR, cz + s1 * innerR,
                1f, 0f, 0f, color
            )
            addQuad(
                cx - hw, cy + c0 * outerR, cz + s0 * outerR,
                cx - hw, cy + c0 * innerR, cz + s0 * innerR,
                cx - hw, cy + c1 * innerR, cz + s1 * innerR,
                cx - hw, cy + c1 * outerR, cz + s1 * outerR,
                -1f, 0f, 0f, color
            )
        }
    }

    /** Angled alloy spoke bar along X-face of wheel. */
    fun addWheelSpokeX(cx: Float, cy: Float, cz: Float, innerR: Float, outerR: Float, angleRad: Float, thickness: Float, depth: Float, color: Int) {
        val ca = cos(angleRad)
        val sa = sin(angleRad)
        val py = -sa * thickness * 0.5f
        val pz = ca * thickness * 0.5f
        val y0 = cy + ca * innerR; val z0 = cz + sa * innerR
        val y1 = cy + ca * outerR; val z1 = cz + sa * outerR
        val xOut = cx + depth * 0.5f
        val xIn = cx - depth * 0.5f
        addQuad(xOut, y0 - py, z0 - pz, xOut, y0 + py, z0 + pz, xOut, y1 + py, z1 + pz, xOut, y1 - py, z1 - pz, 1f, 0f, 0f, color)
        addQuad(xIn, y0 + py, z0 + pz, xIn, y0 - py, z0 - pz, xIn, y1 - py, z1 - pz, xIn, y1 + py, z1 + pz, -1f, 0f, 0f, color)
        addQuadAutoNormal(xIn, y0 + py, z0 + pz, xOut, y0 + py, z0 + pz, xOut, y1 + py, z1 + pz, xIn, y1 + py, z1 + pz, color)
        addQuadAutoNormal(xOut, y0 - py, z0 - pz, xIn, y0 - py, z0 - pz, xIn, y1 - py, z1 - pz, xOut, y1 - py, z1 - pz, color)
    }

    /** Vertical cylinder / pole / tree trunk. */
    fun addCylinderY(cx: Float, baseY: Float, cz: Float, radius: Float, height: Float, segments: Int, color: Int, topRadius: Float = radius) {
        val topY = baseY + height
        val step = (2.0 * PI) / segments
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0).toFloat(); val s0 = sin(a0).toFloat()
            val c1 = cos(a1).toFloat(); val s1 = sin(a1).toFloat()
            val nx = (c0 + c1) * 0.5f
            val nz = (s0 + s1) * 0.5f
            addQuad(
                cx + c0 * radius, baseY, cz + s0 * radius,
                cx + c1 * radius, baseY, cz + s1 * radius,
                cx + c1 * topRadius, topY, cz + s1 * topRadius,
                cx + c0 * topRadius, topY, cz + s0 * topRadius,
                nx, 0f, nz, color
            )
            addTri(cx, topY, cz, cx + c0 * topRadius, topY, cz + s0 * topRadius, cx + c1 * topRadius, topY, cz + s1 * topRadius, 0f, 1f, 0f, color)
        }
    }

    /** Organic faceted dome/sphere cluster for realistic tree canopies. */
    fun addLowPolySphere(cx: Float, cy: Float, cz: Float, rx: Float, ry: Float, rz: Float, rings: Int, sectors: Int, color: Int) {
        for (r in 0 until rings) {
            val v0 = -PI * 0.5 + PI * r / rings
            val v1 = -PI * 0.5 + PI * (r + 1) / rings
            val y0 = (sin(v0) * ry).toFloat(); val cr0 = cos(v0).toFloat()
            val y1 = (sin(v1) * ry).toFloat(); val cr1 = cos(v1).toFloat()
            for (s in 0 until sectors) {
                val u0 = 2.0 * PI * s / sectors
                val u1 = 2.0 * PI * (s + 1) / sectors
                val x00 = cx + (cos(u0) * cr0 * rx).toFloat(); val z00 = cz + (sin(u0) * cr0 * rz).toFloat()
                val x10 = cx + (cos(u1) * cr0 * rx).toFloat(); val z10 = cz + (sin(u1) * cr0 * rz).toFloat()
                val x11 = cx + (cos(u1) * cr1 * rx).toFloat(); val z11 = cz + (sin(u1) * cr1 * rz).toFloat()
                val x01 = cx + (cos(u0) * cr1 * rx).toFloat(); val z01 = cz + (sin(u0) * cr1 * rz).toFloat()
                addQuadAutoNormal(x00, cy + y0, z00, x10, cy + y0, z10, x11, cy + y1, z11, x01, cy + y1, z01, color)
            }
        }
    }

    /** Horizontal disc on XZ plane (showroom turntable / hubcap / soft contact shadow). */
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

    /** Smooth feathered shadow ellipse (solid dark center fading out to 0 alpha). */
    fun addSoftShadowEllipse(cx: Float, y: Float, cz: Float, rx: Float, rz: Float, segments: Int, maxAlpha: Float) {
        val innerRx = rx * 0.58f
        val innerRz = rz * 0.58f
        val step = (2.0 * PI) / segments
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0).toFloat(); val s0 = sin(a0).toFloat()
            val c1 = cos(a1).toFloat(); val s1 = sin(a1).toFloat()
            val ix0 = cx + c0 * innerRx; val iz0 = cz + s0 * innerRz
            val ix1 = cx + c1 * innerRx; val iz1 = cz + s1 * innerRz
            val ox0 = cx + c0 * rx; val oz0 = cz + s0 * rz
            val ox1 = cx + c1 * rx; val oz1 = cz + s1 * rz
            // Solid inner fan
            addTri(cx, y, cz, ix0, y, iz0, ix1, y, iz1, 0f, 1f, 0f, 0xFF04060A.toInt(), maxAlpha)
            // Soft outer ring fading alpha to 0
            pushVert(ix0, y, iz0, 0f, 1f, 0f, 0.02f, 0.03f, 0.05f, maxAlpha)
            pushVert(ox0, y, oz0, 0f, 1f, 0f, 0.02f, 0.03f, 0.05f, 0f)
            pushVert(ox1, y, oz1, 0f, 1f, 0f, 0.02f, 0.03f, 0.05f, 0f)
            pushVert(ix0, y, iz0, 0f, 1f, 0f, 0.02f, 0.03f, 0.05f, maxAlpha)
            pushVert(ox1, y, oz1, 0f, 1f, 0f, 0.02f, 0.03f, 0.05f, 0f)
            pushVert(ix1, y, iz1, 0f, 1f, 0f, 0.02f, 0.03f, 0.05f, maxAlpha)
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
            addQuad(x0i, y0i, cz + tubeR, x0o, y0o, cz + tubeR, x1o, y1o, cz + tubeR, x1i, y1i, cz + tubeR, 0f, 0f, 1f, color)
            addQuad(x0o, y0o, cz - tubeR, x0i, y0i, cz - tubeR, x1i, y1i, cz - tubeR, x1o, y1o, cz - tubeR, 0f, 0f, -1f, color)
            addQuad(x0o, y0o, cz - tubeR, x0o, y0o, cz + tubeR, x1o, y1o, cz + tubeR, x1o, y1o, cz - tubeR, c0, s0, 0f, color)
            addQuad(x0i, y0i, cz + tubeR, x0i, y0i, cz - tubeR, x1i, y1i, cz - tubeR, x1i, y1i, cz + tubeR, -c0, -s0, 0f, color)
        }
    }

    /** Sky dome sphere using vertex normals outward for shader atmospheric scattering. */
    fun addSkyDome(radius: Float, rings: Int, sectors: Int) {
        for (r in 0 until rings) {
            val v0 = -PI * 0.15 + PI * 0.65 * r / rings
            val v1 = -PI * 0.15 + PI * 0.65 * (r + 1) / rings
            val y0 = (sin(v0) * radius).toFloat(); val cr0 = cos(v0).toFloat()
            val y1 = (sin(v1) * radius).toFloat(); val cr1 = cos(v1).toFloat()
            for (s in 0 until sectors) {
                val u0 = 2.0 * PI * s / sectors
                val u1 = 2.0 * PI * (s + 1) / sectors
                val x00 = (cos(u0) * cr0 * radius).toFloat(); val z00 = (sin(u0) * cr0 * radius).toFloat()
                val x10 = (cos(u1) * cr0 * radius).toFloat(); val z10 = (sin(u1) * cr0 * radius).toFloat()
                val x11 = (cos(u1) * cr1 * radius).toFloat(); val z11 = (sin(u1) * cr1 * radius).toFloat()
                val x01 = (cos(u0) * cr1 * radius).toFloat(); val z01 = (sin(u0) * cr1 * radius).toFloat()
                addQuad(x00, y0, z00, x01, y1, z01, x11, y1, z11, x10, y0, z10, 0f, 1f, 0f, 0xFFFFFFFF.toInt())
            }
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
