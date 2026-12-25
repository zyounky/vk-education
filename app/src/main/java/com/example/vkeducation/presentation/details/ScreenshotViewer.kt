package com.example.vkeducation.presentation.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.SubcomposeAsyncImage
import com.example.vkeducation.R
import com.example.vkeducation.presentation.ui.theme.VKEDUCATIONTheme

@Composable
internal fun ScreenshotViewer(
    screenshots: List<String>,
    index: Int,
    onSelect: (Int) -> Unit,
    onClose: () -> Unit
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnClickOutside = false
        )
    ) {
        VKEDUCATIONTheme(darkTheme = true) {
            Surface(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.safeDrawingPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.screenshot_position, index + 1, screenshots.size),
                            style = MaterialTheme.typography.titleMedium
                        )
                        TextButton(onClick = onClose) {
                            Text(stringResource(R.string.screenshot_close))
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = null,
                                modifier = Modifier.padding(start = 6.dp).size(18.dp)
                            )
                        }
                    }

                    SubcomposeAsyncImage(
                        model = screenshots[index],
                        contentDescription = stringResource(R.string.app_details_screenshot, index + 1),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        loading = { CircularProgressIndicator(Modifier.wrapContentSize()) },
                        error = {
                            Text(
                                text = stringResource(R.string.screenshot_error),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.wrapContentSize().padding(16.dp)
                            )
                        }
                    )

                    Row(
                        modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { onSelect(index - 1) },
                            enabled = index > 0,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(8.dp)
                        ) {
                            Text(stringResource(R.string.screenshot_previous))
                        }
                        Button(
                            onClick = { onSelect(index + 1) },
                            enabled = index < screenshots.lastIndex,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(8.dp)
                        ) {
                            Text(stringResource(R.string.screenshot_next))
                        }
                    }
                }
            }
        }
    }
}
