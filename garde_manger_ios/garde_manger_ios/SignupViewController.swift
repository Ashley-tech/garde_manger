//
//  SignupViewController.swift
//  garde_manger_ios
//
//  Created by Ashley Rakotoarisoa on 11/12/2026.
//

import UIKit

class SignupViewController: UIViewController {

    @IBOutlet weak var displayBtn2: UIButton!
    @IBOutlet weak var displayBtn: UIButton!
    @IBOutlet weak var pwdT: UITextField!
    @IBOutlet weak var melrT: UITextField!
    @IBOutlet weak var melT: UITextField!
    @IBOutlet weak var fnT: UITextField!
    @IBOutlet weak var birthT: UIDatePicker!
    @IBOutlet weak var lnT: UITextField!
    @IBOutlet weak var pwdrT: UITextField!
    @IBOutlet weak var adresseT: UITextField!
    @IBOutlet weak var cadresseT: UITextField!
    @IBOutlet weak var villeT: UITextField!
    @IBOutlet weak var paysT: UITextField!
    @IBOutlet weak var cpT: UITextField!
    @IBOutlet weak var fct: UITextField!
    @IBOutlet weak var message_result: UILabel!
    let baseURL = Bundle.main.object(forInfoDictionaryKey: "API_BASE_URL") as? String ?? ""
    override func viewDidLoad() {
        super.viewDidLoad()

        pwdT.isSecureTextEntry = true
        pwdT.textContentType = .newPassword
        pwdT.autocorrectionType = .no
        displayBtn.setTitle("Afficher", for: .normal)

        pwdrT.isSecureTextEntry = true
        pwdrT.textContentType = .newPassword
        pwdrT.autocorrectionType = .no
        displayBtn2.setTitle("Afficher", for: .normal)
    }
    @IBAction func displaypwd(_ sender: Any) {
        let existingText = pwdT.text
        let isSecure = !pwdT.isSecureTextEntry

        pwdT.resignFirstResponder()

        pwdT.isSecureTextEntry = isSecure

        pwdT.becomeFirstResponder()

        // IMPORTANT : remettre le texte APRÈS
        // le retour du focus
        if let text = existingText {
            pwdT.text = ""
            pwdT.insertText(text)
        }
        if isSecure {
            displayBtn.setTitle("Afficher", for: .normal)
        } else {
            displayBtn.setTitle("Masquer", for: .normal)
        }
    }
    
    @IBAction func displaypwd2(_ sender: Any) {
        let existingText = pwdrT.text
        let isSecure = !pwdrT.isSecureTextEntry

        pwdrT.resignFirstResponder()

        pwdrT.isSecureTextEntry = isSecure

        pwdrT.becomeFirstResponder()

        // IMPORTANT : remettre le texte APRÈS
        // le retour du focus
        if let text = existingText {
            pwdrT.text = ""
            pwdrT.insertText(text)
        }
        if isSecure {
            displayBtn2.setTitle("Afficher", for: .normal)
        } else {
            displayBtn2.setTitle("Masquer", for: .normal)
        }
    }
    
    @IBAction func inscrire(_ sender: Any) {
        let formatter = DateFormatter()
        
        formatter.dateFormat = "yyyy-MM-dd"
        
        let formattedDate = formatter.string(from: birthT.date)
        
        print(formattedDate)
        if lnT.text == "" || fnT.text == "" || melT.text == "" || melrT.text == "" || pwdT.text == "" || pwdrT.text == ""{
            message_result.text = "Les champs avec * sont obligatoires"
            message_result.textColor = .red
            return
        }
        
        if melT.text != melrT.text {
            message_result.text = "Les 2 adresses mails saisis sont différents"
            message_result.textColor = .red
            return
        }
        
        if pwdT.text != pwdrT.text {
            message_result.text = "Les 2 mots de passe saisis sont différents"
            message_result.textColor = .red
            return
        }
        
        if pwdT.text?.count ?? 0 < 8 || pwdT.text?.count ?? 0 > 50 {
            message_result.text = "Le mot de passe doit avoir entre 8 et 50 caractères"
            message_result.textColor = .red
            return
        }
        let regexCp = #"^\d{5}$"#
        if cpT.text != "" {
            guard regexCheck(regexCp, cpT.text ?? "") else {
                message_result.text = "Le code postal que vous avez saisi doit contenir exactment 5 chiffres"
                message_result.textColor = .red
                return
            }
        }
        
        verifierCompteExistant(email: melT.text ?? "", dateNaissance: formattedDate)
    }

    private func verifierCompteExistant(email: String, dateNaissance: String) {
        guard let url = URL(string: baseURL + "/comptes/forgot-password") else {
            message_result.text = "URL du serveur invalide"
            message_result.textColor = .red
            return
        }

        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.httpBody = try? JSONSerialization.data(withJSONObject: ["email": email])

        URLSession.shared.dataTask(with: request) { data, response, error in
            DispatchQueue.main.async {
                if let error = error {
                    self.message_result.text = "Erreur de vérification : \(error.localizedDescription)"
                    self.message_result.textColor = .red
                    return
                }

                guard let httpResponse = response as? HTTPURLResponse,
                      (200...299).contains(httpResponse.statusCode),
                      let data = data else {
                    self.message_result.text = "Impossible de vérifier le compte auprès du serveur"
                    self.message_result.textColor = .red
                    return
                }

                do {
                    let result = try JSONDecoder().decode(LoginResponse.self, from: data)
                    guard !result.success else {
                        self.message_result.text = "Cette adresse e-mail possède déjà un compte"
                        self.message_result.textColor = .red
                        return
                    }

                    self.creerCompte(dateNaissance: dateNaissance)
                } catch {
                    self.message_result.text = "Réponse invalide du serveur lors de la vérification"
                    self.message_result.textColor = .red
                }
            }
        }.resume()
    }

    private func creerCompte(dateNaissance: String) {
        guard var url = URL(string: baseURL + "/comptes") else {
            message_result.text = "URL du serveur invalide"
            message_result.textColor = .red
            return
        }

        let compte = CompteRequest(
            nom: lnT.text ?? "",
            prenom: fnT.text ?? "",
            email: melT.text ?? "",
            mdp: pwdT.text ?? "",
            dateNaissance: dateNaissance,
            adresse: adresseT.text,
            adresseComp: cadresseT.text,
            cp: cpT.text,
            ville: villeT.text,
            pays: paysT.text,
            fonction: fct.text
        )

        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")

        do {
            request.httpBody = try JSONEncoder().encode(compte)
        } catch {
            message_result.text = "Impossible de préparer les informations du compte"
            message_result.textColor = .red
            return
        }

        URLSession.shared.dataTask(with: request) { _, response, error in
            DispatchQueue.main.async {
                if let error = error {
                    self.message_result.text = "Erreur lors de la création du compte : \(error.localizedDescription)"
                    self.message_result.textColor = .red
                    return
                }

                guard let httpResponse = response as? HTTPURLResponse,
                      (200...299).contains(httpResponse.statusCode) else {
                    self.message_result.text = "Le serveur n'a pas pu créer le compte"
                    self.message_result.textColor = .red
                    return
                }
                
                self.message_result.text = "Inscription réussie ! Vous allez recevoir un email de confirmation."
                self.message_result.textColor = .green
                url = URL(string: self.baseURL + "/sendMail")!

                var mailRequest = URLRequest(url: url)
                mailRequest.httpMethod = "POST"
                mailRequest.setValue("application/json", forHTTPHeaderField: "Content-Type")

                let mailBody: [String: String] = [
                    "email": self.melT.text!,
                    "subject": "Inscription effectué",
                    "content": """
                    Bonjour,<br /><br /> Nous vous confirmons votre inscription pour faire le suivi de votre stock d'aliments.<br /><br />ordialement,<br /><br />Garde-manger
                    """
                ]

                mailRequest.httpBody = try? JSONSerialization.data(withJSONObject: mailBody)

                URLSession.shared.dataTask(with: mailRequest) { data, response, error in

                     DispatchQueue.main.async {

                        if let error = error {
                             print("MAIL ERROR:", error.localizedDescription)
                             return
                        }

                        print("Mail envoyé ✔️")
                     }
                 }.resume()

                self.message_result.text = "Votre compte a été créé avec succès"
                self.message_result.textColor = .green
                DispatchQueue.main.asyncAfter(deadline: .now() + 1.5) {
                    self.navigationController?.popViewController(animated: true)
                }
            }
        }.resume()
    }
    
    func regexCheck(_ regex: String, _ str: String) -> Bool {
        return str.range(of: regex, options: .regularExpression) != nil
    }
    
}
