package es.uniovi.converter

import android.os.Bundle
import android.view.View
import android.widget.EditText
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.widget.TextView

class MainActivity : AppCompatActivity() {

    // Referencias a las cajas de texto (se inicializan en onCreate)
    private lateinit var editTextEuros: EditText
    private lateinit var editTextDollars: EditText

    // Crea el ViewModel la primera vez, o recupera el MISMO tras un giro de pantalla
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        editTextEuros = findViewById(R.id.editTextEuros)
        editTextDollars = findViewById(R.id.editTextDollars)

        // Referencia al TextView del pie de página
        val textViewRate = findViewById<TextView>(R.id.textViewRate)

        // Nos "suscribimos" al LiveData: esta lambda se ejecuta cada vez que rateInfo cambia,
        // y también al girar la pantalla (así el pie se repinta solo con el valor guardado)
        viewModel.rateInfo.observe(this) { info ->
            textViewRate.text = "1 € = ${info.rate} $ (${info.date})"
        }

        // Pedimos al ViewModel que descargue el ratio (si ya lo hizo, no repite nada)
        viewModel.fetchExchangeRate()
    }

    // Botón "To Dollars": el ratio ahora se lee del ViewModel
    fun onClickToDollars(view: View) {
        convert(editTextEuros, editTextDollars, viewModel.euroToDollar)
    }

    // Botón "To Euros": dividir por el ratio = multiplicar por 1/ratio
    fun onClickToEuros(view: View) {
        convert(editTextDollars, editTextEuros, 1 / viewModel.euroToDollar)
    }

    // Lee 'source', convierte y escribe el resultado en 'destination'
    private fun convert(source: EditText, destination: EditText, factor: Double) {
        val value = source.text.toString().toDoubleOrNull()
        if (value == null) {
            destination.setText("")
            return
        }
        destination.setText((value * factor).toString())
    }
}