package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.StudyRepository
import com.example.data.ai.PlaceholderAiRepository
import com.example.data.local.StudyDatabase
import com.example.data.local.StudyPreferences
import com.example.ui.StudyPulseApp
import com.example.ui.StudyViewModel
import com.example.ui.theme.StudyPulseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val factory = viewModelFactory {
            initializer {
                val db = StudyDatabase.getInstance(applicationContext)
                val studyRepository = StudyRepository(db.studyDao())
                val aiRepository = PlaceholderAiRepository()
                val preferences = StudyPreferences(applicationContext)
                StudyViewModel(studyRepository, aiRepository, preferences)
            }
        }
        val viewModel = ViewModelProvider(this, factory)[StudyViewModel::class.java]

        setContent {
            StudyPulseTheme {
                StudyPulseApp(viewModel = viewModel)
            }
        }
    }
}
