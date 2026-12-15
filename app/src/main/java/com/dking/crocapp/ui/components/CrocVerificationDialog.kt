package com.dking.crocapp.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dking.crocapp.R
import com.dking.crocapp.croc.CrocProcess
import com.dking.crocapp.ui.util.tvFocusOutline
import kotlinx.coroutines.flow.StateFlow

@Composable
fun CrocVerificationDialog(
    prompts: StateFlow<CrocProcess.VerificationPrompt?>,
    onAnswer: (CrocProcess.VerificationPrompt, Boolean) -> Unit
) {
    val pending by prompts.collectAsStateWithLifecycle()
    val prompt = pending ?: return
    AlertDialog(
        onDismissRequest = { onAnswer(prompt, false) },
        title = { Text(stringResource(R.string.transfer_verify_words_title)) },
        text = { Text(stringResource(R.string.transfer_verify_words_message, prompt.words)) },
        confirmButton = {
            TextButton(
                onClick = { onAnswer(prompt, true) },
                modifier = Modifier.tvFocusOutline()
            ) {
                Text(stringResource(R.string.transfer_verify_words_match))
            }
        },
        dismissButton = {
            TextButton(
                onClick = { onAnswer(prompt, false) },
                modifier = Modifier.tvFocusOutline()
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
