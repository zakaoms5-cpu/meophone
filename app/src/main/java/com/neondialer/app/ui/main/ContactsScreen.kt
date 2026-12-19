package com.neondialer.app.ui.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neondialer.app.data.ContactEntry
import com.neondialer.app.logic.PhoneFormatter
import com.neondialer.app.logic.T9Search
import com.neondialer.app.ui.theme.LocalHazeState
import com.neondialer.app.ui.theme.LocalNeonPalette
import com.neondialer.app.ui.theme.liquidGlass
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch

@Composable
fun ContactsScreen(
    contacts: List<ContactEntry>,
    hasContactsPermission: Boolean,
    isRtlScript: Boolean,
    onRequestPermissions: () -> Unit,
    onOpenProfile: (ContactEntry) -> Unit,
    onCallNumber: (String) -> Unit,
    onAddContact: () -> Unit,
    onEditContact: (ContactEntry) -> Unit,
    onShareContact: (ContactEntry) -> Unit,
    onDeleteContact: (ContactEntry) -> Unit,
    onBlockContact: (ContactEntry) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalNeonPalette.current
    val hazeState = LocalHazeState.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val filtered by remember(contacts, searchQuery) {
        derivedStateOf {
            if (searchQuery.isBlank()) contacts
            else contacts.filter { c ->
                T9Search.matchContact(c.displayName, c.primaryNumber, searchQuery).matched
            }
        }
    }

    val favorites by remember(contacts) {
        derivedStateOf { contacts.filter { it.starred } }
    }

    val grouped by remember(filtered) {
        derivedStateOf {
            filtered.groupBy { it.sectionLetter }.toSortedMap(compareBy { if (it == "#") "ZZZ" else it })
        }
    }

    val indexLetters = remember(isRtlScript, grouped) {
        val defaults = if (isRtlScript) {
            listOf("ا", "ب", "پ", "ت", "ج", "ح", "د", "ر", "س", "ص", "ع", "ف", "ک", "ل", "م", "ن", "ه", "و", "ی", "#")
        } else {
            ('A'..'Z').map { it.toString() } + "#"
        }
        val present = grouped.keys.toList()
        if (present.size > 6) present else defaults
    }

    val sectionScrollIndex = remember(grouped, favorites, searchQuery) {
        val map = mutableMapOf<String, Int>()
        var cursor = if (!hasContactsPermission) 1 else 0
        if (searchQuery.isBlank() && favorites.isNotEmpty()) cursor += 1
        grouped.forEach { (letter, list) ->
            map[letter] = cursor
            cursor += 1 + list.size
        }
        map
    }

    Box(modifier = modifier.fillMaxSize()) {
        val sourceMod = if (hazeState != null) Modifier.hazeSource(hazeState) else Modifier

        LazyColumn(
            state = listState,
            modifier = sourceMod.fillMaxSize(),
            contentPadding = PaddingValues(top = 104.dp, bottom = 112.dp, start = 14.dp, end = 34.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!hasContactsPermission) {
                item(key = "contacts_perm") {
                    PermissionBannerCard(
                        title = "Contacts access needed",
                        body = "Allow Contacts permission to browse, search, and manage people offline.",
                        actionLabel = "Grant access",
                        onClick = onRequestPermissions
                    )
                }
            }

            if (searchQuery.isBlank() && favorites.isNotEmpty()) {
                item(key = "favorites_strip") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Favorites",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(favorites, key = { "fav_${it.id}" }) { fav ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(72.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onCallNumber(fav.primaryNumber) }
                                        .padding(vertical = 6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .liquidGlass(shape = CircleShape, elevated = false),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = fav.displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                            color = palette.accent,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 20.sp
                                        )
                                        Icon(
                                            Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = palette.warning,
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(16.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = fav.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (grouped.isEmpty()) {
                item(key = "empty_contacts") {
                    EmptyStateCard(
                        icon = Icons.Rounded.Contacts,
                        title = "No contacts yet",
                        subtitle = "Tap + to add a contact locally."
                    )
                }
            } else {
                grouped.forEach { (letter, list) ->
                    item(key = "sec_$letter") {
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 10.dp, top = 8.dp, bottom = 2.dp)
                        )
                    }
                    items(list, key = { it.id }) { contact ->
                        ContactListRow(
                            contact = contact,
                            onTap = { onOpenProfile(contact) },
                            onEdit = { onEditContact(contact) },
                            onShare = { onShareContact(contact) },
                            onDelete = { onDeleteContact(contact) },
                            onBlock = { onBlockContact(contact) }
                        )
                    }
                }
            }
        }

        // Alphabet side index rail (Latin + Arabic/Persian)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .padding(top = 112.dp, bottom = 116.dp, end = 4.dp)
                .width(24.dp)
                .pointerInput(indexLetters, sectionScrollIndex) {
                    detectVerticalDragGestures { change, _ ->
                        val frac = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 0.999f)
                        val idx = (frac * indexLetters.size).toInt().coerceIn(0, indexLetters.lastIndex)
                        val targetLetter = indexLetters[idx]
                        val scrollIdx = sectionScrollIndex[targetLetter]
                        if (scrollIdx != null) {
                            scope.launch { listState.scrollToItem(scrollIdx) }
                        }
                    }
                },
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            indexLetters.forEach { letter ->
                Text(
                    text = letter,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (sectionScrollIndex.containsKey(letter)) palette.accent else palette.textTertiary,
                    modifier = Modifier.clickable {
                        sectionScrollIndex[letter]?.let { idx ->
                            scope.launch { listState.scrollToItem(idx) }
                        }
                    }
                )
            }
        }

        // Floating glass header row
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            AnimatedContent(
                targetState = searchExpanded,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "contacts_top_bar"
            ) { expanded ->
                if (expanded) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .liquidGlass(shape = CircleShape, blurRadius = 22.dp)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Search, null, tint = palette.accent, modifier = Modifier.padding(start = 8.dp).size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text("Search contacts…", color = palette.textTertiary, style = MaterialTheme.typography.bodyMedium)
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
                                cursorBrush = SolidColor(palette.accent),
                                modifier = Modifier.fillMaxWidth().testTag("contacts_search_input")
                            )
                        }
                        IconButton(
                            onClick = {
                                searchQuery = ""
                                searchExpanded = false
                            }
                        ) {
                            Icon(Icons.Rounded.Close, "Close search", tint = palette.textSecondary)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .liquidGlass(shape = CircleShape, blurRadius = 22.dp)
                                .testTag("contacts_search_button")
                                .clickable { searchExpanded = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Search, "Search contacts", tint = palette.textPrimary, modifier = Modifier.size(21.dp))
                        }

                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .liquidGlass(shape = CircleShape, blurRadius = 22.dp)
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Contacts (${contacts.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textPrimary
                            )
                        }

                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .liquidGlass(shape = CircleShape, blurRadius = 22.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onAddContact,
                                modifier = Modifier.testTag("contacts_add_button")
                            ) {
                                Icon(Icons.Rounded.PersonAdd, "Add contact", tint = palette.accent, modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("contacts_settings_button")
                            ) {
                                Icon(Icons.Rounded.Settings, "Settings", tint = palette.textPrimary, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContactListRow(
    contact: ContactEntry,
    onTap: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onBlock: () -> Unit
) {
    val palette = LocalNeonPalette.current
    var menuOpen by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(shape = RoundedCornerShape(20.dp), blurRadius = 14.dp, elevated = false)
                .combinedClickable(
                    onClick = onTap,
                    onLongClick = { menuOpen = true }
                )
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("contact_row_${contact.id}"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = contact.displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "#",
                    color = palette.accent,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contact.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = PhoneFormatter.formatDisplay(contact.primaryNumber),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (contact.starred) {
                Icon(
                    Icons.Rounded.Star,
                    contentDescription = "Favorite",
                    tint = palette.warning,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text("Edit") },
                leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                onClick = { menuOpen = false; onEdit() }
            )
            DropdownMenuItem(
                text = { Text("Share") },
                leadingIcon = { Icon(Icons.Rounded.Share, null) },
                onClick = { menuOpen = false; onShare() }
            )
            DropdownMenuItem(
                text = { Text("Block") },
                leadingIcon = { Icon(Icons.Rounded.Block, null) },
                onClick = { menuOpen = false; onBlock() }
            )
            DropdownMenuItem(
                text = { Text("Delete", color = palette.danger) },
                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = palette.danger) },
                onClick = { menuOpen = false; onDelete() }
            )
        }
    }
}
