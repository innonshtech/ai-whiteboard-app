package com.avitrisphare.whiteboard.presentation

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.avitrisphare.whiteboard.core.theme.LocalAvitriSphareColors
import com.avitrisphare.whiteboard.core.theme.AvitriSphareTheme
import com.avitrisphare.whiteboard.BuildConfig
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.data.remote.ClassBriefing
import com.avitrisphare.whiteboard.data.remote.PanelApi
import com.avitrisphare.whiteboard.data.remote.PanelTeacher
import com.avitrisphare.whiteboard.domain.model.Note
import com.avitrisphare.whiteboard.domain.repository.NoteRepository
import com.avitrisphare.whiteboard.presentation.canvas.CanvasScreen
import com.avitrisphare.whiteboard.presentation.common.TopToastHost
import com.avitrisphare.whiteboard.presentation.dashboard.DashboardScreen
import com.avitrisphare.whiteboard.presentation.entry.ClassHomeScreen
import com.avitrisphare.whiteboard.presentation.attendance.AttendanceScreen
import com.avitrisphare.whiteboard.presentation.timetable.TimetableScreen
import com.avitrisphare.whiteboard.presentation.homework.HomeworkScreen
import com.avitrisphare.whiteboard.presentation.doubts.DoubtsScreen
import com.avitrisphare.whiteboard.presentation.grading.TestsGradingScreen
import com.avitrisphare.whiteboard.presentation.virtuallab.VirtualLabHostScreen
import com.avitrisphare.whiteboard.presentation.virtuallab.VirtualLabLibraryScreen
import com.avitrisphare.whiteboard.presentation.live.LiveClassCoordinator
import com.avitrisphare.whiteboard.presentation.live.LiveClassScreen
import com.avitrisphare.whiteboard.presentation.entry.LicenseActivationScreen
import com.avitrisphare.whiteboard.presentation.entry.PanelSessionStore
import com.avitrisphare.whiteboard.presentation.entry.QrLoginScreen
import com.avitrisphare.whiteboard.presentation.entry.PanelLockedScreen
import com.avitrisphare.whiteboard.data.remote.LicenseCheckResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import javax.inject.Inject

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.avitrisphare.whiteboard.core.localization.AppLanguage
import com.avitrisphare.whiteboard.core.localization.LocalAppLanguage
import java.util.Locale

@AndroidEntryPoint
class AvitriSphareActivity : ComponentActivity() {

    @Inject
    lateinit var noteRepository: NoteRepository

    @Inject
    lateinit var panelApi: PanelApi

    @Inject
    lateinit var liveClassCoordinator: LiveClassCoordinator

    override fun attachBaseContext(newBase: Context) {
        val prefs = newBase.getSharedPreferences("gyoash_panel", Context.MODE_PRIVATE)
        val lang = prefs.getString("ui_locale", "en") ?: "en"
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(locale)
        config.setLocales(android.os.LocaleList(locale))
        config.setLayoutDirection(locale)
        val ctx = newBase.createConfigurationContext(config)
        super.attachBaseContext(ctx)
    }

    private val externalImportUri = mutableStateOf<String?>(null)

    private fun cacheIncomingUri(uri: Uri): Uri {
        android.util.Log.i("GSH_DEBUG", "cacheIncomingUri called with uri: $uri, scheme: ${uri.scheme}, path: ${uri.path}")
        return try {
            val cacheDir = File(cacheDir, "incoming_lessons").apply { mkdirs() }
            val rawName = getDisplayName(uri) ?: "imported_${System.currentTimeMillis()}.gsh"
            val displayName = if (rawName.endsWith(".gsh", true) || rawName.endsWith(".iwb", true)) rawName else "$rawName.gsh"
            val targetFile = File(cacheDir, displayName)
            android.util.Log.i("GSH_DEBUG", "cacheIncomingUri targetFile: ${targetFile.absolutePath}")

            // If already cached in our internal cache directory, return it directly
            if (uri.scheme == "file") {
                val path = uri.path ?: uri.toString().removePrefix("file://")
                val sourceFile = File(path)
                try {
                    if (sourceFile.canonicalPath.startsWith(cacheDir.canonicalPath)) {
                        android.util.Log.i("GSH_DEBUG", "Already in internal cache: $path")
                        return uri
                    }
                    if (sourceFile.exists()) {
                        android.util.Log.i("GSH_DEBUG", "Copying from file path: $path to ${targetFile.absolutePath}")
                        sourceFile.copyTo(targetFile, overwrite = true)
                        if (targetFile.exists() && targetFile.length() > 0) {
                            return Uri.fromFile(targetFile)
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.w("GSH_DEBUG", "sourceFile copy failed: ${e.message}")
                }
            }

            android.util.Log.i("GSH_DEBUG", "Opening input stream via contentResolver for: $uri")
            val stream = contentResolver.openInputStream(uri)
            if (stream != null) {
                stream.use { input: InputStream ->
                    targetFile.outputStream().use { output: OutputStream ->
                        input.copyTo(output)
                    }
                }
                android.util.Log.i("GSH_DEBUG", "Successfully copied to targetFile, size: ${targetFile.length()}")
            } else {
                android.util.Log.w("GSH_DEBUG", "contentResolver.openInputStream returned null for $uri")
            }

            if (targetFile.exists() && targetFile.length() > 0) {
                Uri.fromFile(targetFile)
            } else {
                uri
            }
        } catch (e: Exception) {
            android.util.Log.e("GSH_DEBUG", "cacheIncomingUri exception for $uri", e)
            uri
        }
    }

    private fun getDisplayName(uri: Uri): String? {
        if (uri.scheme == "file") return uri.lastPathSegment
        return try {
            contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractIncomingUri(intent: Intent?): String? {
        if (intent == null) return null
        android.util.Log.i("GSH_DEBUG", "extractIncomingUri: action=${intent.action}, data=${intent.data}, type=${intent.type}, clipData=${intent.clipData}")
        val dataUri = intent.data
        if (dataUri != null) {
            val res = cacheIncomingUri(dataUri).toString()
            android.util.Log.i("GSH_DEBUG", "extractIncomingUri dataUri resolved to: $res")
            return res
        }
        val streamUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
        }
        if (streamUri != null) {
            val res = cacheIncomingUri(streamUri).toString()
            android.util.Log.i("GSH_DEBUG", "extractIncomingUri streamUri resolved to: $res")
            return res
        }
        val clipUri = intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
        if (clipUri != null) {
            val res = cacheIncomingUri(clipUri).toString()
            android.util.Log.i("GSH_DEBUG", "extractIncomingUri clipUri resolved to: $res")
            return res
        }
        return null
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        android.util.Log.i("GSH_DEBUG", "onNewIntent called with intent: $intent")
        extractIncomingUri(intent)?.let {
            externalImportUri.value = it
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        android.util.Log.i("GSH_DEBUG", "onCreate called with intent: $intent")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val needed = mutableListOf<String>()
            if (checkSelfPermission(android.Manifest.permission.READ_MEDIA_IMAGES) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                needed.add(android.Manifest.permission.READ_MEDIA_IMAGES)
            }
            if (checkSelfPermission(android.Manifest.permission.READ_MEDIA_VIDEO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                needed.add(android.Manifest.permission.READ_MEDIA_VIDEO)
            }
            if (needed.isNotEmpty()) {
                requestPermissions(needed.toTypedArray(), 1001)
            }
        } else {
            if (checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE), 1001)
            }
        }
        extractIncomingUri(intent)?.let {
            externalImportUri.value = it
        }
        window.setFlags(
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
        )
        enableEdgeToEdge()

        setContent {
            val session = remember { PanelSessionStore(this@AvitriSphareActivity) }
            var currentLanguage by remember { mutableStateOf(AppLanguage.fromCode(session.uiLocaleTag())) }
            val onLanguageChange: (AppLanguage) -> Unit = { newLang ->
                if (newLang != currentLanguage) {
                    currentLanguage = newLang
                    session.setUiLocaleTag(newLang.code)
                    val nextLocale = Locale(newLang.code)
                    Locale.setDefault(nextLocale)
                    recreate()
                }
            }

            val currentLocale = remember(currentLanguage) { Locale(currentLanguage.code) }
            val localizedConfiguration = remember(currentLanguage) {
                Configuration(resources.configuration).apply {
                    setLocale(currentLocale)
                    setLocales(android.os.LocaleList(currentLocale))
                    setLayoutDirection(currentLocale)
                }
            }
            val activity = this@AvitriSphareActivity
            val localizedContext = remember(currentLanguage, localizedConfiguration) {
                val configContext = activity.createConfigurationContext(localizedConfiguration)
                object : ContextWrapper(activity) {
                    override fun getResources(): Resources = configContext.resources
                    override fun getAssets(): AssetManager = configContext.assets
                }
            }

            var teacher by remember { mutableStateOf<PanelTeacher?>(null) }
            var schoolName by remember { mutableStateOf("School") }
            var classroomName by remember { mutableStateOf("Classroom") }
            var classroomId by remember { mutableStateOf<String?>(null) }
            var isDarkMode by remember { mutableStateOf(true) }
            var start by remember { mutableStateOf<String?>(null) }
            var isLocked by remember { mutableStateOf(false) }
            var activeLicenseKey by remember { mutableStateOf<String?>(null) }
            var briefingRefreshTick by remember { mutableIntStateOf(0) }
            var pendingImport by remember { mutableStateOf(externalImportUri.value ?: intent?.data?.toString()) }
            val scope = rememberCoroutineScope()

            LaunchedEffect(Unit) {
                val incoming = pendingImport
                if (BuildConfig.DEMO_MODE && incoming == null) {
                    val savedId = session.demoNoteId()
                    val noteId = if (savedId != null) {
                        val existing = withContext(Dispatchers.IO) { noteRepository.getNoteById(savedId) }
                        if (existing != null) savedId else null
                    } else null
                    val resolvedId = noteId ?: run {
                        val note = Note(
                            id = UUID.randomUUID().toString(),
                            title = "Whiteboard"
                        )
                        withContext(Dispatchers.IO) { noteRepository.insertNote(note) }
                        session.saveDemoNoteId(note.id)
                        note.id
                    }
                    start = "canvas/$resolvedId"
                    return@LaunchedEffect
                }
                val panelId = session.panelId()
                val stored = session.snapshot()
                val key = stored.licenseKey
                if (key != null) {
                    when (val check = panelApi.checkLicense(key, panelId)) {
                        is LicenseCheckResult.Valid -> {
                            session.saveLicense(key, check.license)
                            isLocked = false
                        }
                        is LicenseCheckResult.Expired -> {
                            isLocked = true
                            session.saveExpiredLicense(key, check)
                        }
                        is LicenseCheckResult.SchoolInactive -> {
                            isLocked = true
                            session.lockPanel(
                                schoolName = check.schoolName,
                                classroomName = check.classroomName,
                                schoolEmail = check.schoolEmail,
                                schoolPhone = check.schoolPhone
                            )
                        }
                        is LicenseCheckResult.Invalid -> {
                            session.clearLicense()
                            isLocked = false
                        }
                        is LicenseCheckResult.NetworkError -> {
                            if (session.isLicenseExpiredLocally()) {
                                isLocked = true
                                session.lockPanel()
                            }
                        }
                    }
                }
                val fresh = session.snapshot()
                isLocked = isLocked || fresh.isLocked
                activeLicenseKey = fresh.licenseKey
                teacher = if (isLocked) null else fresh.teacher
                schoolName = fresh.schoolName
                classroomName = fresh.classroomName
                classroomId = fresh.classroomId
                start = when {
                    isLocked -> "locked"
                    incoming != null -> {
                        pendingImport = null
                        externalImportUri.value = null
                        val note = Note(
                            id = UUID.randomUUID().toString(),
                            title = "Imported Lesson"
                        )
                        withContext(Dispatchers.IO) { noteRepository.insertNote(note) }
                        "canvas/${note.id}?importUri=${android.net.Uri.encode(incoming)}"
                    }
                    !fresh.isLicensed -> "license"
                    fresh.teacher == null && !BuildConfig.DEMO_MODE -> "qr"
                    else -> "classhome"
                }
            }
            
            CompositionLocalProvider(
                LocalConfiguration provides localizedConfiguration,
                LocalContext provides localizedContext,
                LocalAppLanguage provides currentLanguage
            ) {
                AvitriSphareTheme(darkTheme = isDarkMode) {
                val navController = rememberNavController()
                val lifecycleOwner = LocalLifecycleOwner.current

                fun navigateToLocked() {
                    if (navController.currentDestination?.route != "locked") {
                        navController.navigate("locked") {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }

                fun applyLockForExpired(key: String?, expired: LicenseCheckResult.Expired?) {
                    if (key != null && expired != null) {
                        session.saveExpiredLicense(key, expired)
                        activeLicenseKey = key.uppercase()
                    } else {
                        session.lockPanel()
                    }
                    if (expired != null) {
                        schoolName = expired.schoolName
                        classroomName = expired.classroomName
                    }
                    teacher = null
                    isLocked = true
                    navigateToLocked()
                }

                fun applyLockForSchoolInactive(inactive: LicenseCheckResult.SchoolInactive) {
                    session.lockPanel(
                        schoolName = inactive.schoolName,
                        classroomName = inactive.classroomName,
                        schoolEmail = inactive.schoolEmail,
                        schoolPhone = inactive.schoolPhone
                    )
                    if (!inactive.schoolName.isNullOrBlank()) {
                        schoolName = inactive.schoolName
                    }
                    if (!inactive.classroomName.isNullOrBlank()) {
                        classroomName = inactive.classroomName
                    }
                    teacher = null
                    isLocked = true
                    navigateToLocked()
                }

                suspend fun verifyActiveLicenseOrLock(): Boolean {
                    val currentKey = session.snapshot().licenseKey
                    if (currentKey.isNullOrBlank()) return false
                    return when (val check = panelApi.checkLicense(currentKey, session.panelId())) {
                        is LicenseCheckResult.Valid -> {
                            session.saveLicense(currentKey, check.license)
                            schoolName = check.license.schoolName
                            classroomName = check.license.classroomName
                            classroomId = check.license.classroomId
                            isLocked = false
                            true
                        }
                        is LicenseCheckResult.Expired -> {
                            applyLockForExpired(currentKey, check)
                            false
                        }
                        is LicenseCheckResult.SchoolInactive -> {
                            applyLockForSchoolInactive(check)
                            false
                        }
                        is LicenseCheckResult.Invalid -> {
                            session.clearLicense()
                            teacher = null
                            activeLicenseKey = null
                            isLocked = false
                            navController.navigate("license") {
                                popUpTo(0) { inclusive = true }
                            }
                            false
                        }
                        is LicenseCheckResult.NetworkError -> {
                            if (session.isLicenseExpiredLocally()) {
                                applyLockForExpired(currentKey, null)
                                false
                            } else {
                                true
                            }
                        }
                    }
                }

                LaunchedEffect(externalImportUri.value) {
                    val incomingUri = externalImportUri.value ?: return@LaunchedEffect
                    if (!BuildConfig.DEMO_MODE && (isLocked || session.isLocked() || !session.snapshot().isLicensed)) {
                        externalImportUri.value = null
                        return@LaunchedEffect
                    }
                    externalImportUri.value = null
                    android.util.Log.i("GSH_DEBUG", "LaunchedEffect externalImportUri: navigating to canvas for $incomingUri")
                    val note = Note(
                        id = UUID.randomUUID().toString(),
                        title = "Imported Lesson"
                    )
                    withContext(Dispatchers.IO) { noteRepository.insertNote(note) }
                    navController.navigate("canvas/${note.id}?importUri=${android.net.Uri.encode(incomingUri)}")
                }

                DisposableEffect(lifecycleOwner, start, activeLicenseKey, isLocked) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME &&
                            start != null &&
                            !BuildConfig.DEMO_MODE &&
                            !isLocked &&
                            !activeLicenseKey.isNullOrBlank()
                        ) {
                            scope.launch {
                                verifyActiveLicenseOrLock()
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                LaunchedEffect(start, activeLicenseKey, isLocked) {
                    if (start == null || BuildConfig.DEMO_MODE || isLocked || activeLicenseKey.isNullOrBlank()) {
                        return@LaunchedEffect
                    }
                    while (isActive) {
                        delay(10 * 1000L)

                        // 1. Verify classroom panel license (locks panel immediately if expired/inactive)
                        if (!verifyActiveLicenseOrLock()) {
                            break
                        }

                        // 2. Verify active teacher session is still authorized on the server
                        val currentTeacher = teacher ?: session.snapshot().teacher
                        if (currentTeacher != null && currentTeacher.accessToken.isNotBlank()) {
                            when (panelApi.checkTeacherSession(currentTeacher.accessToken)) {
                                PanelApi.SessionCheckResult.Unauthorized -> {
                                    session.logout()
                                    teacher = null
                                    navController.navigate("qr") {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                                PanelApi.SessionCheckResult.Valid,
                                PanelApi.SessionCheckResult.NetworkError -> Unit
                            }
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = LocalAvitriSphareColors.current.background
                ) {
                    val destination = start
                    if (destination == null) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                "Checking this panel with the school server…",
                                color = Color(0xFF8B95A8)
                            )
                        }
                    } else Box(modifier = Modifier.fillMaxSize()) {
                        NavHost(
                            navController = navController,
                            startDestination = destination
                        ) {
                        composable("license") {
                            LicenseActivationScreen(
                                panelApi = panelApi,
                                panelId = session.panelId(),
                                deviceUuid = session.formattedDeviceId(),
                                onLicenseExpired = { expiredKey, expired ->
                                    applyLockForExpired(expiredKey, expired)
                                }
                            ) { key, license ->
                                session.saveLicense(key, license)
                                activeLicenseKey = key.uppercase()
                                schoolName = license.schoolName
                                classroomName = license.classroomName
                                classroomId = license.classroomId
                                isLocked = false
                                navController.navigate("qr") {
                                    popUpTo("license") { inclusive = true }
                                }
                            }
                        }
                        composable("locked") {
                            val snap = session.snapshot()
                            PanelLockedScreen(
                                schoolName = schoolName.ifBlank { snap.schoolName },
                                deviceUuid = session.formattedDeviceId(),
                                supportEmail = snap.schoolEmail?.takeIf { it.isNotBlank() } ?: "support@gyoash.com",
                                supportPhone = snap.schoolPhone?.takeIf { it.isNotBlank() } ?: "+91 98220 11223",
                                onCheckAgain = { onDone ->
                                    val key = session.snapshot().licenseKey
                                    if (key != null) {
                                        scope.launch {
                                            when (val res = panelApi.checkLicense(key, session.panelId())) {
                                                is LicenseCheckResult.Valid -> {
                                                    session.saveLicense(key, res.license)
                                                    activeLicenseKey = key.uppercase()
                                                    schoolName = res.license.schoolName
                                                    classroomName = res.license.classroomName
                                                    classroomId = res.license.classroomId
                                                    isLocked = false
                                                    onDone(true, "Licence is active!")
                                                    navController.navigate("qr") {
                                                        popUpTo("locked") { inclusive = true }
                                                    }
                                                }
                                                is LicenseCheckResult.Expired -> {
                                                    session.saveExpiredLicense(key, res)
                                                    schoolName = res.schoolName
                                                    classroomName = res.classroomName
                                                    onDone(false, "Licence is still expired. Contact your administrator.")
                                                }
                                                is LicenseCheckResult.SchoolInactive -> {
                                                    onDone(false, "School subscription is inactive.")
                                                }
                                                is LicenseCheckResult.Invalid -> {
                                                    session.clearLicense()
                                                    activeLicenseKey = null
                                                    isLocked = false
                                                    onDone(false, "Licence is invalid.")
                                                    navController.navigate("license") {
                                                        popUpTo("locked") { inclusive = true }
                                                    }
                                                }
                                                is LicenseCheckResult.NetworkError -> {
                                                    onDone(false, "Unable to reach server. Please check network.")
                                                }
                                            }
                                        }
                                    } else {
                                        isLocked = false
                                        navController.navigate("license") {
                                            popUpTo("locked") { inclusive = true }
                                        }
                                    }
                                },
                                onEnterNewKey = {
                                    session.clearLicense()
                                    activeLicenseKey = null
                                    teacher = null
                                    isLocked = false
                                    navController.navigate("license") {
                                        popUpTo("locked") { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable("qr") {
                            QrLoginScreen(
                                panelApi = panelApi,
                                schoolName = schoolName,
                                licenseKey = session.snapshot().licenseKey.orEmpty(),
                                panelId = session.panelId(),
                                licensedSchoolId = session.schoolId(),
                                licensedClassroomId = session.snapshot().classroomId,
                                onLoggedIn = { signedIn ->
                                    scope.launch {
                                        if (session.snapshot().licenseKey == null) {
                                            activeLicenseKey = null
                                            isLocked = false
                                            navController.navigate("license") {
                                                popUpTo(0) { inclusive = true }
                                            }
                                            return@launch
                                        }
                                        if (!verifyActiveLicenseOrLock()) {
                                            return@launch
                                        }
                                        if (!com.avitrisphare.whiteboard.data.remote.teacherMayAccessPanel(
                                                signedIn.schoolId,
                                                signedIn.classroomIds,
                                                session.schoolId(),
                                                session.snapshot().classroomId
                                            )
                                        ) {
                                            return@launch
                                        }
                                        session.login(signedIn)
                                        teacher = signedIn
                                        val import = pendingImport
                                        if (import != null) {
                                            pendingImport = null
                                            val note = Note(
                                                id = UUID.randomUUID().toString(),
                                                title = "Imported Lesson"
                                            )
                                            noteRepository.insertNote(note)
                                            navController.navigate(
                                                "canvas/${note.id}?importUri=${android.net.Uri.encode(import)}"
                                            ) {
                                                popUpTo("qr") { inclusive = true }
                                            }
                                        } else {
                                            navController.navigate("classhome") {
                                                popUpTo("qr") { inclusive = true }
                                            }
                                        }
                                    }
                                },
                                onChangeLicense = {
                                    session.clearLicense()
                                    activeLicenseKey = null
                                    teacher = null
                                    isLocked = false
                                    navController.navigate("license") {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable("classhome") {
                            val signedIn = teacher
                            if (signedIn == null) {
                                LaunchedEffect(Unit) {
                                    navController.navigate("qr") { popUpTo(0) }
                                }
                            } else {
                                val notes by noteRepository.getAllNotes().collectAsState(initial = emptyList())
                                val liveState by liveClassCoordinator.state.collectAsState()
                                var briefing by remember { mutableStateOf(ClassBriefing.waiting()) }
                                val subject = briefing.subject?.takeIf { it.isNotBlank() } ?: signedIn.subject
                                val boardTitle = listOf(classroomName, subject)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" ")
                                LaunchedEffect(signedIn.accessToken, classroomId, classroomName, briefingRefreshTick) {
                                    liveClassCoordinator.checkActiveSession()
                                    briefing = panelApi.loadClassBriefing(
                                        signedIn.accessToken,
                                        classroomId,
                                        classroomName,
                                        activeLicenseKey
                                    )
                                }
                                key(currentLanguage.code) {
                                    ClassHomeScreen(
                                    teacher = signedIn,
                                    schoolName = schoolName,
                                    classroomName = classroomName,
                                    briefing = briefing,
                                    boards = notes.sortedByDescending { it.updatedAt },
                                    onOpenWhiteboard = {
                                        val latest = notes
                                            .filter { it.title == boardTitle }
                                            .maxByOrNull { it.updatedAt }
                                        if (latest != null) {
                                            navController.navigate("canvas/${latest.id}")
                                        } else {
                                            CoroutineScope(Dispatchers.Main).launch {
                                                val note = Note(
                                                    id = UUID.randomUUID().toString(),
                                                    title = boardTitle.ifBlank { "Untitled" }
                                                )
                                                noteRepository.insertNote(note)
                                                navController.navigate("canvas/${note.id}")
                                            }
                                        }
                                    },
                                    onOpenBoard = { noteId ->
                                        navController.navigate("canvas/$noteId")
                                    },
                                    onNewBoard = {
                                        CoroutineScope(Dispatchers.Main).launch {
                                            val note = Note(
                                                id = UUID.randomUUID().toString(),
                                                title = boardTitle.ifBlank { "Untitled" }
                                            )
                                            noteRepository.insertNote(note)
                                            navController.navigate("canvas/${note.id}")
                                        }
                                    },
                                    onOpenBoards = { navController.navigate("dashboard") },
                                    onOpenAttendance = { navController.navigate("attendance") },
                                    onOpenTimetable = { navController.navigate("timetable") },
                                    onOpenHomework = { navController.navigate("homework") },
                                    onOpenDoubts = { navController.navigate("doubts") },
                                    onOpenTestsGrading = { navController.navigate("tests_grading") },
                                    onOpenVirtualLabs = { navController.navigate("virtual_labs") },
                                    onOpenLiveClass = { navController.navigate("live_class") },
                                    onConfirmStartLiveClass = { micOn, camOn, resumeId ->
                                        val encodedResume = resumeId?.let { android.net.Uri.encode(it) } ?: ""
                                        navController.navigate(
                                            "live_class?autoStart=true&mic=$micOn&cam=$camOn&resumeId=$encodedResume"
                                        )
                                    },
                                    isLiveClassActive = liveState.active,
                                    activeLiveSession = liveState.activeServerSession,
                                    seatCap = liveState.seatCap,
                                    onUpdateBoard = { noteId, newTitle, newSubtitle, newTag ->
                                        scope.launch(Dispatchers.IO) {
                                            val existing = noteRepository.getNoteById(noteId)
                                            if (existing != null) {
                                                val updatedTags = if (newTag.isNotBlank()) listOf(newTag) else existing.tags
                                                val updated = existing.copy(
                                                    title = newTitle.ifBlank { "Untitled" },
                                                    subtitle = newSubtitle,
                                                    tags = updatedTags,
                                                    updatedAt = System.currentTimeMillis()
                                                )
                                                noteRepository.updateNote(updated)
                                            }
                                        }
                                    },
                                    onToggleFavoriteBoard = { noteId ->
                                        scope.launch(Dispatchers.IO) {
                                            val existing = noteRepository.getNoteById(noteId) ?: return@launch
                                            noteRepository.updateNote(existing.copy(isFavorite = !existing.isFavorite))
                                        }
                                    },
                                    onDuplicateBoard = { noteId ->
                                        scope.launch(Dispatchers.IO) {
                                            val existing = noteRepository.getNoteById(noteId) ?: return@launch
                                            val newId = UUID.randomUUID().toString()
                                            val now = System.currentTimeMillis()
                                            val baseTitle = existing.title.ifBlank { "Untitled" }
                                            val copy = existing.copy(
                                                id = newId,
                                                title = "$baseTitle (copy)",
                                                createdAt = now,
                                                updatedAt = now
                                            )
                                            val srcFile = java.io.File(filesDir, "strokes_${existing.id}.json")
                                            if (srcFile.exists()) {
                                                srcFile.copyTo(java.io.File(filesDir, "strokes_${newId}.json"), overwrite = true)
                                            }
                                            noteRepository.insertNote(copy)
                                        }
                                    },
                                    onDeleteBoard = { noteId ->
                                        scope.launch(Dispatchers.IO) {
                                            val existing = noteRepository.getNoteById(noteId) ?: return@launch
                                            noteRepository.deleteNote(existing)
                                        }
                                    },
                                    onLogout = {
                                        val token = signedIn.accessToken
                                        scope.launch { panelApi.logout(token) }
                                        liveClassCoordinator.endClass()
                                        session.logout()
                                        teacher = null
                                        navController.navigate("qr") {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    },
                                    currentLanguage = currentLanguage,
                                    onLanguageChange = onLanguageChange
                                )
                                }
                            }
                        }
                        composable(
                            route = "live_class?autoStart={autoStart}&mic={mic}&cam={cam}&resumeId={resumeId}",
                            arguments = listOf(
                                navArgument("autoStart") {
                                    type = NavType.BoolType
                                    defaultValue = false
                                },
                                navArgument("mic") {
                                    type = NavType.BoolType
                                    defaultValue = true
                                },
                                navArgument("cam") {
                                    type = NavType.BoolType
                                    defaultValue = true
                                },
                                navArgument("resumeId") {
                                    type = NavType.StringType
                                    defaultValue = ""
                                }
                            )
                        ) { backStackEntry ->
                            val signedIn = teacher
                            if (signedIn == null) {
                                LaunchedEffect(Unit) { navController.navigate("qr") { popUpTo(0) } }
                            } else {
                                val autoStart = backStackEntry.arguments?.getBoolean("autoStart") ?: false
                                val initialMicOn = backStackEntry.arguments?.getBoolean("mic") ?: true
                                val initialCamOn = backStackEntry.arguments?.getBoolean("cam") ?: true
                                val resumeIdArg = backStackEntry.arguments?.getString("resumeId").orEmpty().ifBlank { null }
                                val notes by noteRepository.getAllNotes().collectAsState(initial = emptyList())
                                val subject = signedIn.subject
                                val boardTitle = listOf(classroomName, subject)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" ")
                                LiveClassScreen(
                                    teacher = signedIn,
                                    schoolName = schoolName,
                                    classroomName = classroomName,
                                    subject = subject,
                                    autoStart = autoStart,
                                    initialMicOn = initialMicOn,
                                    initialCamOn = initialCamOn,
                                    resumeSessionId = resumeIdArg,
                                    onBack = { navController.popBackStack() },
                                    onOpenWhiteboard = {
                                        val latest = notes
                                            .filter { it.title == boardTitle }
                                            .maxByOrNull { it.updatedAt }
                                        if (latest != null) {
                                            navController.navigate("canvas/${latest.id}")
                                        } else {
                                            CoroutineScope(Dispatchers.Main).launch {
                                                val note = Note(
                                                    id = UUID.randomUUID().toString(),
                                                    title = boardTitle.ifBlank { "Untitled" }
                                                )
                                                noteRepository.insertNote(note)
                                                navController.navigate("canvas/${note.id}")
                                            }
                                        }
                                    },
                                    onLogout = {
                                        val token = signedIn.accessToken
                                        scope.launch { panelApi.logout(token) }
                                        liveClassCoordinator.endClass()
                                        session.logout()
                                        teacher = null
                                        navController.navigate("qr") {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    },
                                    currentLanguage = currentLanguage,
                                    onLanguageChange = onLanguageChange
                                )
                            }
                        }
                        composable("attendance") {
                            val signedIn = teacher
                            if (signedIn == null) {
                                LaunchedEffect(Unit) { navController.navigate("classhome") }
                            } else {
                                AttendanceScreen(
                                    teacher = signedIn,
                                    schoolName = schoolName,
                                    classroomName = classroomName,
                                    classroomId = classroomId,
                                    licenseKey = activeLicenseKey,
                                    subject = signedIn.subject,
                                    panelApi = panelApi,
                                    onBack = {
                                        briefingRefreshTick++
                                        navController.popBackStack()
                                    },
                                    onAttendanceSubmitted = { _, _ ->
                                        briefingRefreshTick++
                                    }
                                )
                            }
                        }
                        composable("timetable") {
                            val signedIn = teacher
                            if (signedIn == null) {
                                LaunchedEffect(Unit) { navController.navigate("classhome") }
                            } else {
                                TimetableScreen(
                                    teacher = signedIn,
                                    schoolName = schoolName,
                                    classroomName = classroomName,
                                    subject = signedIn.subject,
                                    panelApi = panelApi,
                                    onBack = {
                                        briefingRefreshTick++
                                        navController.popBackStack()
                                    },
                                    onLaunchClassBoard = { clsName, subName ->
                                        val targetTitle = listOf(clsName, subName).filter { it.isNotBlank() }.joinToString(" ")
                                        CoroutineScope(Dispatchers.Main).launch {
                                            val note = Note(
                                                id = UUID.randomUUID().toString(),
                                                title = targetTitle.ifBlank { "Class Lesson" }
                                            )
                                            noteRepository.insertNote(note)
                                            navController.navigate("canvas/${note.id}")
                                        }
                                    }
                                )
                            }
                        }
                        composable("homework") {
                            val signedIn = teacher
                            if (signedIn == null) {
                                LaunchedEffect(Unit) { navController.navigate("classhome") }
                            } else {
                                HomeworkScreen(
                                    teacher = signedIn,
                                    schoolName = schoolName,
                                    classroomName = classroomName,
                                    classroomId = classroomId,
                                    subject = signedIn.subject,
                                    panelApi = panelApi,
                                    onBack = {
                                        briefingRefreshTick++
                                        navController.popBackStack()
                                    }
                                )
                            }
                        }
                        composable("doubts") {
                            val signedIn = teacher
                            if (signedIn == null) {
                                LaunchedEffect(Unit) { navController.navigate("classhome") }
                            } else {
                                DoubtsScreen(
                                    teacher = signedIn,
                                    schoolName = schoolName,
                                    classroomName = classroomName,
                                    classroomId = classroomId,
                                    subject = signedIn.subject,
                                    panelApi = panelApi,
                                    onBack = {
                                        briefingRefreshTick++
                                        navController.popBackStack()
                                    },
                                    onSolveOnWhiteboard = { chapter, question, attachmentUrl ->
                                        val boardName = "$classroomName Doubt: $chapter"
                                        com.avitrisphare.whiteboard.presentation.canvas.PendingDoubtBoardPayload.set(
                                            chapter = chapter,
                                            question = question,
                                            attachmentUrl = attachmentUrl
                                        )
                                        CoroutineScope(Dispatchers.Main).launch {
                                            val note = Note(
                                                id = UUID.randomUUID().toString(),
                                                title = boardName
                                            )
                                            noteRepository.insertNote(note)
                                            navController.navigate("canvas/${note.id}")
                                        }
                                    }
                                )
                            }
                        }
                        composable("tests_grading") {
                            val signedIn = teacher
                            if (signedIn == null) {
                                LaunchedEffect(Unit) { navController.navigate("classhome") }
                            } else {
                                TestsGradingScreen(
                                    teacher = signedIn,
                                    schoolName = schoolName,
                                    classroomName = classroomName,
                                    subject = signedIn.subject,
                                    panelApi = panelApi,
                                    classroomId = classroomId,
                                    onBack = {
                                        briefingRefreshTick++
                                        navController.popBackStack()
                                    }
                                )
                            }
                        }
                        composable("virtual_labs") {
                            VirtualLabLibraryScreen(
                                onBack = { navController.popBackStack() },
                                onOpenLab = { labId, teacherMode ->
                                    navController.navigate("virtual_lab/$labId?teacherMode=$teacherMode")
                                },
                                onOpenNotebookNote = { noteId ->
                                    navController.navigate("canvas/$noteId")
                                }
                            )
                        }
                        composable(
                            route = "virtual_lab/{labId}?teacherMode={teacherMode}",
                            arguments = listOf(
                                navArgument("labId") { type = NavType.StringType },
                                navArgument("teacherMode") {
                                    type = NavType.BoolType
                                    defaultValue = false
                                }
                            )
                        ) { backStackEntry ->
                            val labId = backStackEntry.arguments?.getString("labId").orEmpty()
                            val teacherMode = backStackEntry.arguments?.getBoolean("teacherMode") ?: false
                            VirtualLabHostScreen(
                                labId = labId,
                                initialTeacherMode = teacherMode,
                                source = "classhome",
                                onBack = { navController.popBackStack() },
                                onOpenNotebookNote = { noteId ->
                                    navController.navigate("canvas/$noteId")
                                }
                            )
                        }
                        composable("dashboard") {
                            var showNewNoteDialog by remember { mutableStateOf(false) }
                            val dashScope = rememberCoroutineScope()

                            DashboardScreen(
                                onNoteClick = { noteId ->
                                    navController.navigate("canvas/$noteId")
                                },
                                onNewNote = {
                                    showNewNoteDialog = true
                                },
                                onBack = { navController.popBackStack() },
                                onToggleTheme = { isDarkMode = !isDarkMode },
                                currentLanguage = currentLanguage,
                                onLanguageChange = onLanguageChange
                            )

                            if (showNewNoteDialog) {
                                NewNoteDialog(
                                    onDismiss = { showNewNoteDialog = false },
                                    onCreate = { title ->
                                        dashScope.launch {
                                            val note = Note(
                                                id = UUID.randomUUID().toString(),
                                                title = title.ifBlank { "Untitled" }
                                            )
                                            noteRepository.insertNote(note)
                                            showNewNoteDialog = false
                                            navController.navigate("canvas/${note.id}")
                                        }
                                    }
                                )
                            }
                        }

                        composable("canvas") {
                            CanvasScreen(
                                noteId = "default",
                                noteTitle = "",
                                onNavigateBack = {
                                    navController.popBackStack()
                                },
                                panelSession = session,
                                currentLanguage = currentLanguage,
                                onLanguageChange = onLanguageChange,
                                onOpenLiveClass = {
                                    navController.navigate("live_class") { launchSingleTop = true }
                                },
                                liveClassroomName = classroomName,
                                liveSubjectName = teacher?.subject.orEmpty()
                            )
                        }

                        composable(
                            route = "canvas/{noteId}?importUri={importUri}",
                            arguments = listOf(
                                navArgument("noteId") { type = NavType.StringType },
                                navArgument("importUri") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                }
                            )
                        ) { backStackEntry ->
                            val noteId = backStackEntry.arguments?.getString("noteId") ?: "new"
                            val importUriStr = backStackEntry.arguments?.getString("importUri")
                            CanvasScreen(
                                noteId = noteId,
                                noteTitle = "",
                                onNavigateBack = {
                                    if (!navController.popBackStack()) {
                                        if (BuildConfig.DEMO_MODE) {
                                            finish()
                                        } else {
                                            navController.navigate("classhome") {
                                                popUpTo(0) { inclusive = true }
                                            }
                                        }
                                    }
                                },
                                demoMode = BuildConfig.DEMO_MODE,
                                panelSession = session,
                                initialImportUri = importUriStr?.let { android.net.Uri.parse(it) },
                                currentLanguage = currentLanguage,
                                onLanguageChange = onLanguageChange,
                                onOpenLiveClass = {
                                    navController.navigate("live_class") { launchSingleTop = true }
                                },
                                liveClassroomName = classroomName,
                                liveSubjectName = teacher?.subject.orEmpty()
                            )
                        }
                    }
                    TopToastHost(isDarkTheme = isDarkMode)
                }
            }
            }
        }
        }
    }
}