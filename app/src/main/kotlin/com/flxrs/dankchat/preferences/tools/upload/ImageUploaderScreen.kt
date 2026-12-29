package com.flxrs.dankchat.preferences.tools.upload

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.flxrs.dankchat.R
import com.flxrs.dankchat.preferences.components.NavigationBarSpacer
import com.flxrs.dankchat.preferences.tools.ImageUploaderConfig
import com.flxrs.dankchat.utils.compose.ConfirmationBottomSheet
import com.flxrs.dankchat.utils.compose.textLinkStyles
import org.koin.compose.viewmodel.koinViewModel
import sh.calvin.autolinktext.rememberAutoLinkText

@Composable
fun ImageUploaderScreen(onNavBack: () -> Unit) {
    val viewModel = koinViewModel<ImageUploaderViewModel>()
    val state = viewModel.state.collectAsStateWithLifecycle().value
    ImageUploaderScreen(
        uploaderConfig = state.uploaderConfig,
        isHostUnresolvable = state.isHostUnresolvable,
        onUploadUrlChange = viewModel::onUploadUrlChange,
        onReset = { viewModel.reset() },
        onSave = { viewModel.save(it) },
        onSaveAndNavBack = {
            viewModel.save(it)
            onNavBack()
        },
    )
}

@Composable
private fun ImageUploaderScreen(
    uploaderConfig: ImageUploaderConfig,
    isHostUnresolvable: Boolean,
    onUploadUrlChange: (String) -> Unit,
    onReset: () -> Unit,
    onSave: (ImageUploaderConfig) -> Unit,
    onSaveAndNavBack: (ImageUploaderConfig) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val uploadUrl = rememberTextFieldState(uploaderConfig.uploadUrl)
    val formField = rememberTextFieldState(uploaderConfig.formField)
    val headers = rememberTextFieldState(uploaderConfig.headers.orEmpty())
    val linkPattern = rememberTextFieldState(uploaderConfig.imageLinkPattern.orEmpty())
    val deleteLinkPattern = rememberTextFieldState(uploaderConfig.deletionLinkPattern.orEmpty())
    val hasChanged =
        remember(uploaderConfig) {
            derivedStateOf {
                uploaderConfig.uploadUrl != uploadUrl.text ||
                    uploaderConfig.formField != formField.text ||
                    uploaderConfig.headers.orEmpty() != headers.text ||
                    uploaderConfig.imageLinkPattern.orEmpty() != linkPattern.text ||
                    uploaderConfig.deletionLinkPattern.orEmpty() != deleteLinkPattern.text
            }
        }

    var resetDialog by remember { mutableStateOf(false) }
    val currentConfig = {
        ImageUploaderConfig(
            uploadUrl = uploadUrl.text.toString(),
            formField = formField.text.toString(),
            headers = headers.text.toString(),
            imageLinkPattern = linkPattern.text.toString(),
            deletionLinkPattern = deleteLinkPattern.text.toString(),
        )
    }

    LaunchedEffect(uploadUrl) {
        snapshotFlow { uploadUrl.text.toString() }.collect(onUploadUrlChange)
    }

    LifecycleStartEffect(Unit) {
        onStopOrDispose {
            onSave(currentConfig())
        }
    }

    Scaffold(
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.exclude(WindowInsets.navigationBars),
        modifier =
            Modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .imePadding(),
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = { Text(stringResource(R.string.preference_uploader_configure_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = { onSaveAndNavBack(currentConfig()) },
                        content = { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) },
                    )
                },
            )
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp)
                    .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val description =
                AnnotatedString.rememberAutoLinkText(
                    text = stringResource(R.string.uploader_description),
                    defaultLinkStyles = textLinkStyles(),
                )
            Text(description, style = MaterialTheme.typography.bodyMedium)

            TextButton(
                onClick = { resetDialog = true },
                modifier = Modifier.align(Alignment.End),
                content = { Text(stringResource(R.string.uploader_reset)) },
            )

            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                state = uploadUrl,
                label = { Text(stringResource(R.string.uploader_url)) },
                isError = isHostUnresolvable,
                supportingText =
                    when {
                        isHostUnresolvable -> ({ Text(stringResource(R.string.uploader_url_unresolved)) })
                        else -> null
                    },
                keyboardOptions =
                    KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Next,
                    ),
                lineLimits = TextFieldLineLimits.SingleLine,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                state = formField,
                label = { Text(stringResource(R.string.uploader_field)) },
                keyboardOptions =
                    KeyboardOptions(
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Next,
                    ),
                lineLimits = TextFieldLineLimits.SingleLine,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                state = headers,
                label = { Text(stringResource(R.string.uploader_headers)) },
                keyboardOptions =
                    KeyboardOptions(
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Next,
                    ),
                lineLimits = TextFieldLineLimits.SingleLine,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                state = linkPattern,
                label = { Text(stringResource(R.string.uploader_image_link)) },
                keyboardOptions =
                    KeyboardOptions(
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Next,
                    ),
                lineLimits = TextFieldLineLimits.SingleLine,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                state = deleteLinkPattern,
                label = { Text(stringResource(R.string.uploader_deletion_link)) },
                keyboardOptions =
                    KeyboardOptions(
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done,
                    ),
                lineLimits = TextFieldLineLimits.SingleLine,
            )

            AnimatedVisibility(visible = hasChanged.value) {
                Button(
                    modifier =
                        Modifier
                            .padding(top = 8.dp)
                            .fillMaxWidth(),
                    onClick = { onSaveAndNavBack(currentConfig()) },
                    shapes = ButtonDefaults.shapes(),
                    content = { Text(stringResource(R.string.save)) },
                )
            }
            NavigationBarSpacer()
        }
    }

    if (resetDialog) {
        ConfirmationBottomSheet(
            title = stringResource(R.string.reset_media_uploader_dialog_message),
            confirmText = stringResource(R.string.reset_media_uploader_dialog_positive),
            confirmColors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            onConfirm = {
                resetDialog = false
                onReset()
                val default = ImageUploaderConfig.DEFAULT
                uploadUrl.setTextAndPlaceCursorAtEnd(default.uploadUrl)
                formField.setTextAndPlaceCursorAtEnd(default.formField)
                headers.setTextAndPlaceCursorAtEnd(default.headers.orEmpty())
                linkPattern.setTextAndPlaceCursorAtEnd(default.imageLinkPattern.orEmpty())
                deleteLinkPattern.setTextAndPlaceCursorAtEnd(default.deletionLinkPattern.orEmpty())
            },
            onDismiss = { resetDialog = false },
        )
    }
}
