package com.touchlock.presentation.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Filled icons the core Material set does not ship. Artwork matches the Material filled 24dp icons.
 * The black fill is what Icon tints.
 */
internal object TouchLockIcons {
    private val viewport = 24.dp

    val SettingsBrightness: ImageVector
        get() {
            settingsBrightness?.let {
                return it
            }
            val built =
                ImageVector.Builder(
                        name = "SettingsBrightness",
                        defaultWidth = viewport,
                        defaultHeight = viewport,
                        viewportWidth = 24f,
                        viewportHeight = 24f,
                    )
                    .apply {
                        path(fill = SolidColor(Color.Black)) {
                            moveTo(21.0f, 3.0f)
                            lineTo(3.0f, 3.0f)
                            curveToRelative(-1.1f, 0f, -2.0f, 0.9f, -2.0f, 2f)
                            verticalLineToRelative(14.0f)
                            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                            horizontalLineToRelative(18.0f)
                            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                            lineTo(23.0f, 5.0f)
                            curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                            close()
                            moveTo(21.0f, 19.01f)
                            lineTo(3.0f, 19.01f)
                            lineTo(3.0f, 4.99f)
                            horizontalLineToRelative(18.0f)
                            verticalLineToRelative(14.02f)
                            close()
                            moveTo(8.0f, 16.0f)
                            horizontalLineToRelative(2.5f)
                            lineToRelative(1.5f, 1.5f)
                            lineToRelative(1.5f, -1.5f)
                            lineTo(16.0f, 16.0f)
                            verticalLineToRelative(-2.5f)
                            lineToRelative(1.5f, -1.5f)
                            lineToRelative(-1.5f, -1.5f)
                            lineTo(16.0f, 8.0f)
                            horizontalLineToRelative(-2.5f)
                            lineTo(12.0f, 6.5f)
                            lineTo(10.5f, 8.0f)
                            lineTo(8.0f, 8.0f)
                            verticalLineToRelative(2.5f)
                            lineTo(6.5f, 12.0f)
                            lineTo(8.0f, 13.5f)
                            lineTo(8.0f, 16.0f)
                            close()
                            moveTo(12.0f, 9.0f)
                            curveToRelative(1.66f, 0f, 3.0f, 1.34f, 3.0f, 3.0f)
                            reflectiveCurveToRelative(-1.34f, 3.0f, -3.0f, 3.0f)
                            lineTo(12.0f, 9.0f)
                            close()
                        }
                    }
                    .build()
            settingsBrightness = built
            return built
        }

    private var settingsBrightness: ImageVector? = null

    val LightMode: ImageVector
        get() {
            lightMode?.let {
                return it
            }
            val built =
                ImageVector.Builder(
                        name = "LightMode",
                        defaultWidth = viewport,
                        defaultHeight = viewport,
                        viewportWidth = 24f,
                        viewportHeight = 24f,
                    )
                    .apply {
                        path(fill = SolidColor(Color.Black)) {
                            moveTo(12.0f, 7.0f)
                            curveToRelative(-2.76f, 0f, -5.0f, 2.24f, -5.0f, 5.0f)
                            reflectiveCurveToRelative(2.24f, 5.0f, 5.0f, 5.0f)
                            reflectiveCurveToRelative(5.0f, -2.24f, 5.0f, -5.0f)
                            reflectiveCurveTo(14.76f, 7.0f, 12.0f, 7.0f)
                            lineTo(12.0f, 7.0f)
                            close()
                            moveTo(2f, 13.0f)
                            lineToRelative(2f, 0f)
                            curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                            reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                            lineToRelative(-2.0f, 0f)
                            curveToRelative(-0.55f, 0f, -1.0f, 0.45f, -1.0f, 1f)
                            reflectiveCurveTo(1.45f, 13.0f, 2f, 13.0f)
                            close()
                            moveTo(20.0f, 13.0f)
                            lineToRelative(2f, 0f)
                            curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                            reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                            lineToRelative(-2.0f, 0f)
                            curveToRelative(-0.55f, 0f, -1.0f, 0.45f, -1.0f, 1f)
                            reflectiveCurveTo(19.45f, 13.0f, 20.0f, 13.0f)
                            close()
                            moveTo(11.0f, 2f)
                            verticalLineToRelative(2f)
                            curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                            reflectiveCurveToRelative(1f, -0.45f, 1f, -1.0f)
                            verticalLineTo(2f)
                            curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                            reflectiveCurveTo(11.0f, 1.45f, 11.0f, 2f)
                            close()
                            moveTo(11.0f, 20.0f)
                            verticalLineToRelative(2f)
                            curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                            reflectiveCurveToRelative(1f, -0.45f, 1f, -1.0f)
                            verticalLineToRelative(-2.0f)
                            curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                            curveTo(11.45f, 19.0f, 11.0f, 19.45f, 11.0f, 20.0f)
                            close()
                            moveTo(5.99f, 4.58f)
                            curveToRelative(-0.39f, -0.39f, -1.03f, -0.39f, -1.41f, 0f)
                            curveToRelative(-0.39f, 0.39f, -0.39f, 1.03f, 0f, 1.41f)
                            lineToRelative(1.06f, 1.06f)
                            curveToRelative(0.39f, 0.39f, 1.03f, 0.39f, 1.41f, 0f)
                            reflectiveCurveToRelative(0.39f, -1.03f, 0f, -1.41f)
                            lineTo(5.99f, 4.58f)
                            close()
                            moveTo(18.36f, 16.95f)
                            curveToRelative(-0.39f, -0.39f, -1.03f, -0.39f, -1.41f, 0f)
                            curveToRelative(-0.39f, 0.39f, -0.39f, 1.03f, 0f, 1.41f)
                            lineToRelative(1.06f, 1.06f)
                            curveToRelative(0.39f, 0.39f, 1.03f, 0.39f, 1.41f, 0f)
                            curveToRelative(0.39f, -0.39f, 0.39f, -1.03f, 0f, -1.41f)
                            lineTo(18.36f, 16.95f)
                            close()
                            moveTo(19.42f, 5.99f)
                            curveToRelative(0.39f, -0.39f, 0.39f, -1.03f, 0f, -1.41f)
                            curveToRelative(-0.39f, -0.39f, -1.03f, -0.39f, -1.41f, 0f)
                            lineToRelative(-1.06f, 1.06f)
                            curveToRelative(-0.39f, 0.39f, -0.39f, 1.03f, 0f, 1.41f)
                            reflectiveCurveToRelative(1.03f, 0.39f, 1.41f, 0f)
                            lineTo(19.42f, 5.99f)
                            close()
                            moveTo(7.05f, 18.36f)
                            curveToRelative(0.39f, -0.39f, 0.39f, -1.03f, 0f, -1.41f)
                            curveToRelative(-0.39f, -0.39f, -1.03f, -0.39f, -1.41f, 0f)
                            lineToRelative(-1.06f, 1.06f)
                            curveToRelative(-0.39f, 0.39f, -0.39f, 1.03f, 0f, 1.41f)
                            reflectiveCurveToRelative(1.03f, 0.39f, 1.41f, 0f)
                            lineTo(7.05f, 18.36f)
                            close()
                        }
                    }
                    .build()
            lightMode = built
            return built
        }

    private var lightMode: ImageVector? = null

    val DarkMode: ImageVector
        get() {
            darkMode?.let {
                return it
            }
            val built =
                ImageVector.Builder(
                        name = "DarkMode",
                        defaultWidth = viewport,
                        defaultHeight = viewport,
                        viewportWidth = 24f,
                        viewportHeight = 24f,
                    )
                    .apply {
                        path(fill = SolidColor(Color.Black)) {
                            moveTo(12.0f, 3.0f)
                            curveToRelative(-4.97f, 0f, -9.0f, 4.03f, -9.0f, 9.0f)
                            reflectiveCurveToRelative(4.03f, 9.0f, 9.0f, 9.0f)
                            reflectiveCurveToRelative(9.0f, -4.03f, 9.0f, -9.0f)
                            curveToRelative(0f, -0.46f, -0.04f, -0.92f, -0.1f, -1.36f)
                            curveToRelative(-0.98f, 1.37f, -2.58f, 2.26f, -4.4f, 2.26f)
                            curveToRelative(-2.98f, 0f, -5.4f, -2.42f, -5.4f, -5.4f)
                            curveToRelative(0f, -1.81f, 0.89f, -3.42f, 2.26f, -4.4f)
                            curveTo(12.92f, 3.04f, 12.46f, 3.0f, 12.0f, 3.0f)
                            lineTo(12.0f, 3.0f)
                            close()
                        }
                    }
                    .build()
            darkMode = built
            return built
        }

    private var darkMode: ImageVector? = null

    val Language: ImageVector
        get() {
            language?.let {
                return it
            }
            val built =
                ImageVector.Builder(
                        name = "Language",
                        defaultWidth = viewport,
                        defaultHeight = viewport,
                        viewportWidth = 24f,
                        viewportHeight = 24f,
                    )
                    .apply {
                        path(fill = SolidColor(Color.Black)) {
                            moveTo(11.99f, 2f)
                            curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12.0f)
                            reflectiveCurveToRelative(4.47f, 10.0f, 9.99f, 10.0f)
                            curveTo(17.52f, 22.0f, 22.0f, 17.52f, 22.0f, 12.0f)
                            reflectiveCurveTo(17.52f, 2f, 11.99f, 2f)
                            close()
                            moveTo(18.92f, 8.0f)
                            horizontalLineToRelative(-2.95f)
                            curveToRelative(-0.32f, -1.25f, -0.78f, -2.45f, -1.38f, -3.56f)
                            curveToRelative(1.84f, 0.63f, 3.37f, 1.91f, 4.33f, 3.56f)
                            close()
                            moveTo(12.0f, 4.04f)
                            curveToRelative(0.83f, 1.2f, 1.48f, 2.53f, 1.91f, 3.96f)
                            horizontalLineToRelative(-3.82f)
                            curveToRelative(0.43f, -1.43f, 1.08f, -2.76f, 1.91f, -3.96f)
                            close()
                            moveTo(4.26f, 14.0f)
                            curveTo(4.1f, 13.36f, 4.0f, 12.69f, 4.0f, 12.0f)
                            reflectiveCurveToRelative(0.1f, -1.36f, 0.26f, -2.0f)
                            horizontalLineToRelative(3.38f)
                            curveToRelative(-0.08f, 0.66f, -0.14f, 1.32f, -0.14f, 2f)
                            curveToRelative(0f, 0.68f, 0.06f, 1.34f, 0.14f, 2f)
                            lineTo(4.26f, 14.0f)
                            close()
                            moveTo(5.08f, 16.0f)
                            horizontalLineToRelative(2.95f)
                            curveToRelative(0.32f, 1.25f, 0.78f, 2.45f, 1.38f, 3.56f)
                            curveToRelative(-1.84f, -0.63f, -3.37f, -1.9f, -4.33f, -3.56f)
                            close()
                            moveTo(8.03f, 8.0f)
                            lineTo(5.08f, 8.0f)
                            curveToRelative(0.96f, -1.66f, 2.49f, -2.93f, 4.33f, -3.56f)
                            curveTo(8.81f, 5.55f, 8.35f, 6.75f, 8.03f, 8.0f)
                            close()
                            moveTo(12.0f, 19.96f)
                            curveToRelative(-0.83f, -1.2f, -1.48f, -2.53f, -1.91f, -3.96f)
                            horizontalLineToRelative(3.82f)
                            curveToRelative(-0.43f, 1.43f, -1.08f, 2.76f, -1.91f, 3.96f)
                            close()
                            moveTo(14.34f, 14.0f)
                            lineTo(9.66f, 14.0f)
                            curveToRelative(-0.09f, -0.66f, -0.16f, -1.32f, -0.16f, -2.0f)
                            curveToRelative(0f, -0.68f, 0.07f, -1.35f, 0.16f, -2.0f)
                            horizontalLineToRelative(4.68f)
                            curveToRelative(0.09f, 0.65f, 0.16f, 1.32f, 0.16f, 2f)
                            curveToRelative(0f, 0.68f, -0.07f, 1.34f, -0.16f, 2f)
                            close()
                            moveTo(14.59f, 19.56f)
                            curveToRelative(0.6f, -1.11f, 1.06f, -2.31f, 1.38f, -3.56f)
                            horizontalLineToRelative(2.95f)
                            curveToRelative(-0.96f, 1.65f, -2.49f, 2.93f, -4.33f, 3.56f)
                            close()
                            moveTo(16.36f, 14.0f)
                            curveToRelative(0.08f, -0.66f, 0.14f, -1.32f, 0.14f, -2.0f)
                            curveToRelative(0f, -0.68f, -0.06f, -1.34f, -0.14f, -2.0f)
                            horizontalLineToRelative(3.38f)
                            curveToRelative(0.16f, 0.64f, 0.26f, 1.31f, 0.26f, 2f)
                            reflectiveCurveToRelative(-0.1f, 1.36f, -0.26f, 2f)
                            horizontalLineToRelative(-3.38f)
                            close()
                        }
                    }
                    .build()
            language = built
            return built
        }

    private var language: ImageVector? = null

    val LockOpen: ImageVector
        get() {
            lockOpen?.let {
                return it
            }
            val built =
                ImageVector.Builder(
                        name = "LockOpen",
                        defaultWidth = viewport,
                        defaultHeight = viewport,
                        viewportWidth = 24f,
                        viewportHeight = 24f,
                    )
                    .apply {
                        path(fill = SolidColor(Color.Black)) {
                            moveTo(12.0f, 17.0f)
                            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                            reflectiveCurveToRelative(-0.9f, -2.0f, -2.0f, -2.0f)
                            reflectiveCurveToRelative(-2.0f, 0.9f, -2.0f, 2f)
                            reflectiveCurveToRelative(0.9f, 2f, 2f, 2f)
                            close()
                            moveTo(18.0f, 8.0f)
                            horizontalLineToRelative(-1.0f)
                            lineTo(17.0f, 6.0f)
                            curveToRelative(0f, -2.76f, -2.24f, -5.0f, -5.0f, -5.0f)
                            reflectiveCurveTo(7.0f, 3.24f, 7.0f, 6.0f)
                            horizontalLineToRelative(1.9f)
                            curveToRelative(0f, -1.71f, 1.39f, -3.1f, 3.1f, -3.1f)
                            curveToRelative(1.71f, 0f, 3.1f, 1.39f, 3.1f, 3.1f)
                            verticalLineToRelative(2f)
                            lineTo(6.0f, 8.0f)
                            curveToRelative(-1.1f, 0f, -2.0f, 0.9f, -2.0f, 2f)
                            verticalLineToRelative(10.0f)
                            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                            horizontalLineToRelative(12.0f)
                            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                            lineTo(20.0f, 10.0f)
                            curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                            close()
                            moveTo(18.0f, 20.0f)
                            lineTo(6.0f, 20.0f)
                            lineTo(6.0f, 10.0f)
                            horizontalLineToRelative(12.0f)
                            verticalLineToRelative(10.0f)
                            close()
                        }
                    }
                    .build()
            lockOpen = built
            return built
        }

    private var lockOpen: ImageVector? = null

    val Shield: ImageVector
        get() {
            shield?.let {
                return it
            }
            val built =
                ImageVector.Builder(
                        name = "Shield",
                        defaultWidth = viewport,
                        defaultHeight = viewport,
                        viewportWidth = 24f,
                        viewportHeight = 24f,
                    )
                    .apply {
                        path(fill = SolidColor(Color.Black)) {
                            moveTo(12.0f, 1f)
                            lineTo(3.0f, 5.0f)
                            verticalLineToRelative(6.0f)
                            curveToRelative(0f, 5.55f, 3.84f, 10.74f, 9.0f, 12.0f)
                            curveToRelative(5.16f, -1.26f, 9.0f, -6.45f, 9.0f, -12.0f)
                            verticalLineTo(5.0f)
                            lineToRelative(-9.0f, -4.0f)
                            close()
                        }
                    }
                    .build()
            shield = built
            return built
        }

    private var shield: ImageVector? = null

    val GppMaybe: ImageVector
        get() {
            gppMaybe?.let {
                return it
            }
            val built =
                ImageVector.Builder(
                        name = "GppMaybe",
                        defaultWidth = viewport,
                        defaultHeight = viewport,
                        viewportWidth = 24f,
                        viewportHeight = 24f,
                    )
                    .apply {
                        path(fill = SolidColor(Color.Black)) {
                            moveTo(12.0f, 2f)
                            lineTo(4.0f, 5.0f)
                            verticalLineToRelative(6.09f)
                            curveToRelative(0f, 5.05f, 3.41f, 9.76f, 8.0f, 10.91f)
                            curveToRelative(4.59f, -1.15f, 8.0f, -5.86f, 8.0f, -10.91f)
                            verticalLineTo(5.0f)
                            lineTo(12.0f, 2f)
                            close()
                            moveTo(13.0f, 16.0f)
                            horizontalLineToRelative(-2.0f)
                            verticalLineToRelative(-2.0f)
                            horizontalLineToRelative(2f)
                            verticalLineTo(16.0f)
                            close()
                            moveTo(13.0f, 12.0f)
                            horizontalLineToRelative(-2.0f)
                            verticalLineTo(7.0f)
                            horizontalLineToRelative(2f)
                            verticalLineTo(12.0f)
                            close()
                        }
                    }
                    .build()
            gppMaybe = built
            return built
        }

    private var gppMaybe: ImageVector? = null

    val AccessibilityNew: ImageVector
        get() {
            accessibilityNew?.let {
                return it
            }
            val built =
                ImageVector.Builder(
                        name = "AccessibilityNew",
                        defaultWidth = viewport,
                        defaultHeight = viewport,
                        viewportWidth = 24f,
                        viewportHeight = 24f,
                    )
                    .apply {
                        path(fill = SolidColor(Color.Black)) {
                            moveTo(20.5f, 6.0f)
                            curveToRelative(-2.61f, 0.7f, -5.67f, 1f, -8.5f, 1f)
                            reflectiveCurveToRelative(-5.89f, -0.3f, -8.5f, -1.0f)
                            lineTo(3.0f, 8.0f)
                            curveToRelative(1.86f, 0.5f, 4.0f, 0.83f, 6.0f, 1f)
                            verticalLineToRelative(13.0f)
                            horizontalLineToRelative(2f)
                            verticalLineToRelative(-6.0f)
                            horizontalLineToRelative(2f)
                            verticalLineToRelative(6.0f)
                            horizontalLineToRelative(2f)
                            verticalLineTo(9.0f)
                            curveToRelative(2f, -0.17f, 4.14f, -0.5f, 6.0f, -1.0f)
                            lineToRelative(-0.5f, -2.0f)
                            close()
                            moveTo(12.0f, 6.0f)
                            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                            reflectiveCurveToRelative(-0.9f, -2.0f, -2.0f, -2.0f)
                            reflectiveCurveToRelative(-2.0f, 0.9f, -2.0f, 2f)
                            reflectiveCurveToRelative(0.9f, 2f, 2f, 2f)
                            close()
                        }
                    }
                    .build()
            accessibilityNew = built
            return built
        }

    private var accessibilityNew: ImageVector? = null

    val Numbers: ImageVector
        get() {
            numbers?.let {
                return it
            }
            val built =
                ImageVector.Builder(
                        name = "Numbers",
                        defaultWidth = viewport,
                        defaultHeight = viewport,
                        viewportWidth = 24f,
                        viewportHeight = 24f,
                    )
                    .apply {
                        path(fill = SolidColor(Color.Black)) {
                            moveTo(20.5f, 10.0f)
                            lineTo(21.0f, 8.0f)
                            horizontalLineToRelative(-4.0f)
                            lineToRelative(1f, -4.0f)
                            horizontalLineToRelative(-2.0f)
                            lineToRelative(-1.0f, 4.0f)
                            horizontalLineToRelative(-4.0f)
                            lineToRelative(1f, -4.0f)
                            horizontalLineToRelative(-2.0f)
                            lineTo(9.0f, 8.0f)
                            horizontalLineTo(5.0f)
                            lineToRelative(-0.5f, 2f)
                            horizontalLineToRelative(4.0f)
                            lineToRelative(-1.0f, 4.0f)
                            horizontalLineToRelative(-4.0f)
                            lineTo(3.0f, 16.0f)
                            horizontalLineToRelative(4.0f)
                            lineToRelative(-1.0f, 4.0f)
                            horizontalLineToRelative(2f)
                            lineToRelative(1f, -4.0f)
                            horizontalLineToRelative(4.0f)
                            lineToRelative(-1.0f, 4.0f)
                            horizontalLineToRelative(2f)
                            lineToRelative(1f, -4.0f)
                            horizontalLineToRelative(4.0f)
                            lineToRelative(0.5f, -2.0f)
                            horizontalLineToRelative(-4.0f)
                            lineToRelative(1f, -4.0f)
                            horizontalLineTo(20.5f)
                            close()
                            moveTo(13.5f, 14.0f)
                            horizontalLineToRelative(-4.0f)
                            lineToRelative(1f, -4.0f)
                            horizontalLineToRelative(4.0f)
                            lineTo(13.5f, 14.0f)
                            close()
                        }
                    }
                    .build()
            numbers = built
            return built
        }

    private var numbers: ImageVector? = null

    val Gesture: ImageVector
        get() {
            gesture?.let {
                return it
            }
            val built =
                ImageVector.Builder(
                        name = "Gesture",
                        defaultWidth = viewport,
                        defaultHeight = viewport,
                        viewportWidth = 24f,
                        viewportHeight = 24f,
                    )
                    .apply {
                        path(fill = SolidColor(Color.Black)) {
                            moveTo(4.59f, 6.89f)
                            curveToRelative(0.7f, -0.71f, 1.4f, -1.35f, 1.71f, -1.22f)
                            curveToRelative(0.5f, 0.2f, 0f, 1.03f, -0.3f, 1.52f)
                            curveToRelative(-0.25f, 0.42f, -2.86f, 3.89f, -2.86f, 6.31f)
                            curveToRelative(0f, 1.28f, 0.48f, 2.34f, 1.34f, 2.98f)
                            curveToRelative(0.75f, 0.56f, 1.74f, 0.73f, 2.64f, 0.46f)
                            curveToRelative(1.07f, -0.31f, 1.95f, -1.4f, 3.06f, -2.77f)
                            curveToRelative(1.21f, -1.49f, 2.83f, -3.44f, 4.08f, -3.44f)
                            curveToRelative(1.63f, 0f, 1.65f, 1.01f, 1.76f, 1.79f)
                            curveToRelative(-3.78f, 0.64f, -5.38f, 3.67f, -5.38f, 5.37f)
                            curveToRelative(0f, 1.7f, 1.44f, 3.09f, 3.21f, 3.09f)
                            curveToRelative(1.63f, 0f, 4.29f, -1.33f, 4.69f, -6.1f)
                            lineTo(21.0f, 14.88f)
                            verticalLineToRelative(-2.5f)
                            horizontalLineToRelative(-2.47f)
                            curveToRelative(-0.15f, -1.65f, -1.09f, -4.2f, -4.03f, -4.2f)
                            curveToRelative(-2.25f, 0f, -4.18f, 1.91f, -4.94f, 2.84f)
                            curveToRelative(-0.58f, 0.73f, -2.06f, 2.48f, -2.29f, 2.72f)
                            curveToRelative(-0.25f, 0.3f, -0.68f, 0.84f, -1.11f, 0.84f)
                            curveToRelative(-0.45f, 0f, -0.72f, -0.83f, -0.36f, -1.92f)
                            curveToRelative(0.35f, -1.09f, 1.4f, -2.86f, 1.85f, -3.52f)
                            curveToRelative(0.78f, -1.14f, 1.3f, -1.92f, 1.3f, -3.28f)
                            curveTo(8.95f, 3.69f, 7.31f, 3.0f, 6.44f, 3.0f)
                            curveTo(5.12f, 3.0f, 3.97f, 4.0f, 3.72f, 4.25f)
                            curveToRelative(-0.36f, 0.36f, -0.66f, 0.66f, -0.88f, 0.93f)
                            lineToRelative(1.75f, 1.71f)
                            close()
                            moveTo(13.88f, 18.55f)
                            curveToRelative(-0.31f, 0f, -0.74f, -0.26f, -0.74f, -0.72f)
                            curveToRelative(0f, -0.6f, 0.73f, -2.2f, 2.87f, -2.76f)
                            curveToRelative(-0.3f, 2.69f, -1.43f, 3.48f, -2.13f, 3.48f)
                            close()
                        }
                    }
                    .build()
            gesture = built
            return built
        }

    private var gesture: ImageVector? = null

    val VolumeDown: ImageVector
        get() {
            volumeDown?.let {
                return it
            }
            val built =
                ImageVector.Builder(
                        name = "VolumeDown",
                        defaultWidth = viewport,
                        defaultHeight = viewport,
                        viewportWidth = 24f,
                        viewportHeight = 24f,
                        autoMirror = true,
                    )
                    .apply {
                        path(fill = SolidColor(Color.Black)) {
                            moveTo(18.5f, 12.0f)
                            curveToRelative(0f, -1.77f, -1.02f, -3.29f, -2.5f, -4.03f)
                            verticalLineToRelative(8.05f)
                            curveToRelative(1.48f, -0.73f, 2.5f, -2.25f, 2.5f, -4.02f)
                            close()
                            moveTo(5.0f, 9.0f)
                            verticalLineToRelative(6.0f)
                            horizontalLineToRelative(4.0f)
                            lineToRelative(5.0f, 5.0f)
                            verticalLineTo(4.0f)
                            lineTo(9.0f, 9.0f)
                            horizontalLineTo(5.0f)
                            close()
                        }
                    }
                    .build()
            volumeDown = built
            return built
        }

    private var volumeDown: ImageVector? = null

    val Backspace: ImageVector
        get() {
            backspace?.let {
                return it
            }
            val built =
                ImageVector.Builder(
                        name = "Backspace",
                        defaultWidth = viewport,
                        defaultHeight = viewport,
                        viewportWidth = 24f,
                        viewportHeight = 24f,
                        autoMirror = true,
                    )
                    .apply {
                        path(fill = SolidColor(Color.Black)) {
                            moveTo(22.0f, 3.0f)
                            lineTo(7.0f, 3.0f)
                            curveToRelative(-0.69f, 0f, -1.23f, 0.35f, -1.59f, 0.88f)
                            lineTo(0f, 12.0f)
                            lineToRelative(5.41f, 8.11f)
                            curveToRelative(0.36f, 0.53f, 0.9f, 0.89f, 1.59f, 0.89f)
                            horizontalLineToRelative(15.0f)
                            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                            lineTo(24.0f, 5.0f)
                            curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                            close()
                            moveTo(19.0f, 15.59f)
                            lineTo(17.59f, 17.0f)
                            lineTo(14.0f, 13.41f)
                            lineTo(10.41f, 17.0f)
                            lineTo(9.0f, 15.59f)
                            lineTo(12.59f, 12.0f)
                            lineTo(9.0f, 8.41f)
                            lineTo(10.41f, 7.0f)
                            lineTo(14.0f, 10.59f)
                            lineTo(17.59f, 7.0f)
                            lineTo(19.0f, 8.41f)
                            lineTo(15.41f, 12.0f)
                            lineTo(19.0f, 15.59f)
                            close()
                        }
                    }
                    .build()
            backspace = built
            return built
        }

    private var backspace: ImageVector? = null

    val Description: ImageVector
        get() {
            description?.let {
                return it
            }
            val built =
                ImageVector.Builder(
                        name = "Description",
                        defaultWidth = viewport,
                        defaultHeight = viewport,
                        viewportWidth = 24f,
                        viewportHeight = 24f,
                    )
                    .apply {
                        path(fill = SolidColor(Color.Black)) {
                            moveTo(14.0f, 2f)
                            lineTo(6.0f, 2f)
                            curveToRelative(-1.1f, 0f, -1.99f, 0.9f, -1.99f, 2f)
                            lineTo(4.0f, 20.0f)
                            curveToRelative(0f, 1.1f, 0.89f, 2f, 1.99f, 2f)
                            lineTo(18.0f, 22.0f)
                            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                            lineTo(20.0f, 8.0f)
                            lineToRelative(-6.0f, -6.0f)
                            close()
                            moveTo(16.0f, 18.0f)
                            lineTo(8.0f, 18.0f)
                            verticalLineToRelative(-2.0f)
                            horizontalLineToRelative(8.0f)
                            verticalLineToRelative(2f)
                            close()
                            moveTo(16.0f, 14.0f)
                            lineTo(8.0f, 14.0f)
                            verticalLineToRelative(-2.0f)
                            horizontalLineToRelative(8.0f)
                            verticalLineToRelative(2f)
                            close()
                            moveTo(13.0f, 9.0f)
                            lineTo(13.0f, 3.5f)
                            lineTo(18.5f, 9.0f)
                            lineTo(13.0f, 9.0f)
                            close()
                        }
                    }
                    .build()
            description = built
            return built
        }

    private var description: ImageVector? = null

    val Calculate: ImageVector
        get() {
            calculate?.let {
                return it
            }
            val built =
                ImageVector.Builder(
                        name = "Calculate",
                        defaultWidth = viewport,
                        defaultHeight = viewport,
                        viewportWidth = 24f,
                        viewportHeight = 24f,
                    )
                    .apply {
                        path(fill = SolidColor(Color.Black)) {
                            moveTo(19.0f, 3.0f)
                            horizontalLineTo(5.0f)
                            curveTo(3.9f, 3.0f, 3.0f, 3.9f, 3.0f, 5.0f)
                            verticalLineToRelative(14.0f)
                            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                            horizontalLineToRelative(14.0f)
                            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                            verticalLineTo(5.0f)
                            curveTo(21.0f, 3.9f, 20.1f, 3.0f, 19.0f, 3.0f)
                            close()
                            moveTo(13.03f, 7.06f)
                            lineTo(14.09f, 6.0f)
                            lineToRelative(1.41f, 1.41f)
                            lineTo(16.91f, 6.0f)
                            lineToRelative(1.06f, 1.06f)
                            lineToRelative(-1.41f, 1.41f)
                            lineToRelative(1.41f, 1.41f)
                            lineToRelative(-1.06f, 1.06f)
                            lineTo(15.5f, 9.54f)
                            lineToRelative(-1.41f, 1.41f)
                            lineToRelative(-1.06f, -1.06f)
                            lineToRelative(1.41f, -1.41f)
                            lineTo(13.03f, 7.06f)
                            close()
                            moveTo(6.25f, 7.72f)
                            horizontalLineToRelative(5.0f)
                            verticalLineToRelative(1.5f)
                            horizontalLineToRelative(-5.0f)
                            verticalLineTo(7.72f)
                            close()
                            moveTo(11.5f, 16.0f)
                            horizontalLineToRelative(-2.0f)
                            verticalLineToRelative(2f)
                            horizontalLineTo(8.0f)
                            verticalLineToRelative(-2.0f)
                            horizontalLineTo(6.0f)
                            verticalLineToRelative(-1.5f)
                            horizontalLineToRelative(2f)
                            verticalLineToRelative(-2.0f)
                            horizontalLineToRelative(1.5f)
                            verticalLineToRelative(2f)
                            horizontalLineToRelative(2f)
                            verticalLineTo(16.0f)
                            close()
                            moveTo(18.0f, 17.25f)
                            horizontalLineToRelative(-5.0f)
                            verticalLineToRelative(-1.5f)
                            horizontalLineToRelative(5.0f)
                            verticalLineTo(17.25f)
                            close()
                            moveTo(18.0f, 14.75f)
                            horizontalLineToRelative(-5.0f)
                            verticalLineToRelative(-1.5f)
                            horizontalLineToRelative(5.0f)
                            verticalLineTo(14.75f)
                            close()
                        }
                    }
                    .build()
            calculate = built
            return built
        }

    private var calculate: ImageVector? = null
}
