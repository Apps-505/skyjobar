package com.leclaude.skyjobar.ui.icons

import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.icons_change_of
import com.leclaude.skyjobar.ui.components.PlayerAvatar
import org.jetbrains.compose.resources.stringResource

/** Pastille d'un joueur qui, touchée, ouvre le choix de son icône. */
@Composable
fun EditableAvatar(name: String, colorIndex: Int, size: Dp, onIconChange: (String) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val icon = LocalPlayerIcons.current[name]
    val description = stringResource(Res.string.icons_change_of, name)
    IconButton(
        onClick = { picking = true },
        modifier = Modifier
            .size(size)
            .semantics { contentDescription = description },
    ) {
        PlayerAvatar(name = name, colorIndex = colorIndex, size = size, icon = icon)
    }
    if (picking) {
        PlayerIconPicker(
            selected = icon,
            onPick = {
                picking = false
                onIconChange(it)
            },
            onDismiss = { picking = false },
        )
    }
}
