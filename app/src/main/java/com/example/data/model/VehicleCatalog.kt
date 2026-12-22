package com.example.data.model

enum class BodyStyle {
    SUV_BOXY,
    SUV_RUGGED,
    SUV_MODERN,
    HATCHBACK,
    SEDAN,
    MPV,
    COUPE_SPORT
}

enum class WheelStyle {
    SPOKE_4_RUGGED,
    SPOKE_3_SPORT,
    CLASSIC_ROUND,
    TWIN_SPOKE_MODERN
}

enum class ClusterStyle {
    ANALOG_TWIN,
    SEMI_DIGITAL,
    DUAL_SCREEN_WIDE,
    CIRCULAR_RUGGED
}

enum class ScreenStyle {
    COMPACT_DIN,
    FLOATING_TABLET,
    INTEGRATED_WIDE,
    PORTRAIT_VERTICAL
}

enum class VentStyle {
    RECTANGULAR,
    CIRCULAR_TURBINE,
    HORIZONTAL_SLATS
}

data class InteriorSpec(
    val variantLabel: String,
    val wheelStyle: WheelStyle,
    val clusterStyle: ClusterStyle,
    val screenStyle: ScreenStyle,
    val ventStyle: VentStyle,
    val dashPrimaryHex: Long,
    val dashTrimHex: Long,
    val seatHex: Long,
    val ambientGlowHex: Long,
    val cowlHeight: Float,
    val cabinWidth: Float,
    val hasGrabBar: Boolean = false,
    val hasWoodAccent: Boolean = false,
    val hasRedStitching: Boolean = false,
    val interiorNote: String
)

data class VehicleSpec(
    val id: String,
    val name: String,
    val segment: String,
    val bodyStyle: BodyStyle,
    val price: Int,
    val starterOwned: Boolean = false,
    val defaultPaintHex: String,
    // Physical exterior dimensions (meters)
    val length: Float,
    val width: Float,
    val height: Float,
    val groundClearance: Float,
    val wheelRadius: Float,
    val hoodRatio: Float,
    val cabinRatio: Float,
    val hasRoofRails: Boolean = false,
    val hasRearSpare: Boolean = false,
    val roundHeadlights: Boolean = false,
    // Unique handling & physics tuning
    val topSpeedKmh: Float,
    val accelForce: Float,
    val brakeForce: Float,
    val grip: Float,
    val turnRate: Float,
    val suspensionStiff: Float,
    val gears: Int,
    val enginePitchBase: Float,
    val interior: InteriorSpec
)

object VehicleCatalog {
    val paintSwatches: List<Pair<String, String>> = listOf(
        "#1A202E" to "Napoli Black",
        "#ECEFF4" to "Pearl White",
        "#D93025" to "Rage Red",
        "#1E56A0" to "Deep Ocean",
        "#4A5568" to "Steel Grey",
        "#B08968" to "Desert Bronze",
        "#1B4D3E" to "Forest Green",
        "#F59E0B" to "Sunburst Gold",
        "#7F1D1D" to "Burgundy Wine",
        "#0EA5E9" to "Electric Sky"
    )

    val rimStyleNames = listOf("Classic Alloy", "Twin 5-Spoke", "Machined Aero", "Off-Road Bead")
    val interiorTrimNames = listOf("Factory", "Walnut & Tan", "Carbon & Red")

    val all: List<VehicleSpec> = listOf(
        VehicleSpec(
            id = "scorpio_classic",
            name = "Scorpio Classic",
            segment = "Full-Size SUV",
            bodyStyle = BodyStyle.SUV_BOXY,
            price = 0,
            starterOwned = true,
            defaultPaintHex = "#1A202E",
            length = 4.46f, width = 1.85f, height = 1.92f,
            groundClearance = 0.34f, wheelRadius = 0.42f, hoodRatio = 0.30f, cabinRatio = 0.56f,
            hasRoofRails = true,
            topSpeedKmh = 165f, accelForce = 11.2f, brakeForce = 18f, grip = 0.86f,
            turnRate = 1.95f, suspensionStiff = 6.2f, gears = 6, enginePitchBase = 62f,
            interior = InteriorSpec(
                variantLabel = "Classic S11Inspired (2023)",
                wheelStyle = WheelStyle.SPOKE_4_RUGGED,
                clusterStyle = ClusterStyle.ANALOG_TWIN,
                screenStyle = ScreenStyle.INTEGRATED_WIDE,
                ventStyle = VentStyle.RECTANGULAR,
                dashPrimaryHex = 0xFF212630, dashTrimHex = 0xFFB8A27A, seatHex = 0xFFC5B494,
                ambientGlowHex = 0xFF38B6FF, cowlHeight = 0.92f, cabinWidth = 1.62f,
                hasWoodAccent = true,
                interiorNote = "Original stylized 3D cabin inspired by classic upright SUV layout (dual-tone beige trim, twin-dial cluster, upright dash)."
            )
        ),
        VehicleSpec(
            id = "alto_800",
            name = "Alto 800",
            segment = "City Hatchback",
            bodyStyle = BodyStyle.HATCHBACK,
            price = 0,
            starterOwned = true,
            defaultPaintHex = "#ECEFF4",
            length = 3.45f, width = 1.54f, height = 1.48f,
            groundClearance = 0.22f, wheelRadius = 0.31f, hoodRatio = 0.25f, cabinRatio = 0.58f,
            topSpeedKmh = 132f, accelForce = 8.4f, brakeForce = 16f, grip = 0.92f,
            turnRate = 2.45f, suspensionStiff = 7.4f, gears = 5, enginePitchBase = 88f,
            interior = InteriorSpec(
                variantLabel = "LXi Inspired (2022)",
                wheelStyle = WheelStyle.CLASSIC_ROUND,
                clusterStyle = ClusterStyle.SEMI_DIGITAL,
                screenStyle = ScreenStyle.COMPACT_DIN,
                ventStyle = VentStyle.RECTANGULAR,
                dashPrimaryHex = 0xFF2F343D, dashTrimHex = 0xFF9EA6B5, seatHex = 0xFF474E5B,
                ambientGlowHex = 0xFFF5B82E, cowlHeight = 0.72f, cabinWidth = 1.34f,
                interiorNote = "Original stylized 3D cabin inspired by compact entry hatchback (slim grey cowl, silver bezel, manual floor console)."
            )
        ),
        VehicleSpec(
            id = "thar_4x4",
            name = "Thar 4x4",
            segment = "Off-Road 4x4",
            bodyStyle = BodyStyle.SUV_RUGGED,
            price = 9500,
            defaultPaintHex = "#D93025",
            length = 3.98f, width = 1.84f, height = 1.86f,
            groundClearance = 0.42f, wheelRadius = 0.44f, hoodRatio = 0.34f, cabinRatio = 0.50f,
            hasRearSpare = true, roundHeadlights = true,
            topSpeedKmh = 152f, accelForce = 10.6f, brakeForce = 17f, grip = 0.88f,
            turnRate = 2.08f, suspensionStiff = 5.4f, gears = 6, enginePitchBase = 58f,
            interior = InteriorSpec(
                variantLabel = "LX Hard-Top Inspired (2024)",
                wheelStyle = WheelStyle.SPOKE_4_RUGGED,
                clusterStyle = ClusterStyle.CIRCULAR_RUGGED,
                screenStyle = ScreenStyle.COMPACT_DIN,
                ventStyle = VentStyle.CIRCULAR_TURBINE,
                dashPrimaryHex = 0xFF1A1D22, dashTrimHex = 0xFF4C5566, seatHex = 0xFF2A2E35,
                ambientGlowHex = 0xFFE63228, cowlHeight = 0.90f, cabinWidth = 1.58f,
                hasGrabBar = true,
                interiorNote = "Original stylized 3D cabin inspired by rugged 4x4 (exposed passenger grab bar, turbine vents, weather-tough flat dash)."
            )
        ),
        VehicleSpec(
            id = "scorpio_n",
            name = "Scorpio-N",
            segment = "Modern SUV",
            bodyStyle = BodyStyle.SUV_MODERN,
            price = 14000,
            defaultPaintHex = "#1B4D3E",
            length = 4.66f, width = 1.92f, height = 1.86f,
            groundClearance = 0.32f, wheelRadius = 0.41f, hoodRatio = 0.31f, cabinRatio = 0.54f,
            hasRoofRails = true,
            topSpeedKmh = 185f, accelForce = 13.0f, brakeForce = 20f, grip = 0.90f,
            turnRate = 2.00f, suspensionStiff = 6.8f, gears = 6, enginePitchBase = 56f,
            interior = InteriorSpec(
                variantLabel = "Z8L Inspired (2024)",
                wheelStyle = WheelStyle.TWIN_SPOKE_MODERN,
                clusterStyle = ClusterStyle.SEMI_DIGITAL,
                screenStyle = ScreenStyle.INTEGRATED_WIDE,
                ventStyle = VentStyle.RECTANGULAR,
                dashPrimaryHex = 0xFF1C1714, dashTrimHex = 0xFF7B4A2F, seatHex = 0xFF6B3F26,
                ambientGlowHex = 0xFF38B6FF, cowlHeight = 0.91f, cabinWidth = 1.68f,
                hasWoodAccent = true,
                interiorNote = "Original stylized 3D cabin inspired by modern body-on-frame SUV (coffee-black dual tone, brushed metal wings)."
            )
        ),
        VehicleSpec(
            id = "bolero_neo",
            name = "Bolero Neo",
            segment = "Utility SUV",
            bodyStyle = BodyStyle.SUV_BOXY,
            price = 7000,
            defaultPaintHex = "#ECEFF4",
            length = 3.99f, width = 1.79f, height = 1.82f,
            groundClearance = 0.31f, wheelRadius = 0.38f, hoodRatio = 0.30f, cabinRatio = 0.56f,
            hasRearSpare = true,
            topSpeedKmh = 148f, accelForce = 9.5f, brakeForce = 16.5f, grip = 0.85f,
            turnRate = 1.98f, suspensionStiff = 6.0f, gears = 5, enginePitchBase = 60f,
            interior = InteriorSpec(
                variantLabel = "N10 Inspired (2023)",
                wheelStyle = WheelStyle.SPOKE_4_RUGGED,
                clusterStyle = ClusterStyle.ANALOG_TWIN,
                screenStyle = ScreenStyle.COMPACT_DIN,
                ventStyle = VentStyle.RECTANGULAR,
                dashPrimaryHex = 0xFF282D36, dashTrimHex = 0xFF9E9178, seatHex = 0xFFACA08A,
                ambientGlowHex = 0xFFF5B82E, cowlHeight = 0.88f, cabinWidth = 1.56f,
                interiorNote = "Original stylized 3D cabin inspired by compact utility SUV (straight-edge cowl, sturdy shifter, high seating)."
            )
        ),
        VehicleSpec(
            id = "swift",
            name = "Swift",
            segment = "Sport Hatchback",
            bodyStyle = BodyStyle.HATCHBACK,
            price = 5500,
            defaultPaintHex = "#D93025",
            length = 3.86f, width = 1.73f, height = 1.52f,
            groundClearance = 0.21f, wheelRadius = 0.34f, hoodRatio = 0.26f, cabinRatio = 0.54f,
            topSpeedKmh = 172f, accelForce = 12.1f, brakeForce = 19.5f, grip = 0.96f,
            turnRate = 2.40f, suspensionStiff = 8.4f, gears = 5, enginePitchBase = 76f,
            interior = InteriorSpec(
                variantLabel = "ZXi+ Inspired (2024)",
                wheelStyle = WheelStyle.SPOKE_3_SPORT,
                clusterStyle = ClusterStyle.ANALOG_TWIN,
                screenStyle = ScreenStyle.FLOATING_TABLET,
                ventStyle = VentStyle.CIRCULAR_TURBINE,
                dashPrimaryHex = 0xFF191D26, dashTrimHex = 0xFFC5CCD8, seatHex = 0xFF252A36,
                ambientGlowHex = 0xFFE63228, cowlHeight = 0.78f, cabinWidth = 1.48f,
                hasRedStitching = true,
                interiorNote = "Original stylized 3D cabin inspired by sporty hatch (flat-bottom steering, tilted driver console, red-lit twin pods)."
            )
        ),
        VehicleSpec(
            id = "baleno",
            name = "Baleno",
            segment = "Premium Hatch",
            bodyStyle = BodyStyle.HATCHBACK,
            price = 6800,
            defaultPaintHex = "#1E56A0",
            length = 3.99f, width = 1.74f, height = 1.50f,
            groundClearance = 0.21f, wheelRadius = 0.34f, hoodRatio = 0.27f, cabinRatio = 0.54f,
            topSpeedKmh = 175f, accelForce = 12.0f, brakeForce = 19f, grip = 0.95f,
            turnRate = 2.34f, suspensionStiff = 8.0f, gears = 5, enginePitchBase = 74f,
            interior = InteriorSpec(
                variantLabel = "Alpha Inspired (2024)",
                wheelStyle = WheelStyle.SPOKE_3_SPORT,
                clusterStyle = ClusterStyle.SEMI_DIGITAL,
                screenStyle = ScreenStyle.FLOATING_TABLET,
                ventStyle = VentStyle.RECTANGULAR,
                dashPrimaryHex = 0xFF151E30, dashTrimHex = 0xFFAAB8CE, seatHex = 0xFF1C273D,
                ambientGlowHex = 0xFF38B6FF, cowlHeight = 0.78f, cabinWidth = 1.50f,
                interiorNote = "Original stylized 3D cabin inspired by navy/silver premium hatchback with floating wide display."
            )
        ),
        VehicleSpec(
            id = "dzire",
            name = "Dzire",
            segment = "Compact Sedan",
            bodyStyle = BodyStyle.SEDAN,
            price = 6500,
            defaultPaintHex = "#4A5568",
            length = 3.99f, width = 1.73f, height = 1.52f,
            groundClearance = 0.21f, wheelRadius = 0.34f, hoodRatio = 0.26f, cabinRatio = 0.48f,
            topSpeedKmh = 174f, accelForce = 11.8f, brakeForce = 19f, grip = 0.94f,
            turnRate = 2.28f, suspensionStiff = 7.8f, gears = 5, enginePitchBase = 75f,
            interior = InteriorSpec(
                variantLabel = "ZXi+ Inspired (2024)",
                wheelStyle = WheelStyle.SPOKE_3_SPORT,
                clusterStyle = ClusterStyle.ANALOG_TWIN,
                screenStyle = ScreenStyle.FLOATING_TABLET,
                ventStyle = VentStyle.RECTANGULAR,
                dashPrimaryHex = 0xFF28221E, dashTrimHex = 0xFFA56D43, seatHex = 0xFFD2C5B0,
                ambientGlowHex = 0xFFF5B82E, cowlHeight = 0.78f, cabinWidth = 1.50f,
                hasWoodAccent = true,
                interiorNote = "Original stylized 3D cabin inspired by compact sedan (warm beige cabin with wood accent strip)."
            )
        ),
        VehicleSpec(
            id = "creta",
            name = "Creta",
            segment = "Urban SUV",
            bodyStyle = BodyStyle.SUV_MODERN,
            price = 12500,
            defaultPaintHex = "#ECEFF4",
            length = 4.33f, width = 1.79f, height = 1.64f,
            groundClearance = 0.26f, wheelRadius = 0.37f, hoodRatio = 0.28f, cabinRatio = 0.54f,
            hasRoofRails = true,
            topSpeedKmh = 190f, accelForce = 13.5f, brakeForce = 20.5f, grip = 0.93f,
            turnRate = 2.20f, suspensionStiff = 7.6f, gears = 6, enginePitchBase = 68f,
            interior = InteriorSpec(
                variantLabel = "SX(O) Inspired (2024)",
                wheelStyle = WheelStyle.TWIN_SPOKE_MODERN,
                clusterStyle = ClusterStyle.DUAL_SCREEN_WIDE,
                screenStyle = ScreenStyle.INTEGRATED_WIDE,
                ventStyle = VentStyle.HORIZONTAL_SLATS,
                dashPrimaryHex = 0xFF202530, dashTrimHex = 0xFFB0BCCF, seatHex = 0xFFCFC8BA,
                ambientGlowHex = 0xFF38B6FF, cowlHeight = 0.84f, cabinWidth = 1.58f,
                interiorNote = "Original stylized 3D cabin inspired by urban crossover (panoramic twin-screen panel & slatted vents)."
            )
        ),
        VehicleSpec(
            id = "i20",
            name = "i20 N-Spec",
            segment = "Hot Hatch",
            bodyStyle = BodyStyle.HATCHBACK,
            price = 9000,
            defaultPaintHex = "#0EA5E9",
            length = 3.99f, width = 1.77f, height = 1.50f,
            groundClearance = 0.20f, wheelRadius = 0.34f, hoodRatio = 0.27f, cabinRatio = 0.53f,
            topSpeedKmh = 195f, accelForce = 14.2f, brakeForce = 21.5f, grip = 0.98f,
            turnRate = 2.48f, suspensionStiff = 8.9f, gears = 6, enginePitchBase = 80f,
            interior = InteriorSpec(
                variantLabel = "Sport Line Inspired (2024)",
                wheelStyle = WheelStyle.SPOKE_3_SPORT,
                clusterStyle = ClusterStyle.DUAL_SCREEN_WIDE,
                screenStyle = ScreenStyle.FLOATING_TABLET,
                ventStyle = VentStyle.HORIZONTAL_SLATS,
                dashPrimaryHex = 0xFF151821, dashTrimHex = 0xFFE63228, seatHex = 0xFF1F232E,
                ambientGlowHex = 0xFFE63228, cowlHeight = 0.77f, cabinWidth = 1.52f,
                hasRedStitching = true,
                interiorNote = "Original stylized 3D cabin inspired by hot hatch (full-width horizontal slats, crimson highlights)."
            )
        ),
        VehicleSpec(
            id = "verna",
            name = "Verna",
            segment = "Executive Sedan",
            bodyStyle = BodyStyle.SEDAN,
            price = 13500,
            defaultPaintHex = "#1A202E",
            length = 4.53f, width = 1.76f, height = 1.47f,
            groundClearance = 0.20f, wheelRadius = 0.34f, hoodRatio = 0.30f, cabinRatio = 0.46f,
            topSpeedKmh = 210f, accelForce = 15.0f, brakeForce = 22f, grip = 0.97f,
            turnRate = 2.32f, suspensionStiff = 8.5f, gears = 6, enginePitchBase = 72f,
            interior = InteriorSpec(
                variantLabel = "Turbo SX Inspired (2024)",
                wheelStyle = WheelStyle.TWIN_SPOKE_MODERN,
                clusterStyle = ClusterStyle.DUAL_SCREEN_WIDE,
                screenStyle = ScreenStyle.INTEGRATED_WIDE,
                ventStyle = VentStyle.HORIZONTAL_SLATS,
                dashPrimaryHex = 0xFF141822, dashTrimHex = 0xFF38B6FF, seatHex = 0xFF212633,
                ambientGlowHex = 0xFF38B6FF, cowlHeight = 0.76f, cabinWidth = 1.55f,
                interiorNote = "Original stylized 3D cabin inspired by futuristic sedan (wrap-around twin screens & cyan ambient strip)."
            )
        ),
        VehicleSpec(
            id = "nexon",
            name = "Nexon",
            segment = "Compact SUV",
            bodyStyle = BodyStyle.SUV_MODERN,
            price = 10500,
            defaultPaintHex = "#F59E0B",
            length = 3.99f, width = 1.80f, height = 1.61f,
            groundClearance = 0.27f, wheelRadius = 0.36f, hoodRatio = 0.27f, cabinRatio = 0.55f,
            hasRoofRails = true,
            topSpeedKmh = 178f, accelForce = 12.8f, brakeForce = 19.5f, grip = 0.92f,
            turnRate = 2.25f, suspensionStiff = 7.4f, gears = 6, enginePitchBase = 70f,
            interior = InteriorSpec(
                variantLabel = "Fearless Inspired (2024)",
                wheelStyle = WheelStyle.TWIN_SPOKE_MODERN,
                clusterStyle = ClusterStyle.DUAL_SCREEN_WIDE,
                screenStyle = ScreenStyle.FLOATING_TABLET,
                ventStyle = VentStyle.RECTANGULAR,
                dashPrimaryHex = 0xFF1A1F2B, dashTrimHex = 0xFF8B9AB5, seatHex = 0xFF293040,
                ambientGlowHex = 0xFFF5B82E, cowlHeight = 0.82f, cabinWidth = 1.56f,
                interiorNote = "Original stylized 3D cabin inspired by coupe-roof compact SUV (layered floating tablet & digital pod)."
            )
        ),
        VehicleSpec(
            id = "harrier",
            name = "Harrier",
            segment = "Flagship SUV",
            bodyStyle = BodyStyle.SUV_MODERN,
            price = 16500,
            defaultPaintHex = "#4A5568",
            length = 4.60f, width = 1.92f, height = 1.72f,
            groundClearance = 0.28f, wheelRadius = 0.40f, hoodRatio = 0.31f, cabinRatio = 0.52f,
            hasRoofRails = true,
            topSpeedKmh = 194f, accelForce = 13.8f, brakeForce = 21f, grip = 0.91f,
            turnRate = 2.04f, suspensionStiff = 6.9f, gears = 6, enginePitchBase = 54f,
            interior = InteriorSpec(
                variantLabel = "Empowered Inspired (2024)",
                wheelStyle = WheelStyle.TWIN_SPOKE_MODERN,
                clusterStyle = ClusterStyle.DUAL_SCREEN_WIDE,
                screenStyle = ScreenStyle.FLOATING_TABLET,
                ventStyle = VentStyle.RECTANGULAR,
                dashPrimaryHex = 0xFF1E222A, dashTrimHex = 0xFF9C6644, seatHex = 0xFF6F4E37,
                ambientGlowHex = 0xFFF5B82E, cowlHeight = 0.89f, cabinWidth = 1.66f,
                hasWoodAccent = true,
                interiorNote = "Original stylized 3D cabin inspired by flagship SUV (broad oak-accent dash & high commanding cowl)."
            )
        ),
        VehicleSpec(
            id = "safari",
            name = "Safari",
            segment = "7-Seat SUV",
            bodyStyle = BodyStyle.SUV_BOXY,
            price = 18500,
            defaultPaintHex = "#1E56A0",
            length = 4.67f, width = 1.92f, height = 1.79f,
            groundClearance = 0.28f, wheelRadius = 0.40f, hoodRatio = 0.30f, cabinRatio = 0.57f,
            hasRoofRails = true,
            topSpeedKmh = 188f, accelForce = 13.2f, brakeForce = 20.5f, grip = 0.89f,
            turnRate = 1.96f, suspensionStiff = 6.5f, gears = 6, enginePitchBase = 53f,
            interior = InteriorSpec(
                variantLabel = "Accomplished Inspired (2024)",
                wheelStyle = WheelStyle.TWIN_SPOKE_MODERN,
                clusterStyle = ClusterStyle.DUAL_SCREEN_WIDE,
                screenStyle = ScreenStyle.FLOATING_TABLET,
                ventStyle = VentStyle.RECTANGULAR,
                dashPrimaryHex = 0xFF1C2333, dashTrimHex = 0xFFC5CCD8, seatHex = 0xFFE2E6EE,
                ambientGlowHex = 0xFF38B6FF, cowlHeight = 0.90f, cabinWidth = 1.68f,
                interiorNote = "Original stylized 3D cabin inspired by 3-row touring SUV (ivory-grey layered cabin & wide console)."
            )
        ),
        VehicleSpec(
            id = "fortuner",
            name = "Fortuner",
            segment = "Luxury SUV",
            bodyStyle = BodyStyle.SUV_MODERN,
            price = 25000,
            defaultPaintHex = "#ECEFF4",
            length = 4.79f, width = 1.86f, height = 1.84f,
            groundClearance = 0.33f, wheelRadius = 0.42f, hoodRatio = 0.33f, cabinRatio = 0.53f,
            hasRoofRails = true,
            topSpeedKmh = 198f, accelForce = 14.6f, brakeForce = 22f, grip = 0.90f,
            turnRate = 1.95f, suspensionStiff = 6.6f, gears = 6, enginePitchBase = 50f,
            interior = InteriorSpec(
                variantLabel = "Legender Inspired (2024)",
                wheelStyle = WheelStyle.SPOKE_4_RUGGED,
                clusterStyle = ClusterStyle.ANALOG_TWIN,
                screenStyle = ScreenStyle.INTEGRATED_WIDE,
                ventStyle = VentStyle.RECTANGULAR,
                dashPrimaryHex = 0xFF17191F, dashTrimHex = 0xFF7D2E2E, seatHex = 0xFF6B2626,
                ambientGlowHex = 0xFFE63228, cowlHeight = 0.93f, cabinWidth = 1.66f,
                hasWoodAccent = true,
                interiorNote = "Original stylized 3D cabin inspired by full-size ladder-frame SUV (maroon-black leather & broad console)."
            )
        ),
        VehicleSpec(
            id = "innova_crysta",
            name = "Innova Crysta",
            segment = "Touring MPV",
            bodyStyle = BodyStyle.MPV,
            price = 15500,
            defaultPaintHex = "#B08968",
            length = 4.73f, width = 1.83f, height = 1.79f,
            groundClearance = 0.25f, wheelRadius = 0.37f, hoodRatio = 0.24f, cabinRatio = 0.62f,
            topSpeedKmh = 180f, accelForce = 12.2f, brakeForce = 19.5f, grip = 0.91f,
            turnRate = 1.98f, suspensionStiff = 6.4f, gears = 6, enginePitchBase = 55f,
            interior = InteriorSpec(
                variantLabel = "ZX Touring Inspired (2024)",
                wheelStyle = WheelStyle.SPOKE_4_RUGGED,
                clusterStyle = ClusterStyle.SEMI_DIGITAL,
                screenStyle = ScreenStyle.INTEGRATED_WIDE,
                ventStyle = VentStyle.RECTANGULAR,
                dashPrimaryHex = 0xFF211E1C, dashTrimHex = 0xFFA47148, seatHex = 0xFFC59B6D,
                ambientGlowHex = 0xFF38B6FF, cowlHeight = 0.86f, cabinWidth = 1.64f,
                hasWoodAccent = true,
                interiorNote = "Original stylized 3D cabin inspired by highway touring MPV (sweeping asymmetric dash & wood trim)."
            )
        ),
        VehicleSpec(
            id = "m5_gt_spec",
            name = "Bavaria M-Spec",
            segment = "Performance Sedan",
            bodyStyle = BodyStyle.SEDAN,
            price = 0,
            starterOwned = true,
            defaultPaintHex = "#101B2E",
            length = 4.96f, width = 1.90f, height = 1.46f,
            groundClearance = 0.19f, wheelRadius = 0.36f, hoodRatio = 0.33f, cabinRatio = 0.45f,
            topSpeedKmh = 250f, accelForce = 17.5f, brakeForce = 24f, grip = 0.99f,
            turnRate = 2.40f, suspensionStiff = 9.0f, gears = 6, enginePitchBase = 52f,
            interior = InteriorSpec(
                variantLabel = "M-Performance Inspired (2024)",
                wheelStyle = WheelStyle.SPOKE_3_SPORT,
                clusterStyle = ClusterStyle.DUAL_SCREEN_WIDE,
                screenStyle = ScreenStyle.INTEGRATED_WIDE,
                ventStyle = VentStyle.HORIZONTAL_SLATS,
                dashPrimaryHex = 0xFF141820, dashTrimHex = 0xFF2563EB, seatHex = 0xFF1E222B,
                ambientGlowHex = 0xFF38B6FF, cowlHeight = 0.74f, cabinWidth = 1.62f,
                hasRedStitching = true,
                interiorNote = "Original stylized 3D cabin inspired by German sports sedan (curved dual display, thick flat-bottom wheel, ambient strips)."
            )
        ),
        VehicleSpec(
            id = "c63_v8_spec",
            name = "Stuttgart C-Spec",
            segment = "Luxury Coupe",
            bodyStyle = BodyStyle.COUPE_SPORT,
            price = 28000,
            defaultPaintHex = "#E2E8F0",
            length = 4.75f, width = 1.88f, height = 1.40f,
            groundClearance = 0.18f, wheelRadius = 0.35f, hoodRatio = 0.34f, cabinRatio = 0.43f,
            topSpeedKmh = 248f, accelForce = 17.0f, brakeForce = 23.5f, grip = 0.98f,
            turnRate = 2.44f, suspensionStiff = 9.1f, gears = 6, enginePitchBase = 48f,
            interior = InteriorSpec(
                variantLabel = "AMG-Line Inspired (2024)",
                wheelStyle = WheelStyle.TWIN_SPOKE_MODERN,
                clusterStyle = ClusterStyle.CIRCULAR_RUGGED,
                screenStyle = ScreenStyle.PORTRAIT_VERTICAL,
                ventStyle = VentStyle.CIRCULAR_TURBINE,
                dashPrimaryHex = 0xFF14161D, dashTrimHex = 0xFFD93025, seatHex = 0xFF231F26,
                ambientGlowHex = 0xFFE63228, cowlHeight = 0.72f, cabinWidth = 1.58f,
                hasRedStitching = true,
                interiorNote = "Original stylized 3D cabin inspired by luxury coupe (portrait center touchscreen, turbine air vents, sport steering)."
            )
        ),
        VehicleSpec(
            id = "rs7_aero_spec",
            name = "Ingolstadt RS-Spec",
            segment = "Grand Tourer",
            bodyStyle = BodyStyle.COUPE_SPORT,
            price = 32000,
            defaultPaintHex = "#D93025",
            length = 5.00f, width = 1.95f, height = 1.42f,
            groundClearance = 0.18f, wheelRadius = 0.37f, hoodRatio = 0.33f, cabinRatio = 0.46f,
            topSpeedKmh = 258f, accelForce = 18.2f, brakeForce = 24.5f, grip = 1.00f,
            turnRate = 2.38f, suspensionStiff = 9.2f, gears = 6, enginePitchBase = 50f,
            interior = InteriorSpec(
                variantLabel = "Sportback Inspired (2024)",
                wheelStyle = WheelStyle.SPOKE_3_SPORT,
                clusterStyle = ClusterStyle.DUAL_SCREEN_WIDE,
                screenStyle = ScreenStyle.INTEGRATED_WIDE,
                ventStyle = VentStyle.HORIZONTAL_SLATS,
                dashPrimaryHex = 0xFF10131A, dashTrimHex = 0xFF94A3B8, seatHex = 0xFF181C24,
                ambientGlowHex = 0xFFF5B82E, cowlHeight = 0.72f, cabinWidth = 1.64f,
                hasRedStitching = true,
                interiorNote = "Original stylized 3D cabin inspired by widebody fastback GT (angular dual-deck digital cockpit & brushed aluminum)."
            )
        ),
        VehicleSpec(
            id = "gt911_spec",
            name = "Zuffenhausen GT",
            segment = "Track Supercar",
            bodyStyle = BodyStyle.COUPE_SPORT,
            price = 38000,
            defaultPaintHex = "#F59E0B",
            length = 4.52f, width = 1.88f, height = 1.30f,
            groundClearance = 0.16f, wheelRadius = 0.36f, hoodRatio = 0.32f, cabinRatio = 0.43f,
            roundHeadlights = true,
            topSpeedKmh = 268f, accelForce = 19.4f, brakeForce = 25.5f, grip = 1.02f,
            turnRate = 2.60f, suspensionStiff = 9.8f, gears = 6, enginePitchBase = 64f,
            interior = InteriorSpec(
                variantLabel = "Carrera GT Inspired (2024)",
                wheelStyle = WheelStyle.SPOKE_3_SPORT,
                clusterStyle = ClusterStyle.CIRCULAR_RUGGED,
                screenStyle = ScreenStyle.INTEGRATED_WIDE,
                ventStyle = VentStyle.HORIZONTAL_SLATS,
                dashPrimaryHex = 0xFF12151C, dashTrimHex = 0xFFF5B82E, seatHex = 0xFF1C2029,
                ambientGlowHex = 0xFFF5B82E, cowlHeight = 0.68f, cabinWidth = 1.54f,
                hasRedStitching = true,
                interiorNote = "Original stylized 3D cabin inspired by rear-engine coupe (low slung cowl, central tachometer pod, tight cockpit)."
            )
        )
    )

    fun byId(id: String): VehicleSpec = all.firstOrNull { it.id == id } ?: all.first()
}
