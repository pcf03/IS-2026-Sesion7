package es.uniovi.converter

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class MainViewModel : ViewModel() {

    // Versión mutable PRIVADA: solo el ViewModel puede cambiarla
    private val _rateInfo = MutableLiveData(RateInfo(1.16, "valor por defecto"))
    // Versión de solo lectura PÚBLICA: la Activity solo puede observarla
    val rateInfo: LiveData<RateInfo> = _rateInfo

    // Para los botones: el ratio actual, siempre al día.
    // Se llama igual que antes, así que MainActivity no cambia en los botones
    val euroToDollar: Double
        get() = _rateInfo.value?.rate ?: 1.16

    // Marca para no repetir la descarga
    var yaDescargado: Boolean = false

    init {
        Log.d("MainViewModel", "ViewModel created! Fetching data...")
    }

    fun fetchExchangeRate() {
        if (yaDescargado) return
        yaDescargado = true

        viewModelScope.launch {
            try {
                // PETICIÓN: GET https://api.frankfurter.app/latest?from=EUR&to=USD&amount=1.0
                val response = RetrofitClient.api.convert("EUR", "USD", 1.0)
                val body = response.body()

                if (!response.isSuccessful || body == null) {
                    Log.e("MainViewModel", "Error al obtener el cambio: ${response.code()}")
                    yaDescargado = false
                    return@launch
                }

                // postValue guarda el dato nuevo y AVISA a todos los observadores
                _rateInfo.postValue(RateInfo(body.rates.USD, body.date))
                Log.d("MainViewModel", "Cambio actualizado: ${body.rates.USD} (${body.date})")
            } catch (e: Exception) {
                Log.e("MainViewModel", "Excepción al obtener el cambio", e)
                yaDescargado = false
            }
        }
    }
}