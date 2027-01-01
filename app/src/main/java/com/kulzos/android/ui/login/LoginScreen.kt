package com.kulzos.android.ui.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kulzos.android.R
import com.kulzos.android.data.auth.AuthRepository
import com.kulzos.android.data.auth.LoginProtocol
import com.kulzos.android.data.auth.LoginResult
import com.kulzos.android.ui.components.openExternal
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoginUiState(
    val nick: String = "",
    val password: String = "",
    val remember: Boolean = true,
    val loading: Boolean = false,
    val error: String? = null,
    val done: Boolean = false,
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val auth: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(LoginUiState())
    val state = _state.asStateFlow()

    fun onNick(value: String) { _state.value = _state.value.copy(nick = value, error = null) }
    fun onPassword(value: String) { _state.value = _state.value.copy(password = value, error = null) }
    fun onRemember(value: Boolean) { _state.value = _state.value.copy(remember = value) }

    fun submit() {
        val current = _state.value
        if (current.nick.isBlank() || current.password.isBlank()) {
            _state.value = current.copy(error = "nick ve şifre gerekli")
            return
        }
        viewModelScope.launch {
            _state.value = current.copy(loading = true, error = null)
            val result = runCatching { auth.login(current.nick, current.password, current.remember) }
                .getOrElse { LoginResult.Failure(it.message ?: "giriş başarısız") }
            _state.value = _state.value.copy(
                loading = false,
                password = "",
                error = (result as? LoginResult.Failure)?.message,
                done = result is LoginResult.Success,
            )
        }
    }
}

@Composable
fun LoginScreen(
    onBack: () -> Unit,
    onLoggedIn: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var visible by remember { mutableStateOf(false) }
    if (state.done) onLoggedIn()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "geri") }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(R.drawable.ic_kulzos_mark), contentDescription = null, modifier = Modifier.size(92.dp).clip(RoundedCornerShape(30.dp)))
            Spacer(Modifier.height(12.dp))
            Text("kulzos", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
            Text("tekrar hoş geldin", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(state.nick, viewModel::onNick, label = { Text("nick") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = state.password,
            onValueChange = viewModel::onPassword,
            label = { Text("şifre") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { visible = !visible }) {
                    Icon(if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, contentDescription = "şifreyi göster")
                }
            },
        )
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("beni hatırla", fontWeight = FontWeight.Bold)
                Text("oturum bu cihazda güvenle saklanır", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = state.remember, onCheckedChange = viewModel::onRemember)
        }
        state.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
        }
        Button(
            onClick = viewModel::submit,
            enabled = !state.loading,
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp).height(54.dp),
            shape = RoundedCornerShape(999.dp),
        ) { Text(if (state.loading) "giriş yapılıyor" else "giriş yap", fontWeight = FontWeight.ExtraBold) }
        TextButton(onClick = { openExternal(context, LoginProtocol.FORGOT_URL) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("şifreni mi unuttun?")
        }
        Text(
            "şifren yalnızca kulzos.com'a gönderilir; oturum bilgisi Android Keystore ile şifrelenerek saklanır.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        TextButton(onClick = { openExternal(context, LoginProtocol.REGISTER_URL) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("hesabın yok mu? kayıt ol")
        }
    }
}
