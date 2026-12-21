package com.foodnote.app.ui.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foodnote.app.R
import com.foodnote.app.data.LocationHolder
import com.foodnote.app.ui.components.DEFAULT_MAP_POINT
import com.foodnote.app.ui.components.MapCamera
import com.foodnote.app.ui.components.MapSearchBox
import com.foodnote.app.ui.components.MapSearchState
import com.foodnote.app.ui.components.OsmMap
import com.foodnote.app.ui.components.rememberLocationAction
import com.foodnote.app.util.LatLng
import kotlinx.coroutines.launch

/** Écran plein cadre pour poser un repère sur la carte (utilisé par le formulaire de prix). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickLocationScreen(
    onCancel: () -> Unit,
    onPicked: (lat: Double, lng: Double, label: String) -> Unit,
) {
    val location by LocationHolder.current.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val search = remember { MapSearchState() }

    var point by remember { mutableStateOf<LatLng?>(null) }
    var label by remember { mutableStateOf("") }
    var camera by remember {
        val start = location
        mutableStateOf(
            if (start != null) MapCamera(start, 15.0, 0) else MapCamera(DEFAULT_MAP_POINT, 12.0, 0),
        )
    }

    val showMessage: (Int) -> Unit = { res ->
        scope.launch { snackbar.showSnackbar(context.getString(res)) }
    }
    val locate = rememberLocationAction { ok ->
        val here = LocationHolder.current.value
        if (ok && here != null) {
            camera = MapCamera(here, 16.0, camera.token + 1)
        } else {
            showMessage(R.string.location_failed)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.pick_title)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
                    }
                },
            )
        },
    ) { padding ->
        Box(
            Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            OsmMap(
                markers = emptyList(),
                camera = camera,
                myLocation = location,
                pin = point,
                onMarkerClick = {},
                onTap = { tapped ->
                    point = tapped
                    label = ""
                    search.clearResults()
                },
                onLongPress = { tapped ->
                    point = tapped
                    label = ""
                },
                modifier = Modifier.fillMaxSize(),
            )

            MapSearchBox(
                state = search,
                onSearch = { search.run(scope, showMessage) },
                onPick = { result ->
                    point = result.point
                    label = result.label
                    camera = MapCamera(result.point, 17.0, camera.token + 1)
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(12.dp),
            )

            SmallFloatingActionButton(
                onClick = locate,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp),
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                Icon(Icons.Default.LocationOn, contentDescription = stringResource(R.string.my_position))
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(12.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
            ) {
                androidx.compose.foundation.layout.Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
                ) {
                    val chosen = point
                    Text(
                        text = if (chosen == null) stringResource(R.string.pick_hint) else stringResource(R.string.location_set),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Button(
                        onClick = { chosen?.let { onPicked(it.lat, it.lng, label) } },
                        enabled = chosen != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) { Text(stringResource(R.string.pick_confirm)) }
                }
            }
        }
    }
}
