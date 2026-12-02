package com.jamarglex.manijero

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.ktor.client.engine.android.Android
import com.jamarglex.manijero.chat.answerHttpClient
import com.jamarglex.manijero.platform.androidAskBaseUrl
import com.jamarglex.manijero.chat.KtorAnswerService
import com.jamarglex.manijero.chat.PilotToken
import com.jamarglex.manijero.connection.ConnectionTools
import com.jamarglex.manijero.cuaderno.AndroidCuadernoClock
import com.jamarglex.manijero.cuaderno.CuadernoRepository
import com.jamarglex.manijero.cuaderno.DeviceLandCalendar
import com.jamarglex.manijero.cuaderno.LandCreationDay
import com.jamarglex.manijero.cuaderno.SharedPreferencesCuadernoStorage
import com.jamarglex.manijero.lands.AndroidLandBackupFiles
import com.jamarglex.manijero.lands.ContentResolverBackupDocuments
import com.jamarglex.manijero.lands.LandRepository
import com.jamarglex.manijero.lands.SharedPreferencesLandStorage
import com.jamarglex.manijero.privacy.AndroidImprovementConsentStore
import com.jamarglex.manijero.welcome.AndroidWelcomeNoticeStore

class MainActivity : ComponentActivity() {
    private val localNetworkPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    private val answerClient by lazy { answerHttpClient(Android.create()) }
    private val defaultAskBaseUrl by lazy { androidAskBaseUrl(BuildConfig.ASK_BASE_URL) }

    // The pilot bearer token built in from the git-ignored `pilot-token.local`, or `null`. It is only
    // handed to the answer transport and never shown or logged.
    private val pilotToken by lazy { PilotToken.fromBuildSetting(BuildConfig.PILOT_TOKEN) }

    // The variant source sets decide: debug builds get the `Conexión` test tools, release builds get
    // `null` and keep the fixed answer URL.
    private val connectionTools: ConnectionTools? by lazy {
        testBuildConnectionTools(applicationContext, defaultAskBaseUrl, answerClient)
    }
    private val answerService by lazy {
        val tools = connectionTools
        if (tools != null) {
            KtorAnswerService(answerClient, tools.address::current, acceptInspection = true, pilotToken = pilotToken)
        } else {
            KtorAnswerService(answerClient, defaultAskBaseUrl, pilotToken)
        }
    }
    private val welcomeNotice by lazy { AndroidWelcomeNoticeStore(applicationContext) }
    private val improvementConsent by lazy { AndroidImprovementConsentStore(applicationContext) }
    private val landRepository by lazy {
        LandRepository(SharedPreferencesLandStorage(applicationContext))
    }
    // The cuaderno has its own private preferences file, so the land store and its migration or
    // backup can never touch it.
    private val cuadernoRepository by lazy {
        // A land's creation day is the device's local day; set before any migration or form reads it.
        LandCreationDay.calendar = DeviceLandCalendar()
        // An older cuaderno store is migrated with the land store's lands, read only when needed.
        CuadernoRepository(
            storage = SharedPreferencesCuadernoStorage(applicationContext),
            landsForMigration = { landRepository.snapshot() },
        )
    }
    // The device's local day, used only by the `Campañas` dates; shared code never reads a clock.
    private val cuadernoClock by lazy { AndroidCuadernoClock() }

    // The portable land backup goes through the system document picker: the person chooses where
    // the file lives, and no storage permission is requested. Any file type can be picked because a
    // shared backup may arrive with a generic type; the shared validator refuses anything else.
    private val createBackupDocument = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> landBackupFiles.onCreateDocumentResult(uri) }

    private val openBackupDocument = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> landBackupFiles.onOpenDocumentResult(uri) }

    private val landBackupFiles: AndroidLandBackupFiles by lazy {
        AndroidLandBackupFiles(
            documents = ContentResolverBackupDocuments(contentResolver),
            launchCreateDocument = { name -> createBackupDocument.launch(name) },
            launchOpenDocument = { openBackupDocument.launch(arrayOf("*/*")) },
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= 37 &&
            checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED
        ) {
            localNetworkPermissionLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        }

        setContent {
            App(
                landRepository,
                answerService,
                landBackupFiles,
                connectionTools,
                welcomeNotice,
                improvementConsent,
                cuadernoRepository,
                cuadernoClock,
            )
        }
    }

    override fun onDestroy() {
        answerClient.close()
        super.onDestroy()
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
