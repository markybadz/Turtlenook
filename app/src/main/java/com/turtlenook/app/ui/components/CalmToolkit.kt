package com.turtlenook.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.turtlenook.app.data.db.CalmingActivityEntity

/**
 * The child's calm toolkit (Bubble breathing, Glitter jar, My comfort thing, ...) as one reusable
 * two-column grid. Used by both Calm Mode ("You are safe. Take your time.") and "My calm things",
 * so layout, tile size and tap wiring live in one place.
 *
 * [header] adds full-width rows above the tiles; [footer] adds rows after them. The grid ends with
 * navigation-bar padding plus breathing room so the last row is never clipped.
 */
@Composable
fun CalmToolkitGrid(
    activities: List<CalmingActivityEntity>,
    onPick: (CalmingActivityEntity) -> Unit,
    modifier: Modifier = Modifier,
    header: LazyGridScope.() -> Unit = {},
    footer: LazyGridScope.() -> Unit = {},
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(top = 12.dp, bottom = navBarsBottomPadding()),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier,
    ) {
        header()
        items(activities, key = { it.id }) { a ->
            BigTile(label = a.title, onClick = { onPick(a) }) { ActivityPicture(a, size = 64.dp, emojiSize = 48) }
        }
        footer()
    }
}
