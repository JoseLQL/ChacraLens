package com.chacralens.app.core.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Small icons the Material core set lacks, drawn on the standard 24×24 grid. */
object ChacraIcons {
    /** Speech bubble with two text lines: the assistant. */
    val Chat: ImageVector by lazy {
        icon(
            "Chat",
            "M6,3h12a2,2 0 0,1 2,2v10a2,2 0 0,1 -2,2H9l-5,4V5a2,2 0 0,1 2,-2z" +
                "M7,7.5h10v1.6H7z" +
                "M7,11h7v1.6H7z",
        )
    }

    /** Photo camera with lens: take a photo. */
    val Camera: ImageVector by lazy {
        icon(
            "Camera",
            "M9,4h6l1.5,2H20a2,2 0 0,1 2,2v10a2,2 0 0,1 -2,2H4a2,2 0 0,1 -2,-2V8a2,2 0 0,1 2,-2h3.5z" +
                "M12,9a4,4 0 1,0 0,8a4,4 0 1,0 0,-8z" +
                "M12,11a2,2 0 1,0 0,4a2,2 0 1,0 0,-4z",
        )
    }

    /** Open book: the disease guide. */
    val Book: ImageVector by lazy {
        icon(
            "Book",
            "M2.5,5.6C5.3,4.4 8.5,4.5 11.2,6.1V19.6C8.5,18.1 5.3,18 2.5,19.1z" +
                "M12.8,6.1C15.5,4.5 18.7,4.4 21.5,5.6V19.1C18.7,18 15.5,18.1 12.8,19.6z",
        )
    }

    private fun icon(name: String, pathData: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).addPath(
            pathData = addPathNodes(pathData),
            pathFillType = PathFillType.EvenOdd,
            fill = SolidColor(Color.Black),
        ).build()
}
