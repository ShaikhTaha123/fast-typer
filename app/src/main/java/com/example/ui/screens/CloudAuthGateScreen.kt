package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.cloud.GoogleSignInButton
import com.example.game.ButtonTarget
import com.example.game.UiStrings
import com.example.ui.components.AnimatedIconButton
import com.example.ui.components.GameCard
import com.example.ui.components.SecondaryGameButton
import com.example.ui.theme.BlueGradientTop
import com.example.ui.theme.PendingGrey
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextOnBlue
import com.example.ui.theme.WrongRed

@Composable
fun CloudAuthGateScreen(
    strings: UiStrings,
    onButtonTap: () -> Unit,
    onBack: () -> Unit,
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var authError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedIconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("auth_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = strings.backDesc,
                    tint = TextOnBlue,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        GameCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = 24.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudQueue,
                    contentDescription = strings.cloudTitle,
                    tint = BlueGradientTop,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = strings.cloudTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextDark,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = strings.cloudSubtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = PendingGrey,
                    textAlign = TextAlign.Center
                )

                if (authError != null) {
                    Text(
                        text = authError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = WrongRed,
                        textAlign = TextAlign.Center
                    )
                }

                GoogleSignInButton(
                    label = strings.signInWithGoogle,
                    onButtonTap = onButtonTap,
                    onAuthSuccess = {
                        authError = null
                        onAuthSuccess()
                    },
                    onAuthError = { msg -> authError = msg }
                )

                SecondaryGameButton(
                    onClick = onBack,
                    buttonTarget = ButtonTarget.MENU_BACK
                ) {
                    Text(
                        text = strings.menu,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = LocalContentColor.current
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))
    }
}
