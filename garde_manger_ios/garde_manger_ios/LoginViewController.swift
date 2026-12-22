//
//  LoginViewController.swift
//  garde_manger_ios
//
//  Created by Ashley Rakotoarisoa on 10/12/2026.
//

import UIKit

class LoginViewController: UIViewController {

    @IBOutlet weak var melt: UITextField!
    @IBOutlet weak var pwt: UITextField!
    @IBOutlet weak var message_result: UILabel!
    @IBOutlet weak var loadingIcon: UIActivityIndicatorView!
    @IBOutlet weak var displayBtn: UIButton!
    let baseURL = Bundle.main.object(forInfoDictionaryKey: "API_BASE_URL") as? String ?? "http://192.168.1.25:8080"
    override func viewDidLoad() {
        super.viewDidLoad()
        loadingIcon.isHidden = true
        loadingIcon.stopAnimating()
        print(baseURL)
        pwt.isSecureTextEntry = true
        pwt.textContentType = .password
        pwt.autocorrectionType = .no
        displayBtn.setTitle("Afficher", for: .normal)
    }
    private func loginSuccess(compteId: String, compteEmail: String) {
        // Enregistrer la session
        SessionManager.shared.saveSession(
            compteId: compteId,
            compteEmail: compteEmail
        )
        // Afficher le Dashboard
        let storyboard = UIStoryboard(name: "Main", bundle: nil)
        let controller = storyboard.instantiateViewController(
            withIdentifier: "DashboardViewController"
        )
        navigationController?.setViewControllers(
            [controller],
            animated: true
        )
    }
    func regexCheck(_ regex: String, _ str: String) -> Bool {
        return str.range(of: regex, options: .regularExpression) != nil
    }
    @IBAction func connecter(_ sender: Any) {
        message_result.text = ""
        guard
            let email = melt.text?.trimmingCharacters(in: .whitespacesAndNewlines),
            !email.isEmpty,
            let mdp = pwt.text, !mdp.isEmpty
        else {
            message_result.text = "Tous les champs sont obligatoires"
            message_result.textColor = .red
            return
        }

        let regexMail = #"^[A-Z0-9a-z._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$"#
        guard regexCheck(regexMail, email) else {
            message_result.text = "Votre adresse email ne respecte pas le format classique"
            message_result.textColor = .red
            return
        }

        loadingIcon.isHidden = false
        loadingIcon.startAnimating()

        guard let url = URL(string: baseURL + "/login") else {
            loadingIcon.stopAnimating()
            loadingIcon.isHidden = true
            message_result.text = "URL de connexion invalide"
            message_result.textColor = .red
            return
        }

        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")

        let body: [String: String] = [
            "email": email,
            "password": mdp
        ]

        do {
            request.httpBody = try JSONSerialization.data(withJSONObject: body)
        } catch {
            loadingIcon.stopAnimating()
            loadingIcon.isHidden = true
            message_result.text = "Impossible de préparer la requête"
            message_result.textColor = .red
            return
        }

        URLSession.shared.dataTask(with: request) { data, response, error in
            DispatchQueue.main.async {
                self.loadingIcon.stopAnimating()
                self.loadingIcon.isHidden = true

                if let error = error {
                    self.message_result.text = error.localizedDescription
                    self.message_result.textColor = .red
                    return
                }

                if let httpResponse = response as? HTTPURLResponse,
                   !(200...299).contains(httpResponse.statusCode) {
                    self.message_result.text = "Le serveur a répondu avec le code \(httpResponse.statusCode)"
                    self.message_result.textColor = .red
                    return
                }

                guard let data = data else {
                    self.message_result.text = "Aucune réponse serveur"
                    self.message_result.textColor = .red
                    return
                }

                do {
                    let decoded = try JSONDecoder().decode(LoginResponse.self, from: data)

                    if decoded.success {
                        self.message_result.text = decoded.message
                        self.message_result.textColor = .green

                        if let userId = decoded.userId {
                            self.loginSuccess(
                                compteId: String(userId),
                                compteEmail: email
                            )
                        }
                    } else {
                        self.message_result.text = decoded.message
                        self.message_result.textColor = .red
                    }
                } catch {
                    self.message_result.text = "Réponse invalide du serveur"
                    self.message_result.textColor = .red
                }
            }
        }.resume()
    }
    @IBAction func displayPwd(_ sender: Any) {
        let existingText = pwt.text
        let isSecure = !pwt.isSecureTextEntry

        pwt.resignFirstResponder()

        pwt.isSecureTextEntry = isSecure

        pwt.becomeFirstResponder()

        // IMPORTANT : remettre le texte APRÈS
        // le retour du focus
        if let text = existingText {
            pwt.text = ""
            pwt.insertText(text)
        }
        if isSecure {
            displayBtn.setTitle("Afficher", for: .normal)
        } else {
            displayBtn.setTitle("Masquer", for: .normal)
        }
    }
}
