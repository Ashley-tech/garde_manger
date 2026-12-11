//
//  LoginResponse.swift
//  garde_manger_ios
//
//  Created by Ashley Rakotoarisoa on 11/12/2026.
//

import Foundation

struct LoginResponse: Codable {
    let message: String
    let success: Bool
    let compteid: Int
}
