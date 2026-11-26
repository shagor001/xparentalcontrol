package com.example.x_parentalcontrol.admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import com.example.x_parentalcontrol.core.firebase.FirestoreRepository
import com.example.x_parentalcontrol.parent.ui.SystemOwnerAdminScreen
import com.example.x_parentalcontrol.ui.theme.XParentalControlTheme
import kotlinx.coroutines.launch

class SystemAdminActivity : ComponentActivity() {

    private val firestoreRepo = FirestoreRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            XParentalControlTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val scope = rememberCoroutineScope()
                    val allFamilies by firestoreRepo.getAllFamiliesFlow().collectAsState(initial = emptyList())

                    SystemOwnerAdminScreen(
                        families = allFamilies,
                        onUpdateStatus = { famId, status, tier ->
                            scope.launch {
                                firestoreRepo.updateFamilyAccountStatus(famId, status, tier)
                            }
                        },
                        onBack = { finish() }
                    )
                }
            }
        }
    }
}
