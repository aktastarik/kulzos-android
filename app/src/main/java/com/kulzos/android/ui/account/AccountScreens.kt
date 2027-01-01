package com.kulzos.android.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kulzos.android.data.auth.AuthRepository
import com.kulzos.android.data.auth.LoginProtocol
import com.kulzos.android.ui.components.openExternal
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class AccountViewModel @Inject constructor(
    auth: AuthRepository,
) : ViewModel() {
    val session = auth.sessionState
}

@Composable
fun LoginRequiredScreen(
    title: String,
    message: String,
    onLogin: () -> Unit,
    viewModel: AccountViewModel = hiltViewModel(),
) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val context = LocalContext.current
    if (session.loggedIn) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("yakında", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("bu bölümün okunabilir bir listesi henüz doğrulanmadı.", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(28.dp))
            Text("giriş yapman gerekiyor", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(8.dp))
            Text(message, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(22.dp))
            Button(onClick = onLogin, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(999.dp)) {
                Text("giriş yap", fontWeight = FontWeight.ExtraBold)
            }
            TextButton(onClick = { openExternal(context, LoginProtocol.REGISTER_URL) }) { Text("hesabın yok mu? kayıt ol") }
        }
    }
}

@Composable
fun ProfileGate(
    onLogin: () -> Unit,
    onOpenOwnProfile: (String) -> Unit,
    onSettings: () -> Unit,
    viewModel: AccountViewModel = hiltViewModel(),
) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    if (session.loggedIn && !session.nick.isNullOrBlank()) {
        onOpenOwnProfile(com.kulzos.android.data.remote.KulzosUrls.nickToSlug(session.nick!!))
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(session.nick.orEmpty(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Button(onClick = { onOpenOwnProfile(com.kulzos.android.data.remote.KulzosUrls.nickToSlug(session.nick!!)) }) { Text("profilimi aç") }
            TextButton(onClick = onSettings) { Text("ayarlar") }
            TextButton(onClick = { /* logout is on settings */ onSettings() }) { Text("çıkış için ayarlar") }
        }
    } else {
        LoginRequiredScreen(
            title = "profil",
            message = "profilini görmek için kulzos hesabınla giriş yap.",
            onLogin = onLogin,
        )
    }
}
