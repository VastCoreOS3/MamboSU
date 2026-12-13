@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material.ExperimentalMaterialApi::class, androidx.compose.animation.ExperimentalAnimationApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
package me.weishu.kernelsu.ui.screen

import android.content.Context
import android.os.Build
import android.system.Os
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Shape
import androidx.core.content.pm.PackageInfoCompat
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.NavGraphs
import com.ramcosta.composedestinations.generated.destinations.InstallScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.GlobalScope
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.blur
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Link
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.IntSize
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import me.weishu.kernelsu.KernelVersion
import me.weishu.kernelsu.Natives
import me.weishu.kernelsu.R
import me.weishu.kernelsu.getKernelVersion
import me.weishu.kernelsu.ui.LocalBottomBarScrollDown
import me.weishu.kernelsu.ui.component.RebootListPopup
import me.weishu.kernelsu.ui.component.rememberConfirmDialog
import me.weishu.kernelsu.ui.util.checkNewVersion
import me.weishu.kernelsu.ui.util.getSELinuxStatus
import me.weishu.kernelsu.ui.util.module.LatestVersionInfo
import me.weishu.kernelsu.ui.util.rootAvailable


@OptIn(kotlinx.coroutines.DelicateCoroutinesApi::class)
@Destination<RootGraph>(start = true)
@Composable
fun HomeScreen(navigator: DestinationsNavigator) {
    val context = LocalContext.current
    
    val kernelVersion = getKernelVersion()
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    val isFloating = remember { prefs.getBoolean("enable_floating_navbar", false) }
    val dpiScale = 1.0f
    
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    val sysNavBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val floatingPadding = if (isFloating) sysNavBarPadding + 96.dp else 0.dp

    val systemDensity = LocalDensity.current
    val customDensity = remember(systemDensity, dpiScale) {
        Density(
            density = systemDensity.density * dpiScale,
            fontScale = systemDensity.fontScale * dpiScale
        )
    }

    val bottomBarScrollDown = LocalBottomBarScrollDown.current
    val scrollState = rememberScrollState()

    LaunchedEffect(scrollState.value, scrollState.maxValue) {
        if (scrollState.value == 0 || scrollState.maxValue == 0) {
            bottomBarScrollDown.value = false
        }
    }

    CompositionLocalProvider(
        LocalDensity provides customDensity
    ) {
        Scaffold(
            topBar = { TopBar(scrollBehavior = scrollBehavior) },
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .verticalScroll(scrollState)
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val isManager = remember { Natives.isManager }
                val ksuVersion = remember(isManager) { if (isManager) Natives.version else null }
                val lkmMode = remember(ksuVersion) {
                    ksuVersion?.let { if (kernelVersion.isGKI()) Natives.isLkmMode else null }
                }
                val requireNewKernel = remember { Natives.managerUAPIVersion > Natives.kernelUAPIVersion }
                val isRootAvailable = remember { rootAvailable() }
                StatusCard(
                    kernelVersion = kernelVersion,
                    ksuVersion = ksuVersion,
                    lkmMode = lkmMode,
                    onClickInstall = { navigator.navigate(InstallScreenDestination) }
                )

                        if (ksuVersion == null && getSELinuxStatus() == "Permissive") {
                            androidx.compose.material3.Button(
                                onClick = {
                                    context.startService(android.content.Intent(context, me.weishu.kernelsu.magica.MagicaService::class.java))
                                    kotlinx.coroutines.GlobalScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                        kotlinx.coroutines.delay(30000)
                                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                            android.widget.Toast.makeText(context, R.string.jailbreak_timeout, android.widget.Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.error,
                            contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.home_jailbreak))
                    }
                }
//            if (ksuVersion != null && !Natives.isLkmMode) {
//                WarningCard(stringResource(id = R.string.home_gki_warning))
//            }
                if (isManager && requireNewKernel) {
                    WarningCard(
                        stringResource(id = R.string.require_kernel_version).format(
                            ksuVersion, Natives.MINIMAL_SUPPORTED_KERNEL
                        )
                    )
                }
                if (ksuVersion != null && !isRootAvailable) {
                    WarningCard(
                        stringResource(id = R.string.grant_root_failed)
                    )
                }
//            val checkUpdate =
//                LocalContext.current.getSharedPreferences("settings", Context.MODE_PRIVATE)
//                    .getBoolean("check_update", true)
//            if (checkUpdate) {
//                UpdateCard()
//            }
                InfoCard()
                val hideHomeSupport = prefs.getBoolean("hide_home_support", false)
                val hideHomeLearn = prefs.getBoolean("hide_home_learn", false)
                if (!hideHomeLearn) {
                    LearnMoreCard()
                }
                if (!hideHomeSupport) {
                    DonateCard()
                }
                Spacer(modifier = Modifier.height(floatingPadding))
            }
        }
    }
}

@Composable
fun UpdateCard() {
    val context = LocalContext.current
    val latestVersionInfo = LatestVersionInfo()
    val newVersion by produceState(initialValue = latestVersionInfo) {
        value = withContext(Dispatchers.IO) {
            checkNewVersion()
        }
    }

    val currentVersionCode = remember { getManagerVersion(context).second }
    val newVersionCode = newVersion.versionCode
    val newVersionUrl = newVersion.downloadUrl
    val changelog = newVersion.changelog

    val uriHandler = LocalUriHandler.current
    val title = stringResource(id = R.string.module_changelog)
    val updateText = stringResource(id = R.string.module_update)

    AnimatedVisibility(
        visible = newVersionCode > currentVersionCode,
        enter = fadeIn() + expandVertically(),
        exit = shrinkVertically() + fadeOut()
    ) {
        val updateDialog = rememberConfirmDialog(onConfirm = { uriHandler.openUri(newVersionUrl) })
        WarningCard(
            message = stringResource(id = R.string.new_version_available).format(newVersionCode),
            MaterialTheme.colorScheme.outlineVariant
        ) {
            if (changelog.isEmpty()) {
                uriHandler.openUri(newVersionUrl)
            } else {
                updateDialog.showConfirm(
                    title = title,
                    content = changelog,
                    markdown = true,
                    confirm = updateText
                )
            }
        }
    }
}


@Composable
private fun TopBar(
    scrollBehavior: TopAppBarScrollBehavior? = null
) {
    val context = LocalContext.current
    val isOfficialEnabled = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE).getBoolean("enable_official_launcher", false) }
    val appNameId = if (isOfficialEnabled) R.string.app_name else R.string.app_name_mambo
    val managerVersion = remember { getManagerVersion(context) }

    TopAppBar(
        title = {
            Column(verticalArrangement = Arrangement.Center) {
                Text(
                    text = stringResource(appNameId),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "${managerVersion.first} (${managerVersion.second})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        actions = { RebootListPopup() },
        windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        scrollBehavior = scrollBehavior
    )
}

@Composable
private fun StatusCard(
    kernelVersion: KernelVersion,
    ksuVersion: Int?,
    lkmMode: Boolean?,
    onClickInstall: () -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme

    val isJailbreak = Natives.isLateLoadMode
    val installed = ksuVersion != null
    val unsupported = !installed && !kernelVersion.isGKI() && lkmMode != true

    val workingMode = if (isJailbreak) {
        stringResource(R.string.jailbreak_mode)
    } else {
        when (lkmMode) {
            null -> "Legacy"
            true -> "LKM"
            else -> "GKI"
        }
    }

    val title = when {
        installed -> stringResource(R.string.home_working)
        unsupported -> stringResource(R.string.home_unsupported)
        else -> stringResource(R.string.home_not_installed)
    }

    val description = when {
        installed -> "Version: $ksuVersion · $workingMode"
        unsupported -> stringResource(R.string.home_unsupported_reason)
        else -> stringResource(R.string.home_kernel_patch_desc)
    }

    val statusIcon = when {
        installed -> Icons.Outlined.CheckCircle
        unsupported -> Icons.Outlined.Block
        else -> Icons.Outlined.Warning
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(cs.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = cs.onSurface,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_kernel_patch),
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            if (!installed && !unsupported) {
                Spacer(Modifier.width(12.dp))
                Button(
                    onClick = onClickInstall,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text(stringResource(R.string.install))
                }
            }
        }
    }
}

@Composable
fun WarningCard(
    message: String, color: Color = MaterialTheme.colorScheme.error, onClick: (() -> Unit)? = null
) {
    TonalCard(containerColor = color) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(onClick?.let { Modifier.clickable { it() } } ?: Modifier)
                .padding(24.dp)
        ) {
            Text(
                text = message, style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun TonalCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
    shape: Shape = RoundedCornerShape(20.dp),
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = shape
    ) {
        content()
    }
}

@Composable
fun LearnMoreCard() {
    val uriHandler = LocalUriHandler.current
    val url = stringResource(R.string.home_learn_kernelsu_url)
    val cs = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .clickable { uriHandler.openUri(url) },
        shape = RoundedCornerShape(28.dp),
        color = cs.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(cs.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    tint = cs.onPrimaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_learn_kernelsu),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.home_click_to_learn_kernelsu),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = cs.onSurfaceVariant
            )
        }
    }
}

@Composable
fun DonateCard() {
    val uriHandler = LocalUriHandler.current

    TonalCard {
        Row(modifier = Modifier
            .fillMaxWidth()
            .clickable {
                uriHandler.openUri("https://patreon.com/weishu")
            }
            .padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(
                    text = stringResource(R.string.home_support_title),
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.home_support_content),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

@Composable
private fun InfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    showDivider: Boolean = true
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(cs.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = cs.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
    if (showDivider) {
        HorizontalDivider(
            modifier = Modifier.padding(start = 80.dp, end = 20.dp),
            color = cs.outlineVariant.copy(alpha = 0.5f)
        )
    }
}

@Composable
private fun InfoCard() {
    val context = LocalContext.current

    val developerOptionsEnabled = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE).getBoolean("enable_developer_options", false) }
    val managerVersion = remember { getManagerVersion(context) }
    val myUid = remember { android.os.Process.myUid() }
    val unameRelease = remember { Os.uname().release }
    val unameMachine = remember { Os.uname().machine }
    val selinuxStatus = getSELinuxStatus()
    val hookMode = remember { runCatching { Natives.hookMode }.getOrDefault("") }

    val cs = MaterialTheme.colorScheme

    val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}"
        .replaceFirstChar { it.uppercase() }
    val androidVersion = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
    val uidText = if (developerOptionsEnabled) " | UID: $myUid" else ""
    val managerVersionText = "${managerVersion.first} (${managerVersion.second})$uidText"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = cs.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            InfoRow(
                icon = Icons.Filled.PhoneAndroid,
                label = stringResource(R.string.home_device),
                value = deviceName
            )
            InfoRow(
                icon = Icons.Filled.Memory,
                label = stringResource(R.string.home_kernel),
                value = "$unameRelease ($unameMachine)"
            )
            InfoRow(
                icon = Icons.Filled.Android,
                label = stringResource(R.string.home_android),
                value = androidVersion
            )
            InfoRow(
                icon = Icons.Filled.Fingerprint,
                label = stringResource(R.string.home_fingerprint),
                value = Build.FINGERPRINT
            )
            InfoRow(
                icon = Icons.Filled.Security,
                label = stringResource(R.string.home_selinux_status),
                value = selinuxStatus,
                showDivider = hookMode.isNotBlank()
            )
            if (hookMode.isNotBlank()) {
                InfoRow(
                    icon = Icons.Filled.Link,
                    label = stringResource(R.string.hook_mode),
                    value = hookMode,
                    showDivider = true
                )
            }
            InfoRow(
                icon = Icons.Filled.AutoAwesomeMotion,
                label = stringResource(R.string.home_manager_version),
                value = managerVersionText,
                showDivider = false
            )
        }
    }
}

fun getManagerVersion(context: Context): Pair<String, Long> {
    val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)!!
    val versionCode = PackageInfoCompat.getLongVersionCode(packageInfo)
    return Pair(packageInfo.versionName!!, versionCode)
}

@Preview
@Composable
private fun StatusCardPreview() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Preview 1: Working
        StatusCard(
            kernelVersion = KernelVersion(5, 10, 101),
            ksuVersion = 1,
            lkmMode = null
        )

        // Preview 2: Working + Full Featured
        StatusCard(
            kernelVersion = KernelVersion(5, 10, 101),
            ksuVersion = 20000,
            lkmMode = true
        )

        // Preview 3: Not Installed
        StatusCard(
            kernelVersion = KernelVersion(5, 10, 101),
            ksuVersion = null,
            lkmMode = true
        )

        // Preview 4: Unsupported
        StatusCard(
            kernelVersion = KernelVersion(4, 10, 101),
            ksuVersion = null,
            lkmMode = false
        )
    }
}

@Preview
@Composable
private fun WarningCardPreview() {
    Column {
        WarningCard(message = "Warning message")
        WarningCard(
            message = "Warning message ",
            MaterialTheme.colorScheme.outlineVariant,
            onClick = {})
    }
}
