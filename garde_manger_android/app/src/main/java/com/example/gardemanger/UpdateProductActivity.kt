package com.example.gardemanger

import android.app.ProgressDialog
import android.content.Intent
import android.os.AsyncTask
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import org.json.JSONException
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.MalformedURLException
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class UpdateProductActivity : AppCompatActivity(), View.OnClickListener {
    lateinit var annuler : Button;
    lateinit var valider : Button;
    lateinit var nomE: EditText;
    lateinit var markE: EditText;
    lateinit var dc: EditText;
    lateinit var titre : TextView;
    lateinit var dp: EditText;
    lateinit var ts: Spinner;
    lateinit var extras : Bundle;
    var produitId = "0"
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_update_product)
        annuler = findViewById(R.id.retour_updateproduct_button)
        annuler.setOnClickListener(this)
        valider = findViewById(R.id.updateproduct_button)
        valider.setOnClickListener(this)
        nomE = findViewById(R.id.editTextNomPU)
        markE = findViewById(R.id.editTextMarqueU)
        dc = findViewById(R.id.editTextDateCU)
        dp = findViewById(R.id.editTextDatePU)
        ts = findViewById(R.id.typeUSpinner)
        extras = intent.extras!!
        produitId = extras.getString("productId").toString()
        titre = findViewById(R.id.updateproducttitle)
        titre.setText("Mise à jour de votre produit n°"+produitId)
        AsyncChargerInformations().execute()
    }

    fun regexCheck(re: Regex, str: String):Boolean{
        return re.matches(str)
    }

    override fun onClick(v: View) {
        var i : Intent
        when (v.getId()){
            R.id.retour_updateproduct_button -> {
                AlertDialog.Builder(this)
                    .setTitle("Modification de vos informations")
                    .setMessage("Êtes-vous sûr de vouloir annuler toutes les modifications ?")
                    .setNegativeButton("Non", null)
                    .setPositiveButton("Oui") { _, _ ->
                        finish()
                    }
                    .show()
            }
            R.id.updateproduct_button -> {
                if (nomE.text.toString().equals("")){
                    Toast.makeText(
                        this,
                        "Le champ du nom du produit est obligatoire.",
                        Toast.LENGTH_SHORT
                    ).show()
                    return;
                }
                if (ts.getSelectedItem().toString().contains("--Sélectionner un type--")){
                    Toast.makeText(
                        this,
                        "Le champ du type de produit est obligatoire.",
                        Toast.LENGTH_SHORT
                    ).show()
                    return
                }
                var regexD = Regex("^\\d{4}-\\d{2}-\\d{2}$")
                if ((dc.text.toString() != "" && !regexCheck(regexD,dc.text.toString())) || (dp.text.toString() != "" && !regexCheck(regexD,dp.text.toString()))){
                    Toast.makeText(this,"Un des champs de date ne respecte pas le format AAAA-MM-DD",
                        Toast.LENGTH_SHORT).show();
                    return
                }
                val dateConsommation = dc.text.toString()
                val datePeremption = dp.text.toString()
                val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val calendrier = Calendar.getInstance()
                val dateActuelle = dateFormatter.format(calendrier.time)
                calendrier.add(Calendar.DAY_OF_YEAR, 7)
                val dateLimiteBientotPerime = dateFormatter.format(calendrier.time)
                if (dateConsommation.isNotEmpty() && dateConsommation > dateActuelle) {
                    Toast.makeText(
                        this,
                        "La date de consommation ne peut pas être dans le futur.",
                        Toast.LENGTH_SHORT
                    ).show()
                    return
                }
                var etat = ""
                if (dateConsommation == ""){
                    if (datePeremption == ""){
                        etat = "Non périssable";
                    } else {
                        if (datePeremption < dateActuelle) {
                            etat = "Périmé";
                        } else if (datePeremption <= dateLimiteBientotPerime) {
                            etat = "Bientôt périmé";
                        } else {
                            etat = "Valide";
                        }
                    }
                } else {
                    if (datePeremption == ""){
                        etat = "Consommé";
                    } else {
                        if (dateConsommation > datePeremption) {
                            Toast.makeText(
                                this,
                                "La date de consommation ne peut pas être après la date de péremption.",
                                Toast.LENGTH_SHORT
                            ).show()
                            return;
                        } else if (dateConsommation > dateActuelle) {
                            Toast.makeText(
                                this,
                                "La date de consommation ne peut pas être dans le futur.",
                                Toast.LENGTH_SHORT
                            ).show()
                            return;
                        } else if (dateConsommation == datePeremption) {
                            etat = "Consommé et périmé";
                        } else if (datePeremption < dateActuelle) {
                            etat = "Périmé";
                        } else if (datePeremption <= dateLimiteBientotPerime) {
                            etat = "Bientôt périmé";
                        } else {
                            etat = "Valide";
                        }
                    }
                }

                if (produitId.isNotEmpty()) {
                    AsyncUpdateProduct().execute(
                        nomE.text.toString(),
                        markE.text.toString(),
                        ts.getSelectedItem().toString(),
                        dateConsommation,
                        datePeremption,
                        etat
                    )
                } else {
                    Toast.makeText(
                        this,
                        "Une erreur s'est produite car il manque l'identifiant du poduit à modifier.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private inner class AsyncChargerInformations : AsyncTask<Void, Void, UpdateProductActivity.InformationsProduit?>() {
        override fun doInBackground(vararg params: Void?): UpdateProductActivity.InformationsProduit? {
            var connection: HttpURLConnection? = null

            return try {
                connection = URL("http://10.0.2.2:8080/produits/${produitId}")
                    .openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 15000
                connection.readTimeout = 15000
                connection.setRequestProperty("Accept", "application/json")

                val responseCode = connection.responseCode
                if (responseCode != HttpURLConnection.HTTP_OK) {
                    Log.e("LOAD_INFOS", "Échec du chargement des informations : HTTP $responseCode")
                    return null
                }

                val compte = JSONObject(
                    connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                )
                fun valeur(key: String): String =
                    compte.optString(key).takeUnless { it == "null" }?.trim().orEmpty()

                UpdateProductActivity.InformationsProduit(
                    nom = valeur("libelle"),
                    marque = valeur("marque"),
                    type = valeur("type"),
                    dateConsommation = valeur("dateConsommation"),
                    datePeremption = valeur("datePeremption")
                )
            } catch (e: IOException) {
                Log.e("LOAD_INFOS", "Impossible de charger vos informations.", e)
                null
            } catch (e: JSONException) {
                Log.e("LOAD_INFOS", "Impossible de charger vos informations.", e)
                null
            } finally {
                connection?.disconnect()
            }
        }

        override fun onPostExecute(result: UpdateProductActivity.InformationsProduit?) {
            if (result == null) {
                Toast.makeText(
                    this@UpdateProductActivity,
                    "Impossible de charger les informations sur le produit.",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            nomE.setText(result.nom)
            markE.setText(result.marque)
            dc.setText(result.dateConsommation)
            dp.setText(result.datePeremption)
            when (result.type) {
                "Boisson" -> ts.setSelection(1)
                "Céréales" -> ts.setSelection(2)
                "Épicerie salée" -> ts.setSelection(3)
                "Épicerie sucrée" -> ts.setSelection(4)
                "Pain" -> ts.setSelection(5)
                else -> ts.setSelection(0)
            }
        }
    }

    private data class InformationsProduit(
        val nom: String,
        val marque: String,
        val type: String,
        val dateConsommation: String,
        val datePeremption: String
    )

    private inner class AsyncUpdateProduct : AsyncTask<String, Void, String>() {
        private val pdLoading = ProgressDialog(this@UpdateProductActivity)
        private var co: HttpURLConnection? = null
        private var url: URL? = null
        private var idc: String? = null
        override fun onPreExecute() {
            super.onPreExecute()

            pdLoading.setMessage("Modification du produit...")
            pdLoading.setCancelable(false)
            pdLoading.show()
        }

        override fun doInBackground(vararg strings: String?): String {
            try {
                url = URL("http://10.0.2.2:8080/produits/${produitId}")
            } catch (e: MalformedURLException) {
                e.printStackTrace()
                return "false"
            }

            try {
                co = url!!.openConnection() as HttpURLConnection
                co!!.readTimeout = 15000
                co!!.connectTimeout = 15000
                co!!.requestMethod = "PATCH"
                co!!.setRequestProperty(
                    "Content-Type",
                    "application/json; charset=UTF-8"
                )

                co!!.doInput = true
                co!!.doOutput = true

                val requestBody = JSONObject()
                    .put("libelle", strings[0])
                    .put("marque", strings[1])
                    .put("type", strings[2])
                    .put("dateConsommation", strings[3])
                    .put("datePeremption", strings[4])
                    .put("etat", strings[5])
                    .toString()

                val os: OutputStream = co!!.outputStream

                val writer = BufferedWriter(OutputStreamWriter(os, "UTF-8"))

                writer.write(requestBody)
                writer.flush()
                writer.close()

                os.close()

                co!!.connect()

            } catch (e: IOException) {
                e.printStackTrace()
                return "Exception"
            }
            try {
                val responseCode = co!!.responseCode
                Log.d("HTTP_CODE", responseCode.toString())
                return if (responseCode in 200..299) {
                    val input: InputStream = co!!.inputStream
                    val reader = BufferedReader(InputStreamReader(input))
                    val result = StringBuilder()
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        result.append(line)
                    }
                    result.toString()
                } else {
                    "Unsuccessful"
                }
            } catch (e: IOException) {
                e.printStackTrace()
                return "Exception"
            } finally {
                co?.disconnect()
            }
        }

        override fun onPostExecute(result: String?) {
            super.onPostExecute(result)
            pdLoading.dismiss()

            if (result == null) return
            Log.d("message", result)
            if (result == "Unsuccessful" || result == "Exception" || result == "false") {
                Toast.makeText(
                    this@UpdateProductActivity,
                    "Une erreur s'est produite lors de la modification du produit. Veuillez réessayer ultérieurement.",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            Toast.makeText(
                this@UpdateProductActivity,
                "Votre produit a été modifié avec succès.",
                Toast.LENGTH_LONG
            ).show()
            setResult(RESULT_OK)
            finish()
        }
    }
}