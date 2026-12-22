package com.example.engine

import com.example.data.model.TransmissionMode
import com.example.data.model.VehicleCatalog
import com.example.data.model.VehicleCustomization
import com.example.data.model.VehicleSpec
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class DrivingInput(
    val throttle: Float = 0f,
    val brake: Float = 0f,
    val steerTarget: Float = 0f, // -1 (left) to +1 (right)
    val handbrake: Boolean = false,
    val gearUpRequested: Boolean = false,
    val gearDownRequested: Boolean = false
)

data class VehicleState(
    val x: Float = 4.5f,
    val y: Float = 0f,
    val z: Float = 72f,
    val vx: Float = 0f,
    val vz: Float = 0f,
    val headingDeg: Float = 180f, // faces North (-Z toward Arch Gate)
    val speedMs: Float = 0f,
    val speedKmh: Float = 0f,
    val steerAngle: Float = 0f, // -1..+1 normalized visual steering
    val wheelSpinDeg: Float = 0f,
    val gear: Int = 1, // -1 = R, 0 = N, 1..6 = forward
    val rpm: Float = 850f,
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val bounceY: Float = 0f,
    val driftFactor: Float = 0f,
    val gearShiftAnim: Float = 0f, // 0..1 triggers driver right hand moving to shifter
    val isBraking: Boolean = false,
    val headlightsOn: Boolean = false,
    val leftIndicator: Boolean = false,
    val rightIndicator: Boolean = false,
    val hazardsOn: Boolean = false,
    val hornActive: Boolean = false,
    val collisionImpulse: Float = 0f,
    val collisionCount: Int = 0,
    val distanceTraveledM: Float = 0f,
    val fuelPercent: Float = 100f,
    val refuelActive: Boolean = false
)

class VehiclePhysicsEngine {
    val trafficCars: MutableList<AiTrafficCar> = WorldData.createInitialTraffic()

    fun resetTraffic() {
        trafficCars.clear()
        trafficCars.addAll(WorldData.createInitialTraffic())
    }

    fun step(
        state: VehicleState,
        input: DrivingInput,
        spec: VehicleSpec,
        custom: VehicleCustomization?,
        transmission: TransmissionMode,
        steerSensitivity: Float,
        dtRaw: Float
    ): VehicleState {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)

        val engineMult = 1f + ((custom?.engineLv ?: 1) - 1) * 0.11f
        val brakeMult = 1f + ((custom?.brakeLv ?: 1) - 1) * 0.12f
        val gripMult = 1f + ((custom?.handlingLv ?: 1) - 1) * 0.08f
        val suspMult = 1f + ((custom?.suspensionLv ?: 1) - 1) * 0.10f

        val maxSpeedMs = (spec.topSpeedKmh * engineMult) / 3.6f
        val accelRate = spec.accelForce * engineMult
        val brakeRate = spec.brakeForce * brakeMult

        // Smooth steering input
        val desiredSteer = (input.steerTarget * (0.7f + steerSensitivity * 0.5f)).coerceIn(-1f, 1f)
        val steerBlend = (dt * 7.5f).coerceIn(0f, 1f)
        val newSteer = state.steerAngle + (desiredSteer - state.steerAngle) * steerBlend

        val headingRad = state.headingDeg * (PI.toFloat() / 180f)
        val fx = sin(headingRad)
        val fz = cos(headingRad)
        // Right-hand perpendicular vector matching OpenGL Y-up rotation
        val rx = -cos(headingRad)
        val rz = sin(headingRad)

        var forwardVel = state.vx * fx + state.vz * fz
        var lateralVel = state.vx * rx + state.vz * rz

        // Gear management
        var gear = state.gear
        var shiftAnim = (state.gearShiftAnim - dt * 2.8f).coerceAtLeast(0f)

        if (transmission == TransmissionMode.MANUAL) {
            if (input.gearUpRequested && gear < spec.gears) {
                gear += 1
                shiftAnim = 1f
            } else if (input.gearDownRequested && gear > -1) {
                gear -= 1
                shiftAnim = 1f
            }
        } else {
            // Automatic transmission with smooth reverse switching when stopped/braking
            if (input.brake > 0.1f && forwardVel < 0.8f && input.throttle < 0.1f) {
                gear = -1
            } else if (input.throttle > 0.1f && forwardVel >= -0.8f) {
                val targetSpeedRatio = abs(forwardVel) / maxSpeedMs
                val autoGear = (1 + (targetSpeedRatio * spec.gears).toInt()).coerceIn(1, spec.gears)
                if (autoGear != gear) {
                    if (gear > 0 && abs(autoGear - gear) == 1) shiftAnim = 0.65f
                    gear = autoGear
                }
            } else if (abs(forwardVel) < 0.3f && input.brake < 0.1f && gear == -1) {
                gear = 1
            }
        }

        // Longitudinal acceleration & braking
        var accel = 0f
        val isBraking: Boolean
        if (gear == -1) {
            // Reverse gear: brake acts as reverse throttle in Auto, throttle reverses in Manual
            val revPower = if (transmission == TransmissionMode.AUTO) input.brake else input.throttle
            val stopPower = if (transmission == TransmissionMode.AUTO) input.throttle else input.brake
            if (revPower > 0.05f) {
                accel = -accelRate * 0.58f * revPower
            }
            if (stopPower > 0.05f && forwardVel < 0f) {
                accel += brakeRate * stopPower
            }
            isBraking = stopPower > 0.1f && forwardVel < -0.2f
        } else if (gear == 0) {
            if (input.brake > 0.05f) {
                accel = if (forwardVel > 0.2f) -brakeRate * input.brake else if (forwardVel < -0.2f) brakeRate * input.brake else 0f
            }
            isBraking = input.brake > 0.1f
        } else {
            val gearCapMs = maxSpeedMs * ((gear.toFloat() / spec.gears.toFloat()) * 0.78f + 0.28f)
            if (input.throttle > 0.05f && forwardVel < gearCapMs) {
                val torqueFactor = (1.0f - (forwardVel / (gearCapMs * 1.15f)) * 0.42f).coerceIn(0.35f, 1.1f)
                accel += accelRate * torqueFactor * input.throttle
            }
            if (input.brake > 0.05f) {
                if (forwardVel > 0.4f) {
                    accel -= brakeRate * input.brake
                } else if (transmission == TransmissionMode.AUTO) {
                    accel -= accelRate * 0.45f * input.brake
                }
            }
            isBraking = input.brake > 0.1f || input.handbrake
        }

        if (input.handbrake) {
            if (abs(forwardVel) > 0.4f) {
                accel -= kotlin.math.sign(forwardVel) * brakeRate * 0.85f
            } else {
                forwardVel *= 0.6f
            }
        }

        // Aerodynamic drag + rolling resistance
        val drag = 0.011f * forwardVel * abs(forwardVel)
        val rolling = 0.9f * forwardVel * if (input.throttle < 0.05f) 1.35f else 0.55f
        forwardVel += (accel - drag - rolling) * dt
        forwardVel = forwardVel.coerceIn(-maxSpeedMs * 0.35f, maxSpeedMs)

        if (abs(forwardVel) < 0.08f && input.throttle < 0.05f && input.brake < 0.05f) {
            forwardVel = 0f
        }

        // Lateral tire grip (reduced during handbrake for controlled drifting)
        val effectiveGrip = spec.grip * gripMult * if (input.handbrake) 0.22f else 1.0f
        lateralVel *= (1f - (effectiveGrip * 7.8f * dt).coerceIn(0f, 0.96f))

        // Steering rotation scaled smoothly with velocity
        val speedFactor = (abs(forwardVel) / 6.5f).coerceIn(0f, 1f)
        val highSpeedStabilize = 1f - (abs(forwardVel) / (maxSpeedMs * 1.6f)).coerceIn(0f, 0.42f)
        val reverseSign = if (forwardVel >= -0.05f) 1f else -1f
        val yawDelta = -newSteer * spec.turnRate * 46f * speedFactor * highSpeedStabilize * reverseSign * dt
        val newHeadingDeg = normalizeAngle(state.headingDeg + yawDelta)

        val newRad = newHeadingDeg * (PI.toFloat() / 180f)
        val nfx = sin(newRad)
        val nfz = cos(newRad)
        val nrx = -cos(newRad)
        val nrz = sin(newRad)

        var vx = nfx * forwardVel + nrx * lateralVel
        var vz = nfz * forwardVel + nrz * lateralVel

        var nx = state.x + vx * dt
        var nz = state.z + vz * dt

        // Collision checks against city boundaries, buildings & Arch pillars
        var impulse = 0f
        var hitCount = state.collisionCount
        val carRadius = (spec.width * 0.55f).coerceAtLeast(0.95f)

        val maxCoord = WorldData.WORLD_HALF - 4f
        if (nx > maxCoord || nx < -maxCoord) {
            nx = nx.coerceIn(-maxCoord, maxCoord)
            impulse = maxOf(impulse, abs(vx) * 0.5f)
            vx *= -0.35f
        }
        if (nz > maxCoord || nz < -maxCoord) {
            nz = nz.coerceIn(-maxCoord, maxCoord)
            impulse = maxOf(impulse, abs(vz) * 0.5f)
            vz *= -0.35f
        }

        for (b in WorldData.buildings) {
            val closestX = nx.coerceIn(b.x - b.halfW, b.x + b.halfW)
            val closestZ = nz.coerceIn(b.z - b.halfD, b.z + b.halfD)
            val dx = nx - closestX
            val dz = nz - closestZ
            val distSq = dx * dx + dz * dz
            if (distSq < carRadius * carRadius) {
                val dist = sqrt(distSq).coerceAtLeast(0.001f)
                val pen = carRadius - dist
                val px = dx / dist
                val pz = dz / dist
                nx += px * pen
                nz += pz * pen
                val vn = vx * px + vz * pz
                if (vn < 0f) {
                    impulse = maxOf(impulse, abs(vn))
                    vx -= 1.35f * vn * px
                    vz -= 1.35f * vn * pz
                    vx *= 0.65f
                    vz *= 0.65f
                }
            }
        }

        // Update AI traffic cars safely with lane following & gentle collision checks
        stepTraffic(dt)
        for (ai in trafficCars) {
            val dx = nx - ai.x
            val dz = nz - ai.z
            val minD = if (ai.style == 2) 3.2f else 2.2f
            val distSq = dx * dx + dz * dz
            if (distSq < minD * minD) {
                val dist = sqrt(distSq).coerceAtLeast(0.001f)
                val pen = minD - dist
                val px = dx / dist
                val pz = dz / dist
                nx += px * pen * 0.7f
                nz += pz * pen * 0.7f
                val relSpd = abs(vx) + abs(vz)
                impulse = maxOf(impulse, relSpd * 0.55f)
                vx *= 0.5f
                vz *= 0.5f
                ai.speed = (ai.speed * 0.35f).coerceAtLeast(0f)
            }
        }

        if (impulse > 2.6f) {
            hitCount += 1
        }

        val stepDist = sqrt((nx - state.x) * (nx - state.x) + (nz - state.z) * (nz - state.z))
        val speedMs = sqrt(vx * vx + vz * vz)
        val signedSpeedKmh = (if (forwardVel >= -0.05f) speedMs else -speedMs) * 3.6f

        // Suspension pitch (squat under accel, dive under brake) & roll (cornering lean)
        val targetPitch = (-accel * 0.22f / suspMult).coerceIn(-3.6f, 3.6f)
        val targetRoll = (newSteer * (abs(forwardVel) / 14f) * 3.2f / suspMult).coerceIn(-4.2f, 4.2f)
        val suspLerp = (dt * spec.suspensionStiff * suspMult).coerceIn(0f, 1f)
        val newPitch = state.pitchDeg + (targetPitch - state.pitchDeg) * suspLerp
        val newRoll = state.rollDeg + (targetRoll - state.rollDeg) * suspLerp
        val roadMicroBounce = sin((state.wheelSpinDeg * 0.08f).toDouble()).toFloat() * (speedMs / 35f) * 0.018f

        // RPM calculation
        val gearRatio = when {
            gear <= 0 -> 1f
            else -> gear.toFloat() / spec.gears.toFloat()
        }
        val rpmNormalized = if (gear == 0) {
            input.throttle * 0.78f
        } else {
            (abs(forwardVel) / (maxSpeedMs * (gearRatio * 0.78f + 0.26f))).coerceIn(0f, 1.05f)
        }
        val targetRpm = 850f + rpmNormalized * 5950f
        val newRpm = state.rpm + (targetRpm - state.rpm) * (dt * 8f).coerceIn(0f, 1f)

        val wheelCirc = (2f * PI.toFloat() * spec.wheelRadius).coerceAtLeast(1.2f)
        val wheelDeltaDeg = (forwardVel * dt / wheelCirc) * 360f
        val driftFactor = (abs(lateralVel) / 8f).coerceIn(0f, 1f)

        // Fuel consumption & petrol pump proximity auto-refill
        val distToPump = sqrt((nx - WorldData.FUEL_X) * (nx - WorldData.FUEL_X) + (nz - WorldData.FUEL_Z) * (nz - WorldData.FUEL_Z))
        val atPump = distToPump < 11.5f
        val fuelDelta = if (atPump) dt * 28f else -(0.06f + abs(input.throttle) * 0.28f) * dt
        val newFuel = (state.fuelPercent + fuelDelta).coerceIn(0f, 100f)

        return state.copy(
            x = nx,
            z = nz,
            vx = vx,
            vz = vz,
            headingDeg = newHeadingDeg,
            speedMs = speedMs,
            speedKmh = signedSpeedKmh,
            steerAngle = newSteer,
            wheelSpinDeg = (state.wheelSpinDeg + wheelDeltaDeg) % 360f,
            gear = gear,
            rpm = newRpm,
            pitchDeg = newPitch,
            rollDeg = newRoll,
            bounceY = roadMicroBounce,
            driftFactor = driftFactor,
            gearShiftAnim = shiftAnim,
            isBraking = isBraking,
            collisionImpulse = impulse,
            collisionCount = hitCount,
            distanceTraveledM = state.distanceTraveledM + stepDist,
            fuelPercent = newFuel,
            refuelActive = atPump && state.fuelPercent < 99.5f
        )
    }

    private fun stepTraffic(dt: Float) {
        for (ai in trafficCars) {
            // Smooth acceleration back toward cruise speed
            if (ai.speed < ai.targetSpeed) {
                ai.speed = (ai.speed + dt * 4f).coerceAtMost(ai.targetSpeed)
            }
            if (ai.laneAxisX) {
                ai.x += ai.direction * ai.speed * dt
                if (ai.x > ai.maxCoord) ai.x = ai.minCoord
                if (ai.x < ai.minCoord) ai.x = ai.maxCoord
            } else {
                ai.z += ai.direction * ai.speed * dt
                if (ai.z > ai.maxCoord) ai.z = ai.minCoord
                if (ai.z < ai.minCoord) ai.z = ai.maxCoord
            }
        }
    }

    companion object {
        fun normalizeAngle(deg: Float): Float {
            var a = deg % 360f
            if (a < 0f) a += 360f
            return a
        }
    }
}
