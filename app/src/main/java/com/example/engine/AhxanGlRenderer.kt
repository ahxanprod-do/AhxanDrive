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
import kotlin.math.abs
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
    @Volatile var garagePitchDeg: Float = 14f

    @Volatile var vehicleSpec: VehicleSpec = VehicleCatalog.all.first()
    @Volatile var customization: VehicleCustomization = VehicleCustomization()
    @Volatile var vehicleState: VehicleState = VehicleState()
    @Volatile var aiTraffic: List<AiTrafficCar> = emptyList()
    @Volatile var activeMission: MissionSpec? = null
    @Volatile var currentCheckpointIdx: Int = 0

    // Main PBR-inspired shader program
    private var program = 0
    private var aPos = 0
    private var aNorm = 0
    private var aColor = 0
    private var uMvp = 0
    private var uModel = 0
    private var uCamPos = 0
    private var uLightDir = 0
    private var uLightColor = 0
    private var uAmbient = 0
    private var uFogColor = 0
    private var uFogDensity = 0
    private var uSkyZenith = 0
    private var uSkyHorizon = 0
    private var uSpecPower = 0
    private var uEmissive = 0
    private var uMatType = 0
    private var uWetness = 0
    private var uTime = 0

    // Sky Dome gradient + sun + cloud shader program
    private var skyProgram = 0
    private var skyAPos = 0
    private var skyUMvp = 0
    private var skyUZenith = 0
    private var skyUHorizon = 0
    private var skyUSunDir = 0
    private var skyUSunColor = 0
    private var skyUTime = 0
    private var skyUNight = 0

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var viewWidth = 1
    private var viewHeight = 1
    private var animTime = 0f
    private var lastFrameNs = 0L

    // Static world meshes split by material for authentic PBR-like shading
    private var skyDomeMesh: GlMesh? = null
    private var roadAsphaltMesh: GlMesh? = null
    private var terrainGroundMesh: GlMesh? = null
    private var worldBuildingsMesh: GlMesh? = null
    private var worldGlassMesh: GlMesh? = null
    private var worldPropsMesh: GlMesh? = null
    private var showroomFloorMesh: GlMesh? = null
    private var showroomStructureMesh: GlMesh? = null
    private var showroomLightsMesh: GlMesh? = null
    private var checkpointRingMesh: GlMesh? = null
    private var parkingPadMesh: GlMesh? = null
    private var headlightConeMesh: GlMesh? = null
    private var shadowDiscMesh: GlMesh? = null
    private var pedestrianMesh: GlMesh? = null
    private val pedestrians: List<Pedestrian> = WorldData.createInitialPedestrians()

    // Cached vehicle-dependent meshes (split by paint vs glass vs trim for true reflections!)
    private var cachedCarKey = ""
    private var carPaintMesh: GlMesh? = null
    private var carGlassMesh: GlMesh? = null
    private var carTrimMesh: GlMesh? = null
    private var wheelMesh: GlMesh? = null
    private var cockpitDashMesh: GlMesh? = null
    private var steeringWheelMesh: GlMesh? = null
    private var leftArmMesh: GlMesh? = null
    private var rightArmMesh: GlMesh? = null
    private var gearLeverMesh: GlMesh? = null
    private var aiPaintMeshes = Array<GlMesh?>(4) { null }
    private var aiTrimMeshes = Array<GlMesh?>(4) { null }

    // Camera state + snap on mode change
    private var camPosX = 0f
    private var camPosY = 3.2f
    private var camPosZ = 80f
    private var lastSceneMode = SceneMode.MENU_SHOWCASE
    private var snapCamera = true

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
        uCamPos = GLES20.glGetUniformLocation(program, "uCamPos")
        uLightDir = GLES20.glGetUniformLocation(program, "uLightDir")
        uLightColor = GLES20.glGetUniformLocation(program, "uLightColor")
        uAmbient = GLES20.glGetUniformLocation(program, "uAmbient")
        uFogColor = GLES20.glGetUniformLocation(program, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(program, "uFogDensity")
        uSkyZenith = GLES20.glGetUniformLocation(program, "uSkyZenith")
        uSkyHorizon = GLES20.glGetUniformLocation(program, "uSkyHorizon")
        uSpecPower = GLES20.glGetUniformLocation(program, "uSpecPower")
        uEmissive = GLES20.glGetUniformLocation(program, "uEmissive")
        uMatType = GLES20.glGetUniformLocation(program, "uMatType")
        uWetness = GLES20.glGetUniformLocation(program, "uWetness")
        uTime = GLES20.glGetUniformLocation(program, "uTime")

        skyProgram = createProgram(SKY_VERTEX_SHADER, SKY_FRAGMENT_SHADER)
        skyAPos = GLES20.glGetAttribLocation(skyProgram, "aPos")
        skyUMvp = GLES20.glGetUniformLocation(skyProgram, "uMvp")
        skyUZenith = GLES20.glGetUniformLocation(skyProgram, "uZenith")
        skyUHorizon = GLES20.glGetUniformLocation(skyProgram, "uHorizon")
        skyUSunDir = GLES20.glGetUniformLocation(skyProgram, "uSunDir")
        skyUSunColor = GLES20.glGetUniformLocation(skyProgram, "uSunColor")
        skyUTime = GLES20.glGetUniformLocation(skyProgram, "uTime")
        skyUNight = GLES20.glGetUniformLocation(skyProgram, "uNight")

        skyDomeMesh = MeshBuilder().apply { addSkyDome(240f, 16, 30) }.build()
        buildIndianCityMeshes()
        buildShowroomMeshes()
        checkpointRingMesh = buildCheckpointBeaconMesh()
        parkingPadMesh = buildParkingPadMesh()
        headlightConeMesh = buildHeadlightConeMesh()
        shadowDiscMesh = MeshBuilder().apply {
            addSoftShadowEllipse(0f, 0.026f, 0f, 1.38f, 2.75f, 24, 0.62f)
        }.build()
        pedestrianMesh = buildPedestrianMesh()
        for (s in 0..3) {
            val (p, t) = buildAiCarMeshes(s)
            aiPaintMeshes[s] = p
            aiTrimMeshes[s] = t
        }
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
        stepPedestrians(dt)

        if (sceneMode != lastSceneMode) {
            lastSceneMode = sceneMode
            snapCamera = true
        }

        val spec = vehicleSpec
        val custom = customization
        val carKey = "${spec.id}_${custom.paintHex}_${custom.rimStyle}_${custom.interiorTrim}"
        if (carKey != cachedCarKey) {
            cachedCarKey = carKey
            rebuildPlayerCarMeshes(spec, custom)
        }

        val wMode = if (sceneMode == SceneMode.GARAGE_SHOWROOM) WeatherMode.NIGHT else weather
        // Rich atmospheric sky palettes matching the golden-hour reference sheet!
        val skyZenith = when {
            sceneMode == SceneMode.GARAGE_SHOWROOM -> floatArrayOf(0.06f, 0.09f, 0.16f)
            wMode == WeatherMode.SUNNY -> floatArrayOf(0.18f, 0.36f, 0.68f) // crisp deep blue zenith
            wMode == WeatherMode.RAINY -> floatArrayOf(0.16f, 0.21f, 0.30f)
            wMode == WeatherMode.NIGHT -> floatArrayOf(0.02f, 0.03f, 0.09f)
            else -> floatArrayOf(0.56f, 0.62f, 0.69f)
        }
        val skyHorizon = when {
            sceneMode == SceneMode.GARAGE_SHOWROOM -> floatArrayOf(0.11f, 0.15f, 0.24f)
            wMode == WeatherMode.SUNNY -> floatArrayOf(0.95f, 0.72f, 0.50f) // glowing warm sunset peach-amber
            wMode == WeatherMode.RAINY -> floatArrayOf(0.36f, 0.42f, 0.52f)
            wMode == WeatherMode.NIGHT -> floatArrayOf(0.08f, 0.12f, 0.24f)
            else -> floatArrayOf(0.76f, 0.79f, 0.84f)
        }
        val fogDensity = when {
            sceneMode == SceneMode.GARAGE_SHOWROOM -> 0.012f
            wMode == WeatherMode.SUNNY -> 0.0032f * graphicsQuality.fogScale
            wMode == WeatherMode.RAINY -> 0.0095f * graphicsQuality.fogScale
            wMode == WeatherMode.NIGHT -> 0.0075f * graphicsQuality.fogScale
            else -> 0.0175f * graphicsQuality.fogScale
        }
        val lightDir = when {
            sceneMode == SceneMode.GARAGE_SHOWROOM -> floatArrayOf(0.45f, 0.82f, 0.55f)
            wMode == WeatherMode.SUNNY -> floatArrayOf(0.62f, 0.34f, -0.70f) // dramatic low golden sun
            wMode == WeatherMode.RAINY -> floatArrayOf(0.25f, 0.88f, 0.15f)
            wMode == WeatherMode.NIGHT -> floatArrayOf(0.35f, 0.68f, -0.45f)
            else -> floatArrayOf(0.30f, 0.70f, 0.45f)
        }
        val lightColor = when {
            sceneMode == SceneMode.GARAGE_SHOWROOM -> floatArrayOf(1.0f, 0.96f, 0.90f)
            wMode == WeatherMode.SUNNY -> floatArrayOf(1.0f, 0.82f, 0.58f)
            wMode == WeatherMode.RAINY -> floatArrayOf(0.68f, 0.76f, 0.88f)
            wMode == WeatherMode.NIGHT -> floatArrayOf(0.48f, 0.58f, 0.86f)
            else -> floatArrayOf(0.82f, 0.84f, 0.86f)
        }
        val ambient = when {
            sceneMode == SceneMode.GARAGE_SHOWROOM -> 0.44f
            wMode == WeatherMode.SUNNY -> 0.42f
            wMode == WeatherMode.RAINY -> 0.36f
            wMode == WeatherMode.NIGHT -> 0.28f
            else -> 0.54f
        }
        val wetness = if (wMode == WeatherMode.RAINY && sceneMode != SceneMode.GARAGE_SHOWROOM) 1.0f else 0.0f

        GLES20.glClearColor(skyHorizon[0], skyHorizon[1], skyHorizon[2], 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val aspect = viewWidth.toFloat() / viewHeight.toFloat()
        val fov = if (sceneMode == SceneMode.GAMEPLAY && cameraMode == CameraMode.COCKPIT) 68f else {
            52f + (abs(vehicleState.speedKmh) / 220f) * 11f
        }
        Matrix.perspectiveM(projMatrix, 0, fov, aspect, 0.12f, graphicsQuality.drawDist.coerceAtLeast(260f))

        // Compute camera matrix first so Sky Dome & PBR specular know exact eye vector
        when (sceneMode) {
            SceneMode.MENU_SHOWCASE -> setupShowcaseCamera()
            SceneMode.GARAGE_SHOWROOM -> setupGarageCamera()
            SceneMode.GAMEPLAY -> setupGameplayCamera(spec, dt)
        }
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // Draw gradient sky dome behind outdoor scenes
        if (sceneMode != SceneMode.GARAGE_SHOWROOM) {
            drawSkyDome(skyZenith, skyHorizon, lightDir, lightColor, if (wMode == WeatherMode.NIGHT) 1f else 0f)
        }

        // Bind PBR-inspired world/car shader
        GLES20.glUseProgram(program)
        GLES20.glUniform3f(uCamPos, camPosX, camPosY, camPosZ)
        GLES20.glUniform3fv(uLightDir, 1, lightDir, 0)
        GLES20.glUniform3fv(uLightColor, 1, lightColor, 0)
        GLES20.glUniform1f(uAmbient, ambient)
        GLES20.glUniform3fv(uFogColor, 1, skyHorizon, 0)
        GLES20.glUniform1f(uFogDensity, fogDensity)
        GLES20.glUniform3fv(uSkyZenith, 1, skyZenith, 0)
        GLES20.glUniform3fv(uSkyHorizon, 1, skyHorizon, 0)
        GLES20.glUniform1f(uWetness, wetness)
        GLES20.glUniform1f(uTime, animTime)

        when (sceneMode) {
            SceneMode.MENU_SHOWCASE -> renderShowcase(spec, custom)
            SceneMode.GARAGE_SHOWROOM -> renderGarage(spec, custom)
            SceneMode.GAMEPLAY -> renderGameplay(spec, custom, wMode)
        }
    }

    private fun setupShowcaseCamera() {
        val orbitDeg = 148f + sin(animTime * 0.22f) * 28f
        val rad = orbitDeg * (PI.toFloat() / 180f)
        camPosX = 1.6f + sin(rad) * 7.2f
        camPosY = 1.85f
        camPosZ = -1.6f + cos(rad) * 7.2f
        Matrix.setLookAtM(viewMatrix, 0, camPosX, camPosY, camPosZ, 0f, 0.95f, -5.5f, 0f, 1f, 0f)
    }

    private fun setupGarageCamera() {
        val radY = garageYawDeg * (PI.toFloat() / 180f)
        val radP = garagePitchDeg.coerceIn(5f, 44f) * (PI.toFloat() / 180f)
        val dist = 6.0f
        camPosX = sin(radY) * cos(radP) * dist
        camPosY = (sin(radP) * dist + 0.85f).coerceAtLeast(1.0f)
        camPosZ = cos(radY) * cos(radP) * dist
        Matrix.setLookAtM(viewMatrix, 0, camPosX, camPosY, camPosZ, 0f, 0.88f, 0f, 0f, 1f, 0f)
    }

    private fun setupGameplayCamera(spec: VehicleSpec, dt: Float) {
        val vs = vehicleState
        val hRad = vs.headingDeg * (PI.toFloat() / 180f)
        val fx = sin(hRad)
        val fz = cos(hRad)
        val rx = -cos(hRad)
        val rz = sin(hRad)

        if (cameraMode == CameraMode.COCKPIT) {
            val seatOffsetX = spec.interior.cabinWidth * 0.22f
            val eyeHeight = spec.groundClearance + spec.interior.cowlHeight + 0.30f + vs.bounceY
            val eyeForward = spec.length * 0.03f
            camPosX = vs.x + rx * seatOffsetX + fx * eyeForward
            camPosY = eyeHeight
            camPosZ = vs.z + rz * seatOffsetX + fz * eyeForward
            val lookPitch = if (invertCamera) 0.12f else -0.04f
            Matrix.setLookAtM(
                viewMatrix, 0,
                camPosX, camPosY, camPosZ,
                camPosX + fx * 18f, camPosY + lookPitch * 10f, camPosZ + fz * 18f,
                0f, 1f, 0f
            )
            snapCamera = false
        } else {
            val invSign = if (invertCamera) -1f else 1f
            val targetX = vs.x - fx * cameraDistance * invSign
            val targetZ = vs.z - fz * cameraDistance * invSign
            val targetY = spec.height * 1.12f + cameraDistance * 0.21f
            if (snapCamera) {
                camPosX = targetX; camPosY = targetY; camPosZ = targetZ
                snapCamera = false
            } else {
                val smooth = (dt * 8.5f).coerceIn(0f, 1f)
                camPosX += (targetX - camPosX) * smooth
                camPosY += (targetY - camPosY) * smooth
                camPosZ += (targetZ - camPosZ) * smooth
            }
            Matrix.setLookAtM(
                viewMatrix, 0,
                camPosX, camPosY, camPosZ,
                vs.x + fx * 4.2f, 1.05f, vs.z + fz * 4.2f,
                0f, 1f, 0f
            )
        }
    }

    private fun drawSkyDome(zenith: FloatArray, horizon: FloatArray, sunDir: FloatArray, sunColor: FloatArray, isNight: Float) {
        GLES20.glDepthMask(false)
        GLES20.glUseProgram(skyProgram)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, camPosX, 0f, camPosZ)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(skyUMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform3fv(skyUZenith, 1, zenith, 0)
        GLES20.glUniform3fv(skyUHorizon, 1, horizon, 0)
        GLES20.glUniform3fv(skyUSunDir, 1, sunDir, 0)
        GLES20.glUniform3fv(skyUSunColor, 1, sunColor, 0)
        GLES20.glUniform1f(skyUTime, animTime)
        GLES20.glUniform1f(skyUNight, isNight)

        val mesh = skyDomeMesh ?: return
        val stride = 10 * 4
        mesh.buffer.position(0)
        GLES20.glVertexAttribPointer(skyAPos, 3, GLES20.GL_FLOAT, false, stride, mesh.buffer)
        GLES20.glEnableVertexAttribArray(skyAPos)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
        GLES20.glDepthMask(true)
    }

    private fun renderShowcase(spec: VehicleSpec, custom: VehicleCustomization) {
        drawCityWorld()
        val heroState = VehicleState(x = 0f, y = 0f, z = -3f, headingDeg = 162f, headlightsOn = true)
        drawVehicleExterior(spec, custom, heroState, lightsOn = true, specPower = 1.05f)
    }

    private fun renderGarage(spec: VehicleSpec, custom: VehicleCustomization) {
        Matrix.setIdentityM(modelMatrix, 0)
        drawMesh(showroomFloorMesh, modelMatrix, specPower = 0.85f, emissive = 0.0f, matType = 1)
        drawMesh(showroomStructureMesh, modelMatrix, specPower = 0.35f, emissive = 0.06f, matType = 4)
        drawMesh(showroomLightsMesh, modelMatrix, specPower = 0.2f, emissive = 0.95f, matType = 0)

        val finishBoost = when (custom.finish) {
            PaintFinish.METALLIC.name -> 1.15f
            PaintFinish.MATTE.name -> 0.18f
            else -> 0.72f
        }
        val showState = VehicleState(x = 0f, y = 0.08f, z = 0f, headingDeg = 22f, headlightsOn = true)
        drawVehicleExterior(spec, custom, showState, lightsOn = true, specPower = finishBoost)
    }

    private fun renderGameplay(spec: VehicleSpec, custom: VehicleCustomization, wMode: WeatherMode) {
        val vs = vehicleState
        if (cameraMode == CameraMode.COCKPIT) {
            drawGameplayWorldAndActors(spec, custom, vs, wMode, drawOwnExterior = false)
            drawCockpitInterior(spec, vs, wMode)
        } else {
            drawGameplayWorldAndActors(spec, custom, vs, wMode, drawOwnExterior = true)
        }
    }

    private fun drawCityWorld() {
        Matrix.setIdentityM(modelMatrix, 0)
        drawMesh(terrainGroundMesh, modelMatrix, 0.05f, 0f, matType = 5)
        drawMesh(roadAsphaltMesh, modelMatrix, 0.28f, 0f, matType = 1)
        drawMesh(worldBuildingsMesh, modelMatrix, 0.18f, 0f, matType = 4)
        drawMesh(worldGlassMesh, modelMatrix, 0.92f, 0.20f, matType = 3)
        drawMesh(worldPropsMesh, modelMatrix, 0.15f, 0f, matType = 0)
        drawPedestrians()
    }

    private fun drawGameplayWorldAndActors(
        spec: VehicleSpec,
        custom: VehicleCustomization,
        vs: VehicleState,
        wMode: WeatherMode,
        drawOwnExterior: Boolean
    ) {
        drawCityWorld()

        val m = activeMission
        if (m != null) {
            if (m.checkpoints.isNotEmpty() && currentCheckpointIdx < m.checkpoints.size) {
                val cp = m.checkpoints[currentCheckpointIdx]
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, cp.x, 0.15f + sin(animTime * 4f) * 0.35f, cp.z)
                Matrix.rotateM(modelMatrix, 0, animTime * 70f, 0f, 1f, 0f)
                drawMesh(checkpointRingMesh, modelMatrix, 0.2f, 0.85f, matType = 0)
            }
            if (m.parkingBayX != 0f || m.parkingBayZ != 0f) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, m.parkingBayX, 0.06f, m.parkingBayZ)
                Matrix.rotateM(modelMatrix, 0, m.parkingBayHeadingDeg, 0f, 1f, 0f)
                drawMesh(parkingPadMesh, modelMatrix, 0.1f, 0.68f, matType = 0)
            }
        } else {
            for (bay in WorldData.parkingBays) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, bay.x, 0.05f, bay.z)
                Matrix.rotateM(modelMatrix, 0, bay.headingDeg, 0f, 1f, 0f)
                drawMesh(parkingPadMesh, modelMatrix, 0.1f, 0.36f, matType = 0)
            }
        }

        // AI Traffic cars with soft shadows & reflective paint
        val trafficSnapshot = aiTraffic
        for (ai in trafficSnapshot) {
            val s = ai.style.coerceIn(0, 3)
            val paintM = aiPaintMeshes[s] ?: continue
            val trimM = aiTrimMeshes[s]
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, ai.x, 0f, ai.z)
            Matrix.rotateM(modelMatrix, 0, ai.headingDeg, 0f, 1f, 0f)
            drawMesh(shadowDiscMesh, modelMatrix, 0f, 0f, matType = 0)
            drawMesh(paintM, modelMatrix, 0.78f, if (wMode == WeatherMode.NIGHT) 0.08f else 0f, matType = 2)
            drawMesh(trimM, modelMatrix, 0.45f, if (wMode == WeatherMode.NIGHT) 0.25f else 0f, matType = 0)
        }

        if (drawOwnExterior) {
            val finishBoost = when (custom.finish) {
                PaintFinish.METALLIC.name -> 1.15f
                PaintFinish.MATTE.name -> 0.18f
                else -> 0.72f
            }
            drawVehicleExterior(spec, custom, vs, vs.headlightsOn || wMode == WeatherMode.NIGHT, finishBoost)
        }
    }

    private fun drawVehicleExterior(
        spec: VehicleSpec,
        custom: VehicleCustomization,
        vs: VehicleState,
        lightsOn: Boolean,
        specPower: Float = 0.90f
    ) {
        // Feathered grounded contact shadow
        val shadowBase = FloatArray(16)
        Matrix.setIdentityM(shadowBase, 0)
        Matrix.translateM(shadowBase, 0, vs.x, vs.y + 0.024f, vs.z)
        Matrix.rotateM(shadowBase, 0, vs.headingDeg, 0f, 1f, 0f)
        drawMesh(shadowDiscMesh, shadowBase, 0f, 0f, matType = 0)

        val base = FloatArray(16)
        Matrix.setIdentityM(base, 0)
        Matrix.translateM(base, 0, vs.x, vs.y + vs.bounceY, vs.z)
        Matrix.rotateM(base, 0, vs.headingDeg, 0f, 1f, 0f)
        Matrix.rotateM(base, 0, vs.pitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(base, 0, vs.rollDeg, 0f, 0f, 1f)

        // Draw clearcoat metallic paint separately from reflective glass & dark trim
        drawMesh(carPaintMesh, base, specPower, 0f, matType = 2)
        drawMesh(carTrimMesh, base, 0.35f, 0f, matType = 0)
        drawMesh(carGlassMesh, base, 1.1f, 0.08f, matType = 3)

        // Dynamic headlights & ground light cones
        val blinkOn = ((animTime * 2.5f).toInt() % 2) == 0
        if (lightsOn) {
            val cone = FloatArray(16)
            Matrix.setIdentityM(cone, 0)
            Matrix.translateM(cone, 0, vs.x, 0.085f, vs.z)
            Matrix.rotateM(cone, 0, vs.headingDeg, 0f, 1f, 0f)
            drawMesh(headlightConeMesh, cone, 0f, 0.95f, matType = 0)
        }
        if (lightsOn || vs.isBraking || (blinkOn && (vs.leftIndicator || vs.rightIndicator || vs.hazardsOn))) {
            val mb = MeshBuilder()
            val rearZ = -spec.length * 0.5f - 0.03f
            val frontZ = spec.length * 0.5f + 0.03f
            val ly = spec.groundClearance + (spec.height - spec.groundClearance) * 0.30f
            val lx = spec.width * 0.36f
            if (lightsOn) {
                mb.addBox(-lx, ly, frontZ, 0.38f, 0.08f, 0.05f, 0xFFF8FAFC.toInt())
                mb.addBox(lx, ly, frontZ, 0.38f, 0.08f, 0.05f, 0xFFF8FAFC.toInt())
                mb.addBox(-lx, ly + 0.02f, rearZ, 0.36f, 0.06f, 0.05f, 0xFFDC2626.toInt())
                mb.addBox(lx, ly + 0.02f, rearZ, 0.36f, 0.06f, 0.05f, 0xFFDC2626.toInt())
            }
            if (vs.isBraking) {
                mb.addBox(-lx, ly + 0.03f, rearZ - 0.01f, 0.42f, 0.14f, 0.05f, 0xFFFF2222.toInt())
                mb.addBox(lx, ly + 0.03f, rearZ - 0.01f, 0.42f, 0.14f, 0.05f, 0xFFFF2222.toInt())
                mb.addBox(0f, spec.groundClearance + (spec.height - spec.groundClearance) * 0.78f, rearZ + 0.45f, 0.48f, 0.045f, 0.04f, 0xFFFF2222.toInt())
            }
            if (blinkOn && (vs.leftIndicator || vs.hazardsOn)) {
                mb.addBox(lx + 0.09f, ly, frontZ, 0.18f, 0.11f, 0.05f, 0xFFFFA500.toInt())
                mb.addBox(lx + 0.09f, ly - 0.10f, rearZ, 0.18f, 0.11f, 0.05f, 0xFFFFA500.toInt())
            }
            if (blinkOn && (vs.rightIndicator || vs.hazardsOn)) {
                mb.addBox(-lx - 0.09f, ly, frontZ, 0.18f, 0.11f, 0.05f, 0xFFFFA500.toInt())
                mb.addBox(-lx - 0.09f, ly - 0.10f, rearZ, 0.18f, 0.11f, 0.05f, 0xFFFFA500.toInt())
            }
            drawMesh(mb.build(), base, 0f, 1.0f, matType = 0)
        }

        val wheelBase = FloatArray(16)
        Matrix.setIdentityM(wheelBase, 0)
        Matrix.translateM(wheelBase, 0, vs.x, vs.y, vs.z)
        Matrix.rotateM(wheelBase, 0, vs.headingDeg, 0f, 1f, 0f)
        drawWheels(spec, vs.steerAngle, vs.wheelSpinDeg, wheelBase)
    }

    private fun drawWheels(spec: VehicleSpec, steerAngle: Float, spinDeg: Float, base: FloatArray) {
        val mesh = wheelMesh ?: return
        val wx = spec.width * 0.46f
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
            drawMesh(mesh, m, 0.65f, 0f, matType = 0)
        }
    }

    private fun drawCockpitInterior(spec: VehicleSpec, vs: VehicleState, wMode: WeatherMode) {
        val carM = FloatArray(16)
        Matrix.setIdentityM(carM, 0)
        Matrix.translateM(carM, 0, vs.x, vs.y + vs.bounceY, vs.z)
        Matrix.rotateM(carM, 0, vs.headingDeg, 0f, 1f, 0f)
        Matrix.rotateM(carM, 0, vs.pitchDeg * 0.35f, 1f, 0f, 0f)
        Matrix.rotateM(carM, 0, vs.rollDeg * 0.35f, 0f, 0f, 1f)

        val dashEmissive = if (wMode == WeatherMode.NIGHT || vs.headlightsOn) 0.28f else 0.08f
        drawMesh(cockpitDashMesh, carM, 0.30f, dashEmissive, matType = 0)

        val seatX = -spec.interior.cabinWidth * 0.22f
        val wheelY = spec.groundClearance + spec.interior.cowlHeight + 0.06f
        val wheelZ = spec.length * 0.22f
        val wheelM = FloatArray(16)
        System.arraycopy(carM, 0, wheelM, 0, 16)
        Matrix.translateM(wheelM, 0, seatX, wheelY, wheelZ)
        Matrix.rotateM(wheelM, 0, -24f, 1f, 0f, 0f)
        Matrix.rotateM(wheelM, 0, vs.steerAngle * 180f, 0f, 0f, 1f)
        drawMesh(steeringWheelMesh, wheelM, 0.45f, 0f, matType = 0)

        drawMesh(leftArmMesh, wheelM, 0.1f, 0f, matType = 0)
        if (vs.gearShiftAnim > 0.05f) {
            val shiftM = FloatArray(16)
            System.arraycopy(carM, 0, shiftM, 0, 16)
            Matrix.translateM(
                shiftM, 0,
                0.04f,
                spec.groundClearance + spec.interior.cowlHeight - 0.12f,
                spec.length * 0.23f - vs.gearShiftAnim * 0.06f
            )
            drawMesh(rightArmMesh, shiftM, 0.1f, 0f, matType = 0)
        } else {
            drawMesh(rightArmMesh, wheelM, 0.1f, 0f, matType = 0)
        }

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
        drawMesh(gearLeverMesh, glM, 0.55f, 0.05f, matType = 0)
    }

    private fun drawMesh(mesh: GlMesh?, model: FloatArray, specPower: Float, emissive: Float, matType: Int) {
        mesh ?: return
        if (mesh.vertexCount <= 0) return
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, model, 0)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, model, 0)
        GLES20.glUniform1f(uSpecPower, specPower)
        GLES20.glUniform1f(uEmissive, emissive)
        GLES20.glUniform1i(uMatType, matType)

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
        val (p, g, t) = buildSculptedVehicleMeshes(spec, paint, detailed = true)
        carPaintMesh = p
        carGlassMesh = g
        carTrimMesh = t
        wheelMesh = buildWheelMesh(spec.wheelRadius, custom.rimStyle)
        cockpitDashMesh = buildCockpitDashMesh(spec, custom.interiorTrim, paint)
        steeringWheelMesh = buildSteeringWheelMesh(spec.interior)
        leftArmMesh = buildDriverArmMesh(isLeft = true)
        rightArmMesh = buildDriverArmMesh(isLeft = false)
        gearLeverMesh = MeshBuilder().apply {
            addBox(0f, 0.14f, 0f, 0.032f, 0.28f, 0.032f, 0xFFBDC6D4.toInt())
            addBox(0f, 0.28f, 0f, 0.072f, 0.062f, 0.092f, 0xFF1C2029.toInt())
        }.build()
    }

    /**
     * Sculpted multi-material automotive body split into (paint, glass, dark/chrome trim)
     * with tapered hood, sloped windshield, fastback/SUV roofline, flared arches, and sport aero!
     */
    private fun buildSculptedVehicleMeshes(
        spec: VehicleSpec,
        paint: Int,
        detailed: Boolean
    ): Triple<GlMesh, GlMesh, GlMesh> {
        val mp = MeshBuilder()
        val mg = MeshBuilder()
        val mt = MeshBuilder()

        val w = spec.width
        val len = spec.length
        val gc = spec.groundClearance
        val lowerH = (spec.height - gc) * 0.48f
        val upperH = (spec.height - gc) * 0.52f
        val halfL = len * 0.5f
        val hoodLen = len * spec.hoodRatio
        val cabinLen = len * spec.cabinRatio
        val trunkLen = (len - hoodLen - cabinLen).coerceAtLeast(0.14f)
        val darkCladding = 0xFF141820.toInt()
        val glassCol = 0xFF111C2D.toInt()
        val chrome = 0xFFD9E2EC.toInt()

        // Lower body tub sculpted with slight top shoulder taper
        mp.addFrustumBox(
            cx = 0f, yBottom = gc + 0.14f, cz = 0f, height = lowerH - 0.14f,
            botW = w, botZFront = halfL - 0.06f, botZBack = -halfL + 0.06f,
            topW = w * 0.94f, topZFront = halfL - 0.14f, topZBack = -halfL + 0.12f,
            color = paint
        )
        // Lower sculpted front/rear bumper lip & side skirts
        mt.addFrustumBox(
            cx = 0f, yBottom = gc + 0.02f, cz = 0f, height = 0.17f,
            botW = w + 0.03f, botZFront = halfL + 0.04f, botZBack = -halfL - 0.04f,
            topW = w + 0.01f, topZFront = halfL + 0.02f, topZBack = -halfL - 0.02f,
            color = darkCladding
        )
        // Sloping muscular hood tapering toward nose grille
        val hoodZStart = halfL - hoodLen
        mp.addFrustumBox(
            cx = 0f, yBottom = gc + lowerH - 0.02f, cz = 0f, height = lowerH * 0.19f,
            botW = w * 0.92f, botZFront = halfL - 0.12f, botZBack = hoodZStart - 0.05f,
            topW = w * 0.84f, topZFront = halfL - 0.24f, topZBack = hoodZStart,
            color = paint
        )
        // Raised power bulge on performance/SUV hoods
        if (spec.bodyStyle == BodyStyle.COUPE_SPORT || spec.bodyStyle == BodyStyle.SUV_BOXY || spec.bodyStyle == BodyStyle.SUV_RUGGED) {
            mp.addFrustumBox(
                cx = 0f, yBottom = gc + lowerH + lowerH * 0.12f, cz = 0f, height = 0.06f,
                botW = w * 0.44f, botZFront = halfL - 0.30f, botZBack = hoodZStart + 0.08f,
                topW = w * 0.36f, topZFront = halfL - 0.38f, topZBack = hoodZStart + 0.14f,
                color = paint
            )
        }

        // Tapered Glasshouse tailored per BodyStyle (no flat vertical cube!)
        val cBack = -halfL + trunkLen
        val cFront = cBack + cabinLen
        val (roofFrontSlope, roofBackSlope, roofW) = when (spec.bodyStyle) {
            BodyStyle.SUV_BOXY, BodyStyle.SUV_RUGGED -> Triple(0.38f, 0.16f, w * 0.82f)
            BodyStyle.MPV -> Triple(0.42f, 0.22f, w * 0.80f)
            BodyStyle.COUPE_SPORT -> Triple(0.56f, 0.62f, w * 0.72f)
            else -> Triple(0.50f, 0.44f, w * 0.76f)
        }
        // Dark reflective glass block
        mg.addFrustumBox(
            cx = 0f, yBottom = gc + lowerH + 0.02f, cz = 0f, height = upperH * 0.86f,
            botW = w * 0.88f, botZFront = cFront, botZBack = cBack,
            topW = roofW, topZFront = cFront - roofFrontSlope, topZBack = cBack + roofBackSlope,
            color = glassCol, alpha = 0.94f
        )
        // Painted sleek roof cap
        mp.addFrustumBox(
            cx = 0f, yBottom = gc + lowerH + upperH * 0.86f, cz = 0f, height = 0.09f,
            botW = roofW * 1.02f, botZFront = cFront - roofFrontSlope, botZBack = cBack + roofBackSlope,
            topW = roofW * 0.92f, topZFront = cFront - roofFrontSlope - 0.08f, topZBack = cBack + roofBackSlope + 0.08f,
            color = paint
        )
        // Flared wheel arches (front & rear)
        for (wz in listOf(len * 0.31f, -len * 0.31f)) {
            mt.addBox(w * 0.49f, gc + spec.wheelRadius + 0.08f, wz, 0.08f, spec.wheelRadius * 0.6f, spec.wheelRadius * 1.65f, darkCladding)
            mt.addBox(-w * 0.49f, gc + spec.wheelRadius + 0.08f, wz, 0.08f, spec.wheelRadius * 0.6f, spec.wheelRadius * 1.65f, darkCladding)
        }

        // Roof rails for SUVs
        if (spec.hasRoofRails) {
            val rMid = (cFront - roofFrontSlope + cBack + roofBackSlope) * 0.5f
            val rLen = ((cFront - roofFrontSlope) - (cBack + roofBackSlope)).coerceAtLeast(0.8f) * 0.85f
            mt.addBox(roofW * 0.38f, gc + lowerH + upperH + 0.03f, rMid, 0.06f, 0.07f, rLen, chrome)
            mt.addBox(-roofW * 0.38f, gc + lowerH + upperH + 0.03f, rMid, 0.06f, 0.07f, rLen, chrome)
        }

        // Exposed rear spare wheel (Thar / Bolero)
        if (spec.hasRearSpare) {
            mt.addCylinderX(0f, gc + 0.84f, -halfL - 0.14f, 0.36f, 0.22f, 12, darkCladding)
            mt.addBox(0f, gc + 0.84f, -halfL - 0.24f, 0.44f, 0.44f, 0.04f, chrome)
        }

        // Front grille & chrome slats
        val fz = halfL + 0.02f
        val hy = gc + lowerH * 0.56f
        mt.addBox(0f, hy - 0.04f, fz, w * 0.52f, lowerH * 0.36f, 0.05f, darkCladding)
        for (s in -2..2) {
            val sx = s * (w * 0.085f)
            mt.addBox(sx, hy - 0.04f, fz + 0.025f, 0.032f, lowerH * 0.28f, 0.025f, if (spec.roundHeadlights) 0xFF475569.toInt() else chrome)
        }
        // Lower aggressive air intake splitter
        mt.addBox(0f, gc + 0.14f, fz + 0.01f, w * 0.78f, 0.12f, 0.06f, 0xFF0A0D12.toInt())

        // Headlight housings
        val hx = w * 0.36f
        if (spec.roundHeadlights) {
            mt.addBox(-hx, hy, fz, 0.24f, 0.24f, 0.05f, 0xFFF1F5F9.toInt())
            mt.addBox(hx, hy, fz, 0.24f, 0.24f, 0.05f, 0xFFF1F5F9.toInt())
        } else {
            mt.addBox(-hx, hy + 0.02f, fz, 0.36f, 0.10f, 0.05f, 0xFFE2E8F0.toInt())
            mt.addBox(hx, hy + 0.02f, fz, 0.36f, 0.10f, 0.05f, 0xFFE2E8F0.toInt())
        }

        // Rear taillight bar + Indian plates
        val rz = -halfL - 0.02f
        mt.addBox(-hx, hy + 0.04f, rz, 0.38f, 0.10f, 0.05f, 0xFF7F1D1D.toInt())
        mt.addBox(hx, hy + 0.04f, rz, 0.38f, 0.10f, 0.05f, 0xFF7F1D1D.toInt())
        mt.addBox(0f, gc + 0.26f, fz + 0.02f, 0.50f, 0.11f, 0.03f, 0xFFF4F6FA.toInt())
        mt.addBox(0f, gc + 0.40f, rz - 0.02f, 0.50f, 0.11f, 0.03f, 0xFFF4F6FA.toInt())

        if (detailed) {
            val my = gc + lowerH + 0.10f
            val mz = cFront - 0.22f
            mp.addBox(w * 0.52f, my, mz, 0.20f, 0.12f, 0.14f, paint)
            mp.addBox(-w * 0.52f, my, mz, 0.20f, 0.12f, 0.14f, paint)
            // Rear spoiler + twin chrome exhaust tips on performance & sedan specs
            if (spec.bodyStyle == BodyStyle.COUPE_SPORT || spec.bodyStyle == BodyStyle.SEDAN) {
                mt.addBox(0f, gc + lowerH + 0.16f, -halfL + 0.16f, w * 0.80f, 0.045f, 0.18f, darkCladding)
                mt.addBox(-w * 0.30f, gc + lowerH + 0.08f, -halfL + 0.16f, 0.05f, 0.14f, 0.09f, darkCladding)
                mt.addBox(w * 0.30f, gc + lowerH + 0.08f, -halfL + 0.16f, 0.05f, 0.14f, 0.09f, darkCladding)
                mt.addBox(-w * 0.30f, gc + 0.12f, rz - 0.03f, 0.18f, 0.075f, 0.06f, chrome)
                mt.addBox(w * 0.30f, gc + 0.12f, rz - 0.03f, 0.18f, 0.075f, 0.06f, chrome)
            }
        }
        return Triple(mp.build(), mg.build(), mt.build())
    }

    /** Multi-spoke alloy wheel with hollow radial tire, metallic brake disc & red caliper! */
    private fun buildWheelMesh(radius: Float, rimStyle: Int): GlMesh {
        val mb = MeshBuilder()
        val tireColor = 0xFF14161B.toInt()
        val rimColor = when (rimStyle) {
            1 -> 0xFF475569.toInt() // Gunmetal
            2 -> 0xFFE2E8F0.toInt() // Bright machined
            3 -> 0xFF27272A.toInt() // Beadlock black
            else -> 0xFFCBD5E1.toInt() // Classic silver alloy
        }
        val innerRim = radius * 0.65f
        mb.addHollowWheelRingX(0f, 0f, 0f, innerRim, radius, 0.28f, 18, tireColor)
        mb.addHollowWheelRingX(0f, 0f, 0f, innerRim - 0.03f, innerRim + 0.01f, 0.29f, 18, rimColor)
        // Metallic brake rotor disc inside wheel + red caliper
        mb.addCylinderX(0f, 0f, 0f, innerRim * 0.72f, 0.06f, 14, 0xFF64748B.toInt())
        mb.addBox(0f, innerRim * 0.56f, 0.02f, 0.14f, 0.10f, 0.12f, 0xFFDC2626.toInt())
        // Multi-spoke alloy pattern
        val spokeCount = if (rimStyle == 1) 10 else if (rimStyle == 2) 7 else 5
        for (i in 0 until spokeCount) {
            val ang = (2.0 * PI * i / spokeCount).toFloat()
            mb.addWheelSpokeX(0.08f, 0f, 0f, 0.05f, innerRim, ang, if (spokeCount >= 8) 0.028f else 0.044f, 0.04f, rimColor)
            mb.addWheelSpokeX(-0.08f, 0f, 0f, 0.05f, innerRim, ang, if (spokeCount >= 8) 0.028f else 0.044f, 0.04f, rimColor)
        }
        mb.addCylinderX(0f, 0f, 0f, 0.075f, 0.30f, 10, 0xFF1E293B.toInt())
        return mb.build()
    }

    private fun buildCockpitDashMesh(spec: VehicleSpec, trimIndex: Int, bodyPaint: Int): GlMesh {
        val mb = MeshBuilder()
        val intr = spec.interior
        val cw = intr.cabinWidth
        val cowlY = spec.groundClearance + intr.cowlHeight
        val dashZ = spec.length * 0.36f
        val dashDepth = 0.44f

        val dashColor = when (trimIndex) {
            1 -> 0xFF2D241C.toInt()
            2 -> 0xFF12151C.toInt()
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

        // Sloped sculpted hood visible through windshield
        mb.addFrustumBox(
            0f, spec.groundClearance + (spec.height - spec.groundClearance) * 0.47f, 0f, 0.08f,
            spec.width * 0.90f, spec.length * 0.48f, spec.length * 0.32f,
            spec.width * 0.80f, spec.length * 0.46f, spec.length * 0.33f,
            bodyPaint
        )
        // Dashboard deck
        mb.addBox(0f, cowlY - 0.16f, dashZ, cw, 0.36f, dashDepth, dashColor)
        mb.addBox(0f, cowlY - 0.08f, dashZ - dashDepth * 0.51f, cw * 0.96f, 0.045f, 0.03f, trimColor)
        mb.addBox(0f, cowlY - 0.115f, dashZ - dashDepth * 0.515f, cw * 0.94f, 0.015f, 0.02f, glow)

        val driverX = -cw * 0.22f
        val clusterY = cowlY + 0.04f
        val clusterZ = dashZ - dashDepth * 0.46f
        when (intr.clusterStyle) {
            ClusterStyle.DUAL_SCREEN_WIDE -> {
                mb.addBox(driverX * 0.55f, clusterY + 0.03f, clusterZ, cw * 0.56f, 0.18f, 0.07f, 0xFF0E1118.toInt())
                mb.addBox(driverX, clusterY + 0.03f, clusterZ - 0.038f, 0.34f, 0.13f, 0.01f, 0xFF1E3A5F.toInt())
                mb.addBox(0.06f, clusterY + 0.03f, clusterZ - 0.038f, 0.32f, 0.13f, 0.01f, 0xFF17253B.toInt())
            }
            ClusterStyle.CIRCULAR_RUGGED -> {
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
                mb.addBox(driverX, clusterY + 0.03f, clusterZ, 0.38f, 0.17f, 0.12f, 0xFF151922.toInt())
                mb.addBox(driverX - 0.09f, clusterY + 0.02f, clusterZ - 0.064f, 0.11f, 0.10f, 0.01f, 0xFF2B374B.toInt())
                mb.addBox(driverX + 0.09f, clusterY + 0.02f, clusterZ - 0.064f, 0.11f, 0.10f, 0.01f, 0xFF2B374B.toInt())
            }
        }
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
            VentStyle.HORIZONTAL_SLATS -> mb.addBox(0f, ventY - 0.02f, ventZ, cw * 0.90f, 0.04f, 0.02f, ventColor)
            VentStyle.RECTANGULAR -> {
                mb.addBox(-cw * 0.40f, ventY, ventZ, 0.12f, 0.06f, 0.025f, ventColor)
                mb.addBox(cw * 0.40f, ventY, ventZ, 0.12f, 0.06f, 0.025f, ventColor)
            }
        }
        if (intr.hasGrabBar) {
            mb.addBox(cw * 0.25f, cowlY - 0.02f, dashZ - dashDepth * 0.62f, 0.34f, 0.04f, 0.045f, 0xFF5A6577.toInt())
        }
        mb.addBox(0f, cowlY - 0.36f, dashZ - 0.48f, 0.26f, 0.26f, 0.92f, dashColor)
        mb.addBox(0f, cowlY - 0.22f, dashZ - 0.48f, 0.22f, 0.03f, 0.80f, trimColor)
        mb.addBox(-cw * 0.50f, cowlY - 0.18f, dashZ - 0.50f, 0.08f, 0.52f, 1.1f, dashColor)
        mb.addBox(cw * 0.50f, cowlY - 0.18f, dashZ - 0.50f, 0.08f, 0.52f, 1.1f, dashColor)
        mb.addBox(-cw * 0.46f, cowlY - 0.12f, dashZ - 0.50f, 0.03f, 0.08f, 0.90f, seatColor)
        mb.addBox(cw * 0.46f, cowlY - 0.12f, dashZ - 0.50f, 0.03f, 0.08f, 0.90f, seatColor)

        val topY = spec.groundClearance + (spec.height - spec.groundClearance) * 0.92f
        val pillarH = (topY - cowlY).coerceAtLeast(0.42f)
        mb.addBox(-cw * 0.48f, cowlY + pillarH * 0.48f, dashZ - 0.12f, 0.08f, pillarH, 0.09f, seatColor)
        mb.addBox(cw * 0.48f, cowlY + pillarH * 0.48f, dashZ - 0.12f, 0.08f, pillarH, 0.09f, seatColor)
        mb.addBox(0f, topY, dashZ - 0.16f, cw, 0.08f, 0.18f, seatColor)
        mb.addBox(0f, topY - 0.09f, dashZ - 0.19f, 0.03f, 0.09f, 0.03f, 0xFF1A1E26.toInt())
        mb.addBox(0f, topY - 0.13f, dashZ - 0.21f, 0.24f, 0.075f, 0.03f, 0xFF12161E.toInt())
        mb.addBox(0f, topY - 0.13f, dashZ - 0.228f, 0.21f, 0.055f, 0.01f, 0xFF334155.toInt())
        mb.addBox(-cw * 0.56f, cowlY + 0.06f, dashZ - 0.06f, 0.16f, 0.11f, 0.05f, 0xFF1E293B.toInt())
        mb.addBox(cw * 0.56f, cowlY + 0.06f, dashZ - 0.06f, 0.16f, 0.11f, 0.05f, 0xFF1E293B.toInt())
        return mb.build()
    }

    private fun buildSteeringWheelMesh(intr: com.example.data.model.InteriorSpec): GlMesh {
        val mb = MeshBuilder()
        val flatBottom = intr.wheelStyle == WheelStyle.SPOKE_3_SPORT
        val rimColor = if (intr.hasRedStitching) 0xFF1A1B20.toInt() else 0xFF1E222B.toInt()
        val spokeColor = intr.dashTrimHex.toInt()
        mb.addTorusZ(0f, 0f, 0f, 0.175f, 0.022f, 24, rimColor, flatBottom)
        if (flatBottom) mb.addBox(0f, 0.175f, 0.004f, 0.025f, 0.048f, 0.052f, 0xFFE63228.toInt())
        mb.addBox(0f, 0f, 0.005f, 0.11f, 0.095f, 0.05f, 0xFF1A1D24.toInt())
        mb.addBox(0f, 0f, -0.024f, 0.042f, 0.022f, 0.01f, 0xFFF5B82E.toInt())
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
            else -> mb.addBox(0f, -0.09f, 0f, 0.038f, 0.12f, 0.022f, spokeColor)
        }
        return mb.build()
    }

    private fun buildDriverArmMesh(isLeft: Boolean): GlMesh {
        val mb = MeshBuilder()
        val skin = 0xFFC6936B.toInt()
        val sleeve = 0xFF1F2A3F.toInt()
        val side = if (isLeft) 1f else -1f
        val handX = side * 0.172f
        mb.addBox(handX, 0.01f, -0.01f, 0.068f, 0.088f, 0.068f, skin)
        mb.addBox(handX + side * 0.09f, -0.09f, -0.22f, 0.072f, 0.078f, 0.34f, sleeve)
        mb.addBox(handX + side * 0.02f, -0.02f, -0.075f, 0.065f, 0.068f, 0.06f, skin)
        return mb.build()
    }

    private fun buildPedestrianMesh(): GlMesh {
        val mb = MeshBuilder()
        // Legs + torso + head
        mb.addBox(-0.11f, 0.42f, 0f, 0.16f, 0.84f, 0.18f, 0xFF1E293B.toInt())
        mb.addBox(0.11f, 0.42f, 0f, 0.16f, 0.84f, 0.18f, 0xFF1E293B.toInt())
        mb.addBox(0f, 1.12f, 0f, 0.46f, 0.62f, 0.24f, 0xFFCBD5E1.toInt())
        mb.addLowPolySphere(0f, 1.62f, 0f, 0.14f, 0.16f, 0.14f, 5, 8, 0xFFC6936B.toInt())
        return mb.build()
    }

    private fun stepPedestrians(dt: Float) {
        for (p in pedestrians) {
            if (p.axisX) {
                p.x += p.dir * p.speed * dt
                if (p.x > p.maxC || p.x < p.minC) p.dir = -p.dir
            } else {
                p.z += p.dir * p.speed * dt
                if (p.z > p.maxC || p.z < p.minC) p.dir = -p.dir
            }
        }
    }

    private fun drawPedestrians() {
        val mesh = pedestrianMesh ?: return
        val m = FloatArray(16)
        for (p in pedestrians) {
            val bob = abs(sin(animTime * 6.5f + p.phaseOffset)) * 0.06f
            Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, p.x, 0.14f + bob, p.z)
            val yaw = if (p.axisX) (if (p.dir > 0) 90f else 270f) else (if (p.dir > 0) 0f else 180f)
            Matrix.rotateM(m, 0, yaw, 0f, 1f, 0f)
            drawMesh(mesh, m, 0.12f, 0f, matType = 0)
        }
    }

    private fun buildIndianCityMeshes() {
        val ground = MeshBuilder()
        val road = MeshBuilder()
        val bld = MeshBuilder()
        val gls = MeshBuilder()
        val props = MeshBuilder()
        val half = WorldData.WORLD_HALF
        val rw = WorldData.ROAD_HALF_WIDTH

        // Ground plane (procedural grass noise in shader matType=5)
        ground.addQuad(-half - 45f, -0.05f, -half - 45f, half + 45f, -0.05f, -half - 45f, half + 45f, -0.05f, half + 45f, -half - 45f, -0.05f, half + 45f, 0f, 1f, 0f, 0xFF3E6B47.toInt())

        // Wide asphalt road network (matType=1 with grain + wet rain reflections)
        for (rc in WorldData.roadCenters) {
            road.addQuad(rc - rw, 0f, -half, rc + rw, 0f, -half, rc + rw, 0f, half, rc - rw, 0f, half, 0f, 1f, 0f, 0xFF282E38.toInt())
            props.addBox(rc - rw - 1.6f, 0.14f, 0f, 3.2f, 0.28f, half * 2f, 0xFF9EA4AD.toInt())
            props.addBox(rc + rw + 1.6f, 0.14f, 0f, 3.2f, 0.28f, half * 2f, 0xFF9EA4AD.toInt())
            road.addQuad(-half, 0.01f, rc - rw, half, 0.01f, rc - rw, half, 0.01f, rc + rw, -half, 0.01f, rc + rw, 0f, 1f, 0f, 0xFF282E38.toInt())
            props.addBox(0f, 0.13f, rc - rw - 1.6f, half * 2f, 0.26f, 3.2f, 0xFF9EA4AD.toInt())
            props.addBox(0f, 0.13f, rc + rw + 1.6f, half * 2f, 0.26f, 3.2f, 0xFF9EA4AD.toInt())

            var p = -half + 6f
            var toggle = 0
            while (p < half - 6f) {
                val atCross = WorldData.roadCenters.any { abs(p - it) < rw + 2f }
                if (!atCross) {
                    props.addQuad(rc - 0.16f, 0.025f, p, rc + 0.16f, 0.025f, p, rc + 0.16f, 0.025f, p + 4.5f, rc - 0.16f, 0.025f, p + 4.5f, 0f, 1f, 0f, 0xFFF5B82E.toInt())
                    props.addQuad(p, 0.03f, rc - 0.16f, p + 4.5f, 0.03f, rc - 0.16f, p + 4.5f, 0.03f, rc + 0.16f, p, 0.03f, rc + 0.16f, 0f, 1f, 0f, 0xFFF5B82E.toInt())
                    val curbCol = if (toggle % 2 == 0) 0xFFE63228.toInt() else 0xFFF4F6FA.toInt()
                    props.addBox(rc - rw - 0.12f, 0.20f, p + 2f, 0.35f, 0.26f, 4.2f, curbCol)
                    props.addBox(rc + rw + 0.12f, 0.20f, p + 2f, 0.35f, 0.26f, 4.2f, curbCol)
                }
                p += 7.5f
                toggle++
            }
        }

        // Grand Indian Arch Gate Monument
        val ax = WorldData.ARCH_X; val az = WorldData.ARCH_Z
        val sandstone = 0xFFD9B27F.toInt(); val sandDark = 0xFFB88B58.toInt()
        bld.addBox(ax - 11.2f, 10.5f, az, 4.8f, 21f, 6.2f, sandstone)
        bld.addBox(ax + 11.2f, 10.5f, az, 4.8f, 21f, 6.2f, sandstone)
        bld.addBox(ax, 21.5f, az, 28.0f, 5.2f, 6.6f, sandstone)
        bld.addBox(ax, 24.8f, az, 22.0f, 2.2f, 5.8f, sandDark)
        bld.addBox(ax, 26.6f, az, 14.0f, 1.8f, 4.8f, sandstone)
        bld.addBox(ax - 11.2f, 1.1f, az, 5.8f, 2.2f, 7.2f, sandDark)
        bld.addBox(ax + 11.2f, 1.1f, az, 5.8f, 2.2f, 7.2f, sandDark)

        // Fuel Station Canopy East Boulevard
        val fx = WorldData.FUEL_X; val fz = WorldData.FUEL_Z
        props.addBox(fx, 0.06f, fz, 18f, 0.12f, 24f, 0xFF505764.toInt())
        bld.addBox(fx, 5.8f, fz, 15f, 1.1f, 20f, 0xFFF4F6FA.toInt())
        props.addBox(fx, 6.45f, fz, 15.2f, 0.45f, 20.2f, 0xFFE63228.toInt())
        for ((px, pz) in listOf(Pair(-5f, -7f), Pair(5f, -7f), Pair(-5f, 7f), Pair(5f, 7f))) {
            props.addBox(fx + px, 2.9f, fz + pz, 0.6f, 5.8f, 0.6f, 0xFFCBD5E1.toInt())
        }
        props.addBox(fx, 1.1f, fz - 3f, 1.4f, 2.1f, 1.0f, 0xFFF5B82E.toInt())
        props.addBox(fx, 1.1f, fz + 3f, 1.4f, 2.1f, 1.0f, 0xFF16A34A.toInt())

        // City Buildings with separate reflective glass curtain-wall windows
        val awningPalette = listOf(0xFFE63228.toInt(), 0xFFF59E0B.toInt(), 0xFF0284C7.toInt(), 0xFF16A34A.toInt())
        var idxShop = 0
        for (b in WorldData.buildings) {
            if (b.z == WorldData.ARCH_Z && abs(b.x) < 15f) continue
            bld.addBox(b.x, b.height * 0.5f, b.z, b.halfW * 2f, b.height, b.halfD * 2f, b.colorHex)
            bld.addBox(b.x, b.height + 0.35f, b.z, b.halfW * 2.08f, 0.7f, b.halfD * 2.08f, 0xFF28303D.toInt())
            if (b.hasWindows) {
                var wy = 4.2f
                while (wy < b.height - 2.4f) {
                    gls.addBox(b.x, wy, b.z + b.halfD + 0.08f, b.halfW * 1.56f, 1.35f, 0.12f, 0xFF93C5FD.toInt(), 0.90f)
                    gls.addBox(b.x, wy, b.z - b.halfD - 0.08f, b.halfW * 1.56f, 1.35f, 0.12f, 0xFFFDE68A.toInt(), 0.85f)
                    wy += 4.5f
                }
            }
            if (b.height <= 24f && idxShop % 2 == 0) {
                props.addBox(b.x, 3.3f, b.z + b.halfD + 0.9f, b.halfW * 1.4f, 0.28f, 1.9f, awningPalette[idxShop % awningPalette.size])
            }
            idxShop++
        }

        // Organic layered canopy trees (replaced boxy cubes!)
        for (t in WorldData.trees) {
            val s = t.scale
            props.addCylinderY(t.x, 0f, t.z, 0.34f * s, 3.6f * s, 7, 0xFF5D4037.toInt(), topRadius = 0.18f * s)
            props.addLowPolySphere(t.x, 4.3f * s, t.z, 2.2f * s, 1.65f * s, 2.2f * s, 5, 9, 0xFF2E6B32.toInt())
            props.addLowPolySphere(t.x + 0.9f * s, 4.9f * s, t.z - 0.6f * s, 1.45f * s, 1.25f * s, 1.45f * s, 4, 8, 0xFF3E8E3E.toInt())
            props.addLowPolySphere(t.x - 0.8f * s, 5.2f * s, t.z + 0.5f * s, 1.35f * s, 1.2f * s, 1.35f * s, 4, 8, 0xFF4CAF50.toInt())
        }

        // Streetlight poles
        for (l in WorldData.lamps) {
            props.addCylinderY(l.x, 0f, l.z, 0.13f, 6.6f, 6, 0xFF334155.toInt(), topRadius = 0.08f)
            val dir = if (l.yawDeg < 180f) 1f else -1f
            props.addBox(l.x + dir * 0.9f, 6.55f, l.z, 1.9f, 0.16f, 0.16f, 0xFF475569.toInt())
            gls.addBox(l.x + dir * 1.65f, 6.42f, l.z, 0.55f, 0.16f, 0.28f, 0xFFFFE082.toInt())
        }

        // Elevated Flyover Bridge along West Avenue
        val fox = WorldData.FLYOVER_X
        bld.addBox(fox, 5.2f, 0f, 11.5f, 0.75f, 88f, 0xFF64748B.toInt())
        props.addBox(fox - 5.6f, 6.0f, 0f, 0.35f, 1.0f, 88f, 0xFFCBD5E1.toInt())
        props.addBox(fox + 5.6f, 6.0f, 0f, 0.35f, 1.0f, 88f, 0xFFCBD5E1.toInt())
        for (pz in listOf(-36f, -12f, 12f, 36f)) {
            bld.addBox(fox - 4.2f, 2.5f, pz, 1.2f, 5.0f, 1.2f, 0xFF94A3B8.toInt())
            bld.addBox(fox + 4.2f, 2.5f, pz, 1.2f, 5.0f, 1.2f, 0xFF94A3B8.toInt())
        }

        // Overhead Green Indian Highway Gantry Sign
        props.addBox(-rw - 1.2f, 4.4f, 18f, 0.5f, 8.8f, 0.5f, 0xFF475569.toInt())
        props.addBox(rw + 1.2f, 4.4f, 18f, 0.5f, 8.8f, 0.5f, 0xFF475569.toInt())
        props.addBox(0f, 8.2f, 18f, rw * 2f + 3f, 0.45f, 0.45f, 0xFF64748B.toInt())
        props.addBox(0f, 8.2f, 18.25f, 12f, 2.2f, 0.25f, 0xFF15803D.toInt())
        props.addBox(0f, 8.2f, 18.42f, 11.4f, 1.75f, 0.08f, 0xFFF8FAFC.toInt())

        // Central traffic signal poles
        for ((sx, sz) in listOf(Pair(rw + 1.1f, rw + 1.1f), Pair(-rw - 1.1f, -rw - 1.1f))) {
            props.addCylinderY(sx, 0f, sz, 0.14f, 5.2f, 6, 0xFF1E293B.toInt())
            props.addBox(sx, 4.9f, sz, 0.55f, 1.35f, 0.45f, 0xFF0F172A.toInt())
            gls.addBox(sx, 5.32f, sz + 0.24f, 0.28f, 0.28f, 0.08f, 0xFFEF4444.toInt())
            gls.addBox(sx, 4.9f, sz + 0.24f, 0.28f, 0.28f, 0.08f, 0xFFF59E0B.toInt())
            gls.addBox(sx, 4.48f, sz + 0.24f, 0.28f, 0.28f, 0.08f, 0xFF22C55E.toInt())
        }

        // Far Metropolitan Glass Skyscraper Skyline silhouettes
        val skylineX = listOf(-108f, -76f, -44f, -16f, 16f, 46f, 78f, 108f)
        for ((i, sx) in skylineX.withIndex()) {
            val sh = 46f + (i % 3) * 20f
            bld.addBox(sx, sh * 0.5f, -half + 6f, 18f, sh, 12f, if (i % 2 == 0) 0xFF334155.toInt() else 0xFF475569.toInt())
            gls.addBox(sx, sh * 0.55f, -half + 12.2f, 14f, sh * 0.65f, 0.3f, 0xFF93C5FD.toInt(), 0.72f)
        }

        // Perimeter walls
        bld.addBox(0f, 1.2f, -half, half * 2f, 2.4f, 2f, 0xFF334155.toInt())
        bld.addBox(0f, 1.2f, half, half * 2f, 2.4f, 2f, 0xFF334155.toInt())
        bld.addBox(-half, 1.2f, 0f, 2f, 2.4f, half * 2f, 0xFF334155.toInt())
        bld.addBox(half, 1.2f, 0f, 2f, 2.4f, half * 2f, 0xFF334155.toInt())

        terrainGroundMesh = ground.build()
        roadAsphaltMesh = road.build()
        worldBuildingsMesh = bld.build()
        worldGlassMesh = gls.build()
        worldPropsMesh = props.build()
    }

    /** Polished industrial automotive garage showroom matching reference Panel #10! */
    private fun buildShowroomMeshes() {
        val fl = MeshBuilder()
        val st = MeshBuilder()
        val lt = MeshBuilder()

        fl.addDiscY(0f, 0f, 0f, 26f, 40, 0xFF151C2B.toInt())
        fl.addCylinderY(0f, 0f, 0f, 3.85f, 0.08f, 36, 0xFF1E293B.toInt())

        // Glowing golden turntable ring + outer cyan ring + overhead LED softbox strips
        lt.addRingY(0f, 0.09f, 0f, 3.72f, 3.88f, 40, 0xFFFACC15.toInt(), 0.95f)
        lt.addRingY(0f, 0.025f, 0f, 6.7f, 6.9f, 40, 0xFF38BDF8.toInt(), 0.55f)
        for (lx in listOf(-2.8f, 0f, 2.8f)) {
            lt.addBox(lx, 5.2f, 0f, 0.35f, 0.12f, 7.6f, 0xFFF8FAFC.toInt())
        }

        // Curved studio wall pillars & ceiling frame
        for (i in 0 until 10) {
            val a = (i * 36.0) * (PI / 180.0)
            val px = (cos(a) * 11.2).toFloat()
            val pz = (sin(a) * 11.2).toFloat()
            st.addBox(px, 3.2f, pz, 0.72f, 6.4f, 0.72f, 0xFF1A243B.toInt())
            lt.addBox(px, 3.2f, pz, 0.18f, 5.2f, 0.76f, 0xFF38BDF8.toInt(), 0.7f)
        }
        st.addRingY(0f, 6.2f, 0f, 10.6f, 11.8f, 36, 0xFF0F172A.toInt())

        showroomFloorMesh = fl.build()
        showroomStructureMesh = st.build()
        showroomLightsMesh = lt.build()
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
        mb.addQuad(-2.1f, 0.04f, -3.3f, 2.1f, 0.04f, -3.3f, 2.1f, 0.04f, 3.3f, -2.1f, 0.04f, 3.3f, 0f, 1f, 0f, 0xFFFACC15.toInt(), 0.30f)
        mb.addBox(-2.0f, 0.07f, 0f, 0.22f, 0.06f, 6.6f, 0xFFFACC15.toInt())
        mb.addBox(2.0f, 0.07f, 0f, 0.22f, 0.06f, 6.6f, 0xFFFACC15.toInt())
        mb.addBox(0f, 0.07f, -3.2f, 4.2f, 0.06f, 0.22f, 0xFFFACC15.toInt())
        mb.addBox(0f, 0.07f, 3.2f, 4.2f, 0.06f, 0.22f, 0xFFFACC15.toInt())
        for ((cx, cz) in listOf(Pair(-2.35f, -3.45f), Pair(2.35f, -3.45f), Pair(-2.35f, 3.45f), Pair(2.35f, 3.45f))) {
            mb.addBox(cx, 0.06f, cz, 0.44f, 0.12f, 0.44f, 0xFF1F2937.toInt())
            mb.addCylinderY(cx, 0.12f, cz, 0.18f, 0.56f, 8, 0xFFF97316.toInt(), topRadius = 0.06f)
            mb.addCylinderY(cx, 0.34f, cz, 0.13f, 0.12f, 8, 0xFFF8FAFC.toInt(), topRadius = 0.10f)
        }
        return mb.build()
    }

    private fun buildHeadlightConeMesh(): GlMesh {
        val mb = MeshBuilder()
        mb.addTri(-0.7f, 0.02f, 2.2f, -3.4f, 0.02f, 15f, 0.2f, 0.02f, 15f, 0f, 1f, 0f, 0xFFFFF5CC.toInt(), 0.20f)
        mb.addTri(0.7f, 0.02f, 2.2f, -0.2f, 0.02f, 15f, 3.4f, 0.02f, 15f, 0f, 1f, 0f, 0xFFFFF5CC.toInt(), 0.20f)
        return mb.build()
    }

    private fun buildAiCarMeshes(style: Int): Pair<GlMesh, GlMesh> {
        return when (style) {
            2 -> { // City Bus
                val mp = MeshBuilder().apply {
                    addFrustumBox(0f, 0.38f, 0f, 2.35f, 2.42f, 3.8f, -3.8f, 2.34f, 3.7f, -3.75f, 0xFFD94A2A.toInt())
                }
                val mt = MeshBuilder().apply {
                    addBox(0f, 2.0f, 0f, 2.45f, 0.9f, 6.6f, 0xFF1B2B40.toInt())
                    addBox(0f, 2.75f, 0f, 2.38f, 0.22f, 7.4f, 0xFFF5F7FA.toInt())
                    addCylinderX(1.12f, 0.45f, 2.5f, 0.45f, 0.28f, 12, 0xFF14161B.toInt())
                    addCylinderX(-1.12f, 0.45f, 2.5f, 0.45f, 0.28f, 12, 0xFF14161B.toInt())
                    addCylinderX(1.12f, 0.45f, -2.5f, 0.45f, 0.28f, 12, 0xFF14161B.toInt())
                    addCylinderX(-1.12f, 0.45f, -2.5f, 0.45f, 0.28f, 12, 0xFF14161B.toInt())
                }
                Pair(mp.build(), mt.build())
            }
            3 -> { // Classic Indian Green/Yellow Auto-Rickshaw
                val mp = MeshBuilder().apply {
                    addBox(0f, 0.65f, 0f, 1.32f, 0.85f, 2.45f, 0xFF1B7A3E.toInt())
                    addFrustumBox(0f, 1.08f, 0f, 0.66f, 1.28f, 1.05f, -1.12f, 1.18f, 0.85f, -1.05f, 0xFFF5C518.toInt())
                }
                val mt = MeshBuilder().apply {
                    addCylinderX(0.62f, 0.24f, -0.82f, 0.24f, 0.16f, 10, 0xFF14161B.toInt())
                    addCylinderX(-0.62f, 0.24f, -0.82f, 0.24f, 0.16f, 10, 0xFF14161B.toInt())
                    addCylinderX(0f, 0.24f, 0.92f, 0.24f, 0.16f, 10, 0xFF14161B.toInt())
                }
                Pair(mp.build(), mt.build())
            }
            1 -> {
                val (p, _, t) = buildSculptedVehicleMeshes(VehicleCatalog.byId("creta"), 0xFF3E6598.toInt(), false)
                Pair(p, t)
            }
            else -> {
                val (p, _, t) = buildSculptedVehicleMeshes(VehicleCatalog.byId("dzire"), 0xFFE2E8F0.toInt(), false)
                Pair(p, t)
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
        private const val SKY_VERTEX_SHADER = """
            uniform mat4 uMvp;
            attribute vec3 aPos;
            varying vec3 vDir;
            void main() {
                vDir = normalize(aPos);
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val SKY_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uZenith;
            uniform vec3 uHorizon;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform float uTime;
            uniform float uNight;
            varying vec3 vDir;
            void main() {
                vec3 d = normalize(vDir);
                float h = clamp(d.y * 1.15, 0.001, 1.0);
                vec3 sky = mix(uHorizon, uZenith, pow(h, 0.65));

                // Sun / Moon disc + atmospheric Mie scattering glow
                vec3 sDir = normalize(uSunDir);
                float sunDot = max(dot(d, sDir), 0.001);
                float halo = pow(sunDot, 10.0) * 0.45 + pow(sunDot, 180.0) * 1.15;
                sky += uSunColor * halo;

                // Soft drifting procedural cloud wisps near horizon
                if (d.y > 0.04 && uNight < 0.5) {
                    vec2 cuv = d.xz / (d.y + 0.25) * 1.8 + vec2(uTime * 0.015, uTime * 0.008);
                    float c = sin(cuv.x * 2.1 + sin(cuv.y * 1.7)) * cos(cuv.y * 1.9 - cuv.x * 0.9);
                    float cloudMask = smoothstep(0.18, 0.72, c) * smoothstep(0.04, 0.26, d.y) * (1.0 - smoothstep(0.45, 0.85, d.y));
                    sky = mix(sky, mix(uHorizon, vec3(1.0, 0.96, 0.90), 0.55), cloudMask * 0.36);
                }

                // Subtle starfield at night
                if (uNight > 0.5 && d.y > 0.08) {
                    float st = fract(sin(dot(floor(d.xz * 120.0), vec2(12.9898, 78.233))) * 43758.5453);
                    if (st > 0.996) {
                        sky += vec3(0.9, 0.95, 1.0) * (st - 0.996) * 210.0 * smoothstep(0.08, 0.35, d.y);
                    }
                }
                gl_FragColor = vec4(sky, 1.0);
            }
        """

        private const val VERTEX_SHADER = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            attribute vec3 aPos;
            attribute vec3 aNorm;
            attribute vec4 aColor;
            varying vec3 vNormal;
            varying vec3 vWorldPos;
            varying vec4 vColor;
            varying float vDist;
            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                vWorldPos = worldPos.xyz;
                vNormal = normalize((uModel * vec4(aNorm, 0.0)).xyz);
                vColor = aColor;
                vec4 clip = uMvp * vec4(aPos, 1.0);
                vDist = clip.z;
                gl_Position = clip;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uCamPos;
            uniform vec3 uLightDir;
            uniform vec3 uLightColor;
            uniform float uAmbient;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uSkyZenith;
            uniform vec3 uSkyHorizon;
            uniform float uSpecPower;
            uniform float uEmissive;
            uniform int uMatType;
            uniform float uWetness;
            uniform float uTime;
            varying vec3 vNormal;
            varying vec3 vWorldPos;
            varying vec4 vColor;
            varying float vDist;

            float hash21(vec2 p) {
                p = fract(p * vec2(123.34, 456.21));
                p += dot(p, p + 45.32);
                return fract(p.x * p.y);
            }

            void main() {
                vec3 n = normalize(vNormal);
                vec3 l = normalize(uLightDir);
                vec3 v = normalize(uCamPos - vWorldPos);
                vec3 h = normalize(l + v);
                vec3 baseCol = vColor.rgb;

                // Procedural PBR-inspired surface micro-detail (no external blurry bitmaps)
                float roughSpec = 24.0;
                float envReflect = 0.0;

                if (uMatType == 1) {
                    // Asphalt road grain + tire wear + wet rain puddle reflections
                    float grain = hash21(floor(vWorldPos.xz * 7.5)) * 0.08 - 0.04;
                    float macro = sin(vWorldPos.x * 0.35) * cos(vWorldPos.z * 0.35) * 0.03;
                    baseCol += vec3(grain + macro);
                    float puddle = smoothstep(0.18, 0.55, sin(vWorldPos.x * 0.19) * cos(vWorldPos.z * 0.17 + 1.1)) * uWetness;
                    envReflect = 0.05 + puddle * 0.42;
                    roughSpec = 18.0 + puddle * 54.0;
                } else if (uMatType == 2) {
                    // Clearcoat metallic car paint with sky reflection & Fresnel rim!
                    envReflect = 0.34 * uSpecPower;
                    roughSpec = 64.0;
                } else if (uMatType == 3) {
                    // Automotive / skyscraper architectural glass
                    envReflect = 0.68;
                    roughSpec = 96.0;
                } else if (uMatType == 4) {
                    // Concrete / sandstone stucco grain
                    float plaster = hash21(floor(vWorldPos.xy * 1.4 + vWorldPos.z * 0.7)) * 0.05 - 0.025;
                    baseCol += vec3(plaster);
                } else if (uMatType == 5) {
                    // Grass/earth variation
                    float gVar = sin(vWorldPos.x * 0.14) * cos(vWorldPos.z * 0.16) * 0.06;
                    baseCol += vec3(gVar * 0.6, gVar, gVar * 0.4);
                }

                float diff = max(dot(n, l), 0.0);
                // Hemisphere sky/ground ambient bounce
                float hemi = n.y * 0.5 + 0.5;
                vec3 ambLight = mix(vec3(0.22, 0.20, 0.18), mix(uSkyHorizon, uSkyZenith, 0.5), hemi) * uAmbient;

                float spec = pow(max(dot(n, h), 0.001), roughSpec) * uSpecPower;
                float fresnel = pow(max(1.0 - max(dot(n, v), 0.0), 0.001), 3.6);

                // Fake sky-horizon environment reflection lookup
                vec3 refl = reflect(-v, n);
                vec3 envCol = mix(uSkyHorizon, uSkyZenith, clamp(refl.y * 1.4, 0.0, 1.0));
                if (refl.y < 0.0) envCol = mix(uSkyHorizon * 0.55, vec3(0.12, 0.14, 0.18), clamp(-refl.y * 2.5, 0.0, 1.0));

                vec3 lit = baseCol * (ambLight + uLightColor * diff * 0.86)
                    + uLightColor * spec * 0.65
                    + baseCol * uEmissive;

                // Blend realistic Fresnel environment reflections on paint, glass & wet asphalt
                if (envReflect > 0.01) {
                    float reflWeight = clamp(envReflect * (0.28 + 0.72 * fresnel), 0.0, 0.72);
                    lit = mix(lit, envCol, reflWeight);
                }

                float fogFactor = clamp(1.0 - exp(-pow(max(vDist, 0.001) * uFogDensity, 1.55)), 0.0, 1.0);
                vec3 finalCol = mix(lit, uFogColor, fogFactor);
                gl_FragColor = vec4(finalCol, vColor.a);
            }
        """
    }
}
