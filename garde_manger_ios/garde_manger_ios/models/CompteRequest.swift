//
//  Compte.swift
//  garde_manger_ios
//
//  Created by Ashley Rakotoarisoa on 22/12/2026.
//

import Foundation

struct CompteRequest : Codable {
    let nom: String
    let prenom: String
    let email: String
    let mdp: String
    let dateNaissance: String
    let adresse: String?
    let adresseComp: String?
    let cp: String?
    let ville: String?
    let pays: String?
    let fonction: String?
}
