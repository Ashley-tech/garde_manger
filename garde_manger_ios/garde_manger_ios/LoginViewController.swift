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
    @IBOutlet weak var displayBtn: UIButton!
    override func viewDidLoad() {
        super.viewDidLoad()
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
    @IBAction func connecter(_ sender: Any) {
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
            displayBtn.setTitle("Afficher le mot de passe", for: .normal)
        } else {
            displayBtn.setTitle("Masquer le mot de passe", for: .normal)
        }
    }
}
