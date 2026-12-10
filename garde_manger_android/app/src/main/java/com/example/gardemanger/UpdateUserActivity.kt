package com.example.gardemanger

import android.app.ProgressDialog
import android.content.Intent
import android.os.AsyncTask
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.text.InputType
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.EditText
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

class UpdateUserActivity : AppCompatActivity(), View.OnClickListener {
    lateinit var signup : Button;
    lateinit var retour : Button;
    lateinit var display : Button;
    lateinit var mdp : EditText;
    lateinit var displayr : Button;
    lateinit var mdp_reconfirm : EditText;
    lateinit var email : EditText;
    lateinit var ln : EditText;
    lateinit var fn : EditText;
    lateinit var naissance : EditText;
    lateinit var adresse : EditText;
    lateinit var adresse_comp : EditText;
    lateinit var cp : EditText;
    lateinit var ville : EditText;
    lateinit var pays : EditText;
    lateinit var extras : Bundle;
    lateinit var fonction : EditText;
    var showPwd = false;
    var showReconfirmPwd = false;
    var compteId = "0"
    var oldEmail = ""
    var selectedMdp = ""
    var m =""
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_update_user)
        retour = findViewById(R.id.retour_button_update_user)
        retour.setOnClickListener(this)
        display = findViewById(R.id.pwddisplaybuttonsignup2)
        displayr = findViewById(R.id.pwdreconfirmdisplaybuttonsignup2)
        display.setOnClickListener(this)
        displayr.setOnClickListener(this)
        mdp = findViewById(R.id.editTextNewPassword2)
        mdp_reconfirm = findViewById(R.id.editTextNewPasswordReconfirm2)
        signup = findViewById(R.id.validate_update_user_button)
        signup.setOnClickListener(this)
        email = findViewById(R.id.editTextEmailU)
        ln = findViewById(R.id.editTextLNU)
        fn = findViewById(R.id.editTextFNU)
        naissance = findViewById(R.id.editTextDNU)
        adresse = findViewById(R.id.editTextAddressU)
        adresse_comp = findViewById(R.id.editTextAddressComplementU)
        cp = findViewById(R.id.editTextCPU)
        ville = findViewById(R.id.editTextCityU)
        pays = findViewById(R.id.editTextPaysU)
        fonction = findViewById(R.id.editTextFunctionU)
        val am = AccountManagement(this)
        compteId = am.getCompteId().toString()
        oldEmail = am.getCompteEmail().toString()
        extras = intent.extras!!
        m = extras.getString("mdp").toString()
        AsyncChargerInformations().execute()
    }

    override fun onBackPressed() {
        super.onBackPressed()
        AlertDialog.Builder(this)
            .setTitle("Modification de vos informations")
            .setMessage("Êtes-vous sûr de vouloir annuler toutes les modifications ?")
            .setNegativeButton("Non", null)
            .setPositiveButton("Oui") { _, _ ->
                finish()
            }
            .show()
    }

    override fun onClick(v: View) {
        var i : Intent;
        when(v.getId()) {
            R.id.retour_button_update_user -> {
                AlertDialog.Builder(this)
                    .setTitle("Modification de vos informations")
                    .setMessage("Êtes-vous sûr de vouloir annuler toutes les modifications ?")
                    .setNegativeButton("Non", null)
                    .setPositiveButton("Oui") { _, _ ->
                        finish()
                    }
                    .show()
            }

            R.id.pwddisplaybuttonsignup2 -> {
                if (showPwd) {
                    mdp.inputType =
                        InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                    showPwd = false;
                } else {
                    mdp.inputType =
                        InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    showPwd = true;
                }
            }

            R.id.pwdreconfirmdisplaybuttonsignup2 -> {
                if (showReconfirmPwd) {
                    mdp_reconfirm.inputType =
                        InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                    showReconfirmPwd = false;
                } else {
                    mdp_reconfirm.inputType =
                        InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    showReconfirmPwd = true;
                }
            }

            R.id.validate_update_user_button -> {
                if (email.text.toString() == "" || ln.text.toString() == "" || fn.text.toString() == "" || naissance.text.toString() == ""){
                    Toast.makeText(this, "Merci de renseigner obligatoirement tous les champs avec *.", Toast.LENGTH_SHORT).show()
                    return
                }
                if (!mdp.text.toString().equals(mdp_reconfirm.text.toString())){
                    Toast.makeText(this, "Les 2 mots de passe saisis sont différents. Veuillez recommencer.", Toast.LENGTH_SHORT).show()
                    return
                }

                if (!mdp.text.toString().equals("") && (mdp.text.toString().length < 8 || mdp.text.toString().length > 50)){
                    Toast.makeText(this, "Le mot de passe doit contenir entre 8 et 50 caractères.", Toast.LENGTH_SHORT).show()
                    return
                }
                var regexD = Regex("^\\d{4}-\\d{2}-\\d{2}$")
                if(!regexCheck(regexD,naissance.text.toString())) {
                    Toast.makeText(this, "Votre date de naissance ne respecte pas le format AAAA-MM-DD", Toast.LENGTH_SHORT).show()
                    return
                }

                if (mdp.text.toString().equals("")){
                    selectedMdp = m;
                } else {
                    selectedMdp = mdp.text.toString()
                }

                if (!email.text.toString().equals(oldEmail)){
                    AsyncCheck().execute((email.text.toString()))
                } else {
                    AsyncUpdateUser().execute(
                        ln.text.toString(),
                        fn.text.toString(),
                        email.text.toString(),
                        selectedMdp,
                        naissance.text.toString(),
                        adresse.text.toString(),
                        adresse_comp.text.toString(),
                        cp.text.toString(),
                        ville.text.toString(),
                        pays.text.toString(),
                        fonction.text.toString()
                    )
                }
            }
        }
    }

    private inner class AsyncMailAuto : AsyncTask<String, Void, String>() {
        private val pdLoading = ProgressDialog(this@UpdateUserActivity)
        private var co: HttpURLConnection? = null
        private var url: URL? = null
        private var idc: String? = null

        override fun doInBackground(vararg strings: String?): String {
            try {
                url = URL("http://10.0.2.2:8080/sendEmail")
            } catch (e: MalformedURLException) {
                e.printStackTrace()
                return "false"
            }

            try {
                co = url!!.openConnection() as HttpURLConnection
                co!!.readTimeout = 15000
                co!!.connectTimeout = 15000
                co!!.requestMethod = "POST"
                co!!.setRequestProperty(
                    "Content-Type",
                    "application/json; charset=UTF-8"
                )

                co!!.doInput = true
                co!!.doOutput = true

                val requestBody = JSONObject()
                    .put("to", strings[0])
                    .put("subject", strings[1])
                    .put("text", strings[2])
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
                    this@UpdateUserActivity,
                    "Vous pouvez désormais vous connecter avec votre nouvelle adresse email, mais nous n'avons pas pu vous envoyer un email de confirmation.",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            Toast.makeText(
                this@UpdateUserActivity,
                "Nous vous avons envoyé un email de confirmation. Vous pouvez désormais vous connecter avec votre nouvelle adresse email et votre mot de passe.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun regexCheck(re: Regex, str: String):Boolean{
        return re.matches(str)
    }

    private inner class AsyncCheck : AsyncTask<String, Void, String>() {
        private val pdLoading = ProgressDialog(this@UpdateUserActivity)
        private var co: HttpURLConnection? = null
        private var url: URL? = null
        private var idc: String? = null
        override fun onPreExecute() {
            super.onPreExecute()

            pdLoading.setMessage("Vérification de votre adresse mail...")
            pdLoading.setCancelable(false)
            pdLoading.show()
        }

        override fun doInBackground(vararg strings: String?): String {
            try {
                url = URL("http://10.0.2.2:8080/comptes/forgot-password")
            } catch (e: MalformedURLException) {
                e.printStackTrace()
                return "false"
            }

            try {
                co = url!!.openConnection() as HttpURLConnection
                co!!.readTimeout = 15000
                co!!.connectTimeout = 15000
                co!!.requestMethod = "POST"
                co!!.setRequestProperty(
                    "Content-Type",
                    "application/json; charset=UTF-8"
                )

                co!!.doInput = true
                co!!.doOutput = true

                val requestBody = JSONObject().put("email", strings[0]).toString()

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
                return if (responseCode == HttpURLConnection.HTTP_OK) {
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
            try {
                val json = JSONObject(result)
                val found = json.getBoolean("success")
                if (found) {
                    val idc = json.getInt("userId").toString()
                    Toast.makeText(
                        this@UpdateUserActivity,
                        "Votre adresse mail saisi existe dans notre base de données. Merci de renseigner une autre adresse mail",
                        Toast.LENGTH_LONG
                    ).show()
                    return;
                }
                AsyncUpdateUser().execute(
                    ln.text.toString(),
                    fn.text.toString(),
                    email.text.toString(),
                    selectedMdp,
                    naissance.text.toString(),
                    adresse.text.toString(),
                    adresse_comp.text.toString(),
                    cp.text.toString(),
                    ville.text.toString(),
                    pays.text.toString(),
                    fonction.text.toString()
                )
            } catch (e: Exception) {
                Toast.makeText(
                    this@UpdateUserActivity,
                    "Erreur de parsing JSON",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private inner class AsyncUpdateUser : AsyncTask<String, Void, String>() {
        private val pdLoading = ProgressDialog(this@UpdateUserActivity)
        private var co: HttpURLConnection? = null
        private var url: URL? = null
        private var idc: String? = null
        override fun onPreExecute() {
            super.onPreExecute()

            pdLoading.setMessage("Modification de vos informations...")
            pdLoading.setCancelable(false)
            pdLoading.show()
        }

        override fun doInBackground(vararg strings: String?): String {
            try {
                url = URL("http://10.0.2.2:8080/comptes/${compteId}")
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
                    .put("nom", strings[0])
                    .put("prenom", strings[1])
                    .put("email", strings[2])
                    .put("mdp", strings[3])
                    .put("dateNaissance", strings[4])
                    .put("adresse", strings[5])
                    .put("adresseComp", strings[6])
                    .put("cp", strings[7])
                    .put("ville", strings[8])
                    .put("pays", strings[9])
                    .put("fonction", strings[10])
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
                    this@UpdateUserActivity,
                    "Une erreur s'est produite lors de la modification des informations. Veuillez réessayer ultérieurement.",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            Toast.makeText(
                this@UpdateUserActivity,
                "La modification de vos informations a été effectué avec succès.",
                Toast.LENGTH_LONG
            ).show()
            if (!email.text.toString().equals(oldEmail)) {
                AsyncMailAuto().execute(
                    email.text.toString(),
                    "Modification de votre compte Garde-Manger",
                    "Bonjour ${fn.text.toString()},\n\n Votre compte Garde-Manger a été modifié avec succès. Votre nouvelle adresse email est : ${email.text.toString()}.\n\nSi vous n'êtes pas à l'origine de cette modification, veuillez nous contacter immédiatement.\n\nCordialement,\nL'équipe Garde-Manger"
                )
                val am = AccountManagement(this@UpdateUserActivity)
                am.updateInfo(compteId,email.text.toString())
            }
            setResult(RESULT_OK)
            finish()
        }
    }

    private inner class AsyncChargerInformations : AsyncTask<Void, Void, UpdateUserActivity.InformationsCompte?>() {
        override fun doInBackground(vararg params: Void?): UpdateUserActivity.InformationsCompte? {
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

                UpdateUserActivity.InformationsCompte(
                    nom = valeur("nom"),
                    prenom = valeur("prenom"),
                    email = valeur("email"),
                    dateNaissance = valeur("dateNaissance"),
                    adresse = valeur("adresse"),
                    adresseComp = valeur("adresseComp"),
                    cp = valeur("cp"),
                    city = valeur("ville"),
                    pays = valeur("pays"),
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

        override fun onPostExecute(result: UpdateUserActivity.InformationsCompte?) {
            if (result == null) {
                Toast.makeText(
                    this@UpdateUserActivity,
                    "Impossible de charger vos informations.",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            ln.setText(result.nom)
            fn.setText(result.prenom)
            email.setText(result.email)
            naissance.setText(result.dateNaissance)
            adresse.setText(result.adresse)
            adresse_comp.setText(result.adresseComp)
            cp.setText(result.cp)
            ville.setText(result.city)
            pays.setText(result.pays)
            fonction.setText(result.fonction)
        }
    }

    private data class InformationsCompte(
        val nom: String,
        val prenom: String,
        val email: String,
        val dateNaissance: String,
        val adresse: String,
        val adresseComp: String,
        val cp: String,
        val city: String,
        val pays: String,
        val fonction: String
    )
}