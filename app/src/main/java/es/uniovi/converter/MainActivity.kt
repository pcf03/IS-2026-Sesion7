package es.uniovi.converter

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    // Ratio fijo de momento (1 EUR = 1.16 USD). No puede ser nulo y se inicializa aquí mismo
    private var euroToDollar: Double = 1.16

    // Referencias a las cajas de texto. lateinit = "las inicializo luego, en onCreate",
    // porque findViewById solo funciona cuando la pantalla ya está creada
    private lateinit var editTextEuros: EditText
    private lateinit var editTextDollars: EditText

    // Se ejecuta al crearse la pantalla
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Carga el XML activity_main.xml como interfaz de esta pantalla
        setContentView(R.layout.activity_main)
        // Ajusta los márgenes para no tapar la barra de estado (código de la plantilla)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Enlazamos las variables con las cajas del XML mediante su id
        editTextEuros = findViewById(R.id.editTextEuros)
        editTextDollars = findViewById(R.id.editTextDollars)
        // Al arrancar la pantalla, pedimos el ratio real al servicio web
        fetchExchangeRate()
    }

    // Pide el ratio EUR->USD al servicio web y actualiza euroToDollar
    private fun fetchExchangeRate() {
        // Crea una corutina atada al ciclo de vida de esta Activity:
        // si la Activity se destruye, la corutina se cancela sola
        lifecycleScope.launch {
            try {
                // PETICIÓN: GET https://api.frankfurter.app/latest?from=EUR&to=USD&amount=1.0
                // Aquí la corutina se SUSPENDE y el hilo principal queda libre para la pantalla
                val response = RetrofitClient.api.convert("EUR", "USD", 1.0)

                // RESPUESTA: el JSON ya convertido a objeto ExchangeRateResponse (o null si falló)
                val body = response.body()

                // Si el servidor contestó con error (404, 500...) o sin cuerpo, lo anotamos y salimos
                if (!response.isSuccessful || body == null) {
                    Log.e("MainActivity", "Error al obtener el cambio: ${response.code()}")
                    return@launch
                }

                // Guardamos el ratio real (rates.USD, p. ej. 1.0935).
                // Estamos de vuelta en el hilo principal, así que es seguro tocar la interfaz
                euroToDollar = body.rates.USD
                Toast.makeText(
                    this@MainActivity,
                    "Cambio actualizado: $euroToDollar",
                    Toast.LENGTH_SHORT
                ).show()
                Log.d("MainActivity", "Cambio actualizado: $euroToDollar")
            } catch (e: Exception) {
                // Sin conexión, timeout, JSON inesperado...
                Log.e("MainActivity", "Excepción al obtener el cambio", e)
            }
        }
    }

    // Lo llama el botón "To Dollars" (android:onClick="onClickToDollars")
    fun onClickToDollars(view: View) {
        // Mensaje temporal y log para comprobar que el botón responde
        Toast.makeText(this, "¡Me han pulsado! (a dólares)", Toast.LENGTH_SHORT).show()
        Log.d("MainActivity", "Pulsado botón a dólares")
        // Euros -> dólares: se multiplica por el ratio
        convert(editTextEuros, editTextDollars, euroToDollar)
    }

    // Lo llama el botón "To Euros"
    fun onClickToEuros(view: View) {
        Toast.makeText(this, "¡Me han pulsado! (a euros)", Toast.LENGTH_SHORT).show()
        Log.d("MainActivity", "Pulsado botón a euros")
        // Dólares -> euros: se divide por el ratio, es decir, se multiplica por 1/ratio
        convert(editTextDollars, editTextEuros, 1 / euroToDollar)
    }

    // Lee 'source', convierte y escribe el resultado en 'destination'
    private fun convert(source: EditText, destination: EditText, factor: Double) {
        // Texto de la caja origen
        val text = source.text.toString()
        // toDoubleOrNull devuelve null si no es un número válido (p. ej. caja vacía)
        val value = text.toDoubleOrNull()
        if (value == null) {
            // Si no hay número válido, vaciamos el destino y salimos
            destination.setText("")
            return
        }
        // Calculamos y mostramos el resultado
        destination.setText((value * factor).toString())
    }
}