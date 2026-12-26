package app.copymanga.client.ui.profile

import app.copymanga.client.util.CmCenteredPane

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.AsyncImage
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.client.ui.components.CmLargeTopBar
import app.copymanga.client.ui.components.CmLoading
import app.copymanga.client.ui.components.CmSegmentedTabs
import app.copymanga.client.ui.design.CmRadius
import app.copymanga.client.util.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import app.copymanga.client.util.koinGet
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

class CopyMangaAuthScreen : Screen() {

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val autofillManager = LocalAutofillManager.current
        val scope = rememberCoroutineScope()
        val apiService: CopyMangaApiService = remember { koinGet() }

        var mode by remember { mutableIntStateOf(0) } // 0 = login, 1 = register
        var username by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var inviteCode by remember { mutableStateOf("") }
        var showPassword by remember { mutableStateOf(false) }
        var isLoading by remember { mutableStateOf(false) }
        var errorMsg by remember { mutableStateOf<String?>(null) }
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

        Box(modifier = Modifier.fillMaxSize()) {
            // Ambient top gradient wash
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
            Scaffold(
                containerColor = Color.Transparent,
                modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
                topBar = {
                    CmLargeTopBar(
                        title = if (mode == 0) "登录拷贝漫画" else "注册拷贝账号",
                        onBack = { navigator.pop() },
                        scrollBehavior = scrollBehavior,
                        containerColor = Color.Transparent,
                        actions = {
                            TextButton(onClick = { navigator.push(LineSettingsScreen()) }) {
                                Text("切换线路")
                            }
                        },
                    )
                },
            ) { padding ->
                CmCenteredPane(
                    maxWidth = 480.dp,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                ) {
                    CmSegmentedTabs(
                        tabs = listOf("账号登录", "新用户注册"),
                        selectedIndex = mode,
                        onSelect = { mode = it },
                    )
                    Spacer(Modifier.height(24.dp))
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("用户名") },
                        singleLine = true,
                        shape = RoundedCornerShape(CmRadius.md),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            autoCorrectEnabled = false,
                            imeAction = ImeAction.Next,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics {
                                contentType = if (mode == 0) {
                                    ContentType.Username + ContentType.EmailAddress
                                } else {
                                    ContentType.NewUsername
                                }
                            },
                    )
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("密码") },
                        singleLine = true,
                        shape = RoundedCornerShape(CmRadius.md),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            autoCorrectEnabled = false,
                            imeAction = if (mode == 0) ImeAction.Done else ImeAction.Next,
                        ),
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = null,
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics {
                                contentType = if (mode == 0) {
                                    ContentType.Password
                                } else {
                                    ContentType.NewPassword
                                }
                            },
                    )
                    if (mode == 1) {
                        Spacer(Modifier.height(14.dp))
                        OutlinedTextField(
                            value = inviteCode,
                            onValueChange = { inviteCode = it },
                            label = { Text("邀请码（可选）") },
                            singleLine = true,
                            shape = RoundedCornerShape(CmRadius.md),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (!errorMsg.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = errorMsg.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                    Button(
                        enabled = !isLoading && username.isNotBlank() && password.isNotBlank(),
                        onClick = {
                            scope.launch {
                                isLoading = true
                                errorMsg = null
                                if (mode == 0) {
                                    runCatching {
                                        apiService.login(username.trim(), password)
                                        runCatching { apiService.getMemberInfo() }
                                    }.onSuccess {
                                        autofillManager?.commit()
                                        isLoading = false
                                        context.toast("登录成功")
                                        navigator.pop()
                                    }.onFailure { err ->
                                        isLoading = false
                                        errorMsg = err.message ?: "请求失败"
                                    }
                                } else {
                                    runCatching {
                                        apiService.register(username.trim(), password, inviteCode.trim())
                                    }.onSuccess {
                                        runCatching {
                                            apiService.login(username.trim(), password)
                                            runCatching { apiService.getMemberInfo() }
                                        }.onSuccess {
                                            autofillManager?.commit()
                                            isLoading = false
                                            context.toast("注册并登录成功")
                                            navigator.pop()
                                        }.onFailure { loginErr ->
                                            isLoading = false
                                            mode = 0
                                            errorMsg = "注册成功，自动登录失败：${loginErr.message ?: "请手动登录"}"
                                        }
                                    }.onFailure { regErr ->
                                        isLoading = false
                                        errorMsg = regErr.message ?: "注册失败"
                                    }
                                }
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        if (isLoading) {
                            CmLoading(size = 24.dp, color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Text(if (mode == 0) "立即登录" else "注册并登录", fontWeight = FontWeight.Bold)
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
        val autofillManager = LocalAutofillManager.current
        val scope = rememberCoroutineScope()
        val apiService: CopyMangaApiService = remember { koinGet() }
        val preferences: CopyMangaPreferences = remember { koinGet() }

        var nickname by remember { mutableStateOf(preferences.nickname().get()) }
        var avatarUrl by remember { mutableStateOf(preferences.avatar().get()) }
        var uploadedAvatarPath by remember { mutableStateOf<String?>(null) }
        var isSaving by remember { mutableStateOf(false) }

        val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                isSaving = true
                runCatching {
                    val bytes = withContext(Dispatchers.IO) {
                        decodeAndCompressAvatar(context, uri)
                    }
                    apiService.uploadImage(bytes)
                }.onSuccess { uploaded ->
                    uploadedAvatarPath = uploaded.path.ifBlank { uploaded.url }
                    if (uploaded.url.isNotBlank()) avatarUrl = uploaded.url
                    isSaving = false
                    context.toast("头像已上传，点击保存以生效")
                }.onFailure { err ->
                    isSaving = false
                    context.toast(err.message ?: "头像上传失败")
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Box(
                    contentAlignment = Alignment.BottomEnd,
                    modifier = Modifier
                        .size(96.dp)
                        .clickable { imagePicker.launch("image/*") },
                ) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    ) {
                        Icon(
                            Icons.Rounded.CameraAlt,
                            contentDescription = "更换头像",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it },
                    label = { Text("昵称") },
                    singleLine = true,
                    shape = RoundedCornerShape(CmRadius.md),
                    modifier = Modifier.fillMaxWidth(),
                )

                Button(
                    enabled = !isSaving && nickname.isNotBlank(),
                    shape = CircleShape,
                    onClick = {
                        scope.launch {
                            isSaving = true
                            runCatching {
                                apiService.updateProfile(nickname.trim(), uploadedAvatarPath)
                                runCatching { apiService.getMemberInfo() }
                            }.onSuccess {
                                isSaving = false
                                context.toast("资料已更新")
                                navigator.pop()
                            }.onFailure { err ->
                                isSaving = false
                                context.toast(err.message ?: "保存失败")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    if (isSaving) {
                        CmLoading(size = 22.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Text("保存修改", fontWeight = FontWeight.Bold)
                    }
                }

                FilledTonalButton(
                    shape = CircleShape,
                    onClick = {
                        scope.launch {
                            apiService.logout()
                            context.toast("已退出登录")
                            navigator.pop()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("退出当前账号", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                }
            }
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
