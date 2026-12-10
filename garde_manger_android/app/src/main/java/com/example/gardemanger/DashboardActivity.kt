package com.example.gardemanger

import android.app.ProgressDialog
import android.content.Context
import android.content.Intent
import android.os.AsyncTask
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.Callable
import java.util.concurrent.Executors

class DashboardActivity : AppCompatActivity(), View.OnClickListener {
    private val updateProductLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                AsyncChargerProduits().execute()
            }
        }

    lateinit var quitter : Button;
    lateinit var infos : Button;
    lateinit var ajouter : Button;
    lateinit var produitsT : TextView
    lateinit var produitsBientotPerimes : TextView
    lateinit var produitsPerimes : TextView
    lateinit var produitsListV : ListView
    var compteId = "0"
    var email = ""
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)
        quitter = findViewById(R.id.quit_button_dashboard)
        quitter.setOnClickListener(this)
        infos = findViewById(R.id.info_button)
        infos.setOnClickListener(this)
        ajouter = findViewById(R.id.new_product_button)
        ajouter.setOnClickListener(this)
        produitsT = findViewById(R.id.nbProduitsTotal)
        produitsBientotPerimes = findViewById(R.id.nbProduitsBientotPerimes)
        produitsPerimes = findViewById(R.id.nbProduitsPerimes)
        produitsListV = findViewById(R.id.produits_list)
        val am = AccountManagement(this)
        compteId = am.getCompteId().toString()
        email = am.getCompteEmail().toString()
        AsyncChargerProduits().execute()
    }
    override fun onClick(v: View) {
        var i: Intent;
        when (v.getId()) {
            R.id.quit_button_dashboard -> {
                finishAffinity()
            }
            R.id.info_button -> {
                i = Intent(this,UserActivity::class.java);
                startActivity(i);
            }
            R.id.new_product_button -> {
                i = Intent(this,NewProductActivity::class.java);
                startActivity(i);
            }
        }
    }

    private inner class AsyncLoadProducts : AsyncTask<Void, Void, String>() {
        private val pdLoading = ProgressDialog(this@DashboardActivity)

        private var co: HttpURLConnection? = null
        private var url: URL? = null

        override fun onPreExecute() {
            super.onPreExecute()

            pdLoading.setMessage("Chargement de vos produits...")
            pdLoading.setCancelable(false)
            pdLoading.show()
        }

        override fun doInBackground(vararg params: Void?): String {
            try {

                /*
                 * Récupération des produits
                 */

                url = URL("http://10.0.2.2:8080/comptes/"+compteId+"/produits")

                co = url!!.openConnection() as HttpURLConnection

                co!!.readTimeout = 15000
                co!!.connectTimeout = 15000
                co!!.requestMethod = "GET"

                co!!.setRequestProperty(
                    "Content-Type",
                    "application/json"
                )

                co!!.doInput = true

                co!!.connect()

                val responseCode2 = co!!.responseCode

                if (responseCode2 == HttpURLConnection.HTTP_OK) {

                    val input2: InputStream = co!!.inputStream
                    val reader2 = BufferedReader(InputStreamReader(input2))

                    val result2 = StringBuilder()

                    var line2: String?

                    while (reader2.readLine().also { line2 = it } != null) {
                        result2.append(line2)
                    }

                    return result2.toString()

                } else {
                    return "Unsuccessful"
                }

            } catch (e: Exception) {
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

            Log.d("PRODUCTS_RESULT", result)
            afficherProduits(result)
        }
    }

    private fun afficherProduits(result: String) {
        try {
            val jsonArray = JSONArray(result)
            val list = ArrayList<HashMap<String, String>>()
            var nombreBientotPerimes = 0
            var nombrePerimes = 0

            for (i in 0 until jsonArray.length()) {
                val produit = jsonArray.getJSONObject(i)
                val map = HashMap<String, String>()
                map["id"] = produit.getInt("id").toString()
                map["libelle"] = produit.optString("libelle").takeIf { it != "null" } ?: ""
                map["marque"] = produit.optString("marque").takeIf { it != "null" && it != "" } ?: "(Pas de marque)"
                map["type"] = produit.optString("type").takeIf { it != "null" } ?: ""
                map["dateConsommation"] = produit.optString("dateConsommation").takeIf { it != "null" } ?: "(Non consommé)"
                map["datePeremption"] = produit.optString("datePeremption").takeIf { it != "null" } ?: "(Non déterminé)"
                val etat = produit.optString("etat").takeIf { it != "null" } ?: ""
                map["etat"] = etat

                when (etat) {
                    "Périmé", "Consommé et périmé" -> nombrePerimes++
                    "Bientôt périmé" -> nombreBientotPerimes++
                }

                list.add(map)
            }

            val adapter = ProduitAdapter(
                this,
                list,
                onDeleteClick = { produitId -> confirmerSuppressionProduit(produitId) },
                onUpdateClick = { produitId ->
                    val intent = Intent(this, UpdateProductActivity::class.java)
                    intent.putExtra("productId", produitId)
                    updateProductLauncher.launch(intent)
                }
            )
            produitsListV.adapter = adapter
            produitsT.text = "Produits : ${jsonArray.length()}"
            produitsBientotPerimes.text = "Bientôt périmés : $nombreBientotPerimes"
            produitsPerimes.text = "Produits périmés : $nombrePerimes"

            val alertMessages = mutableListOf<String>()
            if (nombreBientotPerimes > 0) {
                val produitLabel = if (nombreBientotPerimes == 1) "produit" else "produits"
                val perimeLabel = if (nombreBientotPerimes == 1) "périmé" else "périmés"
                alertMessages.add("$nombreBientotPerimes $produitLabel bientôt $perimeLabel.")
            }
            if (nombrePerimes > 0) {
                val produitLabel = if (nombrePerimes == 1) "produit" else "produits"
                val perimeLabel = if (nombrePerimes == 1) "périmé" else "périmés"
                alertMessages.add("$nombrePerimes $produitLabel $perimeLabel.")
            }
            if (alertMessages.isNotEmpty()) {
                AlertDialog.Builder(this)
                    .setTitle("Attention")
                    .setMessage(alertMessages.joinToString("\n"))
                    .setPositiveButton("OK", null)
                    .show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(
                this,
                "Erreur de parsing JSON",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private inner class AsyncUpdateProduitState : AsyncTask<String, Void, Boolean>() {
        override fun doInBackground(vararg params: String?): Boolean {
            if (params.size < 2) return false
            return updateProduitState(params[0] ?: return false, params[1] ?: return false)
        }

        override fun onPostExecute(success: Boolean) {
            if (!success) {
                Toast.makeText(
                    this@DashboardActivity,
                    "Impossible de mettre à jour l'état du produit.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private inner class AsyncChargerProduits : AsyncTask<Void, Void, String?>() {
        override fun doInBackground(vararg params: Void?): String? {
            var connection: HttpURLConnection? = null

            return try {
                connection = URL("http://10.0.2.2:8080/comptes/$compteId/produits")
                    .openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 15000
                connection.readTimeout = 15000
                connection.setRequestProperty("Content-Type", "application/json")

                if (connection.responseCode !in 200..299) {
                    Log.e("LOAD_PRODUCTS", "Échec du chargement des produits: HTTP ${connection.responseCode}")
                    return null
                }

                val products = JSONArray(connection.inputStream.bufferedReader().use { it.readText() })
                val updates = ArrayList<Triple<Int, String, String>>()
                val dateReference = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

                for (index in 0 until products.length()) {
                    val product = products.getJSONObject(index)
                    val dateConsommation = product.optString("dateConsommation").takeUnless { it == "null" } ?: ""
                    val datePeremption = product.optString("datePeremption").takeUnless { it == "null" } ?: ""
                    val etat = calculerEtatProduit(dateConsommation, datePeremption, dateReference)

                    if (etat != product.optString("etat")) {
                        updates.add(Triple(index, product.getInt("id").toString(), etat))
                    }
                }

                if (updates.isNotEmpty()) {
                    val executor = Executors.newFixedThreadPool(minOf(updates.size, 4))
                    try {
                        val results = executor.invokeAll(updates.map { update ->
                            Callable { updateProduitState(update.second, update.third) }
                        })
                        if (results.any { !it.get() }) return null
                    } finally {
                        executor.shutdown()
                    }

                    updates.forEach { update ->
                        products.getJSONObject(update.first).put("etat", update.third)
                    }
                }

                products.toString()
            } catch (e: Exception) {
                Log.e("LOAD_PRODUCTS", "Impossible de charger les produits ou mettre à jour leur état.", e)
                null
            } finally {
                connection?.disconnect()
            }
        }

        override fun onPostExecute(result: String?) {
            if (result == null) {
                Toast.makeText(
                    this@DashboardActivity,
                    "Impossible de charger les produits ou de mettre à jour leur état.",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            afficherProduits(result)
        }
    }

    private fun updateProduitState(produitId: String, etat: String): Boolean {
        var connection: HttpURLConnection? = null

        return try {
            connection = URL("http://10.0.2.2:8080/produits/$produitId")
                .openConnection() as HttpURLConnection
            connection.requestMethod = "PATCH"
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.outputStream.use { output ->
                output.write(JSONObject().put("etat", etat).toString().toByteArray(Charsets.UTF_8))
            }

            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                Log.e("UPDATE_PRODUCT_STATE", "Échec de mise à jour du produit n°$produitId: HTTP $responseCode")
            }
            responseCode in 200..299
        } catch (e: Exception) {
            Log.e("UPDATE_PRODUCT_STATE", "Impossible de mettre à jour l'état du produit n°$produitId.", e)
            false
        } finally {
            connection?.disconnect()
        }
    }

    private fun calculerEtatProduit(
        dateConsommation: String,
        datePeremption: String,
        dateReference: String
    ): String {
        if (dateConsommation.isEmpty() && datePeremption.isEmpty()) return "Non périssable"
        if (dateConsommation.isNotEmpty() && datePeremption.isEmpty()) return "Consommé"
        if (dateConsommation.isNotEmpty() && dateConsommation == datePeremption) {
            return "Consommé et périmé"
        }
        if (datePeremption < dateReference) return "Périmé"

        val dateLimite = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 7)
        }
        val dateLimiteFormatee = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(dateLimite.time)
        return if (datePeremption <= dateLimiteFormatee) "Bientôt périmé" else "Valide"
    }

    private fun confirmerSuppressionProduit(produitId: String) {
        AlertDialog.Builder(this)
            .setTitle("Supprimer le produit")
            .setMessage("Voulez-vous vraiment supprimer le produit n°$produitId ?")
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Supprimer") { _, _ ->
                AsyncDeleteProduit().execute(produitId)
            }
            .show()
    }

    private inner class AsyncDeleteProduit : AsyncTask<String, Void, Boolean>() {
        override fun doInBackground(vararg params: String?): Boolean {
            val produitId = params.firstOrNull() ?: return false
            var connection: HttpURLConnection? = null

            return try {
                connection = URL("http://10.0.2.2:8080/produits/$produitId")
                    .openConnection() as HttpURLConnection
                connection.requestMethod = "DELETE"
                connection.connectTimeout = 15000
                connection.readTimeout = 15000

                val responseCode = connection.responseCode
                if (responseCode !in 200..299) {
                    Log.e("DELETE_PRODUCT", "Échec de suppression du produit n°$produitId: HTTP $responseCode")
                }
                responseCode in 200..299
            } catch (e: Exception) {
                Log.e("DELETE_PRODUCT", "Impossible de supprimer le produit n°$produitId.", e)
                false
            } finally {
                connection?.disconnect()
            }
        }

        override fun onPostExecute(success: Boolean) {
            Toast.makeText(
                this@DashboardActivity,
                if (success) "Produit supprimé." else "Impossible de supprimer le produit.",
                Toast.LENGTH_LONG
            ).show()
            if (success) AsyncChargerProduits().execute()
        }
    }

    class ProduitAdapter(
        private val context: Context,
        private val list: ArrayList<HashMap<String, String>>,
        private val onDeleteClick: (String) -> Unit,
        private val onUpdateClick: (String) -> Unit
    ) : BaseAdapter() {
        override fun getCount(): Int = list.size
        override fun getItem(position: Int): Any = list[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val view = LayoutInflater.from(context).inflate(R.layout.item_produit, parent, false)
            val item01 = view.findViewById<TextView>(R.id.itemproduit01)
            val item02 = view.findViewById<TextView>(R.id.itemproduit02)
            val item03 = view.findViewById<TextView>(R.id.itemproduit03)
            val item04 = view.findViewById<TextView>(R.id.itemproduit04)
            val item05 = view.findViewById<TextView>(R.id.itemproduit05)
            val item06 = view.findViewById<TextView>(R.id.itemproduit06)
            val item07 = view.findViewById<TextView>(R.id.itemproduit07)

            val modifierButton = view.findViewById<Button>(R.id.modifier_produit_button)

            val deleteButton = view.findViewById<Button>(R.id.delete_produit_button)

            val item = list[position]

            item01.text = item["libelle"]
            item02.text = "Identifiant : "+item["id"]
            item03.text = item["marque"]
            item04.text = "Type : "+item["type"]
            item05.text = "Date de consommation : "+item["dateConsommation"]
            item06.text = "Date de péremption : "+item["datePeremption"]
            item07.text = "État : "+item["etat"]

            val textColor = when (item["etat"]) {
                "Périmé", "Consommé et périmé" -> context.getColor(R.color.red)
                "Bientôt périmé" -> context.getColor(R.color.orange)
                else -> context.getColor(R.color.green)
            }
            listOf(item01, item02, item03, item04, item05, item06, item07)
                .forEach { it.setTextColor(textColor) }

            modifierButton.setOnClickListener {
                item["id"]?.let(onUpdateClick)
            }

            deleteButton.setOnClickListener {
                item["id"]?.let(onDeleteClick)
            }

            return view
        }
    }
}