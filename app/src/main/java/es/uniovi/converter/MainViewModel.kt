package es.uniovi.converter

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

// El ViewModel sobrevive a los giros de pantalla, la Activity no
class MainViewModel : ViewModel() {

    // El ratio vive aquí ahora. 1.16 es el valor por defecto hasta que llegue el real
    var euroToDollar: Double = 1.16

    // Marca para no repetir la descarga (ni durante ni después de una descarga correcta)
    var yaDescargado: Boolean = false

    // Se ejecuta UNA vez, cuando se crea el ViewModel (no al girar la pantalla)
    init {
        Log.d("MainViewModel", "ViewModel created! Fetching data...")
    }

    // Pública: la llama la Activity desde onCreate()
    fun fetchExchangeRate() {
        // Si ya se descargó o hay una descarga en marcha, no hacemos nada
        if (yaDescargado) return
        // La marcamos ya, para que un giro durante la descarga no lance otra petición
        yaDescargado = true

        // viewModelScope: la corutina vive mientras viva el ViewModel
        // (a diferencia de lifecycleScope, no se cancela al girar la pantalla)
        viewModelScope.launch {
            try {
                // PETICIÓN: GET https://api.frankfurter.app/latest?from=EUR&to=USD&amount=1.0
                val response = RetrofitClient.api.convert("EUR", "USD", 1.0)
                // RESPUESTA: JSON ya convertido a objeto (o null si falló)
                val body = response.body()

                if (!response.isSuccessful || body == null) {
                    Log.e("MainViewModel", "Error al obtener el cambio: ${response.code()}")
                    // Falló: permitimos reintentar la próxima vez
                    yaDescargado = false
                    return@launch
                }

                // Éxito: guardamos el ratio real. Sin Toast: el ViewModel no puede tocar la interfaz
                euroToDollar = body.rates.USD
                Log.d("MainViewModel", "Cambio actualizado: $euroToDollar")
            } catch (e: Exception) {
                Log.e("MainViewModel", "Excepción al obtener el cambio", e)
                // Permitimos reintentar
                yaDescargado = false
            }
        }
    }
}