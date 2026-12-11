//
//  SessionManager.swift
//  garde_manger_ios
//
//  Created by Ashley Rakotoarisoa on 11/12/2026.
//

import Foundation

class SessionManager {

    static let shared = SessionManager()
    private init() {}
    var compteId: String {
        return UserDefaults.standard.string(forKey: "compteId") ?? ""
    }
    var compteEmail: String {
        return UserDefaults.standard.string(forKey: "compteEmail") ?? ""
    }
    var isConnected: Bool {
        return !compteId.isEmpty && !compteEmail.isEmpty
    }
    func saveSession(compteId: String, compteEmail: String) {
        UserDefaults.standard.set(compteId, forKey: "compteId")
        UserDefaults.standard.set(compteEmail, forKey: "compteEmail")
    }
    func logout() {
        UserDefaults.standard.removeObject(forKey: "compteId")
        UserDefaults.standard.removeObject(forKey: "compteEmail")
    }

}
