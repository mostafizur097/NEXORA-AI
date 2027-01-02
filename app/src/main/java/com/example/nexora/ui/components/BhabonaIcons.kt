package com.example.nexora.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Lightweight drop-in replacements for the subset of Material Extended icons used by Bhabona AI.
 *
 * Keeping only the exact ~60 needed icons in a single class eliminates the ~35 MB
 * `material-icons-extended` artifact (35,000+ classes), preventing D8 OutOfMemoryError on
 * constrained mobile IDEs like CodeAssist (256 MB heap).
 */
object BhabonaIcons {
    private fun icon(
        name: String,
        pathData: String,
        autoMirror: Boolean = false,
        fillType: PathFillType = PathFillType.NonZero
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror
    ).addPath(
        pathData = PathParser().parsePathString(pathData).toNodes(),
        pathFillType = fillType,
        fill = SolidColor(Color.Black)
    ).build()

    // AutoMirrored icons
    val NoteAdd: ImageVector by lazy {
        icon(
            "NoteAdd",
            "M14,2H6c-1.1,0-1.99,0.9-1.99,2L4,20c0,1.1 0.89,2 1.99,2H18c1.1,0 2-0.9 2-2V8l-6-6zm2,14h-3v3h-2v-3H8v-2h3v-3h2v3h3v2zm-3-7V3.5L18.5,9H13z",
            autoMirror = true
        )
    }

    val PlaylistAddCheck: ImageVector by lazy {
        icon(
            "PlaylistAddCheck",
            "M3,10h11v2H3v-2zm0-4h11v2H3V6zm0,8h7v2H3v-2zm17.59-2.07l-4.25,4.24-2.12-2.12-1.41,1.41L16.34,19l5.66-5.66-1.41-1.41z",
            autoMirror = true
        )
    }

    val VolumeOff: ImageVector by lazy {
        icon(
            "VolumeOff",
            "M16.5,12c0-1.77-1.02-3.29-2.5-4.03v2.21l2.45,2.45c0.03-0.2 0.05-0.41 0.05-0.63zm2.5,0c0,0.94-0.2,1.82-0.54,2.64l1.51,1.51C20.63,14.91 21,13.5 21,12c0-4.28-2.99-7.86-7-8.77v2.06c2.89,0.86 5,3.54 5,6.71zM4.27,3L3,4.27 7.73,9H3v6h4l5,5v-6.73l4.25,4.25c-0.67,0.52-1.42,0.93-2.25,1.18v2.06c1.38-0.31 2.63-0.95 3.69-1.81L19.73,21 21,19.73l-9-9L4.27,3zM12,4L9.91,6.09 12,8.18V4z",
            autoMirror = true
        )
    }

    val VolumeUp: ImageVector by lazy {
        icon(
            "VolumeUp",
            "M3,9v6h4l5,5V4L7,9H3zm13.5,3c0-1.77-1.02-3.29-2.5-4.03v8.05c1.48-0.73 2.5-2.25 2.5-4.02zM14,3.23v2.06c2.89,0.86 5,3.54 5,6.71s-2.11,5.85-5,6.71v2.06c4.01-0.91 7-4.49 7-8.77s-2.99-7.86-7-8.77z",
            autoMirror = true
        )
    }

    // Outlined variants
    val AutoAwesomeOutlined: ImageVector by lazy {
        icon(
            "AutoAwesomeOutlined",
            "M19,9l1.25-2.75L23,5l-2.75-1.25L19,1l-1.25,2.75L15,5l2.75,1.25L19,9zm-7.5,0.5L9,4 6.5,9.5 1,12l5.5,2.5L9,20l2.5-5.5L17,12l-5.5-2.5zM19,15l-1.25,2.75L15,19l2.75,1.25L19,23l1.25-2.75L23,19l-2.75-1.25L19,15zm-8.5-3.5L9,15l-1.5-3.5L4,10l3.5-1.5L9,5l1.5,3.5L14,10l-3.5,1.5z",
            fillType = PathFillType.EvenOdd
        )
    }

    val ChatBubbleOutline: ImageVector by lazy {
        icon(
            "ChatBubbleOutline",
            "M20,2H4c-1.1,0-2,0.9-2,2v18l4-4h14c1.1,0 2-0.9 2-2V4c0-1.1-0.9-2-2-2zm0,14H6l-2,2V4h16v12z"
        )
    }

    val GridViewOutlined: ImageVector by lazy {
        icon(
            "GridViewOutlined",
            "M3,3v8h8V3H3zm6,6H5V5h4v4zm-6,4v8h8v-8H3zm6,6H5v-4h4v4zm4-16v8h8V3h-8zm6,6h-4V5h4v4zm-6,4v8h8v-8h-8zm6,6h-4v-4h4v4z"
        )
    }

    // Rounded / filled icons
    val AccessibilityNew: ImageVector by lazy {
        icon(
            "AccessibilityNew",
            "M20.5,6c-2.61,0.7-5.67,1-8.5,1s-5.89-0.3-8.5-1L3,8c1.86,0.5 4,0.83 6,1v13h2v-6h2v6h2V9c2-0.17 4.14-0.5 6-1l-0.5-2zM12,6c1.1,0 2-0.9 2-2s-0.9-2-2-2-2,0.9-2,2 0.9,2 2,2z"
        )
    }

    val Archive: ImageVector by lazy {
        icon(
            "Archive",
            "M20.54,5.23l-1.39-1.68C18.88,3.21 18.47,3 18,3H6c-0.47,0-0.88,0.21-1.16,0.55L3.46,5.23C3.17,5.57 3,6.02 3,6.5V19c0,1.1 0.9,2 2,2h14c1.1,0 2-0.9 2-2V6.5c0-0.48-0.17-0.93-0.46-1.27zM12,17.5L6.5,12H10v-2h4v2h3.5L12,17.5zM5.12,5l0.81-1h12l0.94,1H5.12z"
        )
    }

    val AutoAwesome: ImageVector by lazy {
        icon(
            "AutoAwesome",
            "M19,9l1.25-2.75L23,5l-2.75-1.25L19,1l-1.25,2.75L15,5l2.75,1.25L19,9zm-7.5,0.5L9,4 6.5,9.5 1,12l5.5,2.5L9,20l2.5-5.5L17,12l-5.5-2.5zM19,15l-1.25,2.75L15,19l2.75,1.25L19,23l1.25-2.75L23,19l-2.75-1.25L19,15z"
        )
    }

    val BatterySaver: ImageVector by lazy {
        icon(
            "BatterySaver",
            "M16,4h-2V2h-4v2H8C7.45,4 7,4.45 7,5v16c0,0.55 0.45,1 1,1h8c0.55,0 1-0.45 1-1V5c0-0.55-0.45-1-1-1zm-1,10h-2v2h-2v-2H9v-2h2v-2h2v2h2v2z"
        )
    }

    val Block: ImageVector by lazy {
        icon(
            "Block",
            "M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10-4.48 10-10S17.52,2 12,2zM4,12c0-4.42 3.58-8 8-8 1.85,0 3.55,0.63 4.9,1.69L5.69,16.9C4.63,15.55 4,13.85 4,12zm8,8c-1.85,0-3.55-0.63-4.9-1.69L18.31,7.1C19.37,8.45 20,10.15 20,12c0,4.42-3.58,8-8,8z"
        )
    }

    val Bluetooth: ImageVector by lazy {
        icon(
            "Bluetooth",
            "M17.71,7.71L12,2h-1v7.59L6.41,5 5,6.41 10.59,12 5,17.59 6.41,19 11,14.41V22h1l5.71-5.71-4.3-4.29 4.3-4.29zM13,5.83l1.88,1.88L13,9.59V5.83zm1.88,10.46L13,18.17v-3.76l1.88,1.88z"
        )
    }

    val Brightness6: ImageVector by lazy {
        icon(
            "Brightness6",
            "M20,15.31L23.31,12 20,8.69V4h-4.69L12,0.69 8.69,4H4v4.69L0.69,12 4,15.31V20h4.69L12,23.31 15.31,20H20v-4.69zM12,18V6c3.31,0 6,2.69 6,6s-2.69,6-6,6z"
        )
    }

    val CalendarToday: ImageVector by lazy {
        icon(
            "CalendarToday",
            "M20,3h-1V1h-2v2H7V1H5v2H4c-1.1,0-2,0.9-2,2v16c0,1.1 0.9,2 2,2h16c1.1,0 2-0.9 2-2V5c0-1.1-0.9-2-2-2zm0,18H4V8h16v13z"
        )
    }

    val ChatBubble: ImageVector by lazy {
        icon(
            "ChatBubble",
            "M20,2H4c-1.1,0-2,0.9-2,2v18l4-4h14c1.1,0 2-0.9 2-2V4c0-1.1-0.9-2-2-2z"
        )
    }

    val Checklist: ImageVector by lazy {
        icon(
            "Checklist",
            "M22,7h-9v2h9V7zm0,8h-9v2h9v-2zM5.54,11L2,7.46l1.41-1.41 2.12,2.12 4.24-4.24 1.41,1.41L5.54,11zm0,8L2,15.46l1.41-1.41 2.12,2.12 4.24-4.24 1.41,1.41L5.54,19z"
        )
    }

    val Code: ImageVector by lazy {
        icon(
            "Code",
            "M9.4,16.6L4.8,12l4.6-4.6L8,6l-6,6 6,6 1.4-1.4zm5.2,0l4.6-4.6-4.6-4.6L16,6l6,6-6,6-1.4-1.4z"
        )
    }

    val ContentCopy: ImageVector by lazy {
        icon(
            "ContentCopy",
            "M16,1H4c-1.1,0-2,0.9-2,2v14h2V3h12V1zm3,4H8c-1.1,0-2,0.9-2,2v14c0,1.1 0.9,2 2,2h11c1.1,0 2-0.9 2-2V7c0-1.1-0.9-2-2-2zm0,16H8V7h11v14z"
        )
    }

    val DarkMode: ImageVector by lazy {
        icon(
            "DarkMode",
            "M12,3c-4.97,0-9,4.03-9,9s4.03,9 9,9 9-4.03 9-9c0-0.46-0.04-0.92-0.1-1.36-0.98,1.37-2.58,2.26-4.4,2.26-2.98,0-5.4-2.42-5.4-5.4 0-1.81 0.89-3.42 2.26-4.4-0.44-0.06-0.9-0.1-1.36-0.1z"
        )
    }

    val Dashboard: ImageVector by lazy {
        icon(
            "Dashboard",
            "M3,13h8V3H3v10zm0,8h8v-6H3v6zm10,0h8V11h-8v10zm0-18v6h8V3h-8z"
        )
    }

    val DeleteForever: ImageVector by lazy {
        icon(
            "DeleteForever",
            "M6,19c0,1.1 0.9,2 2,2h8c1.1,0 2-0.9 2-2V7H6v12zm2.46-7.12l1.41-1.41L12,12.59l2.12-2.12 1.41,1.41L13.41,14l2.12,2.12-1.41,1.41L12,15.41l-2.12,2.12-1.41-1.41L10.59,14l-2.13-2.12zM15.5,4l-1-1h-5l-1,1H5v2h14V4z"
        )
    }

    val DeleteSweep: ImageVector by lazy {
        icon(
            "DeleteSweep",
            "M15,16h4v2h-4zm0-8h7v2h-7zm0,4h6v2h-6zM3,18c0,1.1 0.9,2 2,2h6c1.1,0 2-0.9 2-2V8H3v10zM14,5h-3l-1-1H6L5,5H2v2h12z"
        )
    }

    val Description: ImageVector by lazy {
        icon(
            "Description",
            "M14,2H6c-1.1,0-1.99,0.9-1.99,2L4,20c0,1.1 0.89,2 1.99,2H18c1.1,0 2-0.9 2-2V8l-6-6zm2,16H8v-2h8v2zm0-4H8v-2h8v2zm-3-5V3.5L18.5,9H13z"
        )
    }

    val Dialpad: ImageVector by lazy {
        icon(
            "Dialpad",
            "M12,19c-1.1,0-2,0.9-2,2s0.9,2 2,2 2-0.9 2-2-0.9-2-2-2zM6,1c-1.1,0-2,0.9-2,2s0.9,2 2,2 2-0.9 2-2-0.9-2-2-2zm0,6c-1.1,0-2,0.9-2,2s0.9,2 2,2 2-0.9 2-2-0.9-2-2-2zm0,6c-1.1,0-2,0.9-2,2s0.9,2 2,2 2-0.9 2-2-0.9-2-2-2zm12-8c1.1,0 2-0.9 2-2s-0.9-2-2-2-2,0.9-2,2 0.9,2 2,2zm-6,8c-1.1,0-2,0.9-2,2s0.9,2 2,2 2-0.9 2-2-0.9-2-2-2zm6,0c-1.1,0-2,0.9-2,2s0.9,2 2,2 2-0.9 2-2-0.9-2-2-2zm0-6c-1.1,0-2,0.9-2,2s0.9,2 2,2 2-0.9 2-2-0.9-2-2-2zm-6,0c-1.1,0-2,0.9-2,2s0.9,2 2,2 2-0.9 2-2-0.9-2-2-2zm0-6c-1.1,0-2,0.9-2,2s0.9,2 2,2 2-0.9 2-2-0.9-2-2-2z"
        )
    }

    val Download: ImageVector by lazy {
        icon(
            "Download",
            "M5,20h14v-2H5v2zM19,9h-4V3H9v6H5l7,7 7-7z"
        )
    }

    val EditNote: ImageVector by lazy {
        icon(
            "EditNote",
            "M3,10h11v2H3v-2zm0-4h11v2H3V6zm0,8h7v2H3v-2zm15.01-1.13l0.71-0.71c0.39-0.39 1.02-0.39 1.41,0l0.71,0.71c0.39,0.39 0.39,1.02 0,1.41l-0.71,0.71-2.12-2.12zm-0.71,0.71l-5.3,5.3V21h2.12l5.3-5.3-2.12-2.12z"
        )
    }

    val ErrorOutline: ImageVector by lazy {
        icon(
            "ErrorOutline",
            "M11,15h2v2h-2zm0-8h2v6h-2zm0.99-5C6.47,2 2,6.48 2,12s4.47,10 9.99,10C17.52,22 22,17.52 22,12S17.52,2 11.99,2zM12,20c-4.42,0-8-3.58-8-8s3.58-8 8-8 8,3.58 8,8-3.58,8-8,8z"
        )
    }

    val FlashlightOff: ImageVector by lazy {
        icon(
            "FlashlightOff",
            "M18,5V2H6v1.17L7.83,5H18zm-2,6l2-3V7H9.83L16,13.17V11zM2.81,2.81L1.39,4.22 8,10.83V22h8v-3.17l3.78,3.78 1.41-1.41L2.81,2.81z"
        )
    }

    val FlashlightOn: ImageVector by lazy {
        icon(
            "FlashlightOn",
            "M6,2h12v3H6zm0,5v1l2,3v11h8V11l2-3V7H6zm6,8.5c-0.83,0-1.5-0.67-1.5-1.5s0.67-1.5 1.5-1.5 1.5,0.67 1.5,1.5-0.67,1.5-1.5,1.5z"
        )
    }

    val Flight: ImageVector by lazy {
        icon(
            "Flight",
            "M21,16v-2l-8-5V3.5c0-0.83-0.67-1.5-1.5-1.5S10,2.67 10,3.5V9l-8,5v2l8-2.5V19l-2,1.5V22l3.5-1 3.5,1v-1.5L13,19v-5.5l8,2.5z"
        )
    }

    val GraphicEq: ImageVector by lazy {
        icon(
            "GraphicEq",
            "M7,18h2V6H7v12zm4,4h2V2h-2v20zm-8-8h2v-4H3v4zm12,4h2V6h-2v12zm4-8v4h2v-4h-2z"
        )
    }

    val GridView: ImageVector by lazy {
        icon(
            "GridView",
            "M3,3h8v8H3zm0,10h8v8H3zm10-10h8v8h-8zm0,10h8v8h-8z"
        )
    }

    val History: ImageVector by lazy {
        icon(
            "History",
            "M13,3c-4.97,0-9,4.03-9,9H1l3.89,3.89 0.07,0.14L9,12H6c0-3.87 3.13-7 7-7s7,3.13 7,7-3.13,7-7,7c-1.93,0-3.68-0.79-4.94-2.06l-1.42,1.42C8.27,19.99 10.51,21 13,21c4.97,0 9-4.03 9-9s-4.03-9-9-9zm-1,5v5l4.28,2.54 0.72-1.21-3.5-2.08V8H12z"
        )
    }

    val Image: ImageVector by lazy {
        icon(
            "Image",
            "M21,19V5c0-1.1-0.9-2-2-2H5c-1.1,0-2,0.9-2,2v14c0,1.1 0.9,2 2,2h14c1.1,0 2-0.9 2-2zM8.5,13.5l2.5,3.01L14.5,12l4.5,6H5l3.5-4.5z"
        )
    }

    val Key: ImageVector by lazy {
        icon(
            "Key",
            "M12.65,10C11.83,7.67 9.61,6 7,6c-3.31,0-6,2.69-6,6s2.69,6 6,6c2.61,0 4.83-1.67 5.65-4H17v4h4v-4h2v-4H12.65zM7,14c-1.1,0-2-0.9-2-2s0.9-2 2-2 2,0.9 2,2-0.9,2-2,2z"
        )
    }

    val Language: ImageVector by lazy {
        icon(
            "Language",
            "M11.99,2C6.47,2 2,6.48 2,12s4.47,10 9.99,10C17.52,22 22,17.52 22,12S17.52,2 11.99,2zm6.93,6h-2.95c-0.32-1.25-0.78-2.45-1.38-3.56 1.84,0.63 3.37,1.91 4.33,3.56zM12,4.04c0.83,1.2 1.48,2.53 1.91,3.96h-3.82c0.43-1.43 1.08-2.76 1.91-3.96zM4.26,14C4.1,13.36 4,12.69 4,12s0.1-1.36 0.26-2h3.38c-0.08,0.66-0.14,1.32-0.14,2 0,0.68 0.06,1.34 0.14,2H4.26zm0.82,2h2.95c0.32,1.25 0.78,2.45 1.38,3.56-1.84-0.63-3.37-1.9-4.33-3.56zm2.95-8H5.08c0.96-1.66 2.49-2.93 4.33-3.56C8.81,5.55 8.35,6.75 8.03,8zM12,19.96c-0.83-1.2-1.48-2.53-1.91-3.96h3.82c-0.43,1.43-1.08,2.76-1.91,3.96zM14.34,14H9.66c-0.09-0.66-0.16-1.32-0.16-2 0-0.68 0.07-1.35 0.16-2h4.68c0.09,0.65 0.16,1.32 0.16,2 0,0.68-0.07,1.34-0.16,2zm0.25,5.56c0.6-1.11 1.06-2.31 1.38-3.56h2.95c-0.96,1.65-2.49,2.93-4.33,3.56zM16.36,14c0.08-0.66 0.14-1.32 0.14-2 0-0.68-0.06-1.34-0.14-2h3.38c0.16,0.64 0.26,1.31 0.26,2s-0.1,1.36-0.26,2h-3.38z"
        )
    }

    val LightMode: ImageVector by lazy {
        icon(
            "LightMode",
            "M12,7c-2.76,0-5,2.24-5,5s2.24,5 5,5 5-2.24 5-5-2.24-5-5-5zM2,13h2c0.55,0 1-0.45 1-1s-0.45-1-1-1H2c-0.55,0-1,0.45-1,1s0.45,1 1,1zm18,0h2c0.55,0 1-0.45 1-1s-0.45-1-1-1h-2c-0.55,0-1,0.45-1,1s0.45,1 1,1zM11,2v2c0,0.55 0.45,1 1,1s1-0.45 1-1V2c0-0.55-0.45-1-1-1s-1,0.45-1,1zm0,18v2c0,0.55 0.45,1 1,1s1-0.45 1-1v-2c0-0.55-0.45-1-1-1s-1,0.45-1,1zM5.99,4.58c-0.39-0.39-1.03-0.39-1.41,0-0.39,0.39-0.39,1.03 0,1.41l1.06,1.06c0.39,0.39 1.03,0.39 1.41,0s0.39-1.03 0-1.41L5.99,4.58zm12.37,12.37c-0.39-0.39-1.03-0.39-1.41,0-0.39,0.39-0.39,1.03 0,1.41l1.06,1.06c0.39,0.39 1.03,0.39 1.41,0 0.39-0.39 0.39-1.03 0-1.41l-1.06-1.06zm1.06-10.96c0.39-0.39 0.39-1.03 0-1.41-0.39-0.39-1.03-0.39-1.41,0l-1.06,1.06c-0.39,0.39-0.39,1.03 0,1.41s1.03,0.39 1.41,0l1.06-1.06zM7.05,18.36c0.39-0.39 0.39-1.03 0-1.41-0.39-0.39-1.03-0.39-1.41,0l-1.06,1.06c-0.39,0.39-0.39,1.03 0,1.41s1.03,0.39 1.41,0l1.06-1.06z"
        )
    }

    val Memory: ImageVector by lazy {
        icon(
            "Memory",
            "M15,9H9v6h6V9zm-2,4h-2v-2h2v2zm8-2V9h-2V7c0-1.1-0.9-2-2-2h-2V3h-2v2h-2V3H9v2H7c-1.1,0-2,0.9-2,2v2H3v2h2v2H3v2h2v2c0,1.1 0.9,2 2,2h2v2h2v-2h2v2h2v-2h2c1.1,0 2-0.9 2-2v-2h2v-2h-2v-2h2zm-4,6H7V7h10v10z"
        )
    }

    val Mic: ImageVector by lazy {
        icon(
            "Mic",
            "M12,14c1.66,0 2.99-1.34 2.99-3L15,5c0-1.66-1.34-3-3-3S9,3.34 9,5v6c0,1.66 1.34,3 3,3zm5.3-3c0,3-2.54,5.1-5.3,5.1S6.7,14 6.7,11H5c0,3.41 2.72,6.23 6,6.72V21h2v-3.28c3.28-0.48 6-3.3 6-6.72h-1.7z"
        )
    }

    val NetworkCell: ImageVector by lazy {
        icon(
            "NetworkCell",
            "M2,22h20V2L2,22z"
        )
    }

    val OpenInBrowser: ImageVector by lazy {
        icon(
            "OpenInBrowser",
            "M19,4H5c-1.11,0-2,0.9-2,2v12c0,1.1 0.89,2 2,2h4v-2H5V8h14v10h-4v2h4c1.1,0 2-0.9 2-2V6c0-1.1-0.89-2-2-2zm-7,6l-4,4h3v6h2v-6h3l-4-4z"
        )
    }

    val Palette: ImageVector by lazy {
        icon(
            "Palette",
            "M12,3c-4.97,0-9,4.03-9,9s4.03,9 9,9c0.83,0 1.5-0.67 1.5-1.5 0-0.39-0.15-0.74-0.39-1.01-0.23-0.26-0.38-0.61-0.38-0.99 0-0.83 0.67-1.5 1.5-1.5H16c2.76,0 5-2.24 5-5 0-4.42-4.03-8-9-8zm-5.5,9c-0.83,0-1.5-0.67-1.5-1.5S5.67,9 6.5,9 8,9.67 8,10.5 7.33,12 6.5,12zm3-4C8.67,8 8,7.33 8,6.5S8.67,5 9.5,5s1.5,0.67 1.5,1.5S10.33,8 9.5,8zm5,0c-0.83,0-1.5-0.67-1.5-1.5S13.67,5 14.5,5s1.5,0.67 1.5,1.5S15.33,8 14.5,8zm3,4c-0.83,0-1.5-0.67-1.5-1.5S16.67,9 17.5,9s1.5,0.67 1.5,1.5-0.67,1.5-1.5,1.5z"
        )
    }

    val Psychology: ImageVector by lazy {
        icon(
            "Psychology",
            "M13,8.57c-0.79,0-1.43,0.64-1.43,1.43s0.64,1.43 1.43,1.43 1.43-0.64 1.43-1.43S13.79,8.57 13,8.57zM13,3C9.25,3 6.2,5.94 6.02,9.64L4.1,12.2C3.85,12.53 4.09,13 4.5,13H6v3c0,1.1 0.9,2 2,2h1v3h7v-4.68c2.36-1.12 4-3.53 4-6.32 0-3.87-3.13-7-7-7zm3,7c0,0.13-0.01,0.26-0.02,0.39l0.83,0.66c0.08,0.06 0.1,0.16 0.05,0.25l-0.8,1.39c-0.05,0.09-0.16,0.12-0.25,0.09l-0.99-0.4c-0.21,0.16-0.43,0.29-0.67,0.39L14,13.83c-0.01,0.1-0.1,0.17-0.2,0.17h-1.6c-0.1,0-0.18-0.07-0.2-0.17l-0.15-1.06c-0.25-0.1-0.47-0.23-0.68-0.39l-0.99,0.4c-0.09,0.03-0.2,0-0.25-0.09l-0.8-1.39c-0.05-0.08-0.03-0.19 0.05-0.25l0.84-0.66C10.01,10.26 10,10.13 10,10c0-0.13 0.02-0.27 0.04-0.39L9.19,8.95c-0.08-0.06-0.1-0.16-0.05-0.26l0.79-1.38c0.05-0.09 0.15-0.12 0.24-0.09l1,0.4c0.2-0.15 0.43-0.29 0.67-0.39L12,6.17C12.02,6.07 12.1,6 12.2,6h1.6c0.1,0 0.18,0.07 0.2,0.17l0.15,1.06c0.24,0.1 0.46,0.23 0.67,0.39l1-0.4c0.09-0.03 0.2,0 0.24,0.09l0.79,1.38c0.05,0.09 0.03,0.2-0.05,0.26l-0.85,0.66c0.03,0.12 0.05,0.26 0.05,0.39z"
        )
    }

    val Public: ImageVector by lazy {
        icon(
            "Public",
            "M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10-4.48 10-10S17.52,2 12,2zm-1,17.93c-3.95-0.49-7-3.85-7-7.93 0-0.62 0.08-1.21 0.21-1.79L9,15v1c0,1.1 0.9,2 2,2v1.93zm6.9-2.54c-0.26-0.81-1-1.39-1.9-1.39h-1v-3c0-0.55-0.45-1-1-1H8v-2h2c0.55,0 1-0.45 1-1V7h2c1.1,0 2-0.9 2-2v-0.41c2.93,1.19 5,4.06 5,7.41 0,2.08-0.8,3.97-2.1,5.39z"
        )
    }

    val PushPin: ImageVector by lazy {
        icon(
            "PushPin",
            "M16,9V4h1c0.55,0 1-0.45 1-1s-0.45-1-1-1H7C6.45,2 6,2.45 6,3s0.45,1 1,1h1v5c0,1.66-1.34,3-3,3v2h5.97v7l1,1 1-1v-7H19v-2c-1.66,0-3-1.34-3-3z"
        )
    }

    val RadioButtonUnchecked: ImageVector by lazy {
        icon(
            "RadioButtonUnchecked",
            "M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10-4.48 10-10S17.52,2 12,2zm0,18c-4.42,0-8-3.58-8-8s3.58-8 8-8 8,3.58 8,8-3.58,8-8,8z"
        )
    }

    val RecordVoiceOver: ImageVector by lazy {
        icon(
            "RecordVoiceOver",
            "M9,13c2.21,0 4-1.79 4-4s-1.79-4-4-4-4,1.79-4,4 1.79,4 4,4zm0,2c-2.67,0-8,1.34-8,4v2h16v-2c0-2.66-5.33-4-8-4zm7.76-9.64l-1.68,1.69c0.84,1.18 0.84,2.71 0,3.89l1.68,1.69c2.02-2.02 2.02-5.07 0-7.27zM20.07,2l-1.63,1.63c2.77,3.02 2.77,7.56 0,10.74L20.07,16c3.9-3.89 3.91-9.95 0-14z"
        )
    }

    val Security: ImageVector by lazy {
        icon(
            "Security",
            "M12,1L3,5v6c0,5.55 3.84,10.74 9,12 5.16-1.26 9-6.45 9-12V5l-9-4zm0,10.99h7c-0.53,4.12-3.28,7.79-7,8.94V12H5V6.3l7-3.11v8.8z"
        )
    }

    val Shield: ImageVector by lazy {
        icon(
            "Shield",
            "M12,1L3,5v6c0,5.55 3.84,10.74 9,12 5.16-1.26 9-6.45 9-12V5l-9-4z"
        )
    }

    val Sms: ImageVector by lazy {
        icon(
            "Sms",
            "M20,2H4c-1.1,0-1.99,0.9-1.99,2L2,22l4-4h14c1.1,0 2-0.9 2-2V4c0-1.1-0.9-2-2-2zM9,11H7V9h2v2zm4,0h-2V9h2v2zm4,0h-2V9h2v2z"
        )
    }

    val Stop: ImageVector by lazy {
        icon(
            "Stop",
            "M6,6h12v12H6z"
        )
    }

    val StopCircle: ImageVector by lazy {
        icon(
            "StopCircle",
            "M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10-4.48 10-10S17.52,2 12,2zm4,14H8V8h8v8z"
        )
    }

    val TaskAlt: ImageVector by lazy {
        icon(
            "TaskAlt",
            "M22,5.18L10.59,16.6l-4.24-4.24 1.41-1.41 2.83,2.83 10-10L22,5.18zM19.79,10.22C19.92,10.79 20,11.39 20,12c0,4.42-3.58,8-8,8s-8-3.58-8-8 3.58-8 8-8c1.58,0 3.04,0.46 4.28,1.25l1.44-1.44C16.1,2.67 14.13,2 12,2 6.48,2 2,6.48 2,12s4.48,10 10,10 10-4.48 10-10c0-1.19-0.22-2.33-0.6-3.39l-1.61,1.61z"
        )
    }

    val Terminal: ImageVector by lazy {
        icon(
            "Terminal",
            "M20,4H4C2.89,4 2,4.9 2,6v12c0,1.1 0.89,2 2,2h16c1.1,0 2-0.9 2-2V6c0-1.1-0.9-2-2-2zm0,14H4V8h16v10zm-2-1h-6v-2h6v2zM7.5,17l-1.41-1.41L8.67,13l-2.59-2.59L7.5,9l4,4-4,4z"
        )
    }

    val Translate: ImageVector by lazy {
        icon(
            "Translate",
            "M12.87,15.07l-2.54-2.51 0.03-0.03c1.74-1.94 2.98-4.17 3.71-6.53H17V4h-7V2H8v2H1v1.99h11.17C11.5,7.92 10.44,9.75 9,11.35 8.07,10.32 7.3,9.19 6.69,8h-2c0.73,1.63 1.73,3.17 2.98,4.56l-5.09,5.02L4,19l5-5 3.11,3.11 0.76-2.04zM18.5,10h-2L12,22h2l1.12-3h4.75L21,22h2l-4.5-12zm-2.62,7l1.62-4.33L19.12,17h-3.24z"
        )
    }

    val UploadFile: ImageVector by lazy {
        icon(
            "UploadFile",
            "M14,2H6c-1.1,0-1.99,0.9-1.99,2L4,20c0,1.1 0.89,2 1.99,2H18c1.1,0 2-0.9 2-2V8l-6-6zm4,18H6V4h7v5h5v11zM8,15.01l1.41,1.41L11,14.84V19h2v-4.16l1.59,1.59L16,15.01 12.01,11z"
        )
    }

    val VisibilityOff: ImageVector by lazy {
        icon(
            "VisibilityOff",
            "M12,7c2.76,0 5,2.24 5,5 0,0.65-0.13,1.26-0.36,1.83l2.92,2.92c1.51-1.26 2.7-2.89 3.43-4.75-1.73-4.39-6-7.5-11-7.5-1.4,0-2.74,0.25-3.98,0.7l2.16,2.16C10.74,7.13 11.35,7 12,7zM2,4.27l2.28,2.28 0.46,0.46C3.08,8.3 1.78,10.02 1,12c1.73,4.39 6,7.5 11,7.5 1.55,0 3.03-0.3 4.38-0.84l0.42,0.42L19.73,22 21,20.73 3.27,3 2,4.27zM7.53,9.8l1.55,1.55c-0.05,0.21-0.08,0.43-0.08,0.65 0,1.66 1.34,3 3,3 0.22,0 0.44-0.03 0.65-0.08l1.55,1.55c-0.67,0.33-1.41,0.53-2.2,0.53-2.76,0-5-2.24-5-5 0-0.79 0.2-1.53 0.53-2.2zm4.31-0.78l3.15,3.15 0.02-0.16c0-1.66-1.34-3-3-3l-0.17,0.01z"
        )
    }

    val Wifi: ImageVector by lazy {
        icon(
            "Wifi",
            "M1,9l2,2c4.97-4.97 13.03-4.97 18,0l2-2C16.93,2.93 7.08,2.93 1,9zm8,8l3,3 3-3c-1.65-1.66-4.34-1.66-6,0zm-4-4l2,2c2.76-2.76 7.24-2.76 10,0l2-2C15.14,9.14 8.87,9.14 5,13z"
        )
    }

    val WorkspacePremium: ImageVector by lazy {
        icon(
            "WorkspacePremium",
            "M9.68,13.69L12,11.93l2.31,1.76-0.88-2.85L15.75,9h-2.84L12,6.19 11.09,9H8.25l2.31,1.84-0.88,2.85zM20,10c0-4.42-3.58-8-8-8s-8,3.58-8,8c0,2.03 0.76,3.87 2,5.28V23l6-2 6,2v-7.72c1.24-1.41 2-3.25 2-5.28zm-8-6c3.31,0 6,2.69 6,6s-2.69,6-6,6-6-2.69-6-6 2.69-6 6-6zm0,15l-4,1.02v-3.1c1.18,0.68 2.54,1.08 4,1.08s2.82-0.4 4-1.08v3.1L12,19z"
        )
    }
}
