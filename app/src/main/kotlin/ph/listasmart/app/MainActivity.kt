package ph.listasmart.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import ph.listasmart.app.ui.ListaSmartViewModel
import ph.listasmart.app.ui.theme.ListaSmartPHTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val repository = (application as ListaSmartApp).repository

    setContent {
      ListaSmartPHTheme {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background
        ) {
          val vm: ListaSmartViewModel = viewModel(factory = ListaSmartViewModel.factory(repository))
          MainNavigation(viewModel = vm)
        }
      }
    }
  }
}
