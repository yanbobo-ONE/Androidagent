package com.yanbo.faketicket

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yanbo.faketicket.navigation.FakeTicketNavHost
import com.yanbo.faketicket.scenario.FakeTicketScenario
import com.yanbo.faketicket.scenario.ScenarioBuildPolicy
import com.yanbo.faketicket.scenario.ScenarioInjectionPolicy
import com.yanbo.faketicket.ui.FakeTicketViewModel
import com.yanbo.faketicket.ui.components.FakeTicketTestTags

class MainActivity : ComponentActivity() {

    private var pendingScenario by mutableStateOf<FakeTicketScenario?>(null)

    @OptIn(ExperimentalComposeUiApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        handleIntent(intent)

        setContent {
            val viewModel: FakeTicketViewModel = viewModel()

            LaunchedEffect(pendingScenario) {
                pendingScenario?.let { scenario ->
                    viewModel.setScenario(scenario)
                    pendingScenario = null
                }
            }

            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .semantics { testTagsAsResourceId = true }
                    .testTag(FakeTicketTestTags.ROOT)
            ) { innerPadding ->
                FakeTicketNavHost(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    viewModel = viewModel
                )
            }
        }
    }

    private fun handleIntent(intent: Intent?) {
        intent ?: return
        val scenarioName = intent.getStringExtra("scenario") ?: return
        pendingScenario = ScenarioInjectionPolicy(ScenarioBuildPolicy.allowInjection).parse(scenarioName)
    }
}
