package com.example.gardemanger

import android.content.Intent
import android.os.AsyncTask
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class UserActivity : AppCompatActivity(), View.OnClickListener {
    companion object {
        private const val REQUEST_UPDATE_USER = 1
    }

    lateinit var modifier : Button;
    lateinit var deconnect : Button;
    lateinit var deleteB : Button;
    lateinit var retour:Button;
    lateinit var nomT : TextView;
    lateinit var fct : TextView;
    lateinit var bnt : TextView
    lateinit var localizer : TextView
    var compteId="0"
    var email = ""
    var mdp = ""
    lateinit var mdpT: TextView;
    lateinit var melT : TextView;
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_user)
        modifier = findViewById(R.id.update_user_button)
        modifier.setOnClickListener(this)
        deconnect = findViewById(R.id.logout_button)
        deconnect.setOnClickListener(this);
        deleteB = findViewById(R.id.delete_user_button);
        deleteB.setOnClickListener(this)
        retour = findViewById(R.id.retour_button_info_user)
        retour.setOnClickListener(this)
        val am = AccountManagement(this)
        compteId = am.getCompteId().orEmpty()
        email = am.getCompteEmail().orEmpty()
        melT = findViewById(R.id.mailLabel)
        melT.text = "Mail : $email"
        nomT = findViewById(R.id.name_text)
        fct = findViewById(R.id.fctLbl)
        bnt = findViewById(R.id.birthLabel)
        localizer = findViewById(R.id.localizationLbl)
        mdpT = findViewById(R.id.mdpLabel)

        if (compteId.isBlank()) {
            Toast.makeText(this, "Identifiant de compte introuvable.", Toast.LENGTH_LONG).show()
        } else {
            AsyncChargerInformations().execute()
        }
    }

    private data class InformationsCompte(
        val nomComplet: String,
        val email: String,
        var mdp: String,
        val dateNaissance: String,
        val adresse: String,
        val fonction: String
    )

    private inner class AsyncChargerInformations : AsyncTask<Void, Void, InformationsCompte?>() {
        override fun doInBackground(vararg params: Void?): InformationsCompte? {
            var connection: HttpURLConnection? = null

            return try {
                connection = URL("http://10.0.2.2:8080/comptes/$compteId")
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

                val adresse = listOf(
                    valeur("adresse"),
                    valeur("adresseComp"),
                    valeur("cp"),
                    valeur("ville"),
                    valeur("pays")
                ).filter { it.isNotBlank() }.joinToString(", ")

                InformationsCompte(
                    nomComplet = listOf(valeur("prenom"), valeur("nom").uppercase())
                        .filter { it.isNotBlank() }
                        .joinToString(" "),
                    mdp = valeur("mdp"),
                    email = valeur("email"),
                    dateNaissance = valeur("dateNaissance"),
                    adresse = adresse,
                    fonction = valeur("fonction")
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

        override fun onPostExecute(result: InformationsCompte?) {
            if (result == null) {
                Toast.makeText(
                    this@UserActivity,
                    "Impossible de charger vos informations.",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            nomT.text = result.nomComplet
            melT.text = "Mail : ${result.email}"
            bnt.text = "Date de naissance : ${result.dateNaissance}"
            localizer.text = "Adresse : ${result.adresse}"
            fct.text = "Fonction : ${result.fonction}"
            mdpT.text = "Mot de passe : "
            mdp = result.mdp;
            for (i in 0 until result.mdp.length){
                mdpT.setText(mdpT.text.toString() + "*")
            }
        }
    }
    override fun onClick(v: View) {
        var i: Intent;
        when (v.getId()) {
            R.id.retour_button_info_user -> {
                finish()
            }
            R.id.update_user_button -> {
                i = Intent(this,UpdateUserActivity::class.java).putExtra("mdp",mdp);
                startActivityForResult(i, REQUEST_UPDATE_USER);
            }
            R.id.logout_button -> {
                AlertDialog.Builder(this)
                    .setTitle("Déconnexion")
                    .setMessage("Voulez-vous vraiment vous déconnecter ?")
                    .setNegativeButton("Annuler", null)
                    .setPositiveButton("Se déconnecter") { _, _ ->
                        AccountManagement(this).logout()
                    }
                    .show()
            }
            R.id.delete_user_button -> {
                AlertDialog.Builder(this)
                    .setTitle("Supprimer votre compte")
                    .setMessage("Êtes-vous sûr de vouloir supprimer votre compte ? (Vous ne pourrez plus vous reconnecter avec ce compte)")
                    .setNegativeButton("Non", null)
                    .setPositiveButton("Oui") { _, _ ->
                        if (compteId.isBlank()) {
                            Toast.makeText(
                                this,
                                "Identifiant de compte introuvable",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            AsyncDeleteUser().execute(compteId)
                        }
                    }
                    .show()
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_UPDATE_USER && resultCode == RESULT_OK) {
            AsyncChargerInformations().execute()
        }
    }

    private inner class AsyncDeleteUser : AsyncTask<String, Void, Boolean>() {
        override fun doInBackground(vararg params: String?): Boolean {
            val accountId = params.firstOrNull() ?: return false
            var connection: HttpURLConnection? = null

            return try {
                connection = URL("http://10.0.2.2:8080/comptes/$accountId")
                    .openConnection() as HttpURLConnection
                connection.requestMethod = "DELETE"
                connection.connectTimeout = 15000
                connection.readTimeout = 15000

                val responseCode = connection.responseCode
                if (responseCode !in 200..299) {
                    Log.e("DELETE_USER", "Échec de suppression du compte: HTTP $responseCode")
                }
                responseCode in 200..299
            } catch (e: Exception) {
                Log.e("DELETE_USER", "Impossible de supprimer le compte.", e)
                false
            } finally {
                connection?.disconnect()
            }
        }

        override fun onPostExecute(success: Boolean) {
            Toast.makeText(
                this@UserActivity,
                if (success) "Compte supprimé avec succès" else "Erreur lors de la suppression du compte",
                Toast.LENGTH_LONG
            ).show()

            if (success) {
                AccountManagement(this@UserActivity).logout()
            }
        }
    }
}
