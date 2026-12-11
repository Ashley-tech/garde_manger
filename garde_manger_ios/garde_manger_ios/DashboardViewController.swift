//
//  DashboardViewController.swift
//  garde_manger_ios
//
//  Created by Ashley Rakotoarisoa on 10/12/2026.
//

import UIKit

class DashboardViewController: UIViewController {
    override func viewDidLoad() {
        super.viewDidLoad()
    }
    
    @IBAction func logoutButtonTapped(_ sender: UIButton) {
        // Supprimer la session
        SessionManager.shared.logout()
        // Retourner sur LoginView
        let storyboard = UIStoryboard(name: "Main", bundle: nil)
        let controller = storyboard.instantiateViewController(
            withIdentifier: "LoginViewController"
        )
        navigationController?.setViewControllers(
            [controller],
            animated: true
        )
    }
}
