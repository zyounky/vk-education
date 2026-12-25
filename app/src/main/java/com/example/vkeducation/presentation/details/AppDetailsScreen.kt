package com.example.vkeducation.presentation.details

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.vkeducation.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailsScreen(viewModel: AppDetailsViewModel, onBackClick: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val content = state as? AppDetailsState.Content
    val isInWishlist = content?.isInWishlist == true
    val wishlistDescription = stringResource(
        if (isInWishlist) R.string.wishlist_added else R.string.wishlist_not_added
    )
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_details_title)) },
                navigationIcon = {
                    TextButton(onClick = onBackClick) {
                        Text(stringResource(R.string.app_details_back), color = Color.White)
                    }
                },
                actions = {
                    IconToggleButton(
                        checked = isInWishlist,
                        onCheckedChange = { viewModel.toggleWishlist() },
                        enabled = content != null,
                        modifier = Modifier.semantics { stateDescription = wishlistDescription }
                    ) {
                        Icon(
                            painter = painterResource(
                                if (isInWishlist) R.drawable.ic_wishlist_filled
                                else R.drawable.ic_wishlist_outline
                            ),
                            contentDescription = stringResource(
                                if (isInWishlist) R.string.wishlist_remove else R.string.wishlist_add
                            ),
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1967D2),
                    titleContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.Center
        ) {
            when (val current = state) {
                AppDetailsState.Loading -> CircularProgressIndicator()
                AppDetailsState.Error -> Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(stringResource(R.string.app_details_error))
                    Button(onClick = viewModel::retry) {
                        Text(stringResource(R.string.catalog_retry))
                    }
                }
                is AppDetailsState.Content -> AppDetailsContent(
                    state = current,
                    onInstallClick = viewModel::onInstallClick
                )
            }
        }
    }
}

@Composable
internal fun AppDetailsContent(state: AppDetailsState.Content, onInstallClick: () -> Unit) {
    val app = state.app
    var selectedIndex by rememberSaveable(app.id, app.screenshots) { mutableStateOf<Int?>(null) }
    val placeholder = painterResource(R.drawable.ic_catalog_app)
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = app.iconUrl,
                contentDescription = null,
                placeholder = placeholder,
                error = placeholder,
                fallback = placeholder,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(16.dp))
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(app.name, style = MaterialTheme.typography.headlineSmall)
                Text(app.developer, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = stringResource(
                        R.string.app_details_metadata,
                        app.category,
                        app.ageRating,
                        app.size
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (state.wishlistError) {
            Text(
                stringResource(R.string.wishlist_update_error),
                color = MaterialTheme.colorScheme.error
            )
        }

        InstallButton(state = state.installState, onClick = onInstallClick)

        Text(
            stringResource(R.string.app_details_description),
            style = MaterialTheme.typography.titleMedium
        )
        Text(app.description, style = MaterialTheme.typography.bodyMedium)

        if (app.screenshots.isNotEmpty()) {
            Text(
                stringResource(R.string.app_details_screenshots),
                style = MaterialTheme.typography.titleMedium
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(app.screenshots) { index, url ->
                    AsyncImage(
                        model = url,
                        contentDescription = stringResource(R.string.app_details_screenshot, index + 1),
                        placeholder = placeholder,
                        error = placeholder,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.width(240.dp).aspectRatio(16f / 9)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedIndex = index }
                    )
                }
            }
        }
    }

    selectedIndex?.takeIf { it in app.screenshots.indices }?.let { index ->
        ScreenshotViewer(
            screenshots = app.screenshots,
            index = index,
            onSelect = { selectedIndex = it },
            onClose = { selectedIndex = null }
        )
    }
}

@Composable
private fun InstallButton(state: InstallState, onClick: () -> Unit) {
    val label = when (state) {
        InstallState.NotInstalled -> R.string.app_details_install
        is InstallState.Installing -> R.string.app_details_cancel_install
        InstallState.Installed -> R.string.app_details_installed
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onClick,
            enabled = state != InstallState.Installed,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(label))
        }
        if (state is InstallState.Installing) {
            LinearProgressIndicator(
                progress = { state.progress / 100f },
                modifier = Modifier.fillMaxWidth()
            )
            Text(stringResource(R.string.app_details_install_progress, state.progress))
        }
    }
}
