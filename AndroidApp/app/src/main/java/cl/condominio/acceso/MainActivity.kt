package cl.condominio.acceso

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.condominio.acceso.ui.AppViewModel
import cl.condominio.acceso.ui.pantallas.LoginScreen
import cl.condominio.acceso.ui.pantallas.MainScreen
import cl.condominio.acceso.ui.theme.TemaApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TemaApp {
                val vm: AppViewModel = viewModel()
                val usuario by vm.usuario.collectAsState()
                val avisos = remember { SnackbarHostState() }

                // Mensajes de la app (errores y confirmaciones)
                LaunchedEffect(Unit) {
                    vm.mensajes.collect { texto ->
                        avisos.currentSnackbarData?.dismiss()
                        avisos.showSnackbar(texto)
                    }
                }

                val u = usuario
                if (u != null) {
                    MainScreen(vm, u, avisos)
                } else {
                    Box(Modifier.fillMaxSize()) {
                        LoginScreen(vm)
                        SnackbarHost(avisos, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
                    }
                }
            }
        }
    }
}
