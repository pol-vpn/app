package com.v2ray.ang.ui.mobile

import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.R
import com.v2ray.ang.dto.AppInfo
import com.v2ray.ang.handler.PolAppsMode
import com.v2ray.ang.ui.mobile.base.BaseComponentActivity
import com.v2ray.ang.ui.mobile.compose.PolColors
import com.v2ray.ang.ui.mobile.main.component.PolRtl
import com.v2ray.ang.ui.mobile.main.component.faDigits
import com.v2ray.ang.vm.PolAppsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Pol's simple app picker: three plain choices, one suggestion button, and a searchable list. */
class PolAppsActivity : BaseComponentActivity() {
    private val viewModel: PolAppsViewModel by viewModels()

    @Composable
    override fun ScreenContent() {
        val mode by viewModel.mode.collectAsStateWithLifecycle()
        val selection by viewModel.selection.collectAsStateWithLifecycle()
        val apps by viewModel.apps.collectAsStateWithLifecycle()
        val loading by viewModel.isLoading.collectAsStateWithLifecycle()
        PolRtl {
            PolAppsScreen(
                mode = mode,
                selection = selection,
                apps = apps,
                loading = loading,
                onBack = { finish() },
                onMode = viewModel::setMode,
                onToggle = viewModel::toggle,
                onSuggest = {
                    if (viewModel.addSuggested() == 0) viewModel.toast(R.string.pol_apps_suggest_none)
                },
                onClear = viewModel::clear,
            )
        }
    }
}

@Composable
fun PolAppsScreen(
    mode: PolAppsMode,
    selection: Set<String>,
    apps: List<AppInfo>,
    loading: Boolean,
    onBack: () -> Unit,
    onMode: (PolAppsMode) -> Unit,
    onToggle: (String) -> Unit,
    onSuggest: () -> Unit,
    onClear: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(apps, query) {
        val q = query.trim()
        if (q.isEmpty()) apps
        else apps.filter {
            it.appName.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(PolColors.Navy, PolColors.NavyDeep)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painterResource(R.drawable.ic_pol_back),
                    contentDescription = stringResource(R.string.pol_back),
                    tint = Color.White
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                stringResource(R.string.pol_apps_title),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp)
        ) {
            item(key = "modes") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModeCard(
                        stringResource(R.string.pol_apps_all),
                        stringResource(R.string.pol_apps_all_body),
                        mode == PolAppsMode.ALL
                    ) { onMode(PolAppsMode.ALL) }
                    ModeCard(
                        stringResource(R.string.pol_apps_only),
                        stringResource(R.string.pol_apps_only_body),
                        mode == PolAppsMode.ONLY
                    ) { onMode(PolAppsMode.ONLY) }
                    ModeCard(
                        stringResource(R.string.pol_apps_except),
                        stringResource(R.string.pol_apps_except_body),
                        mode == PolAppsMode.EXCEPT
                    ) { onMode(PolAppsMode.EXCEPT) }
                }
            }

            if (mode != PolAppsMode.ALL) {
                item(key = "tools") {
                    Column {
                        Spacer(Modifier.height(18.dp))
                        SuggestButton(
                            stringResource(
                                if (mode == PolAppsMode.ONLY) R.string.pol_apps_suggest_only
                                else R.string.pol_apps_suggest_except
                            ),
                            enabled = !loading,
                            onClick = onSuggest
                        )
                        Spacer(Modifier.height(12.dp))
                        SearchBox(query) { query = it }
                        SelectionSummary(selection.size, onClear)
                    }
                }
                when {
                    loading -> item(key = "loading") {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp)
                        ) {
                            CircularProgressIndicator(color = PolColors.Turquoise)
                        }
                    }

                    shown.isEmpty() -> item(key = "empty") {
                        Text(
                            stringResource(R.string.pol_apps_not_found),
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp)
                        )
                    }

                    else -> items(shown, key = { it.packageName }) { app ->
                        AppRow(app, app.packageName in selection) { onToggle(app.packageName) }
                    }
                }
            }
        }

        Text(
            stringResource(R.string.pol_apps_done),
            color = PolColors.NavyDeep,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(PolColors.Turquoise)
                .clickable(role = Role.Button, onClick = onBack)
                .padding(vertical = 14.dp)
        )
    }
}

@Composable
private fun SelectionSummary(count: Int, onClear: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (count > 0) stringResource(R.string.pol_apps_count, faDigits(count.toString()))
            else stringResource(R.string.pol_apps_count_none),
            color = if (count > 0) Color.White.copy(alpha = 0.7f) else PolColors.Gold,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            modifier = Modifier.weight(1f)
        )
        if (count > 0) {
            Text(
                stringResource(R.string.pol_apps_clear),
                color = PolColors.Turquoise,
                fontSize = 13.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onClear)
                    .padding(horizontal = 10.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun ModeCard(title: String, body: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) PolColors.Turquoise.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.06f))
            .border(1.dp, if (selected) PolColors.Turquoise else Color.White.copy(alpha = 0.12f), shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = PolColors.Turquoise,
                unselectedColor = Color.White.copy(alpha = 0.5f)
            )
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(body, color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp, lineHeight = 19.sp)
        }
    }
}

@Composable
private fun SuggestButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Text(
        text,
        color = PolColors.Gold,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(PolColors.Gold.copy(alpha = 0.10f))
            .border(1.dp, PolColors.Gold.copy(alpha = 0.5f), shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 12.dp)
    )
}

@Composable
private fun SearchBox(query: String, onChange: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(R.drawable.ic_search_24dp),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.5f),
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = query,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
            cursorBrush = SolidColor(PolColors.Turquoise),
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 14.dp),
            decorationBox = { field ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            stringResource(R.string.pol_apps_search),
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 14.sp
                        )
                    }
                    field()
                }
            }
        )
    }
}

@Composable
private fun AppRow(app: AppInfo, checked: Boolean, onToggle: () -> Unit) {
    val context = LocalContext.current
    val icon by produceState<ImageBitmap?>(null, app.packageName) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.packageManager.getApplicationIcon(app.packageName).toBitmap(96, 96).asImageBitmap()
            }.getOrNull()
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = if (icon == null) 0.08f else 0f))
        ) {
            icon?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize()) }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            app.appName,
            color = Color.White,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(
                checkedColor = PolColors.Turquoise,
                checkmarkColor = PolColors.NavyDeep,
                uncheckedColor = Color.White.copy(alpha = 0.4f)
            )
        )
        Spacer(Modifier.width(4.dp))
    }
}
