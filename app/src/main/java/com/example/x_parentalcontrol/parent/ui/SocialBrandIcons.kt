package com.example.x_parentalcontrol.parent.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object SocialBrandIcons {

    // 1. WhatsApp Vector Logo
    val WhatsApp: ImageVector by lazy {
        ImageVector.Builder(
            name = "WhatsApp",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(
            fill = SolidColor(Color.White),
            pathFillType = PathFillType.NonZero
        ) {
            moveTo(17.472f, 14.382f)
            curveToRelative(-0.297f, -0.149f, -1.758f, -0.867f, -2.03f, -0.967f)
            curveToRelative(-0.273f, -0.099f, -0.471f, -0.148f, -0.67f, 0.15f)
            curveToRelative(-0.197f, 0.297f, -0.767f, 0.966f, -0.94f, 1.164f)
            curveToRelative(-0.173f, 0.198f, -0.347f, 0.223f, -0.644f, 0.074f)
            curveToRelative(-0.297f, -0.149f, -1.255f, -0.462f, -2.39f, -1.475f)
            curveToRelative(-0.883f, -0.788f, -1.48f, -1.761f, -1.653f, -2.059f)
            curveToRelative(-0.173f, -0.297f, -0.018f, -0.458f, 0.13f, -0.606f)
            curveToRelative(0.134f, -0.133f, 0.298f, -0.347f, 0.446f, -0.521f)
            curveToRelative(0.149f, -0.174f, 0.198f, -0.298f, 0.298f, -0.497f)
            curveToRelative(0.099f, -0.198f, 0.05f, -0.372f, -0.025f, -0.521f)
            curveToRelative(-0.075f, -0.148f, -0.669f, -1.611f, -0.916f, -2.206f)
            curveToRelative(-0.242f, -0.579f, -0.487f, -0.501f, -0.669f, -0.51f)
            curveToRelative(-0.173f, -0.008f, -0.371f, -0.01f, -0.57f, -0.01f)
            curveToRelative(-0.198f, 0f, -0.52f, 0.074f, -0.792f, 0.372f)
            curveToRelative(-0.272f, 0.297f, -1.04f, 1.016f, -1.04f, 2.479f)
            curveToRelative(0f, 1.462f, 1.065f, 2.875f, 1.213f, 3.074f)
            curveToRelative(0.149f, 0.198f, 2.095f, 3.2f, 5.076f, 4.487f)
            curveToRelative(0.709f, 0.306f, 1.263f, 0.489f, 1.694f, 0.626f)
            curveToRelative(0.712f, 0.226f, 1.36f, 0.194f, 1.872f, 0.118f)
            curveToRelative(0.572f, -0.085f, 1.758f, -0.719f, 2.006f, -1.413f)
            curveToRelative(0.248f, -0.695f, 0.248f, -1.29f, 0.173f, -1.414f)
            curveToRelative(-0.074f, -0.124f, -0.272f, -0.198f, -0.57f, -0.347f)
            close()
            moveTo(12.05f, 20.305f)
            curveToRelative(-1.826f, 0f, -3.618f, -0.491f, -5.192f, -1.423f)
            lineToRelative(-0.372f, -0.221f)
            lineToRelative(-3.861f, 1.012f)
            lineToRelative(1.03f, -3.764f)
            lineToRelative(-0.243f, -0.387f)
            curveTo(2.395f, 13.93f, 1.8f, 11.968f, 1.8f, 9.948f)
            curveTo(1.8f, 4.353f, 6.398f, 0f, 12.05f, 0f)
            curveToRelative(2.736f, 0f, 5.308f, 1.066f, 7.242f, 3.001f)
            curveToRelative(1.935f, 1.935f, 3.001f, 4.508f, 3.001f, 7.245f)
            curveToRelative(0f, 5.596f, -4.597f, 10.059f, -10.243f, 10.059f)
            close()
        }.build()
    }

    // 2. Messenger Vector Logo
    val Messenger: ImageVector by lazy {
        ImageVector.Builder(
            name = "Messenger",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.White)) {
            moveTo(12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.03f, 2f, 11f)
            curveTo(2f, 13.82f, 3.42f, 16.32f, 5.66f, 17.95f)
            lineTo(5.66f, 22f)
            lineTo(9.51f, 19.89f)
            curveTo(10.32f, 20.12f, 11.15f, 20.24f, 12f, 20.24f)
            curveTo(17.52f, 20.24f, 22f, 16.21f, 22f, 11.24f)
            curveTo(22f, 6.03f, 17.52f, 2f, 12f, 2f)
            close()
            moveTo(12.98f, 14.14f)
            lineTo(10.42f, 11.41f)
            lineTo(5.42f, 14.14f)
            lineTo(10.92f, 8.32f)
            lineTo(13.48f, 11.05f)
            lineTo(18.48f, 8.32f)
            lineTo(12.98f, 14.14f)
            close()
        }.build()
    }

    // 3. Instagram Vector Logo
    val Instagram: ImageVector by lazy {
        ImageVector.Builder(
            name = "Instagram",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.White)) {
            moveTo(12f, 2.163f)
            curveTo(15.204f, 2.163f, 15.584f, 2.175f, 16.85f, 2.233f)
            curveTo(20.102f, 2.381f, 21.621f, 3.924f, 21.769f, 7.152f)
            curveTo(21.827f, 8.417f, 21.838f, 8.797f, 21.838f, 12.001f)
            curveTo(21.838f, 15.206f, 21.827f, 15.587f, 21.769f, 16.852f)
            curveTo(21.62f, 20.075f, 20.101f, 21.621f, 16.85f, 21.769f)
            curveTo(15.584f, 21.827f, 15.206f, 21.839f, 12f, 21.839f)
            curveTo(8.794f, 21.839f, 8.415f, 21.827f, 7.149f, 21.769f)
            curveTo(3.891f, 21.62f, 2.379f, 20.078f, 2.232f, 16.852f)
            curveTo(2.174f, 15.587f, 2.162f, 15.206f, 2.162f, 12.001f)
            curveTo(2.162f, 8.797f, 2.174f, 8.417f, 2.232f, 7.152f)
            curveTo(2.379f, 3.924f, 3.892f, 2.38f, 7.149f, 2.233f)
            curveTo(8.415f, 2.175f, 8.794f, 2.163f, 12f, 2.163f)
            close()
            moveTo(12f, 7f)
            curveTo(9.239f, 7f, 7f, 9.239f, 7f, 12f)
            curveTo(7f, 14.761f, 9.239f, 17f, 12f, 17f)
            curveTo(14.761f, 17f, 17f, 14.761f, 17f, 12f)
            curveTo(17f, 9.239f, 14.761f, 7f, 12f, 7f)
            close()
        }.build()
    }

    // 4. Telegram Vector Logo
    val Telegram: ImageVector by lazy {
        ImageVector.Builder(
            name = "Telegram",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.White)) {
            moveTo(12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
            close()
            moveTo(17.64f, 8.65f)
            lineTo(15.75f, 17.55f)
            curveTo(15.61f, 18.17f, 15.24f, 18.32f, 14.72f, 18.03f)
            lineTo(11.84f, 15.91f)
            lineTo(10.45f, 17.25f)
            curveTo(10.3f, 17.4f, 10.17f, 17.53f, 9.88f, 17.53f)
            lineTo(10.09f, 14.56f)
            lineTo(15.5f, 9.67f)
            curveTo(15.73f, 9.46f, 15.45f, 9.35f, 15.14f, 9.56f)
            lineTo(8.45f, 13.77f)
            lineTo(5.57f, 12.87f)
            curveTo(4.94f, 12.68f, 4.93f, 12.25f, 5.7f, 11.95f)
            lineTo(16.94f, 7.62f)
            curveTo(17.46f, 7.43f, 17.92f, 7.74f, 17.64f, 8.65f)
            close()
        }.build()
    }

    // 5. YouTube Vector Logo
    val YouTube: ImageVector by lazy {
        ImageVector.Builder(
            name = "YouTube",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.White)) {
            moveTo(23.498f, 6.186f)
            curveToRelative(-0.276f, -1.039f, -1.089f, -1.858f, -2.122f, -2.136f)
            curveToRelative(-1.871f, -0.5f, -9.376f, -0.5f, -9.376f, -0.5f)
            curveToRelative(0f, 0f, -7.505f, 0f, -9.377f, 0.5f)
            curveToRelative(-1.033f, 0.278f, -1.846f, 1.097f, -2.122f, 2.136f)
            curveToRelative(-0.501f, 1.879f, -0.501f, 5.8f, -0.501f, 5.8f)
            curveToRelative(0f, 0f, 0f, 3.921f, 0.501f, 5.8f)
            curveToRelative(0.276f, 1.039f, 1.089f, 1.858f, 2.122f, 2.136f)
            curveToRelative(1.872f, 0.5f, 9.377f, 0.5f, 9.377f, 0.5f)
            curveToRelative(0f, 0f, 7.505f, 0f, 9.376f, -0.5f)
            curveToRelative(1.033f, -0.278f, 1.846f, -1.097f, 2.122f, -2.136f)
            curveToRelative(0.501f, -1.879f, 0.501f, -5.8f, 0.501f, -5.8f)
            curveToRelative(0f, 0f, 0f, -3.921f, -0.501f, -5.8f)
            close()
            moveTo(9.545f, 15.568f)
            lineTo(9.545f, 8.432f)
            lineTo(15.818f, 12f)
            lineTo(9.545f, 15.568f)
            close()
        }.build()
    }

    // 6. Snapchat Vector Logo
    val Snapchat: ImageVector by lazy {
        ImageVector.Builder(
            name = "Snapchat",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.White)) {
            moveTo(12.001f, 2.002f)
            curveToRelative(-3.43f, 0f, -5.864f, 2.502f, -5.864f, 5.488f)
            curveToRelative(0f, 0.771f, 0.203f, 1.94f, 0.457f, 2.656f)
            curveToRelative(0.09f, 0.25f, -0.063f, 0.449f, -0.32f, 0.407f)
            curveToRelative(-0.573f, -0.093f, -1.41f, -0.364f, -1.979f, -0.364f)
            curveToRelative(-0.648f, 0f, -1.066f, 0.354f, -1.066f, 0.88f)
            curveToRelative(0f, 0.732f, 0.902f, 1.488f, 1.956f, 1.916f)
            curveToRelative(0.245f, 0.1f, 0.347f, 0.279f, 0.264f, 0.536f)
            curveToRelative(-0.435f, 1.341f, -1.821f, 3.498f, -3.228f, 4.148f)
            curveToRelative(-0.428f, 0.198f, -0.334f, 0.548f, 0.088f, 0.627f)
            curveToRelative(1.614f, 0.301f, 3.454f, 0.05f, 4.636f, -0.803f)
            curveToRelative(0.245f, -0.176f, 0.493f, -0.117f, 0.686f, 0.114f)
            curveToRelative(1.109f, 1.328f, 2.766f, 2.193f, 4.379f, 2.193f)
            curveToRelative(1.613f, 0f, 3.27f, -0.865f, 4.379f, -2.193f)
            curveToRelative(0.193f, -0.231f, 0.441f, -0.29f, 0.686f, -0.114f)
            curveToRelative(1.182f, 0.853f, 3.022f, 1.104f, 4.636f, 0.803f)
            curveToRelative(0.422f, -0.079f, 0.516f, -0.429f, 0.088f, -0.627f)
            curveToRelative(-1.407f, -0.65f, -2.793f, -2.807f, -3.228f, -4.148f)
            curveToRelative(-0.083f, -0.257f, 0.019f, -0.436f, 0.264f, -0.536f)
            curveToRelative(1.054f, -0.428f, 1.956f, -1.184f, 1.956f, -1.916f)
            curveToRelative(0f, -0.526f, -0.418f, -0.88f, -1.066f, -0.88f)
            curveToRelative(-0.569f, 0f, -1.406f, 0.271f, -1.979f, 0.364f)
            curveToRelative(-0.257f, 0.042f, -0.41f, -0.157f, -0.32f, -0.407f)
            curveToRelative(0.254f, -0.716f, 0.457f, -1.885f, 0.457f, -2.656f)
            curveToRelative(0f, -2.986f, -2.434f, -5.488f, -5.864f, -5.488f)
            close()
        }.build()
    }

    // 7. Skype Vector Logo
    val Skype: ImageVector by lazy {
        ImageVector.Builder(
            name = "Skype",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.White)) {
            moveTo(12.052f, 0.005f)
            curveTo(8.723f, 0.046f, 5.762f, 1.642f, 3.99f, 4.195f)
            curveTo(1.436f, 5.968f, -0.16f, 8.928f, -0.001f, 12.257f)
            curveTo(0.163f, 15.688f, 2.015f, 18.66f, 4.795f, 20.354f)
            curveTo(6.527f, 22.753f, 9.387f, 24.168f, 12.5f, 24f)
            curveTo(15.829f, 23.959f, 18.79f, 22.363f, 20.562f, 19.81f)
            curveTo(23.116f, 18.037f, 24.712f, 15.077f, 24.553f, 11.748f)
            curveTo(24.389f, 8.317f, 22.537f, 5.345f, 19.757f, 3.651f)
            curveTo(18.025f, 1.252f, 15.165f, -0.163f, 12.052f, 0.005f)
            close()
        }.build()
    }

    // 8. Gmail Vector Logo
    val Gmail: ImageVector by lazy {
        ImageVector.Builder(
            name = "Gmail",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.White)) {
            moveTo(20f, 4f)
            lineTo(4f, 4f)
            curveTo(2.9f, 4f, 2.01f, 4.9f, 2.01f, 6f)
            lineTo(2f, 18f)
            curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f)
            lineTo(20f, 20f)
            curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f)
            lineTo(22f, 6f)
            curveTo(22f, 4.9f, 21.1f, 4f, 20f, 4f)
            close()
            moveTo(20f, 8f)
            lineTo(12f, 13f)
            lineTo(4f, 8f)
            lineTo(4f, 6f)
            lineTo(12f, 11f)
            lineTo(20f, 6f)
            lineTo(20f, 8f)
            close()
        }.build()
    }

    // 9. Twitter / X Vector Logo
    val TwitterX: ImageVector by lazy {
        ImageVector.Builder(
            name = "TwitterX",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.White)) {
            moveTo(18.244f, 2.25f)
            lineTo(21.552f, 2.25f)
            lineTo(14.325f, 10.51f)
            lineTo(22.827f, 21.75f)
            lineTo(16.17f, 21.75f)
            lineTo(10.956f, 14.933f)
            lineTo(4.99f, 21.75f)
            lineTo(1.68f, 21.75f)
            lineTo(9.41f, 12.915f)
            lineTo(1.254f, 2.25f)
            lineTo(8.08f, 2.25f)
            lineTo(12.793f, 8.481f)
            lineTo(18.244f, 2.25f)
            close()
        }.build()
    }

    // 10. Tinder Vector Logo
    val Tinder: ImageVector by lazy {
        ImageVector.Builder(
            name = "Tinder",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.White)) {
            moveTo(12f, 2.012f)
            curveTo(8.653f, 5.093f, 5.5f, 9.412f, 5.5f, 13.5f)
            curveTo(5.5f, 17.09f, 8.41f, 20f, 12f, 20f)
            curveTo(15.59f, 20f, 18.5f, 17.09f, 18.5f, 13.5f)
            curveTo(18.5f, 9.412f, 15.347f, 5.093f, 12f, 2.012f)
            close()
        }.build()
    }

    // 11. IMO Vector Logo
    val Imo: ImageVector by lazy {
        ImageVector.Builder(
            name = "IMO",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(fill = SolidColor(Color.White)) {
            moveTo(12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 14.58f, 2.97f, 16.93f, 4.59f, 18.71f)
            lineTo(3.5f, 22f)
            lineTo(6.93f, 20.91f)
            curveTo(8.47f, 21.61f, 10.19f, 22f, 12f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
            close()
            moveTo(11f, 7f)
            lineTo(13f, 7f)
            lineTo(13f, 9f)
            lineTo(11f, 9f)
            lineTo(11f, 7f)
            close()
            moveTo(11f, 11f)
            lineTo(13f, 11f)
            lineTo(13f, 17f)
            lineTo(11f, 17f)
            lineTo(11f, 11f)
            close()
        }.build()
    }
}
