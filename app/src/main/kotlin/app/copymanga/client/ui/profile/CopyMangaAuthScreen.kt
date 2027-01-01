package app.copymanga.client.ui.profile

import app.copymanga.core.network.core.TokenAuthUtils
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.Row
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import app.copymanga.client.util.CmCenteredPane
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.pushOnce
import app.copymanga.core.design.CmLargeTopBar
import app.copymanga.core.design.CmLoading
import app.copymanga.core.design.CmConfirmDialog
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmSegmentedTabs
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.CmSurfaceCard
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.core.design.cardContainerColor
import app.copymanga.core.design.cmPressable
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaPreferences
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

private const val AUTH_MODE_PASSWORD = 0
private const val AUTH_MODE_TOKEN = 1
private const val AUTH_MODE_REGISTER = 2

class CopyMangaAuthScreen(private val initialMode: Int = 0) : Screen() {

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val feedback = LocalCmFeedback.current
        val reducedMotion = LocalCmReducedMotion.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val autofillManager = LocalAutofillManager.current
        val clipboardManager = LocalClipboardManager.current
        val scope = rememberCoroutineScope()
        val apiService: CopyMangaApiService = remember { koinGet() }
        val windowLayout = LocalCmWindowLayout.current

        var mode by rememberSaveable { mutableIntStateOf(initialMode.coerceIn(0, 2)) }
        var username by rememberSaveable { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var inviteCode by rememberSaveable { mutableStateOf("") }
        var tokenInput by rememberSaveable { mutableStateOf("") }
        var showPassword by remember { mutableStateOf(false) }
        var showTokenPlain by remember { mutableStateOf(false) }
        var showTokenHelp by rememberSaveable { mutableStateOf(false) }
        var isLoading by remember { mutableStateOf(false) }
        var errorMsg by remember { mutableStateOf<String?>(null) }
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        val animMs = if (reducedMotion) 1 else 180

        fun submitAuth() {
            if (isLoading) return
            when (mode) {
                AUTH_MODE_TOKEN -> {
                    val cleanToken = TokenAuthUtils.normalizeTokenInput(tokenInput)
                    val formatError = TokenAuthUtils.validateToken(cleanToken)
                    if (formatError != null) {
                        errorMsg = formatError
                        return
                    }
                    keyboardController?.hide()
                    scope.launch {
                        isLoading = true
                        errorMsg = null
                        runCatching { apiService.loginWithToken(cleanToken) }
                            .onSuccess {
                                isLoading = false
                                feedback.show("Token 登录成功")
                                navigator.pop()
                            }
                            .onFailure { err ->
                                isLoading = false
                                errorMsg = err.message ?: "Token 验证失败，请稍后重试"
                            }
                    }
                }
                AUTH_MODE_PASSWORD -> {
                    if (username.isBlank() || password.isBlank()) return
                    keyboardController?.hide()
                    scope.launch {
                        isLoading = true
                        errorMsg = null
                        runCatching {
                            apiService.login(username.trim(), password)
                            runCatching { apiService.getMemberInfo() }
                        }.onSuccess {
                            autofillManager?.commit()
                            isLoading = false
                            feedback.show("登录成功")
                            navigator.pop()
                        }.onFailure { err ->
                            isLoading = false
                            errorMsg = err.message ?: "请求失败"
                        }
                    }
                }
                else -> {
                    if (username.isBlank() || password.isBlank()) return
                    keyboardController?.hide()
                    scope.launch {
                        isLoading = true
                        errorMsg = null
                        runCatching {
                            apiService.register(username.trim(), password, inviteCode.trim())
                        }.onSuccess {
                            runCatching {
                                apiService.login(username.trim(), password)
                                runCatching { apiService.getMemberInfo() }
                            }.onSuccess {
                                autofillManager?.commit()
                                isLoading = false
                                feedback.show("注册并登录成功")
                                navigator.pop()
                            }.onFailure { loginErr ->
                                isLoading = false
                                mode = AUTH_MODE_PASSWORD
                                errorMsg = "注册成功，自动登录失败：${loginErr.message ?: "请手动登录"}"
                            }
                        }.onFailure { regErr ->
                            isLoading = false
                            errorMsg = regErr.message ?: "注册失败"
                        }
                    }
                }
            }
        }

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = when (mode) {
                        AUTH_MODE_TOKEN -> "Token 登录"
                        AUTH_MODE_REGISTER -> "注册拷贝账号"
                        else -> "登录拷贝漫画"
                    },
                    onBack = { navigator.pop() },
                    scrollBehavior = scrollBehavior,
                    actions = {
                        TextButton(
                            onClick = { navigator.pushOnce(LineSettingsScreen()) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("切换线路")
                        }
                    },
                )
            },
        ) { padding ->
            CmCenteredPane(
                maxWidth = if (windowLayout.isTablet) 560.dp else 480.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = windowLayout.horizontalPadding, vertical = CmSpace.md),
                ) {
                    CmSurfaceCard(
                        containerColor = cardContainerColor(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(CmSpace.lg),
                            verticalArrangement = Arrangement.spacedBy(CmSpace.sm),
                        ) {
                            Text(
                                text = when (mode) {
                                    AUTH_MODE_TOKEN -> "Token 快捷登录"
                                    AUTH_MODE_REGISTER -> "创建你的账号"
                                    else -> "欢迎回来"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            CmSegmentedTabs(
                                tabs = listOf("密码登录", "Token 登录", "注册"),
                                selectedIndex = mode,
                                onSelect = {
                                    if (!isLoading) {
                                        mode = it
                                        errorMsg = null
                                    }
                                },
                            )
                            Spacer(Modifier.height(CmSpace.xs))

                            if (mode == AUTH_MODE_TOKEN) {
                                Text(
                                    text = "粘贴拷贝漫画 Token，免密码快捷登录",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedTextField(
                                    value = tokenInput,
                                    onValueChange = {
                                        tokenInput = it
                                        if (errorMsg != null) errorMsg = null
                                    },
                                    label = { Text("访问 Token") },
                                    placeholder = { Text("粘贴 Token，自动识别 Token 前缀 / JSON") },
                                    enabled = !isLoading,
                                    minLines = 1,
                                    maxLines = 3,
                                    shape = RoundedCornerShape(CmRadius.md),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        autoCorrectEnabled = false,
                                        imeAction = ImeAction.Done,
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = { submitAuth() },
                                    ),
                                    visualTransformation = if (showTokenPlain) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { showTokenPlain = !showTokenPlain }) {
                                            Icon(
                                                imageVector = if (showTokenPlain) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = if (showTokenPlain) "隐藏 Token" else "显示 Token",
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .semantics { contentDescription = "Token 输入框" },
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TextButton(
                                        onClick = {
                                            val clip = clipboardManager.getText()?.text.orEmpty()
                                            if (clip.isNotBlank()) {
                                                tokenInput = clip.trim()
                                                errorMsg = null
                                                feedback.show("已填入剪贴板内容")
                                            } else {
                                                feedback.show("剪贴板为空，请先复制 Token")
                                            }
                                        },
                                        enabled = !isLoading,
                                    ) {
                                        Text("从剪贴板粘贴")
                                    }
                                    Spacer(Modifier.weight(1f))
                                    if (tokenInput.isNotEmpty()) {
                                        TextButton(
                                            onClick = {
                                                tokenInput = ""
                                                errorMsg = null
                                            },
                                            enabled = !isLoading,
                                        ) {
                                            Text("清空", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                                Surface(
                                    onClick = { showTokenHelp = !showTokenHelp },
                                    shape = RoundedCornerShape(CmRadius.sm),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 2.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "如何获取 Token？",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = if (showTokenHelp) "收起" else "展开",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        AnimatedVisibility(visible = showTokenHelp) {
                                            Text(
                                                text = "在拷贝漫画网页版登录后，可从浏览器 Cookie 的 token 字段或请求头 authorization 中复制。Token 等同于登录凭证，仅保存在本机，请勿泄露给他人。",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            } else {
                                OutlinedTextField(
                                    value = username,
                                    onValueChange = { username = it },
                                    label = { Text("用户名") },
                                    singleLine = true,
                                    enabled = !isLoading,
                                    shape = RoundedCornerShape(CmRadius.md),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                        autoCorrectEnabled = false,
                                        imeAction = ImeAction.Next,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .semantics {
                                            contentType = if (mode == AUTH_MODE_PASSWORD) {
                                                ContentType.Username + ContentType.EmailAddress
                                            } else {
                                                ContentType.NewUsername
                                            }
                                        },
                                )
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it },
                                    label = { Text("密码") },
                                    singleLine = true,
                                    enabled = !isLoading,
                                    shape = RoundedCornerShape(CmRadius.md),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        autoCorrectEnabled = false,
                                        imeAction = if (mode == AUTH_MODE_PASSWORD) ImeAction.Done else ImeAction.Next,
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (mode == AUTH_MODE_PASSWORD) submitAuth()
                                        },
                                    ),
                                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { showPassword = !showPassword }) {
                                            Icon(
                                                imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = if (showPassword) "隐藏密码" else "显示密码",
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .semantics {
                                            contentType = if (mode == AUTH_MODE_PASSWORD) {
                                                ContentType.Password
                                            } else {
                                                ContentType.NewPassword
                                            }
                                        },
                                )
                                AnimatedVisibility(
                                    visible = mode == AUTH_MODE_REGISTER,
                                    enter = expandVertically(tween(animMs)) + fadeIn(tween(animMs)),
                                    exit = shrinkVertically(tween(animMs)) + fadeOut(tween(animMs)),
                                ) {
                                    OutlinedTextField(
                                        value = inviteCode,
                                        onValueChange = { inviteCode = it },
                                        label = { Text("邀请码（可选）") },
                                        singleLine = true,
                                        enabled = !isLoading,
                                        shape = RoundedCornerShape(CmRadius.md),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { submitAuth() }),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp),
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = !errorMsg.isNullOrBlank(),
                                enter = expandVertically(tween(animMs)) + fadeIn(tween(animMs)),
                                exit = shrinkVertically(tween(animMs)) + fadeOut(tween(animMs)),
                            ) {
                                Text(
                                    text = errorMsg.orEmpty(),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                            Button(
                                enabled = !isLoading && if (mode == AUTH_MODE_TOKEN) {
                                    tokenInput.isNotBlank()
                                } else {
                                    username.isNotBlank() && password.isNotBlank()
                                },
                                onClick = ::submitAuth,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = CmSpace.xs)
                                    .heightIn(min = 52.dp),
                            ) {
                                if (isLoading) {
                                    CmLoading(size = 24.dp, color = MaterialTheme.colorScheme.onPrimary)
                                } else {
                                    Text(
                                        when (mode) {
                                            AUTH_MODE_TOKEN -> "验证并登录"
                                            AUTH_MODE_REGISTER -> "注册并登录"
                                            else -> "立即登录"
                                        },
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

class ProfileEditScreen : Screen() {

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val feedback = LocalCmFeedback.current
        val scope = rememberCoroutineScope()
        val apiService: CopyMangaApiService = remember { koinGet() }
        val preferences: CopyMangaPreferences = remember { koinGet() }
        val windowLayout = LocalCmWindowLayout.current

        var nickname by remember { mutableStateOf(preferences.nickname().get()) }
        var avatarUrl by remember { mutableStateOf(preferences.avatar().get()) }
        var uploadedAvatarPath by remember { mutableStateOf<String?>(null) }
        var isSaving by remember { mutableStateOf(false) }
        var isUploadingAvatar by remember { mutableStateOf(false) }
        var errorMsg by remember { mutableStateOf<String?>(null) }
        var showLogoutConfirm by remember { mutableStateOf(false) }

        val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                isUploadingAvatar = true
                errorMsg = null
                runCatching {
                    val bytes = withContext(Dispatchers.IO) {
                        decodeAndCompressAvatar(context, uri)
                    }
                    apiService.uploadImage(bytes)
                }.onSuccess { uploaded ->
                    uploadedAvatarPath = uploaded.path.ifBlank { uploaded.url }
                    if (uploaded.url.isNotBlank()) avatarUrl = uploaded.url
                    isUploadingAvatar = false
                    feedback.show("头像已上传，点击保存以生效")
                }.onFailure { err ->
                    isUploadingAvatar = false
                    feedback.show(err.message ?: "头像上传失败")
                }
            }
        }

        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = "编辑个人资料",
                    onBack = { navigator.pop() },
                    scrollBehavior = scrollBehavior,
                )
            },
        ) { padding ->
            CmCenteredPane(
                maxWidth = if (windowLayout.isTablet) 560.dp else 480.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = windowLayout.horizontalPadding, vertical = CmSpace.md),
                    verticalArrangement = Arrangement.spacedBy(CmSpace.md),
                ) {
                    CmSurfaceCard(
                        containerColor = cardContainerColor(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(CmSpace.lg),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(CmSpace.md),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(112.dp)
                                    .clip(CircleShape)
                                    .cmPressable(enabled = !isUploadingAvatar, pressedScale = 0.96f) {
                                        imagePicker.launch("image/*")
                                    },
                            ) {
                                AsyncImage(
                                    model = avatarUrl,
                                    contentDescription = "头像，点击更换",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(96.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                )
                                if (isUploadingAvatar) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(96.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.42f)),
                                    ) {
                                        CmLoading(size = 28.dp, color = Color.White)
                                    }
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(end = 4.dp, bottom = 4.dp)
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                ) {
                                    Icon(
                                        Icons.Rounded.CameraAlt,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }

                            Text(
                                text = if (isUploadingAvatar) "正在上传头像…" else "点击头像更换",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            OutlinedTextField(
                                value = nickname,
                                onValueChange = { nickname = it },
                                label = { Text("昵称") },
                                singleLine = true,
                                enabled = !isSaving,
                                shape = RoundedCornerShape(CmRadius.md),
                                modifier = Modifier.fillMaxWidth(),
                            )

                            AnimatedVisibility(visible = !errorMsg.isNullOrBlank()) {
                                Text(
                                    text = errorMsg.orEmpty(),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }

                            Button(
                                enabled = !isSaving && !isUploadingAvatar && nickname.isNotBlank(),
                                shape = CircleShape,
                                onClick = {
                                    scope.launch {
                                        isSaving = true
                                        errorMsg = null
                                        runCatching {
                                            apiService.updateProfile(nickname.trim(), uploadedAvatarPath)
                                            runCatching { apiService.getMemberInfo() }
                                        }.onSuccess {
                                            isSaving = false
                                            feedback.show("资料已更新")
                                            navigator.pop()
                                        }.onFailure { err ->
                                            isSaving = false
                                            errorMsg = err.message ?: "保存失败"
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp),
                            ) {
                                if (isSaving) {
                                    CmLoading(size = 22.dp, color = MaterialTheme.colorScheme.onPrimary)
                                } else {
                                    Text("保存修改", fontWeight = FontWeight.SemiBold)
                                }
                            }

                            FilledTonalButton(
                                shape = CircleShape,
                                enabled = !isSaving,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error,
                                ),
                                onClick = { showLogoutConfirm = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                            ) {
                                Text("退出当前账号", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        if (showLogoutConfirm) {
            CmConfirmDialog(
                title = "退出当前账号",
                text = "退出后将不再自动同步云端书架，本地收藏与下载不受影响。",
                confirmText = "退出登录",
                destructive = false,
                onConfirm = {
                    showLogoutConfirm = false
                    scope.launch {
                        apiService.logout()
                        feedback.show("已退出登录")
                        navigator.pop()
                    }
                },
                onDismiss = { showLogoutConfirm = false },
            )
        }
    }

    private fun decodeAndCompressAvatar(
        context: Context,
        uri: Uri,
        maxDimension: Int = 512,
        jpegQuality: Int = 85,
    ): ByteArray {
        val resolver = context.contentResolver
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
            ?: error("无法读取所选图片")

        val srcWidth = boundsOpts.outWidth
        val srcHeight = boundsOpts.outHeight
        if (srcWidth <= 0 || srcHeight <= 0) error("无法解析所选图片")

        var sampleSize = 1
        while (srcWidth / (sampleSize * 2) >= maxDimension && srcHeight / (sampleSize * 2) >= maxDimension) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
            ?: error("无法解码所选图片")

        val maxSide = max(decoded.width, decoded.height)
        val scaled = if (maxSide > maxDimension) {
            val scale = maxDimension.toFloat() / maxSide.toFloat()
            val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        return try {
            ByteArrayOutputStream().use { baos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, jpegQuality, baos)
                baos.toByteArray()
            }
        } finally {
            scaled.recycle()
        }
    }
}
