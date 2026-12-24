package com.leclaude.skyjobar.ui.icons

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.action_cancel
import com.leclaude.skyjobar.resources.ic_close
import com.leclaude.skyjobar.resources.icon_language
import com.leclaude.skyjobar.resources.icons_animals
import com.leclaude.skyjobar.resources.icons_none
import com.leclaude.skyjobar.resources.icons_objects
import com.leclaude.skyjobar.resources.icons_plants
import com.leclaude.skyjobar.resources.icons_search
import com.leclaude.skyjobar.resources.icons_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val tabs: List<Pair<PlayerIconCategory, StringResource>> = listOf(
    PlayerIconCategory.ANIMALS to Res.string.icons_animals,
    PlayerIconCategory.PLANTS to Res.string.icons_plants,
    PlayerIconCategory.OBJECTS to Res.string.icons_objects,
)

/** Nom d'une icône dans la langue de l'application. */
@Composable
fun iconName(icon: PlayerIcon): String =
    if (stringResource(Res.string.icon_language) == "fr") icon.nameFr else icon.nameEn

/**
 * Choix d'une icône : onglets Animaux / Plantes / Objets et recherche par nom (français ou anglais, dans toutes
 * les catégories). Toucher une icône la choisit et ferme la fenêtre.
 */
@Composable
fun PlayerIconPicker(selected: String?, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var tab by rememberSaveable {
        mutableStateOf(tabs.indexOfFirst { it.first == PlayerIcons.find(selected)?.category }.coerceAtLeast(0))
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(Res.string.icons_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(painterResource(Res.drawable.ic_close), stringResource(Res.string.action_cancel))
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(Res.string.icons_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (query.isBlank()) {
                    PrimaryTabRow(selectedTabIndex = tab) {
                        tabs.forEachIndexed { index, (_, label) ->
                            Tab(selected = tab == index, onClick = {
                                tab = index
                            }, text = { Text(stringResource(label)) })
                        }
                    }
                }
                IconGrid(PlayerIcons.search(query, tabs[tab].first), selected, onPick)
            }
        }
    }
}

@Composable
private fun IconGrid(icons: List<PlayerIcon>, selected: String?, onPick: (String) -> Unit) {
    if (icons.isEmpty()) {
        Text(
            stringResource(Res.string.icons_none),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    LazyVerticalGrid(columns = GridCells.Adaptive(CELL_SIZE.dp), modifier = Modifier.fillMaxWidth()) {
        items(icons, key = { it.id }) { icon ->
            val name = iconName(icon)
            val isSelected = icon.id == selected
            val colors = MaterialTheme.colorScheme
            val background = if (isSelected) colors.secondaryContainer else colors.surface
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .aspectRatio(1f)
                    .padding(4.dp)
                    .background(background, RoundedCornerShape(12.dp))
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onPick(icon.id) })
                    .semantics { contentDescription = name },
            ) {
                Image(painterResource(icon.drawable), contentDescription = null, modifier = Modifier.size(ICON_SIZE.dp))
            }
        }
    }
}

private const val CELL_SIZE = 56
private const val ICON_SIZE = 36
