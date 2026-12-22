package com.example.engine

import android.graphics.Color
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.model.BodyStyle
import com.example.data.model.CameraMode
import com.example.data.model.ClusterStyle
import com.example.data.model.GraphicsQuality
import com.example.data.model.MissionSpec
import com.example.data.model.PaintFinish
import com.example.data.model.ScreenStyle
import com.example.data.model.VehicleCatalog
import com.example.data.model.VehicleCustomization
import com.example.data.model.VehicleSpec
import com.example.data.model.VentStyle
import com.example.data.model.WeatherMode
import com.example.data.model.WheelStyle
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class SceneMode {
    MENU_SHOWCASE,
    GARAGE_SHOWROOM,
    GAMEPLAY
}

class AhxanGlRenderer : GLSurfaceView.Renderer {
    // Public state updated from Compose/ViewModel thread
    @Volatile var sceneMode: SceneMode = SceneMode.MENU_SHOWCASE
    @Volatile var weather: WeatherMode = WeatherMode.SUNNY
    @Volatile var cameraMode: CameraMode = CameraMode.CHASE
    @Volatile var graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH
    @Volatile var cameraDistance: Float = 6.8f
    @Volatile var invertCamera: Boolean = false
    @Volatile var garageYawDeg: Float = 38f
    @Volatile var garagePitchDeg: Float = 16f

    @Volatile var vehicleSpec: VehicleSpec = VehicleCatalog.all.first()
    @Volatile var customization: VehicleCustomization = VehicleCustomization()
    @Volatile var vehicleState: VehicleState = VehicleState()
    @Volatile var aiTraffic: List<AiTrafficCar> = emptyList()
    @Volatile var activeMission: MissionSpec? = null
    @Volatile var currentCheckpointIdx: Int = 0

    private var program = 0
    private var aPos = 0
    private var aNorm = 0
    private var aColor = 0
    private var uMvp = 0
    private var uModel = 0
    private var uLightDir = 0
    private var uLightColor = 0
    private var uAmbient = 0
    private var uFogColor = 0
    private var uFogDensity = 0
    private var uSpecPower = 0
    private var uEmissive = 0

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var viewWidth = 1
    private var viewHeight = 1
    private var animTime = 0f
    private var lastFrameNs = 0L

    // Cached static meshes
    private var worldStaticMesh: GlMesh? = null
    private var showroomMesh: GlMesh? = null
    private var checkpointRingMesh: GlMesh? = null
    private var parkingPadMesh: GlMesh? = null
    private var headlightConeMesh: GlMesh? = null
    private var shadowDiscMesh: GlMesh? = null

    // Cached vehicle-dependent meshes (rebuilt when vehicle or paint/rim/trim changes)
    private var cachedCarKey = ""
    private var carBodyMesh: GlMesh? = null
    private var wheelMesh: GlMesh? = null
    private var cockpitDashMesh: GlMesh? = null
    private var steeringWheelMesh: GlMesh? = null
    private var leftArmMesh: GlMesh? = null
    private var rightArmMesh: GlMesh? = null
    private var gearLeverMesh: GlMesh? = null
    private var aiMeshes = Array<GlMesh?>(4) { null }

    // Smooth camera chase lag
    private var camPosX = 0f
    private var camPosY = 3.2f
    private var camPosZ = 80f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        program = createProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        aPos = GLES20.glGetAttribLocation(program, "aPos")
        aNorm = GLES20.glGetAttribLocation(program, "aNorm")
        aColor = GLES20.glGetAttribLocation(program, "aColor")
        uMvp = GLES20.glGetUniformLocation(program, "uMvp")
        uModel = GLES20.glGetUniformLocation(program, "uModel")
        uLightDir = GLES20.glGetUniformLocation(program, "uLightDir")
        uLightColor = GLES20.glGetUniformLocation(program, "uLightColor")
        uAmbient = GLES20.glGetUniformLocation(program, "uAmbient")
        uFogColor = GLES20.glGetUniformLocation(program, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(program, "uFogDensity")
        uSpecPower = GLES20.glGetUniformLocation(program, "uSpecPower")
        uEmissive = GLES20.glGetUniformLocation(program, "uEmissive")

        worldStaticMesh = buildIndianCityMesh()
        showroomMesh = buildShowroomMesh()
        checkpointRingMesh = buildCheckpointBeaconMesh()
        parkingPadMesh = buildParkingPadMesh()
        headlightConeMesh = buildHeadlightConeMesh()
        shadowDiscMesh = MeshBuilder().apply {
            addDiscY(0f, 0.03f, 0f, 2.35f, 20, 0xFF04060A.toInt(), 0.44f)
        }.build()
        for (s in 0..3) aiMeshes[s] = buildAiCarMesh(s)
        cachedCarKey = ""
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewWidth = width.coerceAtLeast(1)
        viewHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewWidth, viewHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.08f)
        lastFrameNs = nowNs
        animTime += dt

        val spec = vehicleSpec
        val custom = customization
        val carKey = "${spec.id}_${custom.paintHex}_${custom.rimStyle}_${custom.interiorTrim}"
        if (carKey != cachedCarKey) {
            cachedCarKey = carKey
            rebuildPlayerCarMeshes(spec, custom)
        }

        val wMode = if (sceneMode == SceneMode.GARAGE_SHOWROOM) WeatherMode.NIGHT else weather
        val bgColor = when {
            sceneMode == SceneMode.GARAGE_SHOWROOM -> floatArrayOf(0.05f, 0.07f, 0.13f)
            wMode == WeatherMode.SUNNY -> floatArrayOf(0.84f, 0.66f, 0.56f) // Golden-hour sunlit horizon matching reference!
            wMode == WeatherMode.RAINY -> floatArrayOf(0.28f, 0.34f, 0.44f)
            wMode == WeatherMode.NIGHT -> floatArrayOf(0.04f, 0.06f, 0.14f)
            else -> floatArrayOf(0.70f, 0.74f, 0.79f) // Foggy
        }
        val fogDensity = when {
            sceneMode == SceneMode.GARAGE_SHOWROOM -> 0.015f
            wMode == WeatherMode.SUNNY -> 0.0038f * graphicsQuality.fogScale
            wMode == WeatherMode.RAINY -> 0.0110f * graphicsQuality.fogScale
            wMode == WeatherMode.NIGHT -> 0.0085f * graphicsQuality.fogScale
            else -> 0.020f * graphicsQuality.fogScale
        }
        val lightDir = when (wMode) {
            WeatherMode.SUNNY -> floatArrayOf(0.65f, 0.48f, -0.58f) // Low warm golden sun
            WeatherMode.RAINY -> floatArrayOf(0.2f, 0.85f, 0.1f)
            WeatherMode.NIGHT -> floatArrayOf(0.3f, 0.7f, -0.4f)
            WeatherMode.FOGGY -> floatArrayOf(0.3f, 0.65f, 0.5f)
        }
        val lightColor = when {
            sceneMode == SceneMode.GARAGE_SHOWROOM -> floatArrayOf(1.0f, 0.94f, 0.86f)
            wMode == WeatherMode.SUNNY -> floatArrayOf(1.0f, 0.86f, 0.68f)
            wMode == WeatherMode.RAINY -> floatArrayOf(0.64f, 0.72f, 0.84f)
            wMode == WeatherMode.NIGHT -> floatArrayOf(0.42f, 0.52f, 0.80f)
            else -> floatArrayOf(0.78f, 0.80f, 0.83f)
        }
        val ambient = when {
            sceneMode == SceneMode.GARAGE_SHOWROOM -> 0.50f
            wMode == WeatherMode.SUNNY -> 0.48f
            wMode == WeatherMode.RAINY -> 0.38f
            wMode == WeatherMode.NIGHT -> 0.30f
            else -> 0.56f
        }

        GLES20.glClearColor(bgColor[0], bgColor[1], bgColor[2], 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(program)

        GLES20.glUniform3fv(uLightDir, 1, lightDir, 0)
        GLES20.glUniform3fv(uLightColor, 1, lightColor, 0)
        GLES20.glUniform1f(uAmbient, ambient)
        GLES20.glUniform3fv(uFogColor, 1, bgColor, 0)
        GLES20.glUniform1f(uFogDensity, fogDensity)
        GLES20.glUniform1f(uEmissive, 0f)

        val aspect = viewWidth.toFloat() / viewHeight.toFloat()
        val fov = if (sceneMode == SceneMode.GAMEPLAY && cameraMode == CameraMode.COCKPIT) 68f else {
            54f + (kotlin.math.abs(vehicleState.speedKmh) / 220f) * 10f
        }
        Matrix.perspectiveM(projMatrix, 0, fov, aspect, 0.12f, graphicsQuality.drawDist)

        when (sceneMode) {
            SceneMode.MENU_SHOWCASE -> renderShowcase(spec, custom, dt)
            SceneMode.GARAGE_SHOWROOM -> renderGarage(spec, custom)
            SceneMode.GAMEPLAY -> renderGameplay(spec, custom, wMode, dt)
        }
    }

    private fun renderShowcase(spec: VehicleSpec, custom: VehicleCustomization, dt: Float) {
        val orbitDeg = 140f + sin(animTime * 0.28f) * 42f
        val rad = orbitDeg * (PI.toFloat() / 180f)
        val cx = 2.0f + sin(rad) * 7.8f
        val cz = -2.0f + cos(rad) * 7.8f
        Matrix.setLookAtM(viewMatrix, 0, cx, 2.35f, cz, 0f, 1.0f, -6f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // Draw Indian city behind the hero vehicle
        Matrix.setIdentityM(modelMatrix, 0)
        drawMesh(worldStaticMesh, modelMatrix, 0.15f, 0f)

        // Hero car parked facing camera along grand boulevard
        val heroState = VehicleState(x = 0f, y = 0f, z = -3f, headingDeg = 162f, headlightsOn = true)
        drawVehicleExterior(spec, custom, heroState, true)
    }

    private fun renderGarage(spec: VehicleSpec, custom: VehicleCustomization) {
        val radY = garageYawDeg * (PI.toFloat() / 180f)
        val radP = garagePitchDeg.coerceIn(4f, 48f) * (PI.toFloat() / 180f)
        val dist = 6.2f
        val cx = sin(radY) * cos(radP) * dist
        val cy = (sin(radP) * dist + 0.9f).coerceAtLeast(1.0f)
        val cz = cos(radY) * cos(radP) * dist
        Matrix.setLookAtM(viewMatrix, 0, cx, cy, cz, 0f, 0.85f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        Matrix.setIdentityM(modelMatrix, 0)
        drawMesh(showroomMesh, modelMatrix, 0.35f, 0.05f)

        val finishBoost = when (custom.finish) {
            PaintFinish.METALLIC.name -> 0.95f
            PaintFinish.MATTE.name -> 0.14f
            else -> 0.55f
        }
        val showState = VehicleState(x = 0f, y = 0.08f, z = 0f, headingDeg = 18f, headlightsOn = true)
        drawVehicleExterior(spec, custom, showState, true, finishBoost)
    }

    private fun renderGameplay(spec: VehicleSpec, custom: VehicleCustomization, wMode: WeatherMode, dt: Float) {
        val vs = vehicleState
        val hRad = vs.headingDeg * (PI.toFloat() / 180f)
        val fx = sin(hRad)
        val fz = cos(hRad)
        val rx = -cos(hRad)
        val rz = sin(hRad)

        if (cameraMode == CameraMode.COCKPIT) {
            // Right-Hand Drive authentic Indian driver eye position!
            val seatOffsetX = spec.interior.cabinWidth * 0.22f
            val eyeHeight = spec.groundClearance + spec.interior.cowlHeight + 0.30f + vs.bounceY
            val eyeForward = spec.length * 0.03f
            val ex = vs.x + rx * seatOffsetX + fx * eyeForward
            val ez = vs.z + rz * seatOffsetX + fz * eyeForward
            val lookPitch = if (invertCamera) 0.12f else -0.04f
            Matrix.setLookAtM(
                viewMatrix, 0,
                ex, eyeHeight, ez,
                ex + fx * 18f, eyeHeight + lookPitch * 10f, ez + fz * 18f,
                0f, 1f, 0f
            )
            Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

            // Draw city world, traffic, checkpoints, remote players first
            drawGameplayWorldAndActors(spec, custom, vs, wMode, drawOwnExterior = false)

            // Draw Model-Specific 3D Interior Cockpit locked to driver's car frame
            drawCockpitInterior(spec, custom, vs, wMode)
        } else {
            // Smooth spring-follow Third-Person Chase Camera
            val invSign = if (invertCamera) -1f else 1f
            val targetX = vs.x - fx * cameraDistance * invSign
            val targetZ = vs.z - fz * cameraDistance * invSign
            val targetY = spec.height * 1.15f + cameraDistance * 0.24f
            val smooth = (dt * 7.5f).coerceIn(0f, 1f)
            camPosX += (targetX - camPosX) * smooth
            camPosY += (targetY - camPosY) * smooth
            camPosZ += (targetZ - camPosZ) * smooth

            Matrix.setLookAtM(
                viewMatrix, 0,
                camPosX, camPosY, camPosZ,
                vs.x + fx * 3.5f, 1.05f, vs.z + fz * 3.5f,
                0f, 1f, 0f
            )
            Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

            drawGameplayWorldAndActors(spec, custom, vs, wMode, drawOwnExterior = true)
        }
    }

    private fun drawGameplayWorldAndActors(
        spec: VehicleSpec,
        custom: VehicleCustomization,
        vs: VehicleState,
        wMode: WeatherMode,
        drawOwnExterior: Boolean
    ) {
        // City static geometry
        Matrix.setIdentityM(modelMatrix, 0)
        drawMesh(worldStaticMesh, modelMatrix, 0.12f, 0f)

        // Active mission beacons / parking bays
        val m = activeMission
        if (m != null) {
            if (m.checkpoints.isNotEmpty() && currentCheckpointIdx < m.checkpoints.size) {
                val cp = m.checkpoints[currentCheckpointIdx]
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, cp.x, 0.15f + sin(animTime * 4f) * 0.35f, cp.z)
                Matrix.rotateM(modelMatrix, 0, animTime * 70f, 0f, 1f, 0f)
                drawMesh(checkpointRingMesh, modelMatrix, 0.2f, 0.85f)
            }
            if (m.parkingBayX != 0f || m.parkingBayZ != 0f) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, m.parkingBayX, 0.06f, m.parkingBayZ)
                Matrix.rotateM(modelMatrix, 0, m.parkingBayHeadingDeg, 0f, 1f, 0f)
                drawMesh(parkingPadMesh, modelMatrix, 0.1f, 0.72f)
            }
        } else {
            // In Free Drive / Parking mode, highlight default parking bays softly
            for (bay in WorldData.parkingBays) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, bay.x, 0.05f, bay.z)
                Matrix.rotateM(modelMatrix, 0, bay.headingDeg, 0f, 1f, 0f)
                drawMesh(parkingPadMesh, modelMatrix, 0.1f, 0.38f)
            }
        }

        // AI Traffic cars with grounded shadows
        val trafficSnapshot = aiTraffic
        for (ai in trafficSnapshot) {
            val mesh = aiMeshes[ai.style.coerceIn(0, 3)] ?: continue
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, ai.x, 0f, ai.z)
            Matrix.rotateM(modelMatrix, 0, ai.headingDeg, 0f, 1f, 0f)
            drawMesh(shadowDiscMesh, modelMatrix, 0f, 0f)
            drawMesh(mesh, modelMatrix, 0.45f, if (wMode == WeatherMode.NIGHT) 0.12f else 0f)
        }

        // Own vehicle exterior (Chase camera)
        if (drawOwnExterior) {
            val finishBoost = when (custom.finish) {
                PaintFinish.METALLIC.name -> 0.90f
                PaintFinish.MATTE.name -> 0.15f
                else -> 0.55f
            }
            drawVehicleExterior(spec, custom, vs, vs.headlightsOn || wMode == WeatherMode.NIGHT, finishBoost)
        }
    }

    private fun drawVehicleExterior(
        spec: VehicleSpec,
        custom: VehicleCustomization,
        vs: VehicleState,
        lightsOn: Boolean,
        specPower: Float = 0.65f
    ) {
        // Grounded soft contact shadow under vehicle
        val shadowBase = FloatArray(16)
        Matrix.setIdentityM(shadowBase, 0)
        Matrix.translateM(shadowBase, 0, vs.x, vs.y + 0.02f, vs.z)
        Matrix.rotateM(shadowBase, 0, vs.headingDeg, 0f, 1f, 0f)
        drawMesh(shadowDiscMesh, shadowBase, 0f, 0f)

        val base = FloatArray(16)
        Matrix.setIdentityM(base, 0)
        Matrix.translateM(base, 0, vs.x, vs.y + vs.bounceY, vs.z)
        Matrix.rotateM(base, 0, vs.headingDeg, 0f, 1f, 0f)
        // Suspension pitch & roll
        Matrix.rotateM(base, 0, vs.pitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(base, 0, vs.rollDeg, 0f, 0f, 1f)

        drawMesh(carBodyMesh, base, specPower, 0f)

        // Dynamic lights (headlights, brake lights, blinking indicators)
        val blinkOn = ((animTime * 2.5f).toInt() % 2) == 0
        if (lightsOn) {
            val cone = FloatArray(16)
            Matrix.setIdentityM(cone, 0)
            Matrix.translateM(cone, 0, vs.x, 0.09f, vs.z)
            Matrix.rotateM(cone, 0, vs.headingDeg, 0f, 1f, 0f)
            drawMesh(headlightConeMesh, cone, 0f, 0.95f)
        }
        // Subtle glow box overlays for active brake / blinkers
        if (vs.isBraking || (blinkOn && (vs.leftIndicator || vs.rightIndicator || vs.hazardsOn))) {
            val mb = MeshBuilder()
            val rearZ = -spec.length * 0.5f - 0.03f
            val frontZ = spec.length * 0.5f + 0.03f
            val ly = spec.groundClearance + 0.52f
            val lx = spec.width * 0.36f
            if (vs.isBraking) {
                mb.addBox(-lx, ly, rearZ, 0.34f, 0.14f, 0.06f, 0xFFFF2A2A.toInt())
                mb.addBox(lx, ly, rearZ, 0.34f, 0.14f, 0.06f, 0xFFFF2A2A.toInt())
            }
            if (blinkOn && (vs.leftIndicator || vs.hazardsOn)) {
                // Left side relative to driver facing +Z is +X
                mb.addBox(lx + 0.08f, ly, frontZ, 0.20f, 0.12f, 0.06f, 0xFFFFA500.toInt())
                mb.addBox(lx + 0.08f, ly - 0.12f, rearZ, 0.20f, 0.12f, 0.06f, 0xFFFFA500.toInt())
            }
            if (blinkOn && (vs.rightIndicator || vs.hazardsOn)) {
                mb.addBox(-lx - 0.08f, ly, frontZ, 0.20f, 0.12f, 0.06f, 0xFFFFA500.toInt())
                mb.addBox(-lx - 0.08f, ly - 0.12f, rearZ, 0.20f, 0.12f, 0.06f, 0xFFFFA500.toInt())
            }
            drawMesh(mb.build(), base, 0f, 1.0f)
        }

        // Wheels positioned rigidly in world height (do not tilt awkwardly on minor pitch)
        val wheelBase = FloatArray(16)
        Matrix.setIdentityM(wheelBase, 0)
        Matrix.translateM(wheelBase, 0, vs.x, vs.y, vs.z)
        Matrix.rotateM(wheelBase, 0, vs.headingDeg, 0f, 1f, 0f)
        drawWheels(spec, vs.steerAngle, vs.wheelSpinDeg, wheelBase)
    }

    private fun drawWheels(spec: VehicleSpec, steerAngle: Float, spinDeg: Float, base: FloatArray) {
        val mesh = wheelMesh ?: return
        val wx = spec.width * 0.47f
        val frontZ = spec.length * 0.31f
        val rearZ = -spec.length * 0.31f
        val wy = spec.wheelRadius
        val steerDeg = -steerAngle * 28f

        val positions = arrayOf(
            floatArrayOf(wx, wy, frontZ, 1f),
            floatArrayOf(-wx, wy, frontZ, 1f),
            floatArrayOf(wx, wy, rearZ, 0f),
            floatArrayOf(-wx, wy, rearZ, 0f)
        )
        val m = FloatArray(16)
        for (p in positions) {
            System.arraycopy(base, 0, m, 0, 16)
            Matrix.translateM(m, 0, p[0], p[1], p[2])
            if (p[3] > 0.5f) Matrix.rotateM(m, 0, steerDeg, 0f, 1f, 0f)
            Matrix.rotateM(m, 0, spinDeg, 1f, 0f, 0f)
            drawMesh(mesh, m, 0.45f, 0f)
        }
    }

    private fun drawCockpitInterior(
        spec: VehicleSpec,
        custom: VehicleCustomization,
        vs: VehicleState,
        wMode: WeatherMode
    ) {
        val carM = FloatArray(16)
        Matrix.setIdentityM(carM, 0)
        Matrix.translateM(carM, 0, vs.x, vs.y + vs.bounceY, vs.z)
        Matrix.rotateM(carM, 0, vs.headingDeg, 0f, 1f, 0f)
        Matrix.rotateM(carM, 0, vs.pitchDeg * 0.35f, 1f, 0f, 0f)
        Matrix.rotateM(carM, 0, vs.rollDeg * 0.35f, 0f, 0f, 1f)

        val dashEmissive = if (wMode == WeatherMode.NIGHT || vs.headlightsOn) 0.28f else 0.08f
        drawMesh(cockpitDashMesh, carM, 0.22f, dashEmissive)

        // Rotating Model-Specific Steering Wheel positioned on RIGHT side (Indian RHD!)
        val seatX = -spec.interior.cabinWidth * 0.22f // in car local frame (+Z forward, -X is Right!)
        val wheelY = spec.groundClearance + spec.interior.cowlHeight + 0.06f
        val wheelZ = spec.length * 0.22f
        val wheelM = FloatArray(16)
        System.arraycopy(carM, 0, wheelM, 0, 16)
        Matrix.translateM(wheelM, 0, seatX, wheelY, wheelZ)
        Matrix.rotateM(wheelM, 0, -24f, 1f, 0f, 0f) // ergonomic tilt toward driver
        Matrix.rotateM(wheelM, 0, vs.steerAngle * 180f, 0f, 0f, 1f) // full 360° lock-to-lock visual sweep!
        drawMesh(steeringWheelMesh, wheelM, 0.35f, 0f)

        // Animated Driver Hands & Forearms gripping steering wheel rim!
        drawMesh(leftArmMesh, wheelM, 0.1f, 0f)

        if (vs.gearShiftAnim > 0.05f) {
            // Right/left hand smoothly slides down to the center console shifter on gear changes!
            val shiftM = FloatArray(16)
            System.arraycopy(carM, 0, shiftM, 0, 16)
            Matrix.translateM(
                shiftM, 0,
                0.04f,
                spec.groundClearance + spec.interior.cowlHeight - 0.12f,
                spec.length * 0.23f - vs.gearShiftAnim * 0.06f
            )
            drawMesh(rightArmMesh, shiftM, 0.1f, 0f)
        } else {
            drawMesh(rightArmMesh, wheelM, 0.1f, 0f)
        }

        // Animated Gear Lever tilting forward/back based on active gear
        val glM = FloatArray(16)
        System.arraycopy(carM, 0, glM, 0, 16)
        Matrix.translateM(glM, 0, 0f, spec.groundClearance + spec.interior.cowlHeight - 0.22f, spec.length * 0.21f)
        val gearTilt = when {
            vs.gear == -1 -> -16f
            vs.gear == 0 -> 0f
            vs.gear % 2 == 1 -> 14f
            else -> -12f
        }
        Matrix.rotateM(glM, 0, gearTilt, 1f, 0f, 0f)
        drawMesh(gearLeverMesh, glM, 0.45f, 0.05f)
    }

    private fun drawMesh(mesh: GlMesh?, model: FloatArray, specPower: Float, emissive: Float) {
        mesh ?: return
        if (mesh.vertexCount <= 0) return
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, model, 0)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, model, 0)
        GLES20.glUniform1f(uSpecPower, specPower)
        GLES20.glUniform1f(uEmissive, emissive)

        val stride = 10 * 4
        mesh.buffer.position(0)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, mesh.buffer)
        GLES20.glEnableVertexAttribArray(aPos)

        mesh.buffer.position(3)
        GLES20.glVertexAttribPointer(aNorm, 3, GLES20.GL_FLOAT, false, stride, mesh.buffer)
        GLES20.glEnableVertexAttribArray(aNorm)

        mesh.buffer.position(6)
        GLES20.glVertexAttribPointer(aColor, 4, GLES20.GL_FLOAT, false, stride, mesh.buffer)
        GLES20.glEnableVertexAttribArray(aColor)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
    }

    private fun rebuildPlayerCarMeshes(spec: VehicleSpec, custom: VehicleCustomization) {
        val paint = parseHexColor(custom.paintHex, parseHexColor(spec.defaultPaintHex, 0xFF1A202E.toInt()))
        carBodyMesh = buildVehicleBodyMesh(spec, paint, custom.rimStyle, true)
        wheelMesh = buildWheelMesh(spec.wheelRadius, custom.rimStyle)
        cockpitDashMesh = buildCockpitDashMesh(spec, custom.interiorTrim, paint)
        steeringWheelMesh = buildSteeringWheelMesh(spec.interior)
        leftArmMesh = buildDriverArmMesh(isLeft = true)
        rightArmMesh = buildDriverArmMesh(isLeft = false)
        gearLeverMesh = MeshBuilder().apply {
            addBox(0f, 0.14f, 0f, 0.035f, 0.28f, 0.035f, 0xFF9EA6B5.toInt())
            addBox(0f, 0.28f, 0f, 0.075f, 0.065f, 0.095f, 0xFF1C2029.toInt())
        }.build()
    }

    private fun buildVehicleBodyMesh(spec: VehicleSpec, paint: Int, rimStyle: Int, detailed: Boolean): GlMesh {
        val mb = MeshBuilder()
        val w = spec.width
        val len = spec.length
        val gc = spec.groundClearance
        val lowerH = (spec.height - gc) * 0.46f
        val upperH = (spec.height - gc) * 0.54f
        val hoodLen = len * spec.hoodRatio
        val cabinLen = len * spec.cabinRatio
        val trunkLen = (len - hoodLen - cabinLen).coerceAtLeast(0.12f)
        val darkCladding = 0xFF161A22.toInt()
        val glass = 0xFF1B2B40.toInt()
        val chrome = 0xFFD2DBE8.toInt()

        // Lower chassis / body tub
        mb.addBox(0f, gc + lowerH * 0.5f, 0f, w, lowerH, len, paint)
        // Lower Indian road black bumper cladding
        mb.addBox(0f, gc + 0.11f, 0f, w + 0.04f, 0.22f, len + 0.06f, darkCladding)

        // Sculpted hood front
        val hoodZ = len * 0.5f - hoodLen * 0.5f
        val hoodH = lowerH * 0.18f
        mb.addBox(0f, gc + lowerH + hoodH * 0.4f, hoodZ, w * 0.96f, hoodH, hoodLen, paint)

        // Cabin greenhouse tailored by BodyStyle
        val cabinZ = -len * 0.5f + trunkLen + cabinLen * 0.5f
        val roofW = when (spec.bodyStyle) {
            BodyStyle.SUV_BOXY, BodyStyle.SUV_RUGGED -> w * 0.90f
            BodyStyle.MPV -> w * 0.88f
            else -> w * 0.84f
        }
        // Dark glass block
        mb.addBox(0f, gc + lowerH + upperH * 0.48f, cabinZ, roofW, upperH * 0.86f, cabinLen * 0.94f, glass, 0.92f)
        // Roof panel
        mb.addBox(0f, gc + lowerH + upperH * 0.93f, cabinZ, roofW * 0.98f, 0.11f, cabinLen * 0.90f, paint)
        // Corner pillars so car reads crisp & realistic
        val pw = 0.09f
        mb.addBox(roofW * 0.46f, gc + lowerH + upperH * 0.48f, cabinZ + cabinLen * 0.44f, pw, upperH * 0.9f, pw, paint)
        mb.addBox(-roofW * 0.46f, gc + lowerH + upperH * 0.48f, cabinZ + cabinLen * 0.44f, pw, upperH * 0.9f, pw, paint)
        mb.addBox(roofW * 0.46f, gc + lowerH + upperH * 0.48f, cabinZ - cabinLen * 0.44f, pw, upperH * 0.9f, pw, paint)
        mb.addBox(-roofW * 0.46f, gc + lowerH + upperH * 0.48f, cabinZ - cabinLen * 0.44f, pw, upperH * 0.9f, pw, paint)

        // Roof rails for SUVs
        if (spec.hasRoofRails) {
            mb.addBox(roofW * 0.38f, gc + lowerH + upperH + 0.05f, cabinZ, 0.07f, 0.08f, cabinLen * 0.72f, 0xFF8C96A6.toInt())
            mb.addBox(-roofW * 0.38f, gc + lowerH + upperH + 0.05f, cabinZ, 0.07f, 0.08f, cabinLen * 0.72f, 0xFF8C96A6.toInt())
        }

        // Exposed rear-mounted spare wheel (Thar / Bolero Neo)
        if (spec.hasRearSpare) {
            mb.addCylinderY(0f, gc + 0.50f, -len * 0.5f - 0.14f, 0.36f, 0.12f, 10, 0xFF15181F.toInt())
            // Spare wheel cover upright
            mb.addBox(0f, gc + 0.85f, -len * 0.5f - 0.16f, 0.72f, 0.72f, 0.22f, 0xFF15181F.toInt())
            mb.addBox(0f, gc + 0.85f, -len * 0.5f - 0.28f, 0.42f, 0.42f, 0.05f, chrome)
        }

        // Front grille (distinct slats)
        val fz = len * 0.5f + 0.04f
        mb.addBox(0f, gc + lowerH * 0.56f, fz, w * 0.56f, lowerH * 0.40f, 0.05f, darkCladding)
        for (s in -2..2) {
            val sx = s * (w * 0.095f)
            if (spec.roundHeadlights) {
                mb.addBox(sx, gc + lowerH * 0.56f, fz + 0.02f, 0.04f, lowerH * 0.36f, 0.03f, 0xFF3A4252.toInt())
            } else {
                mb.addBox(sx, gc + lowerH * 0.56f, fz + 0.02f, 0.045f, lowerH * 0.32f, 0.03f, chrome)
            }
        }

        // Headlights (round rugged for Thar vs sleek LED bars for modern cars)
        val hy = gc + lowerH * 0.62f
        val hx = w * 0.38f
        if (spec.roundHeadlights) {
            mb.addBox(-hx, hy, fz, 0.28f, 0.28f, 0.06f, 0xFFF7FAFF.toInt())
            mb.addBox(hx, hy, fz, 0.28f, 0.28f, 0.06f, 0xFFF7FAFF.toInt())
        } else {
            mb.addBox(-hx, hy, fz, 0.36f, 0.14f, 0.06f, 0xFFF0F6FF.toInt())
            mb.addBox(hx, hy, fz, 0.36f, 0.14f, 0.06f, 0xFFF0F6FF.toInt())
        }

        // Rear taillights
        val rz = -len * 0.5f - 0.04f
        mb.addBox(-hx, hy, rz, 0.34f, 0.16f, 0.05f, 0xFF991B1B.toInt())
        mb.addBox(hx, hy, rz, 0.34f, 0.16f, 0.05f, 0xFF991B1B.toInt())

        // Indian white number plates front & rear
        mb.addBox(0f, gc + 0.26f, fz + 0.02f, 0.52f, 0.12f, 0.03f, 0xFFF4F6FA.toInt())
        mb.addBox(0f, gc + 0.38f, rz - 0.02f, 0.52f, 0.12f, 0.03f, 0xFFF4F6FA.toInt())

        // Side mirrors (ORVMs) & sport aerodynamic trim
        if (detailed) {
            val my = gc + lowerH + 0.12f
            val mz = cabinZ + cabinLen * 0.36f
            mb.addBox(w * 0.55f, my, mz, 0.20f, 0.14f, 0.12f, paint)
            mb.addBox(-w * 0.55f, my, mz, 0.20f, 0.14f, 0.12f, paint)
            // Skid plate / front splitter accent
            mb.addBox(0f, gc + 0.08f, fz, w * 0.62f, 0.10f, 0.08f, if (spec.bodyStyle == BodyStyle.COUPE_SPORT) darkCladding else chrome)
            // Sport rear spoiler & quad exhaust tips for performance cars
            if (spec.bodyStyle == BodyStyle.COUPE_SPORT || spec.id == "m5_gt_spec") {
                mb.addBox(0f, gc + lowerH + 0.20f, -len * 0.45f, w * 0.84f, 0.05f, 0.18f, darkCladding)
                mb.addBox(-w * 0.32f, gc + lowerH + 0.11f, -len * 0.45f, 0.06f, 0.16f, 0.10f, darkCladding)
                mb.addBox(w * 0.32f, gc + lowerH + 0.11f, -len * 0.45f, 0.06f, 0.16f, 0.10f, darkCladding)
                mb.addBox(-w * 0.34f, gc + 0.12f, rz - 0.02f, 0.16f, 0.08f, 0.06f, chrome)
                mb.addBox(w * 0.34f, gc + 0.12f, rz - 0.02f, 0.16f, 0.08f, 0.06f, chrome)
            }
        }

        return mb.build()
    }

    private fun buildWheelMesh(radius: Float, rimStyle: Int): GlMesh {
        val mb = MeshBuilder()
        val tireColor = 0xFF14161B.toInt()
        val rimColor = when (rimStyle) {
            1 -> 0xFF475569.toInt() // Gunmetal twin spoke
            2 -> 0xFFE2E8F0.toInt() // Machined bright aero
            3 -> 0xFF27272A.toInt() // Off-road dark beadlock
            else -> 0xFFBDC6D4.toInt() // Classic silver alloy
        }
        mb.addCylinderX(0f, 0f, 0f, radius, 0.26f, 14, tireColor)
        mb.addCylinderX(0f, 0f, 0f, radius * 0.62f, 0.28f, 10, rimColor)
        mb.addCylinderX(0f, 0f, 0f, radius * 0.18f, 0.30f, 8, 0xFF181C24.toInt())
        return mb.build()
    }

    /**
     * MODEL-SPECIFIC 3D INTERIOR COCKPIT — distinct dashboard proportions, cowl, screen layout,
     * AC vents, cluster style, trim accents, wood/carbon options, grab bars, pillars, and hood view!
     */
    private fun buildCockpitDashMesh(spec: VehicleSpec, trimIndex: Int, bodyPaint: Int): GlMesh {
        val mb = MeshBuilder()
        val intr = spec.interior
        val cw = intr.cabinWidth
        val cowlY = spec.groundClearance + intr.cowlHeight
        val dashZ = spec.length * 0.36f
        val dashDepth = 0.44f

        val dashColor = when (trimIndex) {
            1 -> 0xFF2D241C.toInt() // Walnut & Tan upgrade
            2 -> 0xFF12151C.toInt() // Carbon & Red upgrade
            else -> intr.dashPrimaryHex.toInt()
        }
        val trimColor = when (trimIndex) {
            1 -> 0xFFB48454.toInt()
            2 -> 0xFFE63228.toInt()
            else -> intr.dashTrimHex.toInt()
        }
        val seatColor = when (trimIndex) {
            1 -> 0xFFC59B6D.toInt()
            2 -> 0xFF1B1F28.toInt()
            else -> intr.seatHex.toInt()
        }
        val glow = intr.ambientGlowHex.toInt()

        // Hood visible beyond windshield for spatial grounding!
        mb.addBox(0f, spec.groundClearance + (spec.height - spec.groundClearance) * 0.49f, spec.length * 0.44f, spec.width * 0.88f, 0.06f, spec.length * 0.24f, bodyPaint)

        // Main dashboard deck
        mb.addBox(0f, cowlY - 0.16f, dashZ, cw, 0.36f, dashDepth, dashColor)
        // Upper dashboard trim accent strip
        mb.addBox(0f, cowlY - 0.08f, dashZ - dashDepth * 0.51f, cw * 0.96f, 0.045f, 0.03f, trimColor)
        // Subtle ambient illumination strip
        mb.addBox(0f, cowlY - 0.115f, dashZ - dashDepth * 0.515f, cw * 0.94f, 0.015f, 0.02f, glow)

        // Right-hand side driver Instrument Cluster (in car frame, RIGHT is -X!)
        val driverX = -cw * 0.22f
        val clusterY = cowlY + 0.04f
        val clusterZ = dashZ - dashDepth * 0.46f
        when (intr.clusterStyle) {
            ClusterStyle.DUAL_SCREEN_WIDE -> {
                // Panoramic curved twin-screen housing (Creta, Verna, i20, Harrier, Safari)
                mb.addBox(driverX * 0.55f, clusterY + 0.03f, clusterZ, cw * 0.56f, 0.18f, 0.07f, 0xFF0E1118.toInt())
                mb.addBox(driverX, clusterY + 0.03f, clusterZ - 0.038f, 0.34f, 0.13f, 0.01f, 0xFF1E3A5F.toInt())
                mb.addBox(0.06f, clusterY + 0.03f, clusterZ - 0.038f, 0.32f, 0.13f, 0.01f, 0xFF17253B.toInt())
            }
            ClusterStyle.CIRCULAR_RUGGED -> {
                // Rugged dual circular binnacle (Thar)
                mb.addBox(driverX, clusterY + 0.03f, clusterZ, 0.34f, 0.16f, 0.09f, 0xFF111318.toInt())
                mb.addBox(driverX - 0.08f, clusterY + 0.03f, clusterZ - 0.048f, 0.11f, 0.11f, 0.01f, glow)
                mb.addBox(driverX + 0.08f, clusterY + 0.03f, clusterZ - 0.048f, 0.11f, 0.11f, 0.01f, 0xFF223348.toInt())
            }
            ClusterStyle.SEMI_DIGITAL -> {
                mb.addBox(driverX, clusterY + 0.02f, clusterZ, 0.36f, 0.15f, 0.08f, 0xFF12151C.toInt())
                mb.addBox(driverX - 0.10f, clusterY + 0.02f, clusterZ - 0.044f, 0.09f, 0.09f, 0.01f, 0xFF273449.toInt())
                mb.addBox(driverX, clusterY + 0.02f, clusterZ - 0.044f, 0.08f, 0.09f, 0.01f, glow)
                mb.addBox(driverX + 0.10f, clusterY + 0.02f, clusterZ - 0.044f, 0.09f, 0.09f, 0.01f, 0xFF273449.toInt())
            }
            ClusterStyle.ANALOG_TWIN -> {
                // Deep twin analog pod cowl
                mb.addBox(driverX, clusterY + 0.03f, clusterZ, 0.38f, 0.17f, 0.12f, 0xFF151922.toInt())
                mb.addBox(driverX - 0.09f, clusterY + 0.02f, clusterZ - 0.064f, 0.11f, 0.10f, 0.01f, 0xFF2B374B.toInt())
                mb.addBox(driverX + 0.09f, clusterY + 0.02f, clusterZ - 0.064f, 0.11f, 0.10f, 0.01f, 0xFF2B374B.toInt())
            }
        }

        // Center Infotainment Head Unit tailored per vehicle
        if (intr.clusterStyle != ClusterStyle.DUAL_SCREEN_WIDE) {
            when (intr.screenStyle) {
                ScreenStyle.FLOATING_TABLET -> {
                    mb.addBox(0f, cowlY + 0.08f, clusterZ + 0.02f, 0.28f, 0.17f, 0.035f, 0xFF0C1018.toInt())
                    mb.addBox(0f, cowlY + 0.08f, clusterZ - 0.002f, 0.25f, 0.14f, 0.01f, 0xFF1A4366.toInt())
                }
                ScreenStyle.PORTRAIT_VERTICAL -> {
                    mb.addBox(0f, cowlY - 0.02f, clusterZ, 0.20f, 0.28f, 0.04f, 0xFF0C1018.toInt())
                    mb.addBox(0f, cowlY - 0.02f, clusterZ - 0.022f, 0.17f, 0.24f, 0.01f, 0xFF1A4366.toInt())
                }
                ScreenStyle.INTEGRATED_WIDE -> {
                    mb.addBox(0f, cowlY - 0.04f, clusterZ - 0.01f, 0.28f, 0.13f, 0.04f, 0xFF0D111A.toInt())
                    mb.addBox(0f, cowlY - 0.04f, clusterZ - 0.033f, 0.24f, 0.10f, 0.01f, 0xFF1F3B5C.toInt())
                }
                ScreenStyle.COMPACT_DIN -> {
                    mb.addBox(0f, cowlY - 0.05f, clusterZ, 0.20f, 0.11f, 0.04f, 0xFF12161E.toInt())
                    mb.addBox(0f, cowlY - 0.05f, clusterZ - 0.022f, 0.16f, 0.08f, 0.01f, 0xFF283A52.toInt())
                }
            }
        }

        // AC Vents tailored per vehicle
        val ventZ = dashZ - dashDepth * 0.515f
        val ventY = cowlY - 0.04f
        val ventColor = 0xFF0B0D12.toInt()
        when (intr.ventStyle) {
            VentStyle.CIRCULAR_TURBINE -> {
                mb.addBox(-cw * 0.42f, ventY, ventZ, 0.09f, 0.09f, 0.03f, trimColor)
                mb.addBox(cw * 0.42f, ventY, ventZ, 0.09f, 0.09f, 0.03f, trimColor)
                mb.addBox(-0.16f, ventY - 0.08f, ventZ, 0.08f, 0.08f, 0.03f, ventColor)
                mb.addBox(0.16f, ventY - 0.08f, ventZ, 0.08f, 0.08f, 0.03f, ventColor)
            }
            VentStyle.HORIZONTAL_SLATS -> {
                mb.addBox(0f, ventY - 0.02f, ventZ, cw * 0.90f, 0.04f, 0.02f, ventColor)
            }
            VentStyle.RECTANGULAR -> {
                mb.addBox(-cw * 0.40f, ventY, ventZ, 0.12f, 0.06f, 0.025f, ventColor)
                mb.addBox(cw * 0.40f, ventY, ventZ, 0.12f, 0.06f, 0.025f, ventColor)
            }
        }

        // Passenger-side grab bar (Thar signature!)
        if (intr.hasGrabBar) {
            mb.addBox(cw * 0.25f, cowlY - 0.02f, dashZ - dashDepth * 0.62f, 0.34f, 0.04f, 0.045f, 0xFF5A6577.toInt())
        }

        // Center Console tunnel & armrest
        mb.addBox(0f, cowlY - 0.36f, dashZ - 0.48f, 0.26f, 0.26f, 0.92f, dashColor)
        mb.addBox(0f, cowlY - 0.22f, dashZ - 0.48f, 0.22f, 0.03f, 0.80f, trimColor)

        // Door cards left/right
        mb.addBox(-cw * 0.50f, cowlY - 0.18f, dashZ - 0.50f, 0.08f, 0.52f, 1.1f, dashColor)
        mb.addBox(cw * 0.50f, cowlY - 0.18f, dashZ - 0.50f, 0.08f, 0.52f, 1.1f, dashColor)
        mb.addBox(-cw * 0.46f, cowlY - 0.12f, dashZ - 0.50f, 0.03f, 0.08f, 0.90f, seatColor)
        mb.addBox(cw * 0.46f, cowlY - 0.12f, dashZ - 0.50f, 0.03f, 0.08f, 0.90f, seatColor)

        // A-Pillars framing the windshield + Roof header + Rear-View Mirror (IRVM)
        val topY = spec.groundClearance + (spec.height - spec.groundClearance) * 0.92f
        val pillarH = (topY - cowlY).coerceAtLeast(0.42f)
        mb.addBox(-cw * 0.48f, cowlY + pillarH * 0.48f, dashZ - 0.12f, 0.08f, pillarH, 0.09f, seatColor)
        mb.addBox(cw * 0.48f, cowlY + pillarH * 0.48f, dashZ - 0.12f, 0.08f, pillarH, 0.09f, seatColor)
        mb.addBox(0f, topY, dashZ - 0.16f, cw, 0.08f, 0.18f, seatColor)
        // Rear-view mirror
        mb.addBox(0f, topY - 0.09f, dashZ - 0.19f, 0.03f, 0.09f, 0.03f, 0xFF1A1E26.toInt())
        mb.addBox(0f, topY - 0.13f, dashZ - 0.21f, 0.24f, 0.075f, 0.03f, 0xFF12161E.toInt())
        mb.addBox(0f, topY - 0.13f, dashZ - 0.228f, 0.21f, 0.055f, 0.01f, 0xFF334155.toInt())

        // Side wing mirrors visible through windshield corners
        mb.addBox(-cw * 0.56f, cowlY + 0.06f, dashZ - 0.06f, 0.16f, 0.11f, 0.05f, 0xFF1E293B.toInt())
        mb.addBox(cw * 0.56f, cowlY + 0.06f, dashZ - 0.06f, 0.16f, 0.11f, 0.05f, 0xFF1E293B.toInt())

        return mb.build()
    }

    private fun buildSteeringWheelMesh(intr: com.example.data.model.InteriorSpec): GlMesh {
        val mb = MeshBuilder()
        val flatBottom = intr.wheelStyle == WheelStyle.SPOKE_3_SPORT
        val rimColor = if (intr.hasRedStitching) 0xFF1A1B20.toInt() else 0xFF1E222B.toInt()
        val spokeColor = intr.dashTrimHex.toInt()

        // Outer steering rim
        mb.addTorusZ(0f, 0f, 0f, 0.175f, 0.022f, 22, rimColor, flatBottom)
        // Top center marker strip for sporty wheels
        if (flatBottom) {
            mb.addBox(0f, 0.175f, 0.004f, 0.025f, 0.048f, 0.052f, 0xFFE63228.toInt())
        }
        // Center airbag hub pad
        mb.addBox(0f, 0f, 0.005f, 0.11f, 0.095f, 0.05f, 0xFF1A1D24.toInt())
        // Clean original geometric badge (no counterfeit brand logos!)
        mb.addBox(0f, 0f, -0.024f, 0.042f, 0.022f, 0.01f, 0xFFF5B82E.toInt())

        // Spokes matched to model style
        mb.addBox(-0.095f, 0f, 0f, 0.12f, 0.032f, 0.022f, spokeColor)
        mb.addBox(0.095f, 0f, 0f, 0.12f, 0.032f, 0.022f, spokeColor)
        when (intr.wheelStyle) {
            WheelStyle.SPOKE_4_RUGGED -> {
                mb.addBox(-0.055f, -0.09f, 0f, 0.03f, 0.11f, 0.022f, spokeColor)
                mb.addBox(0.055f, -0.09f, 0f, 0.03f, 0.11f, 0.022f, spokeColor)
            }
            WheelStyle.TWIN_SPOKE_MODERN -> {
                mb.addBox(-0.026f, -0.095f, 0f, 0.022f, 0.12f, 0.022f, spokeColor)
                mb.addBox(0.026f, -0.095f, 0f, 0.022f, 0.12f, 0.022f, spokeColor)
            }
            else -> {
                mb.addBox(0f, -0.09f, 0f, 0.038f, 0.12f, 0.022f, spokeColor)
            }
        }
        return mb.build()
    }

    /** Driver hand + forearm gripping the steering wheel rim at 9-and-3 positions. */
    private fun buildDriverArmMesh(isLeft: Boolean): GlMesh {
        val mb = MeshBuilder()
        val skin = 0xFFC6936B.toInt()
        val sleeve = 0xFF1F2A3F.toInt()
        val side = if (isLeft) 1f else -1f // in car frame, +X is Left, -X is Right
        val handX = side * 0.172f
        // Hand gripping wheel rim
        mb.addBox(handX, 0.01f, -0.01f, 0.068f, 0.088f, 0.068f, skin)
        // Forearm extending naturally toward driver shoulder
        mb.addBox(handX + side * 0.09f, -0.09f, -0.22f, 0.072f, 0.078f, 0.34f, sleeve)
        // Cuff watch/wrist
        mb.addBox(handX + side * 0.02f, -0.02f, -0.075f, 0.065f, 0.068f, 0.06f, skin)
        return mb.build()
    }

    private fun buildIndianCityMesh(): GlMesh {
        val mb = MeshBuilder()
        val half = WorldData.WORLD_HALF
        // Grass/earth ground plane
        mb.addQuad(-half - 30f, -0.05f, -half - 30f, half + 30f, -0.05f, -half - 30f, half + 30f, -0.05f, half + 30f, -half - 30f, -0.05f, half + 30f, 0f, 1f, 0f, 0xFF3E6B47.toInt())

        // Wide asphalt road network with yellow medians, white lane dashes & Indian red/white curbs
        val rw = WorldData.ROAD_HALF_WIDTH
        for (rc in WorldData.roadCenters) {
            // North-South roads
            mb.addQuad(rc - rw, 0f, -half, rc + rw, 0f, -half, rc + rw, 0f, half, rc - rw, 0f, half, 0f, 1f, 0f, 0xFF282D38.toInt())
            // Raised sidewalks
            mb.addBox(rc - rw - 1.6f, 0.14f, 0f, 3.2f, 0.28f, half * 2f, 0xFF9EA4AD.toInt())
            mb.addBox(rc + rw + 1.6f, 0.14f, 0f, 3.2f, 0.28f, half * 2f, 0xFF9EA4AD.toInt())
            // East-West roads
            mb.addQuad(-half, 0.01f, rc - rw, half, 0.01f, rc - rw, half, 0.01f, rc + rw, -half, 0.01f, rc + rw, 0f, 1f, 0f, 0xFF282D38.toInt())
            mb.addBox(0f, 0.13f, rc - rw - 1.6f, half * 2f, 0.26f, 3.2f, 0xFF9EA4AD.toInt())
            mb.addBox(0f, 0.13f, rc + rw + 1.6f, half * 2f, 0.26f, 3.2f, 0xFF9EA4AD.toInt())

            // Yellow center divider & red-white curbs
            var p = -half + 6f
            var toggle = 0
            while (p < half - 6f) {
                val atCross = WorldData.roadCenters.any { kotlin.math.abs(p - it) < rw + 2f }
                if (!atCross) {
                    mb.addQuad(rc - 0.16f, 0.025f, p, rc + 0.16f, 0.025f, p, rc + 0.16f, 0.025f, p + 4.5f, rc - 0.16f, 0.025f, p + 4.5f, 0f, 1f, 0f, 0xFFF5B82E.toInt())
                    mb.addQuad(p, 0.03f, rc - 0.16f, p + 4.5f, 0.03f, rc - 0.16f, p + 4.5f, 0.03f, rc + 0.16f, p, 0.03f, rc + 0.16f, 0f, 1f, 0f, 0xFFF5B82E.toInt())
                    val curbCol = if (toggle % 2 == 0) 0xFFE63228.toInt() else 0xFFF4F6FA.toInt()
                    mb.addBox(rc - rw - 0.12f, 0.20f, p + 2f, 0.35f, 0.26f, 4.2f, curbCol)
                    mb.addBox(rc + rw + 0.12f, 0.20f, p + 2f, 0.35f, 0.26f, 4.2f, curbCol)
                }
                p += 7.5f
                toggle++
            }
        }

        // Grand Indian Arch Gate Monument at (0, -26)
        val ax = WorldData.ARCH_X
        val az = WorldData.ARCH_Z
        val sandstone = 0xFFD9B27F.toInt()
        val sandDark = 0xFFB88B58.toInt()
        mb.addBox(ax - 11.2f, 10.5f, az, 4.8f, 21f, 6.2f, sandstone)
        mb.addBox(ax + 11.2f, 10.5f, az, 4.8f, 21f, 6.2f, sandstone)
        mb.addBox(ax, 21.5f, az, 28.0f, 5.2f, 6.6f, sandstone)
        mb.addBox(ax, 24.8f, az, 22.0f, 2.2f, 5.8f, sandDark)
        mb.addBox(ax, 26.6f, az, 14.0f, 1.8f, 4.8f, sandstone)
        // Base plinths
        mb.addBox(ax - 11.2f, 1.1f, az, 5.8f, 2.2f, 7.2f, sandDark)
        mb.addBox(ax + 11.2f, 1.1f, az, 5.8f, 2.2f, 7.2f, sandDark)

        // Fuel Station Canopy East Boulevard
        val fx = WorldData.FUEL_X
        val fz = WorldData.FUEL_Z
        mb.addBox(fx, 0.06f, fz, 18f, 0.12f, 24f, 0xFF505764.toInt())
        mb.addBox(fx, 5.8f, fz, 15f, 1.1f, 20f, 0xFFF4F6FA.toInt())
        mb.addBox(fx, 6.45f, fz, 15.2f, 0.45f, 20.2f, 0xFFE63228.toInt())
        mb.addBox(fx - 5f, 2.9f, fz - 7f, 0.6f, 5.8f, 0.6f, 0xFFCBD5E1.toInt())
        mb.addBox(fx + 5f, 2.9f, fz - 7f, 0.6f, 5.8f, 0.6f, 0xFFCBD5E1.toInt())
        mb.addBox(fx - 5f, 2.9f, fz + 7f, 0.6f, 5.8f, 0.6f, 0xFFCBD5E1.toInt())
        mb.addBox(fx + 5f, 2.9f, fz + 7f, 0.6f, 5.8f, 0.6f, 0xFFCBD5E1.toInt())
        mb.addBox(fx, 1.1f, fz - 3f, 1.4f, 2.1f, 1.0f, 0xFFF5B82E.toInt())
        mb.addBox(fx, 1.1f, fz + 3f, 1.4f, 2.1f, 1.0f, 0xFF38B6FF.toInt())

        // Buildings with stylized lit window grids
        for (b in WorldData.buildings) {
            if (b.z == WorldData.ARCH_Z && kotlin.math.abs(b.x) < 15f) continue // Arch pillars already rendered
            mb.addBox(b.x, b.height * 0.5f, b.z, b.halfW * 2f, b.height, b.halfD * 2f, b.colorHex)
            mb.addBox(b.x, b.height + 0.35f, b.z, b.halfW * 2.06f, 0.7f, b.halfD * 2.06f, 0xFF28303D.toInt())
            if (b.hasWindows) {
                var wy = 4.2f
                while (wy < b.height - 2.4f) {
                    mb.addBox(b.x, wy, b.z + b.halfD + 0.08f, b.halfW * 1.55f, 1.3f, 0.12f, 0xFFFDE68A.toInt(), 0.75f)
                    mb.addBox(b.x, wy, b.z - b.halfD - 0.08f, b.halfW * 1.55f, 1.3f, 0.12f, 0xFFBFDBFE.toInt(), 0.65f)
                    wy += 4.5f
                }
            }
        }

        // Roadside Trees
        for (t in WorldData.trees) {
            val s = t.scale
            mb.addCylinderY(t.x, 0f, t.z, 0.35f * s, 3.4f * s, 6, 0xFF5D4037.toInt())
            mb.addBox(t.x, 4.4f * s, t.z, 3.2f * s, 2.8f * s, 3.2f * s, 0xFF2E7D32.toInt())
            mb.addBox(t.x, 6.0f * s, t.z, 2.1f * s, 1.8f * s, 2.1f * s, 0xFF388E3C.toInt())
        }

        // Streetlight poles
        for (l in WorldData.lamps) {
            mb.addCylinderY(l.x, 0f, l.z, 0.14f, 6.6f, 6, 0xFF334155.toInt())
            val dir = if (l.yawDeg < 180f) 1f else -1f
            mb.addBox(l.x + dir * 0.9f, 6.55f, l.z, 1.9f, 0.18f, 0.18f, 0xFF475569.toInt())
            mb.addBox(l.x + dir * 1.65f, 6.42f, l.z, 0.55f, 0.16f, 0.28f, 0xFFFFE082.toInt())
        }

        // Elevated Flyover Bridge along West Avenue (X = -65)
        val fox = WorldData.FLYOVER_X
        mb.addBox(fox, 5.2f, 0f, 11.5f, 0.75f, 88f, 0xFF64748B.toInt())
        mb.addBox(fox - 5.6f, 6.0f, 0f, 0.35f, 1.0f, 88f, 0xFFCBD5E1.toInt())
        mb.addBox(fox + 5.6f, 6.0f, 0f, 0.35f, 1.0f, 88f, 0xFFCBD5E1.toInt())
        for (pz in listOf(-36f, -12f, 12f, 36f)) {
            mb.addBox(fox - 4.2f, 2.5f, pz, 1.2f, 5.0f, 1.2f, 0xFF94A3B8.toInt())
            mb.addBox(fox + 4.2f, 2.5f, pz, 1.2f, 5.0f, 1.2f, 0xFF94A3B8.toInt())
        }

        // Overhead Green Indian Highway Gantry Road Sign across North-South boulevard
        mb.addBox(-rw - 1.2f, 4.4f, 18f, 0.5f, 8.8f, 0.5f, 0xFF475569.toInt())
        mb.addBox(rw + 1.2f, 4.4f, 18f, 0.5f, 8.8f, 0.5f, 0xFF475569.toInt())
        mb.addBox(0f, 8.2f, 18f, rw * 2f + 3f, 0.45f, 0.45f, 0xFF64748B.toInt())
        mb.addBox(0f, 8.2f, 18.25f, 12f, 2.2f, 0.25f, 0xFF15803D.toInt())
        mb.addBox(0f, 8.2f, 18.42f, 11.4f, 1.75f, 0.08f, 0xFFF8FAFC.toInt(), 0.22f)

        // Roadside Indian Market Shop Awnings & Traffic Signals
        val awningPalette = listOf(0xFFE63228.toInt(), 0xFFF59E0B.toInt(), 0xFF0284C7.toInt(), 0xFF16A34A.toInt())
        var idxShop = 0
        for (b in WorldData.buildings) {
            if (b.z == WorldData.ARCH_Z && kotlin.math.abs(b.x) < 15f) continue
            if (b.height <= 24f && idxShop % 2 == 0) {
                mb.addBox(b.x, 3.3f, b.z + b.halfD + 0.9f, b.halfW * 1.4f, 0.28f, 1.9f, awningPalette[idxShop % awningPalette.size])
            }
            idxShop++
        }
        // Traffic signal poles at central intersection (0, 0)
        for ((sx, sz) in listOf(Pair(rw + 1.1f, rw + 1.1f), Pair(-rw - 1.1f, -rw - 1.1f))) {
            mb.addCylinderY(sx, 0f, sz, 0.14f, 5.2f, 6, 0xFF1E293B.toInt())
            mb.addBox(sx, 4.9f, sz, 0.55f, 1.35f, 0.45f, 0xFF0F172A.toInt())
            mb.addBox(sx, 5.32f, sz + 0.24f, 0.28f, 0.28f, 0.08f, 0xFFEF4444.toInt())
            mb.addBox(sx, 4.9f, sz + 0.24f, 0.28f, 0.28f, 0.08f, 0xFFF59E0B.toInt())
            mb.addBox(sx, 4.48f, sz + 0.24f, 0.28f, 0.28f, 0.08f, 0xFF22C55E.toInt())
        }

        // Far horizon metropolitan skyscraper skyline silhouettes matching reference banner
        val skylineX = listOf(-105f, -72f, -40f, -15f, 18f, 46f, 78f, 108f)
        for ((i, sx) in skylineX.withIndex()) {
            val sh = 42f + (i % 3) * 18f
            mb.addBox(sx, sh * 0.5f, -half + 6f, 18f, sh, 12f, if (i % 2 == 0) 0xFF334155.toInt() else 0xFF475569.toInt())
            mb.addBox(sx, sh * 0.65f, -half + 12.2f, 13f, sh * 0.48f, 0.3f, 0xFFFDE68A.toInt(), 0.42f)
        }

        // City perimeter barrier walls
        mb.addBox(0f, 1.2f, -half, half * 2f, 2.4f, 2f, 0xFF334155.toInt())
        mb.addBox(0f, 1.2f, half, half * 2f, 2.4f, 2f, 0xFF334155.toInt())
        mb.addBox(-half, 1.2f, 0f, 2f, 2.4f, half * 2f, 0xFF334155.toInt())
        mb.addBox(half, 1.2f, 0f, 2f, 2.4f, half * 2f, 0xFF334155.toInt())

        return mb.build()
    }

    private fun buildShowroomMesh(): GlMesh {
        val mb = MeshBuilder()
        // Studio dark polished floor
        mb.addDiscY(0f, 0f, 0f, 24f, 36, 0xFF0C1220.toInt())
        // Elevated rotating display turntable
        mb.addCylinderY(0f, 0f, 0f, 3.85f, 0.08f, 32, 0xFF1A2236.toInt())
        // Glowing golden turntable rim ring
        mb.addRingY(0f, 0.09f, 0f, 3.72f, 3.88f, 36, 0xFFF5B82E.toInt(), 0.95f)
        // Outer cyan studio ring
        mb.addRingY(0f, 0.02f, 0f, 6.8f, 7.0f, 36, 0xFF38B6FF.toInt(), 0.55f)
        // Backdrop curved pillar columns
        for (i in 0 until 8) {
            val a = (i * 45.0) * (PI / 180.0)
            val px = (cos(a) * 10.5).toFloat()
            val pz = (sin(a) * 10.5).toFloat()
            mb.addBox(px, 3.2f, pz, 0.65f, 6.4f, 0.65f, 0xFF1A243B.toInt())
            mb.addBox(px, 3.2f, pz, 0.22f, 5.2f, 0.70f, 0xFF38B6FF.toInt(), 0.65f)
        }
        return mb.build()
    }

    private fun buildCheckpointBeaconMesh(): GlMesh {
        val mb = MeshBuilder()
        mb.addRingY(0f, 0.12f, 0f, 4.6f, 5.4f, 24, 0xFFF5B82E.toInt(), 0.95f)
        mb.addRingY(0f, 2.2f, 0f, 3.2f, 3.7f, 24, 0xFFFFD66B.toInt(), 0.75f)
        mb.addBox(0f, 6.5f, 0f, 0.45f, 12.5f, 0.45f, 0xFFF5B82E.toInt(), 0.42f)
        return mb.build()
    }

    private fun buildParkingPadMesh(): GlMesh {
        val mb = MeshBuilder()
        mb.addQuad(-2.1f, 0.04f, -3.3f, 2.1f, 0.04f, -3.3f, 2.1f, 0.04f, 3.3f, -2.1f, 0.04f, 3.3f, 0f, 1f, 0f, 0xFFF5B82E.toInt(), 0.30f)
        mb.addBox(-2.0f, 0.07f, 0f, 0.22f, 0.06f, 6.6f, 0xFFF5B82E.toInt())
        mb.addBox(2.0f, 0.07f, 0f, 0.22f, 0.06f, 6.6f, 0xFFF5B82E.toInt())
        mb.addBox(0f, 0.07f, -3.2f, 4.2f, 0.06f, 0.22f, 0xFFF5B82E.toInt())
        mb.addBox(0f, 0.07f, 3.2f, 4.2f, 0.06f, 0.22f, 0xFFF5B82E.toInt())
        // Orange-white parking traffic cones at the 4 corners (matching reference Panel #18!)
        for ((cx, cz) in listOf(Pair(-2.35f, -3.45f), Pair(2.35f, -3.45f), Pair(-2.35f, 3.45f), Pair(2.35f, 3.45f))) {
            mb.addBox(cx, 0.06f, cz, 0.44f, 0.12f, 0.44f, 0xFF1F2937.toInt())
            mb.addBox(cx, 0.32f, cz, 0.28f, 0.42f, 0.28f, 0xFFF97316.toInt())
            mb.addBox(cx, 0.42f, cz, 0.24f, 0.10f, 0.24f, 0xFFF8FAFC.toInt())
            mb.addBox(cx, 0.62f, cz, 0.15f, 0.20f, 0.15f, 0xFFF97316.toInt())
        }
        return mb.build()
    }

    private fun buildHeadlightConeMesh(): GlMesh {
        val mb = MeshBuilder()
        mb.addTri(-0.7f, 0.02f, 2.2f, -3.2f, 0.02f, 14f, 0.2f, 0.02f, 14f, 0f, 1f, 0f, 0xFFFFF5CC.toInt(), 0.20f)
        mb.addTri(0.7f, 0.02f, 2.2f, -0.2f, 0.02f, 14f, 3.2f, 0.02f, 14f, 0f, 1f, 0f, 0xFFFFF5CC.toInt(), 0.20f)
        return mb.build()
    }

    private fun buildAiCarMesh(style: Int): GlMesh {
        val mb = MeshBuilder()
        return when (style) {
            2 -> { // City Bus
                mb.addBox(0f, 1.45f, 0f, 2.4f, 2.4f, 7.6f, 0xFFD94A2A.toInt())
                mb.addBox(0f, 2.0f, 0f, 2.44f, 0.9f, 6.4f, 0xFF1B2B40.toInt())
                mb.addBox(0f, 2.75f, 0f, 2.42f, 0.26f, 7.5f, 0xFFF5F7FA.toInt())
                mb.addCylinderX(1.1f, 0.45f, 2.5f, 0.45f, 0.28f, 10, 0xFF14161B.toInt())
                mb.addCylinderX(-1.1f, 0.45f, 2.5f, 0.45f, 0.28f, 10, 0xFF14161B.toInt())
                mb.addCylinderX(1.1f, 0.45f, -2.5f, 0.45f, 0.28f, 10, 0xFF14161B.toInt())
                mb.addCylinderX(-1.1f, 0.45f, -2.5f, 0.45f, 0.28f, 10, 0xFF14161B.toInt())
                mb.build()
            }
            3 -> { // Classic Indian Green/Yellow Auto-Rickshaw
                mb.addBox(0f, 0.65f, 0f, 1.32f, 0.85f, 2.45f, 0xFF1B7A3E.toInt())
                mb.addBox(0f, 1.35f, -0.05f, 1.28f, 0.62f, 2.2f, 0xFFF5C518.toInt())
                mb.addCylinderX(0.62f, 0.24f, -0.82f, 0.24f, 0.16f, 8, 0xFF14161B.toInt())
                mb.addCylinderX(-0.62f, 0.24f, -0.82f, 0.24f, 0.16f, 8, 0xFF14161B.toInt())
                mb.addCylinderX(0f, 0.24f, 0.92f, 0.24f, 0.16f, 8, 0xFF14161B.toInt())
                mb.build()
            }
            1 -> { // SUV
                val body = buildVehicleBodyMesh(VehicleCatalog.byId("creta"), 0xFF3E6598.toInt(), 0, false)
                body
            }
            else -> { // Sedan
                val body = buildVehicleBodyMesh(VehicleCatalog.byId("dzire"), 0xFFE2E8F0.toInt(), 0, false)
                body
            }
        }
    }

    private fun parseHexColor(hex: String, fallback: Int): Int =
        try { Color.parseColor(hex) } catch (_: Exception) { fallback }

    private fun createProgram(vsCode: String, fsCode: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsCode)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsCode)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        return prog
    }

    private fun compileShader(type: Int, code: String): Int {
        val s = GLES20.glCreateShader(type)
        GLES20.glShaderSource(s, code)
        GLES20.glCompileShader(s)
        return s
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            attribute vec3 aPos;
            attribute vec3 aNorm;
            attribute vec4 aColor;
            varying vec3 vNormal;
            varying vec4 vColor;
            varying float vDist;
            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                vNormal = normalize((uModel * vec4(aNorm, 0.0)).xyz);
                vColor = aColor;
                vec4 clip = uMvp * vec4(aPos, 1.0);
                vDist = clip.z;
                gl_Position = clip;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uLightDir;
            uniform vec3 uLightColor;
            uniform float uAmbient;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform float uSpecPower;
            uniform float uEmissive;
            varying vec3 vNormal;
            varying vec4 vColor;
            varying float vDist;
            void main() {
                vec3 n = normalize(vNormal);
                vec3 l = normalize(uLightDir);
                float diff = max(dot(n, l), 0.0);
                float spec = pow(max(dot(n, normalize(l + vec3(0.0, 0.5, 0.8))), 0.0), 16.0) * uSpecPower;
                vec3 lit = vColor.rgb * (uAmbient + uLightColor * diff * 0.78) + uLightColor * spec * 0.45 + vColor.rgb * uEmissive;
                float fogFactor = clamp(1.0 - exp(-pow(max(vDist, 0.0) * uFogDensity, 1.55)), 0.0, 1.0);
                vec3 finalCol = mix(lit, uFogColor, fogFactor);
                gl_FragColor = vec4(finalCol, vColor.a);
            }
        """
    }
}
