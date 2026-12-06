package com.travelpilot.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.travelpilot.app.data.local.TravelDatabase
import com.travelpilot.app.data.repository.FirebaseAiRepository
import com.travelpilot.app.data.repository.LiveTelemetryRepository
import com.travelpilot.app.data.repository.OpenPlacesRepository
import com.travelpilot.app.data.repository.PlaceRecommendationRepository
import com.travelpilot.app.data.repository.PlaceholderAiRepository
import com.travelpilot.app.data.repository.TravelRepository
import com.travelpilot.app.ui.TravelPilotApp
import com.travelpilot.app.ui.theme.TravelPilotTheme
import com.travelpilot.app.util.configureAppCheck
import com.google.firebase.FirebaseApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            )
        )

        val database = TravelDatabase.getInstance(applicationContext)
        val travelRepository = TravelRepository(database.travelDao())
        val telemetryRepository = LiveTelemetryRepository()
        val openPlacesRepository = OpenPlacesRepository()
        val firebaseAvailable = try {
            FirebaseApp.getApps(applicationContext).isNotEmpty()
        } catch (_: Exception) {
            false
        }
        val aiRepository = if (firebaseAvailable) {
            FirebaseAiRepository(openPlacesRepository)
        } else {
            PlaceholderAiRepository()
        }
        val placeRecommendationRepository = PlaceRecommendationRepository(
            context = applicationContext,
            openPlacesRepository = openPlacesRepository
        )

        setContent {
            TravelPilotTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        TravelPilotApp(
                            travelRepository = travelRepository,
                            telemetryRepository = telemetryRepository,
                            openPlacesRepository = openPlacesRepository,
                            aiRepository = aiRepository,
                            placeRecommendationRepository = placeRecommendationRepository
                        )
                    }
                }
            }
        }
    }
}
