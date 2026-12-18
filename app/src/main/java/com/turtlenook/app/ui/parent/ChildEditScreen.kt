package com.turtlenook.app.ui.parent

import com.turtlenook.app.domain.displayName
import androidx.compose.ui.platform.LocalContext
import com.turtlenook.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.turtlenook.app.AppContainer
import com.turtlenook.app.data.repository.Outcome
import com.turtlenook.app.domain.Validation
import com.turtlenook.app.ui.components.Avatars
import com.turtlenook.app.ui.components.CalmTopBar
import com.turtlenook.app.ui.components.EmojiIcon
import com.turtlenook.app.ui.components.ErrorText
import kotlinx.coroutines.launch

/**
 * Create (childId == null) or edit a child profile. Only a nickname is required.
 * We deliberately do not ask for full name, birthday, photo, school or diagnosis.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChildEditScreen(
    container: AppContainer,
    parentId: Long,
    childId: Long?,
    onSaved: (Long) -> Unit,
    onDeleted: () -> Unit,
    onBack: (() -> Unit)?,
) {
    var nickname by rememberSaveable { mutableStateOf("") }
    var age by rememberSaveable { mutableStateOf("") }
    var avatar by rememberSaveable { mutableStateOf(Avatars.first()) }
    var comfort by rememberSaveable { mutableStateOf("") }
    var snack by rememberSaveable { mutableStateOf("") }
    var snackError by rememberSaveable { mutableStateOf<String?>(null) }
    var loaded by rememberSaveable { mutableStateOf(childId == null) }
    var nicknameError by rememberSaveable { mutableStateOf<String?>(null) }
    var ageError by rememberSaveable { mutableStateOf<String?>(null) }
    var comfortError by rememberSaveable { mutableStateOf<String?>(null) }
    var formError by rememberSaveable { mutableStateOf<String?>(null) }
    var saving by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val res = LocalContext.current.resources

    LaunchedEffect(childId) {
        if (childId != null && !loaded) {
            val c = container.childRepository.getChild(parentId, childId)
            if (c != null) {
                nickname = c.nickname
                age = c.age?.toString() ?: ""
                avatar = c.avatarKey
                comfort = c.comfortObject
                snack = c.comfortSnack
            } else {
                formError = res.getString(R.string.child_not_found)
            }
            loaded = true
        }
    }

    val isNew = childId == null
    Scaffold(topBar = { CalmTopBar(stringResource(if (isNew) R.string.child_add_title else R.string.child_edit_title), onBack) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isNew) {
                Text(
                    stringResource(R.string.child_only_nickname),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it.take(Validation.NICKNAME_MAX + 5); nicknameError = null },
                label = { Text(stringResource(R.string.child_nickname_label)) },
                singleLine = true,
                isError = nicknameError != null,
                modifier = Modifier.fillMaxWidth(),
            )
            ErrorText(nicknameError)
            OutlinedTextField(
                value = age,
                onValueChange = { v -> age = v.filter { it.isDigit() }.take(2); ageError = null },
                label = { Text(stringResource(R.string.child_age_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = ageError != null,
                modifier = Modifier.fillMaxWidth(),
            )
            ErrorText(ageError)

            Text(stringResource(R.string.child_pick_avatar), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val avatarCd = stringResource(R.string.child_avatar_cd)
                Avatars.forEach { a ->
                    val sel = a == avatar
                    Surface(
                        onClick = { avatar = a },
                        shape = CircleShape,
                        color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (sel) BorderStroke(3.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .size(60.dp)
                            .semantics { contentDescription = avatarCd.format(a); selected = sel },
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            EmojiIcon(a, size = 30)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = comfort,
                onValueChange = { comfort = it.take(Validation.COMFORT_MAX + 5); comfortError = null },
                label = { Text(stringResource(R.string.child_comfort_label)) },
                placeholder = { Text(stringResource(R.string.child_comfort_placeholder)) },
                singleLine = true,
                isError = comfortError != null,
                modifier = Modifier.fillMaxWidth(),
            )
            ErrorText(comfortError)
            OutlinedTextField(
                value = snack,
                onValueChange = { snack = it.take(Validation.COMFORT_MAX + 5); snackError = null },
                label = { Text(stringResource(R.string.child_snack_label)) },
                placeholder = { Text(stringResource(R.string.child_snack_placeholder)) },
                supportingText = { Text(stringResource(R.string.child_snack_support)) },
                singleLine = true,
                isError = snackError != null,
                modifier = Modifier.fillMaxWidth(),
            )
            ErrorText(snackError)
            ErrorText(formError)

            Button(
                enabled = loaded && !saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                onClick = {
                    nicknameError = Validation.nicknameError(nickname)
                    ageError = Validation.ageError(age)
                    comfortError = Validation.comfortObjectError(comfort)
                    snackError = Validation.comfortObjectError(snack)
                    if (nicknameError != null || ageError != null || comfortError != null || snackError != null) return@Button
                    saving = true
                    scope.launch {
                        val repo = container.childRepository
                        if (childId == null) {
                            when (val r = repo.createChild(parentId, nickname, age, avatar, comfort, snack)) {
                                is Outcome.Ok -> {
                                    container.session.setActiveChild(r.value)
                                    onSaved(r.value)
                                }
                                is Outcome.Error -> formError = r.message
                            }
                        } else {
                            when (val r = repo.updateChild(parentId, childId, nickname, age, avatar, comfort, snack)) {
                                is Outcome.Ok -> onSaved(childId)
                                is Outcome.Error -> formError = r.message
                            }
                        }
                        saving = false
                    }
                },
            ) { Text(stringResource(if (isNew) R.string.action_save_continue else R.string.action_save)) }

            if (!isNew) {
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.child_delete), color = MaterialTheme.colorScheme.error) }
            }
        }
    }

    if (confirmDelete && childId != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.child_delete_title, displayName(nickname))) },
            text = { Text(stringResource(R.string.child_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        when (val r = container.childRepository.deleteChild(parentId, childId)) {
                            is Outcome.Ok -> onDeleted()
                            is Outcome.Error -> formError = r.message
                        }
                        confirmDelete = false
                    }
                }) { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}
